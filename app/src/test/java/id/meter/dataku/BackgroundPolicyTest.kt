package id.meter.dataku

import id.meter.dataku.sync.BackgroundPolicy
import org.junit.Assert.*
import org.junit.Test

class BackgroundPolicyTest {
    @Test fun samplesImmediately() = assertTrue(BackgroundPolicy.shouldSample(0))
    @Test fun skipsIntermediateTicks() {
        for (tick in 1..4) assertFalse(BackgroundPolicy.shouldSample(tick))
    }
    @Test fun samplesEveryFiveMinutes() {
        assertTrue(BackgroundPolicy.shouldSample(5))
        assertTrue(BackgroundPolicy.shouldSample(10))
        assertEquals(300_000L, BackgroundPolicy.REFRESH_MS * 5)
    }
    @Test fun seedsOnlyEmptyThresholds() {
        assertTrue(BackgroundPolicy.shouldSeedThresholds(0))
        assertFalse(BackgroundPolicy.shouldSeedThresholds(1))
        assertFalse(BackgroundPolicy.shouldSeedThresholds(4))
    }
}
