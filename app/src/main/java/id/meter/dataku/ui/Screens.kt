package id.meter.dataku.ui

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import android.os.Build
import android.content.Context
import androidx.compose.foundation.Canvas
import id.meter.dataku.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.rotate
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import id.meter.dataku.domain.MeterPrefs
import id.meter.dataku.sync.MeterService
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.meter.dataku.data.AppTotal
import id.meter.dataku.data.QuotaPlan
import id.meter.dataku.domain.QuotaSnapshot
import id.meter.dataku.domain.QuotaState
import id.meter.dataku.domain.RiskState
import id.meter.dataku.util.Fmt
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val GB = 1024.0 * 1024.0 * 1024.0
private const val PAGE_HOME = 0
private const val PAGE_HISTORY = 1
private const val PAGE_NOTIF = 2
private const val PAGE_MORE = 3
private const val PAGE_LIMIT = 4

private fun riskColor(r: RiskState, primary: Color): Color = when (r) {
    RiskState.SAFE -> primary
    RiskState.WARN -> Dw.Amber
    RiskState.SAVER -> Dw.Orange
    RiskState.BLOCK -> Dw.Red
}

private fun resetLabel(plan: QuotaPlan): String =
    Instant.ofEpochMilli(plan.resetAt).atZone(ZoneId.systemDefault()).toLocalDate().plusDays(1)
        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID")))

private fun resetDay(plan: QuotaPlan?): Int =
    plan?.let { id.meter.dataku.domain.QuotaCalendar.anchor(it.resetAt, it.resetDay) } ?: 1

private fun trimNum(d: Double): String = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()

// ---------------------------------------------------------------- root

