package id.meter.dataku.domain

import android.content.Context
import android.content.pm.ApplicationInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import id.meter.dataku.R
import id.meter.dataku.data.AppDb
import id.meter.dataku.data.ThresholdFired
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Menghitung sisa kuota dan menjalankan aksi ambang. */
@Singleton
class QuotaEngine @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val db: AppDb,
    private val notifier: Notifier
) {
    companion object {
        private const val LEVEL_OVER = 999
        private const val ID_NOTIFY = 1
        private const val ID_BLOCK = 3
        private const val ID_EXPIRED = 4
        private const val ID_OVER = 5
    }

    /** Awal periode = sehari setelah reset bulan sebelumnya. */
    fun periodStart(resetAt: Long): Long {
        val d = Instant.ofEpochMilli(resetAt).atZone(ZoneId.systemDefault()).toLocalDate().minusMonths(1)
        return endOfDay(d) + 1
    }

    suspend fun snapshot(now: Long = System.currentTimeMillis()): QuotaSnapshot? {
        val plan = db.plan().get() ?: return null
        val start = periodStart(plan.resetAt)
        val used = db.usage().mobileUsedBetween(start, now)
        val adjust = db.plan().lastAdjust()?.takeIf { it.at >= start }
        val sinceAdjust = if (adjust != null) db.usage().mobileUsedBetween(adjust.at, now) else 0L
        return SnapshotBuilder.build(
            plan, used, sinceAdjust, adjust, db.plan().thresholds(plan.id), now
        )
    }

    suspend fun evaluate(now: Long = System.currentTimeMillis()) {
        val plan = db.plan().get() ?: return
        var snap = snapshot(now) ?: return

        if (snap.state == QuotaState.EXPIRED) {
            notifier.alert(
                ID_EXPIRED, ctx.getString(R.string.app_name), ctx.getString(R.string.periode_berakhir)
            )
            val newReset = nextResetAt(plan.resetAt, now)
            db.plan().upsert(plan.copy(resetAt = newReset))
            db.plan().pruneFiredBefore(plan.resetAt)
            db.appPolicy().releaseAuto()
            snap = snapshot(now) ?: return
        }

        val resetAt = db.plan().get()?.resetAt ?: return

        if (snap.state == QuotaState.OVER) {
            fireOnce(plan.id, LEVEL_OVER, resetAt, now) {
                notifier.alert(ID_OVER, ctx.getString(R.string.app_name), ctx.getString(R.string.kuota_habis), 100)
            }
        }
        if (snap.state != QuotaState.EXPIRED) {
            db.plan().thresholds(plan.id)
                .sortedBy { it.percent }
                .filter { snap.usedPct >= it.percent }
                .forEach { t ->
                    fireOnce(plan.id, t.level, resetAt, now) { apply(t.action, snap) }
                }
        }
    }

    private suspend fun fireOnce(
        planId: Int, level: Int, resetAt: Long, now: Long, action: suspend () -> Unit
    ) {
        if (db.plan().alreadyFired(planId, level, resetAt)) return
        db.plan().markFired(ThresholdFired(planId, level, resetAt, now))
        action()
    }

    private suspend fun apply(action: String, snap: QuotaSnapshot) {
        val title = ctx.getString(R.string.ambang_tercapai)
        val text = ctx.getString(R.string.sisa_tinggal, snap.remainingPct)
        if (action != "BLOCK") {
            notifier.alert(ID_NOTIFY, title, text, snap.usedPct)
            return
        }
        notifier.alert(ID_BLOCK, title, text, snap.usedPct)
        // Pemutusan otomatis hanya di mode Proteksi. Aplikasi sistem dan pengecualian tetap aman.
        if (db.mode().get()?.mode == "PROTECT") {
            db.appPolicy().blockAllExcept(db.appPolicy().bypassList() + systemPackages(), "AUTO_THRESHOLD")
        }
    }

    private fun systemPackages(): List<String> {
        val pm = ctx.packageManager
        val out = ArrayList<String>()
        db.openHelper.readableDatabase.query("SELECT packageName FROM app_policy").use { c ->
            while (c.moveToNext()) {
                val p = c.getString(0)
                try {
                    if (pm.getApplicationInfo(p, 0).flags and ApplicationInfo.FLAG_SYSTEM != 0) out += p
                } catch (_: Exception) {
                    out += p // tidak dikenal (mis. "tethering", "uid:123"): jangan disentuh
                }
            }
        }
        out += ctx.packageName
        return out
    }
}
