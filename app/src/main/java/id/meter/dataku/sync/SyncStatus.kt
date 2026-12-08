package id.meter.dataku.sync

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Menyimpan hasil pembacaan data terakhir supaya bisa ditampilkan di layar. */
object SyncStatus {
    private const val P = "dw_sync"

    fun save(ctx: Context, text: String) {
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit().putString("info", text).apply()
    }

    fun get(ctx: Context): String =
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getString("info", null)
            ?: "Belum pernah membaca data. Tekan ikon perbarui."

    fun flow(ctx: Context): Flow<String> = callbackFlow {
        val sp = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(get(ctx)) }
        sp.registerOnSharedPreferenceChangeListener(l)
        trySend(get(ctx))
        awaitClose { sp.unregisterOnSharedPreferenceChangeListener(l) }
    }
}
