package id.meter.dataku.sync

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.TrafficStats
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import id.meter.dataku.data.AppDb
import id.meter.dataku.data.AppPolicy
import id.meter.dataku.data.UsageBucket
import id.meter.dataku.domain.QuotaEngine
import id.meter.dataku.util.Fmt
import id.meter.dataku.util.Permissions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Membaca pemakaian data dari NetworkStatsManager dan menyimpannya per jam per UID. */
@Singleton
class Sampler @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val db: AppDb,
    private val engine: QuotaEngine
) {
    private val hour = 3_600_000L
    private val pm: PackageManager = ctx.packageManager
    private val pkgCache = ConcurrentHashMap<Int, String>()
    @Volatile private var lastError: String? = null
    private val lock = Mutex()

    /** true bila pembacaan terakhir benar-benar mengubah isi database. */
    @Volatile var lastChanged: Boolean = false
        private set

    /** Mengembalikan jumlah baris yang disimpan (0 bila izin belum ada atau pembacaan gagal). */
    suspend fun sample(now: Long = System.currentTimeMillis()): Int = withContext(Dispatchers.IO) {
        lock.withLock { doSample(now) }
    }

    private suspend fun doSample(now: Long): Int {
        lastChanged = false
        if (!Permissions.hasUsageAccess(ctx)) {
            SyncStatus.save(ctx, "Izin akses penggunaan belum aktif.")
            throw IllegalStateException("Izin akses penggunaan belum aktif")
        }
        val nsm = ctx.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager

        // Data lama dibuat dengan query yang salah (tanpa rincian per jam): buang sekali saja.
        val prefs = ctx.getSharedPreferences("dw_sync", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("details_v2", false)) {
            db.openHelper.writableDatabase.execSQL("DELETE FROM usage_bucket")
            prefs.edit().putBoolean("details_v2", true).apply()
        }

        val floor = (now - 35L * 24 * hour) / hour * hour
        val start = if (!prefs.getBoolean("lookback_v3", false)) floor
            else maxOf(db.usage().lastMobileBucket() - 48L * hour, floor)

        lastError = null
        val mobile = read(nsm, ConnectivityManager.TYPE_MOBILE, 0, start, now)
        val wifi = read(nsm, ConnectivityManager.TYPE_WIFI, 1, start, now)
        if (mobile == null || wifi == null) {
            SyncStatus.save(ctx, "Gagal membaca statistik jaringan: ${lastError ?: "tidak diketahui"}")
            throw IllegalStateException(lastError ?: "Statistik jaringan gagal")
        }
        val rows = mobile + wifi

        // Tulis hanya bila isinya berbeda dari yang sudah tersimpan, supaya layar tidak dihitung ulang percuma.
        val oldRows = db.usage().rowsBetween(start, now)
        val changed = !sameUsage(oldRows, rows)
        lastChanged = changed
        if (changed) {
            // Hapus dulu rentang yang dibaca ulang supaya tidak ganda (kunci utama tabel auto-increment).
            db.withTransaction {
                db.openHelper.writableDatabase.execSQL(
                    "DELETE FROM usage_bucket WHERE bucketStart >= ? AND bucketStart < ?", arrayOf<Any>(start, now)
                )
                db.usage().insertAll(rows)
            }
            ensurePolicies(rows.map { it.packageName }.distinct())
        }
        prefs.edit().putBoolean("lookback_v3", true).apply()
        db.usage().pruneOlderThan(now - 60L * 24 * hour)

        val mobileBytes = mobile.sumOf { it.rxBytes + it.txBytes }
        val sinceBoot = TrafficStats.getMobileRxBytes() + TrafficStats.getMobileTxBytes()
        val time = SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).format(Date(now))
        val newest = mobile.maxOfOrNull { it.bucketStart }
        val newestInfo = if (newest != null)
            " · data terbaru " + SimpleDateFormat("d MMM HH:mm", Locale("id", "ID")).format(Date(newest))
        else " · tidak ada data seluler"
        val periodInfo = db.plan().getAny()?.let {
            val ps = engine.periodStart(it)
            val used = db.usage().mobileUsedBetween(ps, now)
            val d = SimpleDateFormat("d MMM", Locale("id", "ID")).format(Date(ps))
            " · periode ini ${Fmt.bytes(used)} (sejak $d)"
        } ?: ""
        SyncStatus.save(
            ctx,
            "Diperbarui $time · seluler terbaca ${Fmt.bytes(mobileBytes)} (${mobile.size} data)" +
                newestInfo + periodInfo + " · seluler sejak HP menyala ${Fmt.bytes(sinceBoot)}"
        )
        return rows.size
    }

    private fun read(
        nsm: NetworkStatsManager, type: Int, net: Int, start: Long, end: Long
    ): List<UsageBucket>? {
        val stats = try {
            nsm.queryDetails(type, null, start, end)
        } catch (e: Exception) {
            lastError = e.javaClass.simpleName + ": " + (e.message ?: "")
            return null
        }
        val acc = HashMap<Pair<Int, Long>, LongArray>()
        val bucket = NetworkStats.Bucket()
        try {
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                if (bucket.startTimeStamp < start || bucket.startTimeStamp >= end) continue
                val a = acc.getOrPut(bucket.uid to bucket.startTimeStamp) { LongArray(2) }
                a[0] += bucket.rxBytes
                a[1] += bucket.txBytes
            }
        } finally {
            stats.close()
        }
        return acc.entries
            .filter { it.value[0] + it.value[1] > 0 }
            .map { (k, v) ->
                UsageBucket(
                    packageName = pkgOf(k.first),
                    uid = k.first,
                    rxBytes = v[0],
                    txBytes = v[1],
                    bucketStart = k.second,
                    networkType = net,
                    isTethered = k.first == NetworkStats.Bucket.UID_TETHERING,
                    sampledAt = end
                )
            }
    }

    private fun pkgOf(uid: Int): String = pkgCache.getOrPut(uid) {
        when (uid) {
            NetworkStats.Bucket.UID_TETHERING -> "tethering"
            NetworkStats.Bucket.UID_REMOVED -> "removed"
            else -> pm.getPackagesForUid(uid)?.firstOrNull() ?: "uid:$uid"
        }
    }

    private suspend fun ensurePolicies(pkgs: List<String>) {
        val dao = db.appPolicy()
        pkgs.chunked(500).forEach { chunk ->
            val have = dao.existing(chunk).toSet()
            val fresh = chunk.filter { it !in have }.map { AppPolicy(it, label = labelOf(it)) }
            if (fresh.isNotEmpty()) dao.insertAll(fresh)
        }
    }

    private fun labelOf(pkg: String): String = try {
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        when (pkg) {
            "tethering" -> "Tethering / Hotspot"
            "removed" -> "Aplikasi sudah dihapus"
            else -> pkg
        }
    }
}
