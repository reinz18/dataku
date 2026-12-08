package id.meter.dataku.sync

object BackgroundPolicy {
    const val REFRESH_MS = 60_000L
    fun shouldSample(tick: Int) = tick % 5 == 0
    fun shouldSeedThresholds(existingCount: Int) = existingCount == 0
}
