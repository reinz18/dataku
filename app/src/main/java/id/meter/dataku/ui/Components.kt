package id.meter.dataku.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.State
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Shape
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.draw.scale
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.Surface
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.ceil

@Composable
fun DwCard(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape: Shape = RoundedCornerShape(28.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

val BLOB_A = listOf(1.0f, 0.82f, 1.12f, 0.9f, 1.08f, 0.8f, 1.05f, 0.95f)
val BLOB_B = listOf(0.9f, 1.1f, 0.85f, 1.05f, 0.95f, 1.12f, 0.82f, 1.0f)

/** Bentuk organik tertutup yang halus, dibuat dari titik-titik berjari-jari acak. */
fun blobPath(cx: Float, cy: Float, r: Float, factors: List<Float>, rotation: Float = 0f): Path {
    val n = factors.size
    val pts = List(n) { i ->
        val a = rotation + 2.0 * PI * i / n
        Offset(cx + (r * factors[i] * cos(a)).toFloat(), cy + (r * factors[i] * sin(a)).toFloat())
    }
    fun mid(a: Offset, b: Offset) = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
    val path = Path()
    val start = mid(pts[n - 1], pts[0])
    path.moveTo(start.x, start.y)
    for (i in 0 until n) {
        val c = pts[i]
        val m = mid(c, pts[(i + 1) % n])
        path.quadraticBezierTo(c.x, c.y, m.x, m.y)
    }
    path.close()
    return path
}

/** Halaman dengan judul besar Material 3 yang mengecil saat digulir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DwPage(title: String, onBack: (() -> Unit)? = null, content: LazyListScope.() -> Unit) {
    val behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            LargeTopAppBar(
                title = { Text(title, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") }
                    }
                },
                scrollBehavior = behavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 8.dp, bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

/** Fixed header; only the content list scrolls. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DwPinnedPage(title: String, onBack: (() -> Unit)? = null, content: LazyListScope.() -> Unit) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

/** Halaman tanpa scroll (isi sedikit): judul kecil di atas, isi langsung di bawahnya. */
@Composable
fun DwStaticPage(title: String, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") }
            }
            Text(title, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
        }
        content()
    }
}

/** Bagian atas tetap diam, hanya daftar di bawahnya yang bisa di-scroll. */
@Composable
fun DwFixedTopPage(top: @Composable ColumnScope.() -> Unit, list: LazyListScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), content = top)
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = list
        )
    }
}