@Composable
fun AppRoot(
    vm: MainViewModel,
    onRefresh: () -> Unit,
    onGrant: () -> Unit,
    onMode: (String) -> Unit,
    onBlock: (String) -> Unit = { vm.block(it) }
) {
    val st by vm.state.collectAsStateWithLifecycle()
    val daily by vm.daily.collectAsStateWithLifecycle()
    val sync by vm.syncInfo.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableIntStateOf(PAGE_HOME) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("dw_theme", Context.MODE_PRIVATE) }
    var themeMode by rememberSaveable { mutableStateOf(prefs.getString("mode", "SYSTEM") ?: "SYSTEM") }
    var alwaysNotif by rememberSaveable { mutableStateOf(MeterPrefs.always(ctx)) }
    var dynamicColor by rememberSaveable { mutableStateOf(prefs.getBoolean("dynamic", false)) }
    val darkNow = when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    SideEffect {
        (ctx as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = if (darkNow) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = if (darkNow) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
    }

    val firstRun = st.loaded && st.plan == null
    val current = if (firstRun) PAGE_LIMIT else page
    BackHandler(enabled = current == PAGE_LIMIT && !firstRun) { page = PAGE_HOME }
    BackHandler(enabled = current == PAGE_NOTIF) { page = PAGE_HOME }

    DataWatcherTheme(themeMode, dynamicColor) {
        DwBackground {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = 96.dp)) }
            ) { pad ->
                Box(Modifier.fillMaxSize()) {
                Box(Modifier.padding(pad).fillMaxSize()) {
                    AnimatedContent(
                        targetState = if (!st.loaded) -1 else current,
                        transitionSpec = {
                            (fadeIn(tween(200, delayMillis = 30)) +
                                slideInHorizontally(tween(240, easing = EmphasizedEasing)) {
                                    if (targetState > initialState) it / 24 else -it / 24
                                }) togetherWith fadeOut(tween(100))
                        },
                        label = "page"
                    ) { target ->
                    when {
                        target == -1 -> Unit
                        target == PAGE_LIMIT -> ModeLimitScreen(
                            st = st,
                            firstRun = firstRun,
                            onBack = { page = PAGE_HOME },
                            onSave = { mode, gb, day, active ->
                                vm.savePlan(gb, day, active)
                                onMode(mode)
                                page = PAGE_HOME
                                scope.launch { snackbar.showSnackbar("Pengaturan disimpan") }
                            },
                            onAdjust = vm::adjustRemaining
                        )
                        target == PAGE_HISTORY -> HistoryScreen(st, daily, onBlock, vm::unblock)
                        target == PAGE_NOTIF -> NotificationsScreen(st, onGrant) { page = PAGE_HOME }
                        target == PAGE_MORE -> MoreScreen(
                            st = st,
                            themeMode = themeMode,
                            onThemeMode = { themeMode = it; prefs.edit().putString("mode", it).apply() },
                            dynamicColor = dynamicColor,
                            onDynamicColor = { dynamicColor = it; prefs.edit().putBoolean("dynamic", it).apply() },
                            alwaysNotif = alwaysNotif,
                            onAlwaysNotif = {
                                alwaysNotif = it
                                MeterPrefs.setAlways(ctx, it)
                                if (it) MeterService.start(ctx) else MeterService.stop(ctx)
                            },
                            onLimit = { page = PAGE_LIMIT },
                            onGrant = onGrant
                        )
                        else -> HomeScreen(
                            st = st,
                            syncInfo = sync,
                            onMode = onMode,
                            onDetail = { page = PAGE_LIMIT },
                            onHistory = { page = PAGE_HISTORY },
                            onNotif = { page = PAGE_NOTIF },
                            onGrant = onGrant,
                            onRefresh = onRefresh,
                            onAdjust = vm::adjustRemaining
                        )
                    }
                    }
                }
                if (st.loaded && !firstRun) {
                    Box(Modifier.align(Alignment.BottomCenter)) {
                        FloatingPillNav(
                            selected = if (current == PAGE_LIMIT) PAGE_MORE else current,
                            onSelect = { page = it }
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun DwNav(selected: Int, badge: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        "Beranda" to Icons.Rounded.Home,
        "Riwayat" to Icons.Rounded.BarChart,
        "Notifikasi" to Icons.Rounded.Notifications,
        "Lainnya" to Icons.Rounded.GridView
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        items.forEachIndexed { i, (label, icon) ->
            NavigationBarItem(
                selected = selected == i,
                onClick = { onSelect(i) },
                icon = {
                    if (i == PAGE_NOTIF && badge > 0) {
                        BadgedBox(badge = { Badge { Text(badge.toString()) } }) { Icon(icon, label) }
                    } else {
                        Icon(icon, label)
                    }
                },
                label = { Text(label, fontSize = 12.sp) }
            )
        }
    }
}

// ---------------------------------------------------------------- beranda

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    st: HomeState,
    syncInfo: String,
    onMode: (String) -> Unit,
    onDetail: () -> Unit,
    onHistory: () -> Unit,
    onNotif: () -> Unit,
    onGrant: () -> Unit,
    onRefresh: () -> Unit,
    onAdjust: (Double) -> Unit
) {
    val plan = st.plan ?: return
    val badge = st.snap?.let { sn -> st.thresholds.count { sn.usedPct >= it.percent } } ?: 0
    var showAdjust by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
    Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)) {
        Header(badge, onRefresh, onNotif)
    }
    LazyColumn(
        Modifier.fillMaxWidth().weight(1f),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!st.hasAccess) item { AccessBanner(onGrant) }
        item { Staggered(1) { ModeCard(st.mode, onMode, onDetail) } }
        item { Staggered(2) { CellularCard(st, onDetail) } }
        item { Staggered(3) { LimitCard(plan, st.snap, onDetail) { showAdjust = true } } }
        item { Staggered(4) { HistoryCard(st.hist, onHistory) } }
    }
    }

    if (showAdjust) {
        var text by rememberSaveable { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showAdjust = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Sesuaikan sisa kuota", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Samakan dengan angka dari operator bila berbeda.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    shape = RoundedCornerShape(50),
                    label = { Text("Sisa kuota menurut operator (GB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        text.replace(',', '.').toDoubleOrNull()?.let {
                            if (it >= 0) { onAdjust(it); showAdjust = false }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text("Sesuaikan", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun Header(badge: Int, onRefresh: () -> Unit, onNotif: () -> Unit) {
    val scope = rememberCoroutineScope()
    val rot = remember { Animatable(0f) }
    val tonal = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f)) {
            Text("Data", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Text("ku", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        }
        FilledTonalIconButton(
            onClick = {
                onRefresh()
                scope.launch { rot.animateTo(rot.value + 360f, tween(700)) }
            },
            colors = tonal
        ) {
            BoldRefreshIcon(MaterialTheme.colorScheme.onSurfaceVariant, Modifier.rotate(rot.value))
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalIconButton(onClick = onNotif, colors = tonal) {
            if (badge > 0) {
                BadgedBox(badge = { Badge { Text(badge.toString()) } }) { Icon(Icons.Rounded.Notifications, "Notifikasi") }
            } else {
                Icon(Icons.Rounded.Notifications, "Notifikasi")
            }
        }
    }
}

@Composable
private fun AccessBanner(onGrant: () -> Unit) {
    DwCard(shape = RoundedCornerShape(40.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Warning, null, tint = Dw.Amber)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Butuh izin akses penggunaan", fontWeight = FontWeight.Bold)
                Text(
                    "Aktifkan agar pemakaian data per aplikasi bisa dibaca.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onGrant) { Text("Buka pengaturan izin") }
    }
}

@Composable
private fun ModeCard(mode: String, onMode: (String) -> Unit, onDetail: () -> Unit) {
    DwCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Shield, MaterialTheme.colorScheme.primary, boxSize = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(10.dp))
            Text("Mode Pemakaian", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                "Lihat Detail ›", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onDetail)
            )
        }
        Spacer(Modifier.height(12.dp))
        val keys = listOf("NORMAL", "SAVER", "PROTECT")
        ConnectedButtonGroup(
            options = listOf("Normal", "Hemat Data", "Proteksi"),
            selected = keys.indexOf(mode).coerceAtLeast(0),
            onSelect = { onMode(keys[it]) }
        )
    }
}

@Composable
private fun ModeChip(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        label = {
            Text(label, fontSize = 12.sp, maxLines = 1, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        },
        leadingIcon = { Icon(icon, null, Modifier.size(16.dp)) }
    )
}

@Composable
private fun CellularCard(st: HomeState, onDetail: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    DwCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.SignalCellularAlt, primary, boxSize = 40.dp, iconSize = 22.dp)
            Spacer(Modifier.width(10.dp))
            Text("Data Seluler", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            Pill("Utama", MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))

        val snap = st.snap
        if (snap == null) {
            Text("Limit bulanan sedang nonaktif.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onDetail) { Text("Aktifkan limit") }
            return@DwCard
        }

        val ringColor = quotaIndicatorColor(snap.usedPct)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val ringSize = (maxWidth - 112.dp).coerceIn(128.dp, 176.dp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Ring(snap.usedPct / 100f, ringColor, ringSize, 6.dp, wavy = true) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${animatedFloat(snap.usedPct.toFloat()).toInt()}",
                            fontSize = if (ringSize >= 160.dp) 36.sp else 28.sp,
                            fontWeight = FontWeight.SemiBold, color = ringColor)
                        Text("%", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ringColor,
                            modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Text("terpakai", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${Fmt.bytes(animatedFloat((snap.totalBytes - snap.remainingBytes).toFloat()).toLong())}\n/ ${Fmt.gb(snap.totalBytes)}",
                        modifier = Modifier.width(ringSize * 0.60f),
                        fontSize = if (ringSize >= 160.dp) 12.sp else 10.sp,
                        lineHeight = 13.sp, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatRow(Icons.Rounded.ArrowDownward, "Download", Fmt.bytes(animatedFloat(st.rx.toFloat()).toLong()), primary)
                    StatRow(Icons.Rounded.ArrowUpward, "Upload", Fmt.bytes(animatedFloat(st.tx.toFloat()).toLong()), MaterialTheme.colorScheme.tertiary)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        StatusBanner(snap)
    }
}

@Composable
private fun StatRow(icon: ImageVector, label: String, value: String, tint: Color) {
    val split = value.lastIndexOf(' ')
    val amount = if (split > 0) value.substring(0, split) else value
    val unit = if (split > 0) value.substring(split) else ""
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(tint.copy(alpha = 0.10f)).padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(androidx.compose.ui.text.buildAnnotatedString {
                append(amount)
                pushStyle(androidx.compose.ui.text.SpanStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium))
                append(unit)
                pop()
            }, fontSize = 18.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(6.dp))
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(50)).background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(24.dp)) {
                val u = size.width / 24f
                val down = icon == Icons.Rounded.ArrowDownward
                val tip = if (down) 20f else 4f
                val wing = if (down) 13f else 11f
                fun segment(x: Float, y: Float, xx: Float, yy: Float) =
                    drawLine(tint, Offset(x*u, y*u), Offset(xx*u, yy*u), 3f*u, StrokeCap.Round)
                segment(12f, 4f, 12f, 20f)
                segment(5f, wing, 12f, tip)
                segment(12f, tip, 19f, wing)
            }
        }
    }
}


