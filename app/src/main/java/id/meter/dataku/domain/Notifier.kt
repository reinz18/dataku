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
import android.graphics.RectF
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

    /** Bar garis bulat dengan titik batas peringatan, sama dengan kartu di dalam aplikasi. */
    private fun barBitmap(pct: Int, marks: List<Int>): Bitmap {
        val w = 1000
        val h = 40
        val bar = 20f
        val top = (h - bar) / 2f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val color = if (pct >= 100) 0xFFEF5350.toInt() else 0xFF4C8DF6.toInt()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = bar / 2f
        p.color = 0x44808080
        c.drawRoundRect(RectF(0f, top, w.toFloat(), top + bar), r, r, p)
        val fillW = (w * pct.coerceIn(0, 100) / 100f).coerceAtLeast(if (pct > 0) bar else 0f)
        if (fillW > 0f) {
            p.color = color
            c.drawRoundRect(RectF(0f, top, fillW, top + bar), r, r, p)
        }
        val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        val span = w - h.toFloat()
        marks.filter { it in 1..99 }.forEach { m ->
            val x = h / 2f + span * (m / 100f)
            c.drawCircle(x, h / 2f, 13f, clear)
            p.color = if (pct >= m) color else 0xAA808080.toInt()
            c.drawCircle(x, h / 2f, 7.5f, p)
        }
        return bmp
    }

    /** Notifikasi meter yang selalu tampil: persen terpakai, jumlah GB, dan bar bertitik. */
    fun meter(snap: QuotaSnapshot, marks: List<Int>): Notification {
        val pct = snap.usedPct.coerceIn(0, 100)
        val usedGb = Fmt.gb(snap.usedBytes)
        val totalGb = Fmt.gb(snap.totalBytes)
        val rv = RemoteViews(ctx.packageName, R.layout.notif_meter).apply {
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
            .setCustomContentView(rv)
            .setCustomBigContentView(rv)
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

    /** usedPct != null: kartu meter kustom (persen besar + bar garis bulat) seperti di dalam aplikasi. */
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
                    setCustomContentView(rv)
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
