package com.abunawaf.ioslauncher

import android.content.Intent
import android.graphics.Bitmap
import android.provider.AlarmClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

const val PAGE1 = 12
const val PAGE = 20

@Composable
fun Launcher() {
    val d0 = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d0.density, d0.fontScale.coerceIn(0.9f, 1.12f))) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF0D2536))) { Root(constraints.maxWidth, constraints.maxHeight) }
    }
}

@Composable
private fun Root(w: Int, h: Int) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val dens = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var sharp by remember { mutableStateOf<Bitmap?>(null) }
    var bd by remember { mutableStateOf<Backdrop?>(null) }
    LaunchedEffect(Prefs.wall, w, h) { sharp = withContext(Dispatchers.IO) { Walls.load(ctx, w, h) } }
    LaunchedEffect(sharp, Prefs.blur) {
        val s = sharp ?: return@LaunchedEffect
        if (bd != null) delay(30)
        val soft = withContext(Dispatchers.Default) { Walls.soften(s, Prefs.blur) }
        bd = Backdrop(w, h, s.asImageBitmap(), soft)
    }
    val back = bd ?: return

    // نقرأ مكان الكاميرا الحقيقي ونحط الشريط حولها
    val cut = remember(w, h) { view.rootWindowInsets?.displayCutout?.boundingRects?.firstOrNull { it.top < h / 4 } }
    val spot = remember(cut, w, rtl) {
        with(dens) {
            val top = if (cut != null) (cut.exactCenterY().toDp() - 22.dp).coerceAtLeast(6.dp) else 10.dp
            var l = 0.dp; var r = 0.dp
            if (cut != null && cut.width() < w / 2) {
                if (cut.exactCenterX() < w * .3f) l = (cut.right.toDp() - 18.dp).coerceAtLeast(0.dp)
                else if (cut.exactCenterX() > w * .7f) r = ((w - cut.left).toDp() - 18.dp).coerceAtLeast(0.dp)
            }
            if (rtl) BarSpot(top, r, l) else BarSpot(top, l, r)
        }
    }
    val ids = Prefs.home.filter { it in Apps.byId && it !in Prefs.hidden }
    val pages = 1 + (ids.size - PAGE1).coerceAtLeast(0).let { (it + PAGE - 1) / PAGE }
    val pager = rememberPagerState { pages }
    LaunchedEffect(Nav.homeTick) { if (pager.currentPage != 0) pager.animateScrollToPage(0) }
    val cover = Nav.screen == "drawer" || Nav.screen == "menu" || Nav.screen == "hidden"
    BackHandler(Nav.screen != "home" || Status.isHome) { if (Nav.screen != "home") Nav.goHome() else Nav.homeTick++ }

    CompositionLocalProvider(LocalBackdrop provides back) {
        Box(
            Modifier.fillMaxSize().drawBehind { drawImage(back.sharp, dstSize = IntSize(back.w, back.h)) }
                .pointerInput(rtl) { swipeUpDown(rtl) { up, x -> if (up) Nav.screen = "drawer" else Status.expand(view, if (rtl) x < size.width / 2 else x > size.width / 2) } }
                .pointerInput(Unit) { detectTapGestures(onLongPress = { if (Nav.screen == "home") Nav.screen = "tune" }, onTap = { if (Nav.screen == "tune") Nav.goHome() }) }
        ) {
            val a by animateFloatAsState(if (cover) 0f else 1f, tween(200), label = "home")
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = a; val s = .94f + .06f * a; scaleX = s; scaleY = s }) {
                Pages(ids, pager, pages, spot)
            }
            AnimatedVisibility(cover, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                Box(Modifier.fillMaxSize().drawBehind {
                    drawImage(back.softImage, dstSize = IntSize(back.w, back.h), filterQuality = FilterQuality.Medium)
                    drawRect(Color(0xFF091824), alpha = .42f)
                })
            }
            CompositionLocalProvider(LocalDim provides true) {
                AnimatedVisibility(Nav.screen == "drawer", enter = slideInVertically(spring(.85f, Spring.StiffnessMediumLow)) { it / 5 } + fadeIn(), exit = slideOutVertically { it / 6 } + fadeOut(tween(150))) { Drawer(spot) }
                AnimatedVisibility(Nav.screen == "menu", enter = scaleIn(spring(.7f, 500f), .85f) + fadeIn(), exit = scaleOut(targetScale = .9f) + fadeOut(tween(120))) { AppMenu() }
                AnimatedVisibility(Nav.screen == "hidden", enter = slideInVertically(spring(.85f, Spring.StiffnessMediumLow)) { it / 5 } + fadeIn(), exit = slideOutVertically { it / 6 } + fadeOut(tween(150))) { HiddenApps(spot) }
                AnimatedVisibility(Nav.screen == "tune", Modifier.align(Alignment.BottomCenter), enter = slideInVertically(spring(.85f, Spring.StiffnessMediumLow)) { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) { Tune() }
            }
            CompositionLocalProvider(LocalDim provides cover) { GlassBar(spot) }
        }
    }
}

