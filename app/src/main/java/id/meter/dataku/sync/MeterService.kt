package id.meter.dataku.sync

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.AndroidEntryPoint
import id.meter.dataku.data.AppDb
import id.meter.dataku.domain.MeterPrefs
import id.meter.dataku.domain.Notifier
import id.meter.dataku.domain.QuotaEngine
import id.meter.dataku.widget.RingWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Notifikasi meter yang selalu tampil di panel notifikasi (kecuali aplikasi dimatikan paksa).
 * Layanan ini hanya berjalan bila pengaturan "Selalu tampilkan" aktif.
 */
@AndroidEntryPoint
class MeterService : Service() {

    companion object {
        fun start(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, MeterService::class.java))
        }
        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, MeterService::class.java)) }
    }

    @Inject lateinit var sampler: Sampler
    @Inject lateinit var engine: QuotaEngine
    @Inject lateinit var notifier: Notifier
    @Inject lateinit var db: AppDb

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var running = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this, Notifier.ID_METER, notifier.meterEmpty(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
        if (!MeterPrefs.always(this)) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!running) {
            running = true
            scope.launch {
                var tick = 0
                while (isActive) {
                    try {
                        if (!MeterPrefs.always(this@MeterService)) break
                        // Tiap ~5 menit baca ulang pemakaian; tiap 60 detik cukup menyegarkan tampilan.
                        if (BackgroundPolicy.shouldSample(tick)) {
                            sampler.sample()
                            engine.evaluate()
                            RingWidget().updateAll(applicationContext)
                        }
                        refresh()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        SyncStatus.save(applicationContext, "Gagal memperbarui meter: ${e.message}")
                    }
                    tick++
                    delay(BackgroundPolicy.REFRESH_MS)
                }
                stopSelf()
            }
        }
        return START_STICKY
    }

    /** Selalu dikirim ulang dengan ID yang sama, jadi bila sempat digeser ia muncul lagi. */
    private suspend fun refresh() {
        val snap = engine.snapshot()
        val plan = db.plan().get()
        if (snap == null || plan == null) {
            notifier.post(Notifier.ID_METER, notifier.meterEmpty())
            return
        }
        val marks = db.plan().thresholds(plan.id).map { it.percent }
        notifier.post(Notifier.ID_METER, notifier.meter(snap, marks))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
