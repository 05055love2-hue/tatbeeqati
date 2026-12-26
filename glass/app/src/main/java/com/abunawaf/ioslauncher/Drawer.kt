package com.abunawaf.ioslauncher

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** نخلي البحث يفهم الكتابة العربية بأي شكل: أ إ آ ا، ة ه، ى ي */
private fun norm(s: String) = s.lowercase().replace(Regex("[أإآ]"), "ا").replace('ة', 'ه').replace('ى', 'ي').replace(Regex("[\\u064B-\\u0652\\u0640]"), "")

@Composable
fun Drawer(spot: BarSpot) {
    var q by remember { mutableStateOf("") }
    val view = LocalView.current
    val label = stringResource(R.string.search_apps)
    val n = norm(q.trim())
    val hid = Prefs.hidden.toSet()
    val shown = remember(Apps.list, hid) { Apps.list.filter { it.id !in hid } }
    val list = remember(n, shown) { if (n.isEmpty()) shown else shown.filter { norm(it.label).contains(n) }.sortedBy { if (norm(it.label).startsWith(n)) 0 else 1 } }
    val most = remember(shown) { shown.filter { Prefs.count(it.id) > 0 }.sortedByDescending { Prefs.count(it.id) }.take(4) }
    val pull = with(LocalDensity.current) { 90.dp.toPx() }
    val nested = remember {
        object : NestedScrollConnection {
            var sum = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y != 0f) sum = 0f
                if (available.y > 0 && source == NestedScrollSource.UserInput) { sum += available.y; if (sum > pull) { sum = 0f; Nav.goHome() } }
                return Offset.Zero
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(top = spot.bottom + 14.dp).imePadding()) {
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(25.dp).height(50.dp).padding(horizontal = 18.dp)
                .pointerInput(Unit) { var s = 0f; detectVerticalDragGestures(onDragStart = { s = 0f }) { _, d -> s += d; if (s > pull / 2) Nav.goHome() } },
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(18.dp).glyph(SEARCH, w = 2.2f))
            BasicTextField(
                q, { q = it }, Modifier.weight(1f).semantics { contentDescription = label }, singleLine = true,
                textStyle = TextStyle(Color.White, 15.sp, fontFamily = Alex), cursorBrush = SolidColor(Amber),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (n.isNotEmpty()) list.firstOrNull()?.let { Apps.open(it, view, null) } }),
                decorationBox = { f -> Box { if (q.isEmpty()) T(label, 15.sp, c = Color(0xFFE3EDF0)); f() } }
            )
        }
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp).nestedScroll(nested),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (n.isEmpty() && most.size == 4) item("most", { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().glass(30.dp).padding(vertical = 12.dp)) {
                    T(stringResource(R.string.most), 12.sp, Modifier.padding(start = 18.dp, end = 18.dp, bottom = 8.dp), w = 500, c = Mist)
                    Row(Modifier.fillMaxWidth()) { most.forEach { a -> Box(Modifier.weight(1f), Alignment.Center) { Icon(a, 54.dp, true, inDrawer = true) } } }
                }
            }
            if (list.isEmpty() && n.isNotEmpty()) item("none", { GridItemSpan(maxLineSpan) }) {
                T(stringResource(R.string.none), 15.sp, Modifier.padding(top = 70.dp).fillMaxWidth(), align = TextAlign.Center)
            }
            items(list, key = { it.id }) { a -> Box(Modifier.fillMaxWidth(), Alignment.Center) { Icon(a, 56.dp, true, inDrawer = true) } }
        }
    }
}