/**
 * السحب لفوق (كل التطبيقات) ولتحت (الإشعارات) على الرئيسية.
 * نقرأ اللمسة قبل الصفحات والأيقونات، فإذا كانت الحركة لفوق أو لتحت أكثر من الجنب ناخذها حتى لو مالت
 * أو بدت بالجنب شوي، والسحبة القصيرة السريعة تكفي. السحب بالجنب يبقى للصفحات زي ما هو.
 */
private suspend fun PointerInputScope.swipeUpDown(rtl: Boolean, act: (up: Boolean, x: Float) -> Unit) {
    val slop = viewConfiguration.touchSlop
    val need = 32.dp.toPx()
    val fling = 500.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val start = down.position
        val vt = VelocityTracker().apply { addPointerInputChange(down) }
        var mine = false
        var done = false
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            if (e.changes.count { it.pressed } > 1) break
            val c = e.changes.firstOrNull { it.id == down.id } ?: break
            vt.addPointerInputChange(c)
            val d = c.position - start
            if (!mine && abs(d.y) > slop && abs(d.y) > abs(d.x)) {
                if (Nav.screen != "home") break
                mine = true
            }
            if (!c.pressed) {
                if (mine) c.consume()
                if (mine && !done && Nav.screen == "home") {
                    // سرعة السحبة: من آخر الحركة، أو معدّلها كله لو اللمسات قليلة
                    val ms = (c.uptimeMillis - down.uptimeMillis).coerceAtLeast(1L)
                    val avg = d.y * 1000f / ms
                    val v = vt.calculateVelocity().y
                    val vy = if (abs(avg) > abs(v)) avg else v
                    if (abs(d.y) > need || (abs(vy) > fling && abs(d.y) > 2 * slop && vy * d.y > 0)) act(d.y < 0, start.x)
                }
                break
            }
            if (mine) {
                c.consume()
                if (!done && abs(d.y) > need && Nav.screen == "home") { done = true; act(d.y < 0, start.x) }
            }
        }
    }
}

@Composable
private fun Pages(ids: List<String>, pager: PagerState, pages: Int, spot: BarSpot) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().navigationBarsPadding().padding(top = spot.bottom + 8.dp)) {
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1, key = { it }) { p ->
            if (p == 0) First(ids.take(PAGE1)) else Grid(ids.drop(PAGE1 + (p - 1) * PAGE).take(PAGE), 5, Modifier.fillMaxSize().padding(top = 12.dp, bottom = 6.dp))
        }
        if (!Status.isHome) Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), Alignment.Center) {
            GlassButton(stringResource(R.string.make_default), solid = true) { (ctx as? ComponentActivity)?.let { MainActivity.askDefault(it) } }
        } else if (Updater.state == "ready") Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), Alignment.Center) {
            GlassButton(stringResource(R.string.update_new), solid = true) { Updater.install(ctx) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Box(Modifier.press(stringResource(R.string.tune)) { Nav.screen = "tune" }.glass(22.dp).size(44.dp), Alignment.Center) {
                Spacer(Modifier.size(19.dp).glyph("M4 7h9M19 7h1M4 17h1M11 17h9M13.4 7a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0-5.2 0M5.4 17a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0-5.2 0"))
            }
            Row(Modifier.press(stringResource(R.string.search)) { Nav.screen = "drawer" }.glass(22.dp).height(44.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Spacer(Modifier.size(16.dp).glyph(SEARCH, w = 2.4f)); T(stringResource(R.string.search), 13.sp, w = 500)
            }
            Row(Modifier.press(stringResource(R.string.page)) { scope.launch { pager.animateScrollToPage((pager.currentPage + 1) % pages) } }.glass(22.dp).height(44.dp).widthIn(min = 44.dp).padding(horizontal = 14.dp), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                repeat(pages.coerceAtMost(8)) { Spacer(Modifier.size(7.dp).background(Color.White.copy(alpha = if (it == pager.currentPage) 1f else .4f), CircleShape)) }
            }
        }
        val dock = Prefs.dock.filter { it !in Prefs.hidden }.mapNotNull { Apps.byId[it] }
        Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp).fillMaxWidth().glass(36.dp).height(88.dp).padding(horizontal = 10.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            dock.take(4).forEach { Icon(it, 62.dp, false, inDock = true) }
        }
    }
}

