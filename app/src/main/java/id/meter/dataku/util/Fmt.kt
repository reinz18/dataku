package id.meter.dataku.util

import java.util.Locale

object Fmt {
    private val id = Locale("id", "ID")

    fun bytes(b: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = b.coerceAtLeast(0).toDouble()
        var i = 0
        while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
        return if (i <= 1) String.format(id, "%.0f %s", v, units[i])
        else String.format(id, "%.2f %s", v, units[i])
    }

    fun gbToBytes(gb: Double): Long = (gb * 1024.0 * 1024.0 * 1024.0).toLong()

    /** "5 GB" bila bulat, "2,5 GB" bila tidak. */
    fun gbValue(v: Double): String =
        if (Math.abs(v - Math.round(v)) < 0.005) "${Math.round(v)} GB"
        else String.format(id, "%.1f GB", v)

    fun gb(b: Long): String = gbValue(b / (1024.0 * 1024.0 * 1024.0))
}
