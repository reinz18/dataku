package id.meter.dataku.domain

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

object QuotaCalendar {
    fun date(at: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
    fun start(day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        day.atStartOfDay(zone).toInstant().toEpochMilli()
    fun boundary(month: YearMonth, day: Int): LocalDate =
        month.atDay(day.coerceIn(1, month.lengthOfMonth()))
    fun nextReset(day: Int, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val today = date(now, zone)
        val month = YearMonth.from(today)
        val candidate = boundary(month, day)
        val next = if (candidate.isAfter(today)) candidate else boundary(month.plusMonths(1), day)
        return start(next, zone) - 1
    }
    fun periodStart(resetAt: Long, day: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val next = date(resetAt + 1, zone)
        return start(boundary(YearMonth.from(next).minusMonths(1), day), zone)
    }
    fun anchor(resetAt: Long, saved: Int?): Int = saved ?: date(resetAt + 1).dayOfMonth
    fun usedAfterAdjustment(total: Long, baseline: Long): Long = (total - baseline).coerceAtLeast(0)
}