@Composable
fun LogoMark(modifier: Modifier = Modifier) {
    val blue = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val bw = w * 0.17f
        val gap = w * 0.07f
        listOf(0.30f, 0.50f, 0.72f).forEachIndexed { i, f ->
            val x = w * 0.06f + i * (bw + gap)
            drawRoundRect(
                color = blue,
                topLeft = Offset(x, h * 0.92f - h * f),
                size = Size(bw, h * f),
                cornerRadius = CornerRadius(bw / 2, bw / 2)
            )
        }
        val cx = w * 0.55f
        val cy = h * 0.40f
        listOf(w * 0.20f, w * 0.34f).forEach { r ->
            drawArc(
                color = blue, startAngle = -55f, sweepAngle = 110f, useCenter = false,
                topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2),
                style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun Ring(
    progress: Float,
    color: Color,
    size: Dp,
    stroke: Dp,
    blob: Boolean = false,
    wavy: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val track = if (wavy) MaterialTheme.colorScheme.outlineVariant else color.copy(alpha = 0.18f)
    val shown = animatedFloat(progress.coerceIn(0f, 1f), 1000)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (blob) {
                drawPath(
                    blobPath(this.size.width / 2, this.size.height / 2, this.size.minDimension * 0.46f, BLOB_A, 0.4f),
                    color.copy(alpha = 0.13f)
                )
            }
            val w = stroke.toPx()
            val rad = if (wavy) this.size.minDimension * (56f / 144f) else (this.size.minDimension - w) / 2f - w * 0.35f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val sweep = 360f * shown
            val gap = if (wavy) 10f else 12f
            val ts = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)

            // jalur sisa (abu-abu), disisakan celah di kedua ujung
            if (sweep <= 0f) {
                drawArc(track, 0f, 360f, false, Offset(cx - rad, cy - rad), Size(rad * 2, rad * 2), style = ts)
            } else {
                val tSweep = 360f - sweep - 2 * gap
                if (tSweep > 1f) {
                    drawArc(
                        track, -90f + sweep + gap, tSweep, false,
                        Offset(cx - rad, cy - rad), Size(rad * 2, rad * 2), style = ts
                    )
                }
            }
            // progres bergelombang
            if (sweep > 0f && !wavy) {
                drawArc(color, -90f, sweep, false, Offset(cx - rad, cy - rad), Size(rad * 2, rad * 2), style = ts)
            }
            if (sweep > 0f && wavy) {
                val waves = 16
                val amp = 3.dp.toPx()
                val path = Path()
                var a = 0f
                var first = true
                val steps = kotlin.math.ceil(sweep / 0.75f).toInt().coerceAtLeast(1)
                for (step in 0..steps) {
                    a = sweep * step / steps
                    val ang = Math.toRadians(a.toDouble())
                    val th = Math.toRadians((-90f + a).toDouble())
                    val r = rad + amp * sin(waves * ang)
                    val x = cx + (r * cos(th)).toFloat()
                    val y = cy + (r * sin(th)).toFloat()
                    if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
                }
                drawPath(path, color, style = ts)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

@Composable
fun Pill(text: String, color: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.2f))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun axisLabel(v: Double): String =
    if (v % 1.0 == 0.0) "${v.toInt()} GB" else String.format(Locale("id", "ID"), "%.1f GB", v)

@Composable
fun HistChart(bars: List<HistBar>, modifier: Modifier = Modifier) {
    val gb = 1024.0 * 1024.0 * 1024.0
    val peak = bars.maxOfOrNull { it.bytes } ?: 0L
    val maxGb = ceil(peak / gb).coerceAtLeast(1.0)
    val area = 110.dp
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant

    Row(modifier.fillMaxWidth()) {
        Column(
            Modifier.height(area).padding(end = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(maxGb, maxGb / 2, 0.0).forEach {
                Text(axisLabel(it), fontSize = 10.sp, color = muted)
            }
        }
        Column(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().height(area)) {
                // garis bantu bertitik (gaya Material)
                Canvas(Modifier.fillMaxSize()) {
                    val dots = PathEffect.dashPathEffect(floatArrayOf(1f, 9f), 0f)
                    listOf(0.02f, 0.5f, 0.98f).forEach { f ->
                        val y = size.height * f
                        drawLine(
                            grid, Offset(0f, y), Offset(size.width, y),
                            strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dots
                        )
                    }
                }
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                    bars.forEach { b ->
                        val frac = animatedFloat((b.bytes / gb / maxGb).toFloat().coerceIn(0.02f, 1f), 800)
                        val top = peak > 0 && b.bytes == peak
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                            Box(
                                Modifier.fillMaxWidth(0.5f).fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (top) primary else primary.copy(alpha = 0.42f))
                            )
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                bars.forEach {
                    Text(
                        it.label, Modifier.weight(1f), color = muted, fontSize = 10.sp,
                        textAlign = TextAlign.Center, maxLines = 1
                    )
                }
            }
        }
    }
}


/** Wavy quota bar: remaining track only, with rounded ends and a clear gap. */
@Composable
fun WavyLinearProgress(progress: Float, color: Color, track: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 4.dp.toPx()
        val wl = 22.dp.toPx()
        val cy = size.height / 2f
        val left = stroke / 2f
        val right = size.width - left
        val span = (right - left).coerceAtLeast(0f)
        val p = progress.coerceIn(0f, 1f)
        val filled = span * p
        val amp = 3.dp.toPx().coerceAtMost((cy - left).coerceAtLeast(0f))
        val gap = 9.dp.toPx()
        if (p > 0f && span > 0f) {
            val path = Path()
            val steps = ceil(filled / 0.75.dp.toPx()).toInt().coerceAtLeast(1)
            for (i in 0..steps) {
                val x = filled * i / steps
                val y = cy + amp * sin(x / wl * 2f * PI.toFloat())
                if (i == 0) path.moveTo(left + x, y) else path.lineTo(left + x, y)
            }
            drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        val start = if (p > 0f) left + filled + gap else left
        if (p < 1f && start < right) {
            drawLine(track, Offset(start, cy), Offset(right, cy), stroke, StrokeCap.Round)
        }
    }
}

/** Ikon dalam wadah membulat bernuansa lembut (pengganti ikon polos). */
@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    boxSize: Dp = 44.dp,
    iconSize: Dp = 22.dp
) {
    Box(
        modifier.size(boxSize).clip(RoundedCornerShape(boxSize * 0.36f)).background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Bilah navigasi Material 3: indikator pil, sudut atas membulat. */
@Composable
fun DwNavigationBar(selected: Int, badge: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        "Beranda" to Icons.Rounded.Home,
        "Riwayat" to Icons.Rounded.BarChart,
        "Notifikasi" to Icons.Rounded.Notifications,
        "Lainnya" to Icons.Rounded.GridView
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        shadowElevation = 8.dp
    ) {
        NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
            items.forEachIndexed { i, (label, icon) ->
                NavigationBarItem(
                    selected = selected == i,
                    onClick = { onSelect(i) },
                    icon = {
                        if (i == 2 && badge > 0) {
                            BadgedBox(badge = { Badge { Text(badge.toString()) } }) { Icon(icon, label) }
                        } else {
                            Icon(icon, label)
                        }
                    },
                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }
}

/**
 * Seleksi terhubung: satu indikator berwarna meluncur mengikuti pilihan (pola dari m3-kit),
 * lengkap dengan semantik radio untuk pembaca layar dan riak bawaan.
 */
@Composable
fun ConnectedButtonGroup(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            val start by animateDpAsState(if (sel || i == 0) 24.dp else 6.dp,
                spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "startCorner")
            val end by animateDpAsState(if (sel || i == options.lastIndex) 24.dp else 6.dp,
                spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "endCorner")
            val bg by animateColorAsState(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer, label = "segmentBg")
            val fg by animateColorAsState(if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, label = "segmentFg")
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end))
                    .background(bg).selectable(selected = sel, onClick = { onSelect(i) }, role = Role.RadioButton),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** Tombol terbagi: aksi utama di kiri, menu terhubung di kanan. */
@Composable
fun SplitButton(
    label: String, icon: ImageVector, onClick: () -> Unit, menu: List<Pair<String, () -> Unit>>,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
    var open by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    val bg = container
    val fg = content
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.height(40.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 20.dp))
                .background(bg).clickable(onClick = onClick).padding(start = 16.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, color = fg, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
        Box {
            Box(
                Modifier.height(40.dp).width(44.dp)
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp))
                    .background(bg).clickable { open = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Menu", tint = fg, modifier = Modifier.rotate(rot))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, shape = RoundedCornerShape(24.dp)) {
                menu.forEach { (text, action) ->
                    DropdownMenuItem(text = { Text(text) }, onClick = { open = false; action() })
                }
            }
        }
    }
}

/**
 * Toolbar melayang. Semua perpindahan digerakkan satu nilai halus per item (0..1):
 * lebar, warna latar, label, dan ukuran ikon berubah bersamaan, tanpa lompatan tata letak.
 */
@Composable
fun FloatingBar(selected: Int, badge: Int, onSelect: (Int) -> Unit, onRefresh: () -> Unit) {
    val items = listOf(
        "Beranda" to Icons.Rounded.Home,
        "Riwayat" to Icons.Rounded.BarChart,
        "Notifikasi" to Icons.Rounded.Notifications,
        "Lainnya" to Icons.Rounded.GridView
    )
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 6.dp
        ) {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { i, (label, icon) ->
                    val t by animateFloatAsState(
                        if (selected == i) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessLow),
                        label = "nav"
                    )
                    val f = t.coerceIn(0f, 1f)
                    Box(
                        Modifier.weight(1f + 1.5f * f).height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = f))
                            .clickable { onSelect(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            Modifier.wrapContentWidth(unbounded = true),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.scale(1f + 0.1f * f)) {
                                if (i == 2 && badge > 0) {
                                    BadgedBox(badge = { Badge { Text(badge.toString()) } }) { Icon(icon, label) }
                                } else {
                                    Icon(icon, label)
                                }
                            }
                            Text(
                                label,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .padding(start = (8f * f).dp)
                                    .layout { measurable, constraints ->
                                        val p = measurable.measure(
                                            constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
                                        )
                                        val w = (p.width * f).toInt()
                                        layout(w, p.height) { p.placeRelative(0, 0) }
                                    }
                                    .alpha(f)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        FloatingActionButton(
            onClick = onRefresh,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = CircleShape
        ) { Icon(Icons.Rounded.Refresh, "Perbarui") }
    }
}

/** Warna skala meteran seperti pada logo: biru, toska, hijau, kuning, oranye, merah. */
val MeterColors = listOf(
    Color(0xFF1F6BFF), Color(0xFF2FB6F6), Color(0xFF52E0B5), Color(0xFFC9F04F),
    Color(0xFFFFC72C), Color(0xFFFF8F1F), Color(0xFFF2452A)
)

/** Speedometer setengah lingkaran bersegmen warna dengan jarum, mengikuti gaya logo Dataku. */
@Composable
fun SpeedGauge(progress: Float, modifier: Modifier = Modifier) {
    val needle = remember { Animatable(0f) }
    LaunchedEffect(progress) {
        needle.animateTo(
            progress.coerceIn(0f, 1f),
            spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessVeryLow)
        )
    }
    val hubCore = Color(0xFF2A55D6)
    Canvas(modifier) {
        val w = size.width
        val strokeW = w * 0.13f
        val r = w * 0.5f - strokeW * 0.9f
        val cx = w / 2f
        val cy = w * 0.5f
        val tl = Offset(cx - r, cy - r)
        val arcSize = Size(r * 2, r * 2)

        // bayangan lembut dan bingkai putih
        drawArc(
            Color(0x22000000), 180f, 180f, false, Offset(tl.x, tl.y + strokeW * 0.12f), arcSize,
            style = Stroke(strokeW * 1.4f, cap = StrokeCap.Round)
        )
        drawArc(Color.White, 180f, 180f, false, tl, arcSize, style = Stroke(strokeW * 1.4f, cap = StrokeCap.Round))

        // gradasi halus tanpa garis pemisah
        val stops = MeterColors.mapIndexed { i, c ->
            (0.5f + 0.5f * i / (MeterColors.size - 1)) to c
        }.toTypedArray()
        drawArc(
            brush = Brush.sweepGradient(*stops, center = Offset(cx, cy)),
            startAngle = 180f, sweepAngle = 180f, useCenter = false,
            topLeft = tl, size = arcSize,
            style = Stroke(strokeW, cap = StrokeCap.Butt)
        )
        drawCircle(MeterColors.first(), strokeW / 2f, Offset(cx - r, cy))
        drawCircle(MeterColors.last(), strokeW / 2f, Offset(cx + r, cy))

        // jarum
        val ang = Math.toRadians((180f + 180f * needle.value).toDouble())
        val len = r - strokeW * 0.45f
        val hubR = strokeW * 0.62f
        val tip = Offset(cx + (len * cos(ang)).toFloat(), cy + (len * sin(ang)).toFloat())
        val perp = ang + PI / 2
        val bw = hubR * 0.55f
        val b1 = Offset(cx + (bw * cos(perp)).toFloat(), cy + (bw * sin(perp)).toFloat())
        val b2 = Offset(cx - (bw * cos(perp)).toFloat(), cy - (bw * sin(perp)).toFloat())
        val needlePath = Path().apply {
            moveTo(tip.x, tip.y); lineTo(b1.x, b1.y); lineTo(b2.x, b2.y); close()
        }
        drawPath(needlePath, Color(0x33000000), style = Stroke(strokeW * 0.14f, join = StrokeJoin.Round))
        drawPath(needlePath, Color.White)
        drawPath(needlePath, hubCore.copy(alpha = 0.55f), style = Stroke(strokeW * 0.05f, join = StrokeJoin.Round))

        // poros
        drawCircle(Color(0x22000000), hubR * 1.08f, Offset(cx, cy + strokeW * 0.06f))
        drawCircle(Color.White, hubR, Offset(cx, cy))
        drawCircle(hubCore, hubR * 0.66f, Offset(cx, cy))
    }
}

