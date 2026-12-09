package id.meter.dataku.domain

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.view.View
import android.widget.RemoteViews
import id.meter.dataku.util.Fmt
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import id.meter.dataku.R
import id.meter.dataku.ui.MainActivity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Notifier @Inject constructor(@ApplicationContext private val ctx: Context) {

    companion object {
        const val CH_ALERT = "alert"
        const val CH_SYNC = "sync"
        const val ID_SYNC = 1001
        const val CH_METER = "meter"
        const val ID_METER = 1002
    }

    init {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERT, "Peringatan kuota", NotificationManager.IMPORTANCE_DEFAULT)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_SYNC, "Sinkronisasi", NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_METER, "Meter kuota (selalu tampil)", NotificationManager.IMPORTANCE_LOW)
                .apply { setShowBadge(false) }
        )
    }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        ctx, 0,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private data class BarKey(val pct: Int, val marks: List<Int>, val dark: Boolean)
    private var cachedBar: Pair<BarKey, Bitmap>? = null

    /** Static wave; reuse the last bitmap when the visual state is unchanged. */
    @Synchronized
    private fun barBitmap(pct: Int, marks: List<Int>): Bitmap {
        val dark = (ctx.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val key = BarKey(pct.coerceIn(0, 100), marks.filter { it in 1..99 }.distinct().sorted(), dark)
        cachedBar?.let { if (it.first == key) return it.second }
        val w = 720
        val h = 40
        val stroke = 10f
        val cy = h / 2f
        val left = stroke / 2f
        val right = w - left
        val span = right - left
        val end = left + span * key.pct / 100f
        val color = when {
            key.pct < 50 -> if (dark) 0xFF81D99B.toInt() else 0xFF27834D.toInt()
            key.pct < 75 -> if (dark) 0xFFAEC6FF.toInt() else 0xFF164A9E.toInt()
            key.pct < 90 -> if (dark) 0xFFFFBC67.toInt() else 0xFFBC731C.toInt()
            else -> if (dark) 0xFFFF9B99.toInt() else 0xFFC43838.toInt()
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val trackStart = if (key.pct == 0) left else end + 18f
        if (key.pct < 100 && trackStart < right) {
            p.color = if (dark) 0xFF626875.toInt() else 0xFFB8BEC9.toInt()
            c.drawLine(trackStart, cy, right, cy, p)
        }
        if (key.pct > 0) {
            val path = android.graphics.Path()
            val steps = kotlin.math.ceil((end - left) / 2f).toInt().coerceAtLeast(1)
            for (i in 0..steps) {
                val x = (end - left) * i / steps
                val y = cy + 6f * kotlin.math.sin(x / 54f * 2f * Math.PI.toFloat())
                if (i == 0) path.moveTo(left + x, y) else path.lineTo(left + x, y)
            }
            p.color = color
            c.drawPath(path, p)
        }
        val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        p.style = Paint.Style.FILL
        key.marks.forEach { m ->
            val x = left + span * m / 100f
            c.drawCircle(x, cy, 12f, clear)
            p.color = if (key.pct >= m) color else 0xFF808080.toInt()
            c.drawCircle(x, cy, 6f, p)
        }
        // Do not recycle: previously posted RemoteViews may still reference the bitmap.
        cachedBar = key to bmp
        return bmp
    }

    /** Notifikasi meter yang selalu tampil: persen terpakai, jumlah GB, dan bar bertitik. */
    fun meter(snap: QuotaSnapshot, marks: List<Int>): Notification {
        val pct = snap.usedPct.coerceIn(0, 100)
        val usedGb = Fmt.gb((snap.totalBytes - snap.remainingBytes).coerceAtLeast(0L))
        val totalGb = Fmt.gb(snap.totalBytes)
        fun meterView(layout: Int) = RemoteViews(ctx.packageName, layout).apply {
            setViewVisibility(R.id.n_title, View.GONE)
            setViewVisibility(R.id.n_text, View.GONE)
            setTextViewText(R.id.n_pct, "$pct%")
            setTextViewText(R.id.n_used, "terpakai")
            setTextViewText(R.id.n_left, "$usedGb dari $totalGb")
            setImageViewBitmap(R.id.n_bar, barBitmap(pct, marks))
        }
        return NotificationCompat.Builder(ctx, CH_METER)
            .setSmallIcon(R.drawable.ic_stat_data)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(meterView(R.layout.notif_meter_compact))
            .setCustomBigContentView(meterView(R.layout.notif_meter))
            .setContentIntent(openApp())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    fun meterEmpty(): Notification =
        NotificationCompat.Builder(ctx, CH_METER)
            .setSmallIcon(R.drawable.ic_stat_data)
            .setContentTitle(ctx.getString(R.string.app_name))
            .setContentText("Atur limit bulanan untuk melihat pemakaian.")
            .setContentIntent(openApp())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .build()

    @SuppressLint("MissingPermission")
    fun post(id: Int, n: Notification) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    /** usedPct != null: kartu meter kustom (persen besar + bar bergelombang) seperti di dalam aplikasi. */
    @SuppressLint("MissingPermission")
    fun alert(id: Int, title: String, text: String, usedPct: Int? = null) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val n = NotificationCompat.Builder(ctx, CH_ALERT)
            .setSmallIcon(R.drawable.ic_stat_data)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .apply {
                if (usedPct != null) {
                    val pct = usedPct.coerceIn(0, 100)
                    val rv = RemoteViews(ctx.packageName, R.layout.notif_meter).apply {
                        setTextViewText(R.id.n_title, title)
                        setTextViewText(R.id.n_text, text)
                        setTextViewText(R.id.n_pct, "$pct%")
                        setTextViewText(R.id.n_left, "sisa ${(100 - pct).coerceAtLeast(0)}%")
                        setImageViewBitmap(R.id.n_bar, barBitmap(pct, emptyList()))
                    }
                    setStyle(NotificationCompat.DecoratedCustomViewStyle())
                    setCustomBigContentView(rv)
                }
            }
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    fun ongoing(text: String): Notification =
        NotificationCompat.Builder(ctx, CH_SYNC)
            .setSmallIcon(R.drawable.ic_stat_data)
            .setContentTitle(ctx.getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(true)
            .build()
}
