package id.meter.dataku.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.os.PowerManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.VpnService
import android.os.ParcelFileDescriptor
import dagger.hilt.android.AndroidEntryPoint
import id.meter.dataku.data.AppDb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.IOException
import javax.inject.Inject

/**
 * VPN lokal untuk memutus koneksi aplikasi yang diblokir saat memakai data seluler.
 *
 * Aturan:
 *  - Blokir manual (tombol Blokir): berlaku di semua jaringan, tanpa perlu mode apa pun.
 *  - Blokir otomatis (Proteksi, saat ambang tercapai): hanya di data seluler.
 *  - Hemat Data: saat layar mati dan memakai data seluler, semua aplikasi pengguna
 *    (kecuali pengecualian) diputus supaya tidak menyedot kuota di latar belakang.
 *
 * Cara kerja: hanya aplikasi yang diblokir yang diarahkan ke antarmuka VPN (addAllowedApplication),
 * lalu semua paketnya dibuang. Aplikasi lain tidak tersentuh. Di Wi-Fi antarmuka ditutup, jadi
 * blokir otomatis tidak berlaku. Tidak ada lalu lintas yang diteruskan atau dikirim ke mana pun.
 */
@AndroidEntryPoint
class BlockVpnService : VpnService() {

    companion object {
        fun start(ctx: Context) { ContextCompat.startForegroundService(ctx, Intent(ctx, BlockVpnService::class.java)) }
        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, BlockVpnService::class.java)) }
    }

    @Inject lateinit var db: AppDb

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val onCellular = MutableStateFlow(false)
    private val screenOn = MutableStateFlow(true)
    private var screenReceiver: BroadcastReceiver? = null
    private var tun: ParcelFileDescriptor? = null
    @Volatile private var revoked = false
    private var watching = false
    private lateinit var cm: ConnectivityManager

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            onCellular.value = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
                !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
        override fun onLost(network: Network) { onCellular.value = false }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("vpn_service_quiet", "Layanan proteksi (latar belakang)", NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false); setSound(null, null); enableVibration(false) })
        startForeground(701, Notification.Builder(this, "vpn_service_quiet").setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("DATAKU").setContentText("Proteksi VPN aktif").setOnlyAlertOnce(true).setOngoing(true).build())
        if (!watching) {
            watching = true
            cm = getSystemService(ConnectivityManager::class.java)
            cm.registerDefaultNetworkCallback(callback)

            screenOn.value = getSystemService(PowerManager::class.java).isInteractive
            screenReceiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    screenOn.value = i.action != Intent.ACTION_SCREEN_OFF
                }
            }
            registerReceiver(screenReceiver, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            })

            scope.launch {
                combine(
                    db.appPolicy().observeBlocked(),
                    db.appPolicy().observeManual(),
                    db.mode().observeMode(),
                    onCellular,
                    screenOn
                ) { all, manual, mode, cellular, screen ->
                    val auto = VpnPolicy.targets(all.toSet(), manual.toSet(), mode, cellular)
                    val saver = cellular && mode == "SAVER" && !screen
                    Triple(auto.toSet(), saver, Unit)
                }
                    .distinctUntilChanged()
                    .collect { (blocked, saver, _) ->
                        val extra = if (saver) saverTargets() else emptyList()
                        applyBlockList((blocked + extra).toList())
                    }
            }
        }
        return START_STICKY
    }

    /** Semua aplikasi pengguna (bukan sistem) yang tidak masuk daftar pengecualian. */
    private suspend fun saverTargets(): List<String> {
        val bypass = db.appPolicy().bypassList().toSet()
        return db.appPolicy().allPackages().filter { p ->
            p !in bypass && p != packageName && try {
                packageManager.getApplicationInfo(p, 0).flags and ApplicationInfo.FLAG_SYSTEM == 0
            } catch (_: PackageManager.NameNotFoundException) { false }
        }
    }

    @Synchronized
    private fun applyBlockList(pkgs: List<String>) {
        if (revoked) return
        val targets = pkgs.filter { it != packageName && isInstalled(it) }
        if (targets.isEmpty()) { closeTun(); return }

        val builder = Builder()
            .setSession("DataWatch")
            .addAddress("10.255.255.1", 32)
            .addRoute("0.0.0.0", 0)
            .addAddress("fd00:da7a::1", 128)
            .addRoute("::", 0)
        var registered = 0
        targets.forEach {
            try { builder.addAllowedApplication(it); registered++ } catch (_: PackageManager.NameNotFoundException) {}
        }

        if (!VpnPolicy.canEstablish(registered)) { closeTun(); return }
        val fresh = try { builder.establish() } catch (e: Exception) { null }
        if (fresh == null) {
            // Izin VPN dicabut atau belum diberikan.
            disableProtection()
            return
        }
        val old = tun
        tun = fresh
        scope.launch { drain(fresh) }
        try { old?.close() } catch (_: IOException) {}
    }

    /** Membaca dan membuang semua paket. Berhenti sendiri saat antarmuka ditutup. */
    private fun drain(fd: ParcelFileDescriptor) {
        val input = FileInputStream(fd.fileDescriptor)
        val buf = ByteArray(32_767)
        try {
            while (true) if (input.read(buf) < 0) break
        } catch (_: IOException) {
        }
    }

    private fun isInstalled(pkg: String): Boolean = try {
        packageManager.getApplicationInfo(pkg, 0); true
    } catch (_: PackageManager.NameNotFoundException) { false }

    @Synchronized
    private fun closeTun() {
        try { tun?.close() } catch (_: IOException) {}
        tun = null
    }

    /** Dipanggil sistem saat pengguna mematikan VPN dari pengaturan Android. */
    override fun onRevoke() {
        disableProtection()
    }

    private fun disableProtection() {
        revoked = true
        closeTun()
        CoroutineScope(Dispatchers.IO).launch {
            try { withContext(NonCancellable) { db.mode().setProtection(false); db.appPolicy().releaseAuto() } }
            finally { stopSelf() }
        }
    }

    override fun onDestroy() {
        if (watching) try { cm.unregisterNetworkCallback(callback) } catch (_: Exception) {}
        screenReceiver?.let { try { unregisterReceiver(it) } catch (_: Exception) {} }
        closeTun()
        scope.cancel()
        super.onDestroy()
    }
}