@Composable
private fun StatCell(icon: ImageVector, label: String, value: String, tint: Color, modifier: Modifier) {
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = 0.12f))
        .padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, fontSize = 11.sp, lineHeight = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 16.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Visual-only quota palette; independent of configured warning thresholds. */
@Composable
private fun quotaIndicatorColor(percent: Int): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when {
        percent < 50 -> if (dark) Color(0xFF81D99B) else Color(0xFF27834D)
        percent < 75 -> MaterialTheme.colorScheme.primary
        percent < 90 -> if (dark) Color(0xFFFFBC67) else Color(0xFFBC731C)
        else -> if (dark) Color(0xFFFF9B99) else Color(0xFFC43838)
    }
}

@Composable
private fun StatusBanner(snap: QuotaSnapshot) {
    val safe = snap.state == QuotaState.ACTIVE && snap.risk == RiskState.SAFE
    val (color, title, sub) = when {
        snap.state == QuotaState.EXPIRED -> Triple(Dw.Amber, "Periode berakhir", "Periode kuota sudah berakhir.")
        snap.state == QuotaState.OVER -> Triple(Dw.Red, "Kuota habis", "Pemakaian melewati limit.")
        snap.risk == RiskState.SAFE -> Triple(MaterialTheme.colorScheme.primary, "Dalam batas normal", "Pemakaian masih aman.")
        snap.risk == RiskState.WARN -> Triple(Dw.Amber, "Mendekati limit", "Sisa tinggal ${snap.remainingPct}%.")
        snap.risk == RiskState.SAVER -> Triple(Dw.Orange, "Hampir habis", "Sisa tinggal ${snap.remainingPct}%.")
        else -> Triple(Dw.Red, "Batas tercapai", "Sisa tinggal ${snap.remainingPct}%.")
    }
    val animColor by animateColorAsState(color, label = "banner")
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(animColor.copy(alpha = 0.16f))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (safe) Icons.Rounded.CheckCircle else Icons.Rounded.Warning, null, tint = animColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = animColor)
            Text("Sisa ${snap.remainingPct}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (snap.state == QuotaState.EXPIRED || snap.state == QuotaState.OVER) {
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            StatCell(Icons.Rounded.CalendarMonth, "Sisa Hari", "${animatedFloat(snap.daysLeft.toFloat()).toInt()} Hari", animColor, Modifier.weight(1f))
            StatCell(Icons.Rounded.Storage, "Sisa Kuota", Fmt.bytes(animatedFloat(snap.remainingBytes.toFloat()).toLong()), animColor, Modifier.weight(1f))
        }
    }
}