/** ضبط الزجاج: كل حركة تنعكس على الشاشة قدامك */
@Composable
fun Tune() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val t = File(ctx.filesDir, "wall.tmp")
                    ctx.contentResolver.openInputStream(u)!!.use { i -> t.outputStream().use { i.copyTo(it) } }
                    t.renameTo(File(ctx.filesDir, "wall.jpg"))
                }.getOrDefault(false)
            }
            if (ok) { Prefs.wall = System.currentTimeMillis().toString(); Prefs.save() }
        }
    }
    DisposableEffect(Unit) { onDispose { Prefs.save() } }
    Column(
        Modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth().glass(38.dp, extra = .0f).pointerInput(Unit) { detectTapGestures { } }
            .pointerInput(Unit) { var s = 0f; detectVerticalDragGestures(onDragStart = { s = 0f }) { _, d -> s += d; if (s > 60.dp.toPx()) Nav.goHome() } }
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
        Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            T(stringResource(R.string.tune), 19.sp, w = 600)
            GlassButton(stringResource(R.string.done), solid = true) { Nav.goHome() }
        }
        Knob(stringResource(R.string.blur), Prefs.blur) { Prefs.blur = it }
        Knob(stringResource(R.string.clear), Prefs.clear) { Prefs.clear = it }
        Knob(stringResource(R.string.shine), Prefs.shine) { Prefs.shine = it }
        T(stringResource(R.string.bar_shape), 13.sp)
        Segments(listOf("float" to stringResource(R.string.bar_float), "full" to stringResource(R.string.bar_full), "split" to stringResource(R.string.bar_split)), Prefs.bar, Modifier.fillMaxWidth()) { Prefs.bar = it }
        T(stringResource(R.string.icons), 13.sp)
        Segments(listOf("own" to stringResource(R.string.icons_own), "color" to stringResource(R.string.icons_color), "glass" to stringResource(R.string.icons_glass)), Prefs.iconStyle, Modifier.fillMaxWidth()) { Prefs.iconStyle = it; Prefs.save(); Apps.restyle() }
        T(stringResource(R.string.wallpaper), 13.sp)
        Segments(listOf(false to stringResource(R.string.wall_default), true to stringResource(R.string.wall_mine)), Prefs.wall.isNotEmpty(), Modifier.fillMaxWidth()) {
            if (it) pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) else Prefs.wall = ""
        }
        val hiddenCount = Prefs.hidden.count { it in Apps.byId }
        Row(Modifier.fillMaxWidth().press(stringResource(R.string.hidden_apps)) { Prefs.save(); Nav.screen = "hidden" }.height(44.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            T(stringResource(R.string.hidden_apps), 13.sp)
            T(if (hiddenCount > 0) stringResource(R.string.hidden_count, hiddenCount) else stringResource(R.string.no_hidden_short), 13.sp, w = 600, c = Amber)
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            T(stringResource(R.string.credit, BuildConfig.VERSION_NAME), 11.5.sp, c = Color(0xFFCFDDE1))
            Box(Modifier.press { Updater.check(ctx, false) }.height(40.dp), Alignment.Center) {
                T(
                    when (Updater.state) {
                        "checking" -> stringResource(R.string.update_checking); "none" -> stringResource(R.string.update_none)
                        "fail" -> stringResource(R.string.update_fail); "loading" -> stringResource(R.string.update_loading, Updater.percent)
                        "ready" -> stringResource(R.string.update_new); else -> stringResource(R.string.update)
                    }, 12.sp, w = 600, c = Amber
                )
            }
        }
    }
}

@Composable
private fun Knob(n: String, v: Float, on: (Float) -> Unit) = Column {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { T(n, 13.sp); T("${v.toInt()}%", 13.sp, c = Amber) }
    Slider(v, n, Modifier.fillMaxWidth(), on)
}

/** التطبيقات المخفية: نرجّعها من هنا */
@Composable
fun HiddenApps(spot: BarSpot) {
    val apps = Prefs.hidden.mapNotNull { Apps.byId[it] }.sortedWith { a, b -> java.text.Collator.getInstance().compare(a.label, b.label) }
    Column(
        Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }
            .padding(top = spot.bottom + 14.dp).navigationBarsPadding().padding(horizontal = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            T(stringResource(R.string.hidden_apps), 20.sp, w = 600)
            GlassButton(stringResource(R.string.done), solid = true) { Nav.screen = "tune" }
        }
        T(stringResource(R.string.hidden_hint), 12.5.sp, Modifier.padding(bottom = 12.dp), c = Mist, lines = 2)
        if (apps.isEmpty()) {
            Box(Modifier.fillMaxWidth().glass(30.dp).padding(vertical = 28.dp, horizontal = 18.dp), Alignment.Center) {
                T(stringResource(R.string.no_hidden), 15.sp, align = TextAlign.Center, lines = 2)
            }
        } else LazyColumnHidden(apps)
    }
}

@Composable
private fun LazyColumnHidden(apps: List<App>) {
    androidx.compose.foundation.lazy.LazyColumn(
        Modifier.fillMaxWidth().glass(30.dp), contentPadding = PaddingValues(vertical = 6.dp)
    ) {
        items(apps.size, key = { apps[it].id }) { i ->
            val a = apps[i]
            Row(Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                val art = Apps.icons[a.id]
                Box(Modifier.size(46.dp).then(if (art == null || art.glass) Modifier.glass(15.dp) else Modifier)) {
                    art?.let { androidx.compose.foundation.Image(it.img, null, Modifier.fillMaxSize(), filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium) }
                }
                T(a.label, 15.sp, Modifier.weight(1f), w = 500)
                GlassButton(stringResource(R.string.unhide), Modifier.semantics { contentDescription = "unhide:" + a.label }) { Prefs.unhide(a.id) }
            }
        }
    }
}