/** Bar meteran berwarna: gradasi biru sampai merah, dengan kenop di ujung isi. */
@Composable
fun GradientMeterBar(progress: Float, track: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val bar = h * 0.55f
        val cy = h / 2f
        val prog = (w * progress.coerceIn(0f, 1f)).coerceAtLeast(bar)
        drawRoundRect(track, Offset(0f, cy - bar / 2), Size(w, bar), CornerRadius(bar / 2, bar / 2))
        drawRoundRect(
            brush = Brush.horizontalGradient(MeterColors, startX = 0f, endX = w),
            topLeft = Offset(0f, cy - bar / 2),
            size = Size(prog, bar),
            cornerRadius = CornerRadius(bar / 2, bar / 2)
        )
        val knobR = h / 2f - 1f
        val kx = prog.coerceAtMost(w - knobR)
        drawCircle(Color(0x22000000), knobR, Offset(kx, cy + 1.5f))
        drawCircle(Color.White, knobR, Offset(kx, cy))
        drawCircle(Color(0xFF2A55D6), knobR * 0.45f, Offset(kx, cy))
    }
}

/** Ikon refresh dengan garis lebih tebal dan ujung membulat. */
@Composable
fun BoldRefreshIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val s = size.minDimension
        val sw = s * 0.125f
        val r = s * 0.31f
        val c = Offset(s / 2f, s / 2f)
        val start = -40f
        val sweep = 280f
        drawArc(
            tint, start, sweep, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r),
            style = Stroke(sw, cap = StrokeCap.Round)
        )
        val e = Math.toRadians((start + sweep).toDouble())
        val nx = cos(e).toFloat()
        val ny = sin(e).toFloat()
        val px = c.x + r * nx
        val py = c.y + r * ny
        val tx = -ny
        val ty = nx
        val h = s * 0.20f
        val b = s * 0.17f
        val head = Path().apply {
            moveTo(px + tx * h, py + ty * h)
            lineTo(px + nx * b, py + ny * b)
            lineTo(px - nx * b, py - ny * b)
            close()
        }
        drawPath(head, tint)
        drawPath(head, tint, style = Stroke(sw * 0.5f, join = StrokeJoin.Round))
    }
}