@Composable
private fun LimitCard(plan: QuotaPlan, snap: QuotaSnapshot?, onEdit: () -> Unit, onAdjust: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val bar = quotaIndicatorColor(snap?.usedPct ?: 0)
    val soft = scheme.onSurfaceVariant
    DwCard(shape = RoundedCornerShape(28.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.DataUsage, scheme.primary, boxSize = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                "Limit Bulanan", fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface, modifier = Modifier.weight(1f)
            )
            SplitButton(
                label = "Ubah",
                icon = Icons.Rounded.Edit,
                onClick = onEdit,
                menu = listOf("Ubah limit & mode" to onEdit, "Sesuaikan sisa kuota" to onAdjust)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(Fmt.gb(plan.totalBytes), fontSize = 27.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
            Text(" / Bulan", fontSize = 16.sp, color = soft, modifier = Modifier.padding(bottom = 4.dp))
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.Refresh, null, tint = soft, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reset: ${resetLabel(plan)}", fontSize = 12.sp, color = soft)
        }
        Spacer(Modifier.height(14.dp))
        val p = animatedFloat(((snap?.usedPct ?: 0) / 100f).coerceIn(0f, 1f), 1100)
        WavyLinearProgress(
            p, bar, scheme.outlineVariant,
            Modifier.fillMaxWidth().height(20.dp)
        )
        if (snap != null) {
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("${snap.usedPct}% terpakai", fontSize = 12.sp, color = soft, modifier = Modifier.weight(1f))
                Text("Sisa ${Fmt.bytes(snap.remainingBytes)}", fontSize = 12.sp, color = soft)
            }
        }
    }
}

