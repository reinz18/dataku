package id.meter.dataku.domain

import android.content.Context

/** Pengaturan notifikasi meter: selalu tampil (default) atau hanya saat limit tercapai. */
object MeterPrefs {
    private const val P = "dw_notif"
    private const val K = "always"

    fun always(ctx: Context): Boolean =
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getBoolean(K, true)

    fun setAlways(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit().putBoolean(K, on).apply()
    }
}