const val SEARCH = "M4 11a7 7 0 1 0 14 0a7 7 0 1 0-14 0M20 20l-4-4"

@Composable
private fun First(ids: List<String>) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        T(Status.time, 80.sp, Modifier.fillMaxWidth(), w = 200, align = TextAlign.Center, lh = 88.sp)
        T(Status.date, 14.sp, Modifier.fillMaxWidth(), align = TextAlign.Center, c = Mist, shadow = true)
        Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp).height(118.dp), Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.weight(1f).fillMaxHeight().press(stringResource(R.string.battery)) { go(ctx, Intent(Intent.ACTION_POWER_USAGE_SUMMARY)) }.glass(28.dp).padding(horizontal = 16.dp, vertical = 13.dp),
                Arrangement.SpaceBetween
            ) {
                T(stringResource(R.string.battery), 13.sp, w = 500)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    T("${Status.battery}%", 32.sp, w = 300, lh = 38.sp)
                    val c = if (Status.charging || Status.battery > 30) Color(0xFF8FE0B4) else Amber
                    Spacer(Modifier.size(36.dp).drawBehind {
                        val s = Stroke(4.dp.toPx(), cap = StrokeCap.Round); val i = 2.dp.toPx()
                        val z = Size(size.width - 2 * i, size.height - 2 * i)
                        drawArc(Color.White.copy(alpha = .22f), 0f, 360f, false, Offset(i, i), z, style = s)
                        drawArc(c, -90f, 3.6f * Status.battery, false, Offset(i, i), z, style = s)
                    })
                }
                T(stringResource(when { Status.charging && Status.battery >= 100 -> R.string.full; Status.charging -> R.string.charging; Status.saver -> R.string.saver; else -> R.string.on_battery }), 12.sp, c = Mist)
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().press(stringResource(R.string.alarm)) { go(ctx, Intent(AlarmClock.ACTION_SHOW_ALARMS)) }.glass(28.dp).padding(horizontal = 16.dp, vertical = 13.dp),
                Arrangement.SpaceBetween
            ) {
                T(stringResource(R.string.alarm), 13.sp, w = 500)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    T(Status.alarm ?: stringResource(R.string.no_alarm), if (Status.alarm != null) 32.sp else 24.sp, w = 300, lh = 38.sp)
                    Spacer(Modifier.size(28.dp).glyph("M5 13a7 7 0 1 0 14 0a7 7 0 1 0-14 0M12 9.500V13l2.500 1.500M5.500 4.500 3 7M18.500 4.500 21 7", Amber, 1.9f))
                }
                T(if (Status.alarm != null) Status.alarmDay else stringResource(R.string.no_alarm_sub), 12.sp, c = Mist)
            }
        }
        Grid(ids, 3, Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp, bottom = 4.dp))
    }
}

private fun go(c: android.content.Context, i: Intent) { runCatching { c.startActivity(i) }.onFailure { Toast.makeText(c, R.string.cant_open, Toast.LENGTH_SHORT).show() } }