@Composable
private fun HistoryCard(hist: List<HistBar>, onAll: () -> Unit) {
    DwCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.BarChart, MaterialTheme.colorScheme.primary, boxSize = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(10.dp))
            Text("Riwayat Pemakaian", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(
                "Lihat Semua ›", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onAll)
            )
        }
        Spacer(Modifier.height(12.dp))
        HistChart(hist)
    }
}

// ---------------------------------------------------------------- riwayat

@Composable
private fun HistoryScreen(
    st: HomeState,
    daily: List<HistBar>,
    onBlock: (String) -> Unit,
    onUnblock: (String) -> Unit
) {
    DwFixedTopPage(
        top = {
            DwCard(shape = RoundedCornerShape(28.dp)) {
                Text("Riwayat · 7 hari terakhir (data seluler)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(12.dp))
                HistChart(daily)
            }
            Column {
                Text("Pemakai teratas", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Blokir manual memutus internet aplikasi di Wi-Fi dan data seluler.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        list = {
            items(st.top, key = { it.packageName }) { app -> AppRow(app, onBlock, onUnblock) }
        }
    )
}

@Composable
private fun AppRow(app: AppTotal, onBlock: (String) -> Unit, onUnblock: (String) -> Unit) {
    DwCard(shape = RoundedCornerShape(24.dp)) {
        Row(Modifier.padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(app.label ?: app.packageName, maxLines = 1, fontWeight = FontWeight.SemiBold)
                Text(Fmt.bytes(app.total), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (app.blocked) {
                FilledTonalButton(onClick = { onUnblock(app.packageName) }) { Text("Buka") }
            } else {
                OutlinedButton(onClick = { onBlock(app.packageName) }) { Text("Blokir") }
            }
        }
    }
}

// ---------------------------------------------------------------- notifikasi

@Composable
private fun ThresholdMeterCard(usedPct: Int, marks: List<Int>) {
    val cs = MaterialTheme.colorScheme
    val p = animatedFloat((usedPct / 100f).coerceIn(0f, 1f), 900)
    val fill = if (usedPct >= 100) Dw.Red else cs.primary
    val track = cs.surfaceContainerHighest
    val outline = cs.outline
    val dotBg = cs.surfaceContainerLowest
    DwCard(shape = RoundedCornerShape(40.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$usedPct%", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                " terpakai", fontSize = 14.sp, color = cs.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp).weight(1f)
            )
            Text("sisa ${(100 - usedPct).coerceAtLeast(0)}%", fontSize = 13.sp, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        Canvas(Modifier.fillMaxWidth().height(20.dp)) {
            val h = 10.dp.toPx()
            val y = size.height / 2f
            val span = size.width - h
            drawLine(track, Offset(h / 2f, y), Offset(size.width - h / 2f, y), h, StrokeCap.Round)
            if (p > 0.001f) drawLine(fill, Offset(h / 2f, y), Offset(h / 2f + span * p, y), h, StrokeCap.Round)
            marks.forEach { m ->
                val x = h / 2f + span * (m / 100f)
                drawCircle(dotBg, 6.dp.toPx(), Offset(x, y))
                drawCircle(if (usedPct >= m) fill else outline, 3.5.dp.toPx(), Offset(x, y))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "Titik di bar = batas peringatan (${marks.joinToString(", ") { "$it%" }})",
            fontSize = 11.sp, color = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun NotificationsScreen(st: HomeState, onGrant: () -> Unit, onBack: () -> Unit) {
    val colors = listOf(Dw.Green, Dw.Amber, Dw.Red, Dw.Purple)
    DwStaticPage("Notifikasi", onBack) {
        if (!st.hasAccess) AccessBanner(onGrant)
        val snap = st.snap
        if (snap == null) {
            Text("Aktifkan limit bulanan untuk melihat status peringatan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            ThresholdMeterCard(snap.usedPct, st.thresholds.map { it.percent })
            st.thresholds.forEachIndexed { i, t ->
                val reached = snap.usedPct >= t.percent
                val c = colors[i % colors.size]
                val title = if (t.percent >= 100) "Limit tercapai" else "Peringatan ${i + 1} · ${t.percent}%"
                DwCard(shape = RoundedCornerShape(50)) {
                    Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            if (reached) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                            if (reached) c else MaterialTheme.colorScheme.outline,
                            boxSize = 44.dp, iconSize = 24.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(title, fontWeight = FontWeight.Bold)
                            Text(
                                (if (reached) "Sudah tercapai" else "Belum tercapai") +
                                    " · ${Fmt.gbValue(snap.totalBytes * t.percent / 100.0 / GB)}",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- lainnya

@Composable
private fun MoreScreen(
    st: HomeState,
    themeMode: String,
    onThemeMode: (String) -> Unit,
    dynamicColor: Boolean,
    onDynamicColor: (Boolean) -> Unit,
    alwaysNotif: Boolean,
    onAlwaysNotif: (Boolean) -> Unit,
    onLimit: () -> Unit,
    onGrant: () -> Unit
) {
    val modes = listOf("SYSTEM", "LIGHT", "DARK")
    val dynamicOk = Build.VERSION.SDK_INT >= 31
    DwStaticPage("Setting") {
        MoreRow(Icons.Rounded.Shield, "Mode Pemakaian & Limit", "Atur mode, limit, dan peringatan", onLimit)
        MoreRow(
            Icons.Rounded.Info, "Izin akses penggunaan",
            if (st.hasAccess) "Aktif" else "Belum aktif, ketuk untuk membuka pengaturan", onGrant
        )
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            modifier = Modifier.fillMaxWidth()
        ) {
            ListItem(
                headlineContent = { Text("Notifikasi selalu tampil", fontWeight = FontWeight.Bold) },
                supportingContent = {
                    Text(if (alwaysNotif) "Meter kuota tampil terus di panel" else "Hanya muncul saat limit tercapai")
                },
                trailingContent = { SettingsSwitch(alwaysNotif, onAlwaysNotif) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
        DwCard(shape = RoundedCornerShape(28.dp)) {
            Text("Tema", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            ConnectedButtonGroup(
                options = listOf("Sistem", "Terang", "Gelap"),
                selected = modes.indexOf(themeMode).coerceAtLeast(0),
                onSelect = { onThemeMode(modes[it]) }
            )
        }
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            modifier = Modifier.fillMaxWidth()
        ) {
            ListItem(
                headlineContent = { Text("Warna dinamis", fontWeight = FontWeight.Bold) },
                supportingContent = {
                    Text(if (dynamicOk) "Ikuti warna wallpaper (Material You)" else "Butuh Android 12 atau lebih baru")
                },
                trailingContent = { SettingsSwitch(dynamicColor, onDynamicColor, enabled = dynamicOk) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        thumbContent = if (checked) {
            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
        } else null
    )
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        spring(dampingRatio = 0.58f, stiffness = 420f),
        label = "press"
    )
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
    ) {
        ListItem(
            headlineContent = { Text(title, fontWeight = FontWeight.Bold) },
            supportingContent = { Text(sub) },
            leadingContent = { IconBadge(icon, MaterialTheme.colorScheme.primary) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

// ---------------------------------------------------------------- mode & limit

@Composable
private fun ModeLimitScreen(
    st: HomeState,
    firstRun: Boolean,
    onBack: () -> Unit,
    onSave: (String, Double, Int, Boolean) -> Unit,
    onAdjust: (Double) -> Unit
) {
    val plan = st.plan
    val initGb = plan?.let { it.totalBytes / GB } ?: 5.0
    var mode by rememberSaveable { mutableStateOf(st.mode) }
    var limitOn by rememberSaveable { mutableStateOf(plan?.active ?: true) }
    var totalText by rememberSaveable { mutableStateOf(trimNum(initGb)) }
    var custom by rememberSaveable { mutableStateOf(initGb != 5.0 && initGb != 10.0 && initGb != 20.0) }
    var dayText by rememberSaveable { mutableStateOf(resetDay(plan).toString()) }
    var remainText by rememberSaveable { mutableStateOf("") }

    val total = totalText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val number = KeyboardOptions(keyboardType = KeyboardType.Decimal)

    DwPinnedPage(
        title = if (firstRun) "Atur Kuota Data" else "Mode Pemakaian & Limit",
        onBack = if (firstRun) null else onBack
    ) {

        item {
            DwCard(shape = RoundedCornerShape(40.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Settings, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text("Mode Pemakaian", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeRow(Icons.Rounded.SignalCellularAlt, "Normal", "Gunakan data seperti biasa tanpa pembatasan.", mode == "NORMAL") { mode = "NORMAL" }
                    ModeRow(Icons.Rounded.Eco, "Hemat Data", "Layar mati + data seluler: aplikasi latar belakang diputus.", mode == "SAVER") { mode = "SAVER" }
                    ModeRow(Icons.Rounded.VerifiedUser, "Proteksi", "Peringatan dan pembatasan saat mencapai limit.", mode == "PROTECT") { mode = "PROTECT" }
                }
            }
        }

        item {
            DwCard(shape = RoundedCornerShape(40.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BarChart, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Limit Bulanan", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Switch(checked = limitOn, onCheckedChange = { limitOn = it })
                }
                Spacer(Modifier.height(10.dp))
                val presets = listOf("5", "10", "20")
                ConnectedButtonGroup(
                    options = listOf("5 GB", "10 GB", "20 GB", "Custom"),
                    selected = when {
                        custom -> 3
                        totalText in presets -> presets.indexOf(totalText)
                        else -> 3
                    },
                    onSelect = { i ->
                        if (i == 3) custom = true else { custom = false; totalText = presets[i] }
                    }
                )
                if (custom) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        shape = RoundedCornerShape(50),
                        value = totalText, onValueChange = { totalText = it },
                        label = { Text("Total kuota (GB)") },
                        keyboardOptions = number, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    shape = RoundedCornerShape(50),
                    value = dayText, onValueChange = { dayText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Reset tiap tanggal (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text("Setiap awal bulan, pemakaian akan direset otomatis.", fontSize = 13.sp)
                }
            }
        }

        item {
            DwCard(shape = RoundedCornerShape(40.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Notifications, null, tint = Dw.Amber)
                    Spacer(Modifier.width(8.dp))
                    Text("Peringatan Penggunaan", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                val marks = listOf(
                    Triple(50, Dw.Green, "Peringatan 1"),
                    Triple(80, Dw.Amber, "Peringatan 2"),
                    Triple(90, Dw.Red, "Peringatan 3"),
                    Triple(100, Dw.Purple, "Limit Tercapai")
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    marks.forEach { (pct, color, label) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Ring(pct / 100f, color, 66.dp, 6.dp, wavy = false) {
                                Text("$pct%", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(Fmt.gbValue(total * pct / 100.0), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("($label)", fontSize = 10.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (plan != null) {
            item {
                DwCard(shape = RoundedCornerShape(40.dp)) {
                    Text("Sesuaikan sisa kuota", fontWeight = FontWeight.Bold)
                    Text(
                        "Samakan dengan angka dari operator bila berbeda.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        shape = RoundedCornerShape(50),
                        value = remainText, onValueChange = { remainText = it },
                        label = { Text("Sisa kuota menurut operator (GB)") },
                        keyboardOptions = number, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            remainText.replace(',', '.').toDoubleOrNull()?.let { if (it >= 0) onAdjust(it) }
                        }
                    ) { Text("Sesuaikan sisa") }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val day = dayText.toIntOrNull()?.coerceIn(1, 31) ?: 1
                    if (total > 0) onSave(mode, total, day, limitOn)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp)
            ) {
                Icon(Icons.Rounded.Save, null)
                Spacer(Modifier.width(8.dp))
                Text("Simpan Pengaturan", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ModeRow(icon: ImageVector, title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    Row(
        Modifier.fillMaxWidth().clip(shape).border(border, shape).clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (title == "Normal") MaterialTheme.colorScheme.primary else Dw.Green, modifier = Modifier.size(34.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable
private fun LimitChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        label = {
            Text(label, fontSize = 13.sp, maxLines = 1, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    )
}
