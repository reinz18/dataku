package id.meter.dataku.sync

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.AndroidEntryPoint
import id.meter.dataku.R
import id.meter.dataku.domain.Notifier
import id.meter.dataku.domain.QuotaEngine
import id.meter.dataku.widget.RingWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import javax.inject.Inject

/** Pembaruan manual dari layar utama: jalan sebentar sebagai foreground service lalu berhenti. */
@AndroidEntryPoint
class SampleService : Service() {

    @Inject lateinit var sampler: Sampler
    @Inject lateinit var engine: QuotaEngine
    @Inject lateinit var notifier: Notifier

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var job: Job? = null
    private var latestStartId = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this, Notifier.ID_SYNC, notifier.ongoing(getString(R.string.notif_sync)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        latestStartId = startId
        if (job?.isActive == true) return START_NOT_STICKY
        job = scope.launch {
            try {
                sampler.sample()
                engine.evaluate()
                RingWidget().updateAll(applicationContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SyncStatus.save(applicationContext, "Gagal memperbarui: ${e.message}")
            } finally {
                stopSelf(latestStartId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
