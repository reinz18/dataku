package id.meter.dataku.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import id.meter.dataku.data.AppDb
import id.meter.dataku.vpn.BlockVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BootEntry {
    fun db(): AppDb
}

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        Scheduler.schedule(context)

        val db = EntryPointAccessors
            .fromApplication(context.applicationContext, BootEntry::class.java)
            .db()
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (id.meter.dataku.domain.MeterPrefs.always(context)) MeterService.start(context)
                val on = id.meter.dataku.vpn.VpnPolicy.shouldStartAtBoot(db.mode().get()?.protectionEnabled == true, db.appPolicy().hasBlocked())
                if (on && VpnService.prepare(context) == null) BlockVpnService.start(context)
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }
}