@Composable
private fun Grid(ids: List<String>, rows: Int, m: Modifier) {
    BoxWithConstraints(m.padding(horizontal = 14.dp)) {
        val cell = maxHeight / rows
        val size = minOf(62.dp, cell - 24.dp).coerceAtLeast(44.dp)
        Column(Modifier.fillMaxSize()) {
            ids.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().height(cell.coerceAtMost(112.dp))) {
                    repeat(4) { i ->
                        Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) { row.getOrNull(i)?.let { id -> Apps.byId[id]?.let { Icon(it, size, true) } } }
                    }
                }
            }
        }
    }
}

/** أيقونة تطبيق حقيقي */
@Composable
fun Icon(a: App, size: Dp, label: Boolean, inDock: Boolean = false, inDrawer: Boolean = false) {
    val view = LocalView.current
    val co = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Column(
        Modifier.press(a.label, onLong = { Nav.menu = a; Nav.screen = "menu" }) {
            val r = co[0]?.takeIf { it.isAttached }?.let { c ->
                val p = c.positionInWindow()
                android.graphics.Rect(p.x.toInt(), p.y.toInt(), p.x.toInt() + c.size.width, p.y.toInt() + c.size.height)
            }
            Apps.open(a, view, r)
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val art = Apps.icons[a.id]
        val img = art?.img
        val glass = art?.glass == true
        Box(Modifier.size(size).onGloballyPositioned { co[0] = it }.then(if (glass || img == null) Modifier.glass(size * .33f) else Modifier)) {
            if (img != null) Image(img, null, Modifier.fillMaxSize(), filterQuality = FilterQuality.Medium)
        }
        if (label) T(a.label, 12.sp, Modifier.padding(top = 5.dp).widthIn(max = size + 22.dp), align = TextAlign.Center, shadow = true, lh = 17.sp)
    }
}

/** ضغطة طويلة على أيقونة */
@Composable
private fun AppMenu() {
    val a = Nav.menu ?: return
    val ctx = LocalContext.current
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { Nav.goHome() } }, Alignment.Center) {
        Column(Modifier.width(270.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val art = Apps.icons[a.id]
            Box(Modifier.size(88.dp).then(if (art?.glass == true) Modifier.glass(29.dp) else Modifier)) {
                art?.let { Image(it.img, null, Modifier.fillMaxSize(), filterQuality = FilterQuality.High) }
            }
            T(a.label, 20.sp, Modifier.padding(top = 12.dp, bottom = 18.dp), w = 600)
            Column(Modifier.fillMaxWidth().glass(30.dp).padding(vertical = 6.dp)) {
                val on = a.id in Prefs.home
                if (a.id !in Prefs.dock) Item(stringResource(if (on) R.string.remove_home else R.string.add_home), if (on) "M5 12h14" else "M12 5v14M5 12h14") {
                    if (on) Prefs.home.remove(a.id) else { Prefs.home.add(a.id); Toast.makeText(ctx, R.string.added, Toast.LENGTH_SHORT).show() }
                    Prefs.save(); Nav.goHome()
                }
                Item(stringResource(R.string.hide_app), "M3 3l18 18M10.600 6.100A9.800 9.800 0 0 1 12 6c5.500 0 9 6 9 6a16.500 16.500 0 0 1-2.700 3.400M6.600 6.600C4.200 8.200 3 12 3 12s3.500 6 9 6a8.900 8.900 0 0 0 4.400-1.100M9.900 9.900a3 3 0 0 0 4.200 4.200") {
                    Prefs.hide(a.id); Toast.makeText(ctx, R.string.hidden_done, Toast.LENGTH_LONG).show(); Nav.goHome()
                }
                Item(stringResource(R.string.info), "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0M12 11v5M12 7.800v.1") { Apps.info(a); Nav.goHome() }
                if (!a.system) Item(stringResource(R.string.uninstall), "M5 7h14M10 7V4.500h4V7M7 7l1 13h8l1-13", Color(0xFFFFA99B)) { Apps.uninstall(ctx, a); Nav.goHome() }
            }
        }
    }
}

@Composable
private fun Item(t: String, d: String, c: Color = Color.White, tap: () -> Unit) =
    Row(Modifier.fillMaxWidth().press(onClick = tap).height(52.dp).padding(horizontal = 20.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        T(t, 15.sp, w = 500, c = c); Spacer(Modifier.size(20.dp).glyph(d, c))
    }