/** Ikon pengaturan bergerigi bulat (lebih lembut dari roda gigi biasa). */
@Composable
fun RoundedCogIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val s = size.minDimension
        val c = Offset(s / 2f, s / 2f)
        drawCircle(tint, radius = s * 0.235f, center = c, style = Stroke(s * 0.115f))
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val dx = cos(a).toFloat()
            val dy = sin(a).toFloat()
            drawLine(
                tint,
                Offset(c.x + dx * s * 0.34f, c.y + dy * s * 0.34f),
                Offset(c.x + dx * s * 0.40f, c.y + dy * s * 0.40f),
                strokeWidth = s * 0.17f, cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun NavGlyph(kind: Int, tint: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x: Float, y: Float, xx: Float, yy: Float) =
            drawLine(tint, Offset(x*u,y*u), Offset(xx*u,yy*u), 1.8f*u, StrokeCap.Round)
        when (kind) {
            0 -> {
                val p = Path().apply {
                    moveTo(3*u,10*u); lineTo(12*u,3*u); lineTo(21*u,10*u)
                    lineTo(21*u,20*u); lineTo(15*u,20*u); lineTo(15*u,14*u)
                    lineTo(9*u,14*u); lineTo(9*u,20*u); lineTo(3*u,20*u); close()
                }
                drawPath(p,tint,style=stroke)
            }
            1 -> {
                line(5f,20f,5f,11f); line(12f,20f,12f,4f); line(19f,20f,19f,8f)
            }
            else -> {
                val p = Path()
                for (i in 0 until 48) {
                    val angle = i * Math.PI / 24.0
                    val radius = if (i % 6 in 1..3) 10f else 7.8f
                    val x = (12f + radius * kotlin.math.cos(angle).toFloat()) * u
                    val y = (12f + radius * kotlin.math.sin(angle).toFloat()) * u
                    if (i == 0) p.moveTo(x,y) else p.lineTo(x,y)
                }
                p.close()
                drawPath(p,tint,style=stroke)
                drawCircle(tint,3.2f*u,Offset(12*u,12*u),style=stroke)
            }
        }
    }
}

