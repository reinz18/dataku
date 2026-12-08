package id.meter.dataku

import id.meter.dataku.domain.QuotaCalendar
import id.meter.dataku.data.UsageBucket
import id.meter.dataku.sync.sameUsage
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class QuotaAccuracyTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private fun at(s: String) = QuotaCalendar.start(LocalDate.parse(s), zone)
    @Test fun firstDayDoesNotDrift() {
        for (month in 1..12) {
            val date = LocalDate.of(2027, month, 1)
            val reset = QuotaCalendar.nextReset(1, QuotaCalendar.start(date, zone), zone)
            assertEquals(QuotaCalendar.start(date.plusMonths(1), zone)-1, reset)
            assertEquals(QuotaCalendar.start(date, zone), QuotaCalendar.periodStart(reset, 1, zone))
        }
    }
    @Test fun shortMonthKeepsAnchor() {
        val reset = QuotaCalendar.nextReset(31, at("2028-02-01"), zone)
        assertEquals(at("2028-02-29")-1, reset)
        val next = QuotaCalendar.nextReset(31, reset+1, zone)
        assertEquals(at("2028-03-31")-1, next)
        assertEquals(at("2028-02-29"), QuotaCalendar.periodStart(next, 31, zone))
    }
    @Test fun localMidnight() {
        assertEquals(LocalDate.parse("2027-03-01"), QuotaCalendar.date(at("2027-03-01"), zone))
        assertEquals(LocalDate.parse("2027-02-28"), QuotaCalendar.date(at("2027-03-01")-1, zone))
    }
    @Test fun adjustmentCountsGrowthInSameBucket() {
        assertEquals(25L, QuotaCalendar.usedAfterAdjustment(125, 100))
        assertEquals(0L, QuotaCalendar.usedAfterAdjustment(90, 100))
    }
    @Test fun distributionChangesDespiteSameTotal() {
        val a = UsageBucket(packageName="a", uid=1, rxBytes=10, txBytes=0, bucketStart=0, networkType=0, sampledAt=1)
        val b = a.copy(packageName="b", uid=2)
        assertFalse(sameUsage(listOf(a), listOf(b)))
        assertFalse(sameUsage(listOf(a), listOf(a.copy(rxBytes=0, txBytes=10))))
        assertTrue(sameUsage(listOf(a,b), listOf(b.copy(id=3),a.copy(sampledAt=2))))
    }
}
