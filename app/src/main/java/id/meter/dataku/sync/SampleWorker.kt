package id.meter.dataku.sync

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import id.meter.dataku.domain.QuotaEngine
import id.meter.dataku.widget.RingWidget
import kotlinx.coroutines.CancellationException

@HiltWorker
class SampleWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted params: WorkerParameters,
    private val sampler: Sampler,
    private val engine: QuotaEngine
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = try {
        sampler.sample()
        engine.evaluate()
        RingWidget().updateAll(applicationContext)
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SyncStatus.save(applicationContext, "Gagal (latar belakang): ${e.javaClass.simpleName}: ${e.message}")
        Result.retry()
    }
}