/** Bilah navigasi pil melayang: Beranda, Riwayat, Setting. Item aktif melebar dan menampilkan label. */
@Composable
fun FloatingPillNav(selected: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    // (kode halaman, label, jenis ikon)
    val items = listOf(Triple(0, "Beranda", 0), Triple(1, "Riwayat", 1), Triple(3, "Setting", 2))
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(0.70f),
            shape = RoundedCornerShape(36.dp),
            color = cs.surfaceContainerLowest,
            shadowElevation = 2.dp
        ) {
            Row(Modifier.padding(4.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                items.forEach { (page, label, kind) ->
                    val t by animateFloatAsState(
                        if (selected == page) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
                        label = "nav"
                    )
                    val f = t.coerceIn(0f, 1f)
                    Box(
                        Modifier.weight(1f + 1.5f * f).height(48.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(cs.primary.copy(alpha = f))
                            .selectable(selected = selected == page, role = Role.Tab, onClick = { onSelect(page) })
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            Modifier.wrapContentWidth(unbounded = true),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NavGlyph(kind, lerp(cs.onSurfaceVariant, cs.onPrimary, f))
                            Text(
                                label,
                                color = cs.onPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .padding(start = (4f * f).dp)
                                    .layout { measurable, constraints ->
                                        val p = measurable.measure(
                                            constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
                                        )
                                        val w = (p.width * f).toInt()
                                        layout(w, p.height) { p.placeRelative(0, 0) }
                                    }
                                    .alpha(f)
                            )
                        }
                    }
                }
            }
        }
    }
}
