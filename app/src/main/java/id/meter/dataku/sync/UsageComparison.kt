package id.meter.dataku.sync

import id.meter.dataku.data.UsageBucket

/** Ignore generated IDs and sampling timestamps, but compare every usage field. */
internal fun sameUsage(a: List<UsageBucket>, b: List<UsageBucket>): Boolean {
    fun normalize(rows: List<UsageBucket>) = rows.groupingBy { it.copy(id = 0, sampledAt = 0) }.eachCount()
    return normalize(a) == normalize(b)
}
