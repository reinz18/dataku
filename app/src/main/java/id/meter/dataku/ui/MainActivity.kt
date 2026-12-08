package id.meter.dataku.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import id.meter.dataku.sync.SampleService
import id.meter.dataku.sync.Scheduler
import id.meter.dataku.util.Permissions
import id.meter.dataku.vpn.BlockVpnService

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val vpnConsent =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            if (r.resultCode == RESULT_OK) BlockVpnService.start(this) else vm.saveMode("NORMAL")
        }

    /** NORMAL mematikan VPN. HEMAT dan PROTEKSI menyalakannya (butuh persetujuan sekali). */
    private fun applyMode(mode: String) {
        vm.saveMode(mode)
        // NORMAL: layanan tetap hidup supaya blokir manual terus berlaku (tanpa blokir, antarmuka ditutup).
        ensureVpn()
    }

    private fun ensureVpn() {
        val consent = VpnService.prepare(this)
        if (consent == null) BlockVpnService.start(this) else vpnConsent.launch(consent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        Scheduler.schedule(this)
        if (id.meter.dataku.domain.MeterPrefs.always(this)) id.meter.dataku.sync.MeterService.start(this)

        // Selama layar terlihat, baca data langsung tiap 30 detik (tidak bergantung pada WorkManager).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    vm.syncOnce()
                    delay(60_000)
                }
            }
        }

        setContent {
            AppRoot(
                vm = vm,
                onRefresh = { lifecycleScope.launch { vm.syncOnce(force = true) } },
                onGrant = { startActivity(Permissions.usageAccessIntent()) },
                onMode = ::applyMode,
                onBlock = { vm.block(it); ensureVpn() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshAccess()
        if (VpnService.prepare(this) == null) BlockVpnService.start(this)
    }
}
