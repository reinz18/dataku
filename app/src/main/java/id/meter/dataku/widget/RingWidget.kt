package id.meter.dataku.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import id.meter.dataku.domain.QuotaEngine
import id.meter.dataku.domain.QuotaSnapshot
import id.meter.dataku.domain.RiskState
import id.meter.dataku.ui.MainActivity
import id.meter.dataku.util.Fmt

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntry {
    fun engine(): QuotaEngine
}

class RingWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val engine = EntryPointAccessors
            .fromApplication(context.applicationContext, WidgetEntry::class.java)
            .engine()
        val snap = try { engine.snapshot() } catch (e: Exception) { null }
        provideContent { Content(snap) }
    }

    @androidx.compose.runtime.Composable
    private fun Content(snap: QuotaSnapshot?) {
        val white = ColorProvider(Color.White)
        val ctx = LocalContext.current
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFF1E2A38)))
                .padding(12.dp)
                .clickable(actionStartActivity(Intent(ctx, MainActivity::class.java))),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (snap == null) {
                Text("Atur kuota", style = TextStyle(color = white, fontSize = 14.sp))
            } else {
                val tint = when (snap.risk) {
                    RiskState.SAFE -> Color(0xFF66BB6A)
                    RiskState.WARN -> Color(0xFFFFCA28)
                    RiskState.SAVER -> Color(0xFFFF9800)
                    RiskState.BLOCK -> Color(0xFFEF5350)
                }
                Text(
                    "${snap.remainingPct}%",
                    style = TextStyle(color = ColorProvider(tint), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    Fmt.bytes(snap.remainingBytes) + " sisa",
                    style = TextStyle(color = white, fontSize = 13.sp)
                )
                Spacer(GlanceModifier.height(6.dp))
                LinearProgressIndicator(
                    progress = snap.remainingPct / 100f,
                    modifier = GlanceModifier.fillMaxWidth(),
                    color = ColorProvider(tint),
                    backgroundColor = ColorProvider(Color(0x33FFFFFF))
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    "${snap.daysLeft} hari lagi reset",
                    style = TextStyle(color = ColorProvider(Color(0xFFB0BEC5)), fontSize = 11.sp)
                )
            }
        }
    }
}
