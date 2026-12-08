package id.meter.dataku.ui

import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.FlowPreview
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.room.withTransaction
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import id.meter.dataku.data.AppDb
import id.meter.dataku.data.AppTotal
import id.meter.dataku.data.ManualAdjust
import id.meter.dataku.data.QuotaPlan
import id.meter.dataku.data.Threshold
import id.meter.dataku.data.UsageMode
import id.meter.dataku.domain.QuotaEngine
import id.meter.dataku.domain.QuotaSnapshot
import id.meter.dataku.domain.QuotaCalendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import id.meter.dataku.sync.Sampler
import id.meter.dataku.sync.Scheduler
import id.meter.dataku.sync.SyncStatus
import id.meter.dataku.util.Fmt
import id.meter.dataku.util.Permissions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class HistBar(val label: String, val bytes: Long)

data class HomeState(
    val loaded: Boolean = false,
    val plan: QuotaPlan? = null,
    val snap: QuotaSnapshot? = null,
    val top: List<AppTotal> = emptyList(),
    val hasAccess: Boolean = true,
    val mode: String = "NORMAL",
    val rx: Long = 0,
    val tx: Long = 0,
    val hist: List<HistBar> = emptyList(),
    val thresholds: List<Threshold> = emptyList()
)

private const val DAY = 86_400_000L
private val ID = Locale("id", "ID")

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val db: AppDb,
    private val engine: QuotaEngine,
    private val sampler: Sampler
) : ViewModel() {

    private val zone = ZoneId.systemDefault()
    private val access = MutableStateFlow(Permissions.hasUsageAccess(ctx))
    private val bump = MutableStateFlow(0)
    private val modeState = MutableStateFlow("NORMAL")

    init {
        viewModelScope.launch(Dispatchers.IO) {
            modeState.value = db.mode().get()?.mode ?: "NORMAL"
        }
    }

    val syncInfo: StateFlow<String> =
        SyncStatus.flow(ctx).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncStatus.get(ctx))

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val state: StateFlow<HomeState> =
        combine(db.plan().observeAny(), access, bump, modeState) { plan, hasAccess, _, mode ->
            Triple(plan, hasAccess, mode)
        }
            .flatMapLatest { (plan, hasAccess, mode) ->
                if (plan == null) {
                    flowOf(HomeState(loaded = true, hasAccess = hasAccess, mode = mode))
                } else {
                    db.usage()
                        .observeTopConsumers(engine.periodStart(plan), Long.MAX_VALUE, 20)
                        .debounce(400)
                        .map { top -> build(plan, hasAccess, mode, top) }
                }
            }
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    @OptIn(ExperimentalCoroutinesApi::class)
    val daily: StateFlow<List<HistBar>> =
        flow {
            while (true) {
                emit(LocalDate.now())
                delay(30_000)
            }
        }.distinctUntilChanged().flatMapLatest { today ->
            val first = today.minusDays(6)
            db.usage().observeMobilePoints(QuotaCalendar.start(first), QuotaCalendar.start(today.plusDays(1))).map { pts ->
                val totals = pts.groupBy { QuotaCalendar.date(it.at) }
                val fmt = DateTimeFormatter.ofPattern("d/M")
                (0L..6L).map { i ->
                    val day = first.plusDays(i)
                    HistBar(day.format(fmt), totals[day]?.sumOf { it.total } ?: 0L)
                }
            }
        }
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private suspend fun build(plan: QuotaPlan, hasAccess: Boolean, mode: String, top: List<AppTotal>): HomeState {
        val now = System.currentTimeMillis()
        val start = engine.periodStart(plan)
        val snap = if (plan.active) engine.snapshot(now) else null
        val (rx, tx) = rxTx(start)
        val fmt = DateTimeFormatter.ofPattern("d MMM", ID)
        val hist = (0..4).map { k ->
            val t = start + k * 7 * DAY
            val bytes = if (t > now) 0L else db.usage().mobileUsedBetween(start, minOf(t + DAY - 1, now))
            HistBar(Instant.ofEpochMilli(t).atZone(zone).format(fmt), bytes)
        }
        return HomeState(
            loaded = true, plan = plan, snap = snap, top = top, hasAccess = hasAccess, mode = mode,
            rx = rx, tx = tx, hist = hist, thresholds = db.plan().thresholds(plan.id)
        )
    }

    private fun rxTx(from: Long): Pair<Long, Long> =
        db.openHelper.readableDatabase.query(
            "SELECT COALESCE(SUM(rxBytes),0), COALESCE(SUM(txBytes),0) FROM usage_bucket " +
                "WHERE networkType = 0 AND bucketStart >= ?",
            arrayOf<Any>(from)
        ).use { c -> if (c.moveToFirst()) c.getLong(0) to c.getLong(1) else 0L to 0L }

    /** Membaca data sekarang, lalu memaksa tampilan dihitung ulang. */
    suspend fun syncOnce(force: Boolean = false) {
        withContext(Dispatchers.IO) {
            try {
                sampler.sample()
                engine.evaluate()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SyncStatus.save(ctx, "Gagal memperbarui: ${e.javaClass.simpleName}: ${e.message}")
            }
        }
        // Tampilan otomatis diperbarui lewat database bila data berubah; paksa hanya untuk refresh manual.
        if (force) bump.value++
    }

    fun refreshAccess() { access.value = Permissions.hasUsageAccess(ctx) }

    fun saveMode(mode: String) = viewModelScope.launch {
        val cur = db.mode().get() ?: UsageMode()
        db.mode().upsert(cur.copy(mode = mode, protectionEnabled = mode != "NORMAL"))
        modeState.value = mode
        if (mode != "PROTECT") db.appPolicy().releaseAuto()
        withContext(Dispatchers.IO) { engine.evaluate() }
    }

    /** [day] = tanggal mulai periode baru tiap bulan (mis. 1 berarti reset tiap tanggal 1). */
    fun savePlan(totalGb: Double, day: Int, active: Boolean) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        val old = db.plan().getAny()
        val oldDay = old?.let {
            QuotaCalendar.anchor(it.resetAt, it.resetDay)
        }
        val resetAt = if (old != null && oldDay == day && old.resetAt > now) old.resetAt
        else QuotaCalendar.nextReset(day, now)

        db.withTransaction {
        db.plan().upsert(
            QuotaPlan(
                id = 1,
                totalBytes = Fmt.gbToBytes(totalGb),
                resetAt = resetAt,
                operatorName = old?.operatorName,
                isSharedPlan = old?.isSharedPlan ?: false,
                sharedNote = old?.sharedNote,
                active = active,
                resetDay = day
            )
        )
        if (id.meter.dataku.sync.BackgroundPolicy.shouldSeedThresholds(db.plan().thresholds(1).size)) db.plan().upsertThresholds(
            listOf(
                Threshold(1, 1, 50, "NOTIFY"),
                Threshold(1, 2, 80, "NOTIFY"),
                Threshold(1, 3, 90, "THROTTLE"),
                Threshold(1, 4, 100, "BLOCK")
            )
        )
        if (db.mode().get() == null) db.mode().upsert(UsageMode())
        }
        bump.value++
        Scheduler.runNow(ctx)
    }

    fun adjustRemaining(remainingGb: Double) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            sampler.sample()
            val now = System.currentTimeMillis()
            val plan = db.plan().getAny()
            val baseline = plan?.let { db.usage().mobileUsedBetween(engine.periodStart(it), now) }
            db.plan().insertAdjust(ManualAdjust(at = now, remainingBytes = Fmt.gbToBytes(remainingGb), usedBaseline = baseline))
        }
        bump.value++
    }

    fun block(pkg: String) = viewModelScope.launch { db.appPolicy().blockManual(pkg) }
    fun unblock(pkg: String) = viewModelScope.launch { db.appPolicy().unblock(pkg) }
}
