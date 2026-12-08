package id.meter.dataku.domain

import id.meter.dataku.data.ManualAdjust
import id.meter.dataku.data.QuotaPlan
import id.meter.dataku.data.Threshold
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil

enum class QuotaState { ACTIVE, EXPIRED, OVER }

enum class RiskState { SAFE, WARN, SAVER, BLOCK }

data class QuotaSnapshot(
    val totalBytes: Long,
    val usedBytes: Long,
    val remainingBytes: Long,
    val usedPct: Int,
    val remainingPct: Int,
    val daysLeft: Int,
    val risk: RiskState,
    val state: QuotaState,
    val adjustBase: Long
)

fun riskOf(usedPct: Int, thresholds: List<Threshold>): RiskState {
    val hit = thresholds.filter { usedPct >= it.percent }.maxByOrNull { it.percent }
        ?: return RiskState.SAFE
    return when (hit.action) {
        "NOTIFY" -> RiskState.WARN
        "THROTTLE" -> RiskState.SAVER
        "BLOCK" -> RiskState.BLOCK
        else -> RiskState.SAFE
    }
}

fun endOfDay(d: LocalDate): Long =
    d.atTime(23, 59, 59, 999_000_000).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun nextResetAt(from: Long, now: Long): Long {
    var date = Instant.ofEpochMilli(from).atZone(ZoneId.systemDefault()).toLocalDate()
    var candidate = date.withDayOfMonth(minOf(date.dayOfMonth, date.lengthOfMonth()))
    while (endOfDay(candidate) <= now) {
        date = candidate.plusMonths(1)
        candidate = date.withDayOfMonth(minOf(date.dayOfMonth, date.lengthOfMonth()))
    }
    return endOfDay(candidate)
}

private fun daysLeft(resetAt: Long, now: Long): Int =
    ceil((resetAt - now).toDouble() / 86_400_000.0).toInt().coerceAtLeast(0)

object SnapshotBuilder {

    fun build(
        plan: QuotaPlan,
        usedTotal: Long,
        usedSinceAdjust: Long,
        lastAdjust: ManualAdjust?,
        thresholds: List<Threshold>,
        now: Long
    ): QuotaSnapshot {
        val base = lastAdjust?.remainingBytes ?: plan.totalBytes
        val usedForRemaining = if (lastAdjust != null) usedSinceAdjust else usedTotal

        val remaining = (base - usedForRemaining).coerceAtLeast(0)
        val usedPct = if (plan.totalBytes > 0)
            ((plan.totalBytes - remaining).coerceIn(0, plan.totalBytes) * 100 / plan.totalBytes).toInt()
        else 0

        val state = when {
            now >= plan.resetAt -> QuotaState.EXPIRED
            remaining == 0L && usedTotal > 0 -> QuotaState.OVER
            else -> QuotaState.ACTIVE
        }

        return QuotaSnapshot(
            totalBytes = plan.totalBytes,
            usedBytes = usedTotal.coerceAtLeast(0),
            remainingBytes = remaining,
            usedPct = usedPct,
            remainingPct = (100 - usedPct).coerceAtLeast(0),
            daysLeft = daysLeft(plan.resetAt, now),
            risk = if (state == QuotaState.ACTIVE) riskOf(usedPct, thresholds) else RiskState.SAFE,
            state = state,
            adjustBase = base
        )
    }
}
