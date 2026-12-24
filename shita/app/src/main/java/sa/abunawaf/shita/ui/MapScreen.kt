package sa.abunawaf.shita.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngQuad
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.ImageSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import sa.abunawaf.shita.App
import sa.abunawaf.shita.data.CityDb
import sa.abunawaf.shita.MainViewModel
import sa.abunawaf.shita.R
import sa.abunawaf.shita.UiState
import sa.abunawaf.shita.data.Box as GeoBox
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Grid
import sa.abunawaf.shita.data.Layer
import sa.abunawaf.shita.data.Net
import sa.abunawaf.shita.data.Ramp
import kotlin.math.roundToInt

private const val WX = "wx"
private const val PIN = "pin"

/** خريطتنا بألوان التطبيق وأسماء عربية، فوق بيانات OpenFreeMap. نتأكد أول إن الخدمة ترد. */
private suspend fun styleJson(c: android.content.Context, dark: Boolean): String {
    val t = JSONObject(Net.get("https://tiles.openfreemap.org/planet", 400_000))
    val src = JSONObject().put("type", "vector").put("tiles", t.getJSONArray("tiles")).put("minzoom", 0).put("maxzoom", t.optInt("maxzoom", 14))
    val colors = if (dark) mapOf("BG" to "#163054", "WATER" to "#081629", "ROAD" to "#A9C4E2", "LINE" to "#D5E4F4", "TEXT" to "#FFFFFF", "HALO" to "#081629")
    else mapOf("BG" to "#EDF1F5", "WATER" to "#B9D0E4", "ROAD" to "#6F87A3", "LINE" to "#2F4A6B", "TEXT" to "#0A1B38", "HALO" to "#FFFFFF")
    var s = withContext(Dispatchers.IO) { c.assets.open("map.json").bufferedReader().use { it.readText() } }
    colors.forEach { (k, v) -> s = s.replace("@$k", v) }
    return s.replace("\"@SRC\"", src.toString())
}

/** آخر الشبكات اللي حمّلناها، عشان ما نعيد التحميل مع كل حركة */
private object GridCache {
    private val l = ArrayDeque<Grid>()
    fun find(v: GeoBox, now: Long): Grid? = l.lastOrNull { it.box.contains(v) && now - it.fetchedAt < 30 * 60_000 && (it.box.w < 4 || v.w > it.box.w / 4.5) }
    fun add(g: Grid) { l.addLast(g); while (l.size > 6) l.removeFirst() }
    fun clear() = l.clear()
}

@Composable
fun MapScreen(title: String, layers: List<Layer>, back: (() -> Unit)?, vm: MainViewModel, s: UiState, fmt: Fmt, nav: Nav, onRadar: (() -> Unit)?) {
    val c = LocalContext.current
    val p = LocalPal.current
    val place = s.place ?: return
    var layer by rememberSaveable { mutableStateOf(layers[0]) }
    var hour by rememberSaveable { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var failed by remember { mutableStateOf(false) }
    var tries by remember { mutableIntStateOf(0) }
    var view by remember { mutableStateOf<GeoBox?>(null) }
    var grid by remember { mutableStateOf<Grid?>(null) }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var tap by remember { mutableStateOf<LatLng?>(null) }
    val locate = rememberLocate(vm)
    val online by vm.online.collectAsStateWithLifecycle()
    // رجع النت: نكمل اللي ما تحمّل بدون ما يضغط المستخدم
    LaunchedEffect(online) { if (online > 0) { if (failed) tries++; if (err != null) reload++ } }

    val mv = remember {
        MapLibre.getInstance(c)
        MapView(c, MapLibreMapOptions.createFromAttributes(c).textureMode(true).compassEnabled(false).rotateGesturesEnabled(false).tiltGesturesEnabled(false)
            .minZoomPreference(2.5).maxZoomPreference(13.0)
            .camera(CameraPosition.Builder().target(LatLng(place.lat, place.lon)).zoom(5.2).build())).apply { onCreate(null) }
    }
    MapLife(mv)

    fun visible(m: MapLibreMap): GeoBox {
        val b = m.projection.visibleRegion.latLngBounds
        return GeoBox(b.latitudeSouth, b.longitudeWest, b.latitudeNorth, b.longitudeEast)
    }

    DisposableEffect(mv) {
        val bad = MapView.OnDidFailLoadingMapListener { if (style == null) failed = true }
        mv.addOnDidFailLoadingMapListener(bad)
        mv.contentDescription = "خريطة تفاعلية"
        mv.getMapAsync { m ->
            map = m
            mv.contentDescription = "خريطة تفاعلية"
            m.uiSettings.isAttributionEnabled = false; m.uiSettings.isLogoEnabled = false
            m.addOnCameraIdleListener { view = visible(m) }
            m.addOnMapClickListener { tap = it; true }
        }
        onDispose { mv.removeOnDidFailLoadingMapListener(bad) }
    }

    // تحميل الخريطة، ومعالجة الفشل أو البطء
    LaunchedEffect(map, p.dark, tries) {
        val m = map ?: return@LaunchedEffect
        failed = false; style = null
        val json = try { styleJson(c, p.dark) } catch (e: CancellationException) { throw e } catch (e: Exception) { failed = true; return@LaunchedEffect }
        m.setStyle(Style.Builder().fromJson(json)) { st -> style = st; failed = false; view = visible(m) }
        delay(25_000)
        if (style == null) failed = true
    }

    // نتبع المكان المختار
    LaunchedEffect(map, place.id) {
        val m = map ?: return@LaunchedEffect
        val cur = m.cameraPosition.target
        if (cur != null && cur.distanceTo(LatLng(place.lat, place.lon)) > 3000) m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(place.lat, place.lon), maxOf(m.cameraPosition.zoom, 5.2)), 700)
        tap = null
    }
    // أسماء المدن من قائمتنا العربية وبخط التطبيق
    val face = remember { ResourcesCompat.getFont(c, R.font.plex_semibold) }
    val cities = (c.applicationContext as App).cities
    LaunchedEffect(style, view) {
        val st = style ?: return@LaunchedEffect; val v = view ?: return@LaunchedEffect
        delay(150)
        val l = cities.labels(v)
        val den = c.resources.displayMetrics.density
        val img = withContext(Dispatchers.Default) { l.map { it.ar }.distinct().associateWith { label(it, face, den, p.dark) } }
        if (st === style) runCatching { names(st, l, img) }
    }
    LaunchedEffect(style, place.id) { style?.let { pin(it, place.lat, place.lon, p.dark) } }

    // بيانات الطبقة للمنطقة الظاهرة
    LaunchedEffect(view, reload) {
        val v = view ?: return@LaunchedEffect
        delay(600) // ننتظر لين توقف عن التحريك
        val now = System.currentTimeMillis()
        GridCache.find(v, now)?.let { grid = it; err = null; loading = false; return@LaunchedEffect }
        loading = true; err = null
        try {
            val g = Grid.load(around(v))
            GridCache.add(g); grid = g
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            err = e.message ?: "ما قدرنا نجيب الطبقة"
        } finally { loading = false }
    }

    val g = grid
    val hours = g?.times?.size ?: 0
    // أول ساعة في البيانات ممكن تصير قديمة إذا بقيت الخريطة مفتوحة
    val h = hour.coerceIn(0, maxOf(0, hours - 1))
    LaunchedEffect(style, g, layer, h) {
        val st = style ?: return@LaunchedEffect
        if (g == null) return@LaunchedEffect
        val bmp = withContext(Dispatchers.Default) { paint(g, layer, h, p.dark) }
        if (st.isFullyLoaded || st === style) runCatching { overlay(st, g.box, bmp) }
    }
    LaunchedEffect(playing, hours) { while (playing && hours > 1) { delay(750); hour = (h0(hour, hours) + 1) % hours } }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars), horizontalAlignment = Alignment.CenterHorizontally) {
        TopRow(title, back, place.name) {
            if (onRadar != null) IconBtn(R.drawable.ic_rain, "خريطة الأمطار والسحب", onClick = onRadar)
            IconBtn(R.drawable.ic_refresh, "تحديث الخريطة", enabled = !loading) { GridCache.clear(); if (style == null) tries++; reload++ }
        }
        Pick(layers.map { it to it.label }, layer, Modifier.widthIn(max = MAX_W).padding(horizontal = 12.dp)) { layer = it }
        Gap(8)
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))) {
            AndroidView({ mv }, Modifier.fillMaxSize().semantics { contentDescription = "خريطة تفاعلية" })
            Legend(layer, fmt, Modifier.align(Alignment.TopStart).padding(10.dp))
            Column(Modifier.align(Alignment.CenterEnd).padding(10.dp).clip(RoundedCornerShape(16.dp)).background(p.sheet.copy(alpha = .92f))) {
                ZoomBtn(R.drawable.ic_add, "تكبير") { map?.animateCamera(CameraUpdateFactory.zoomIn(), 250) }
                ZoomBtn(R.drawable.ic_remove, "تصغير") { map?.animateCamera(CameraUpdateFactory.zoomOut(), 250) }
                IconBtn(R.drawable.ic_locate, "موقعي على الخريطة", enabled = !s.locating) {
                    if (place.isCurrent) map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(place.lat, place.lon), 8.0), 600) else locate()
                }
            }
            if (loading || (style == null && !failed)) Row(Modifier.align(Alignment.TopEnd).padding(10.dp).clip(RoundedCornerShape(14.dp)).background(p.sheet.copy(alpha = .92f)).padding(10.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), p.ice, 2.dp); Spacer(Modifier.width(8.dp)); Dim(if (style == null) "نحمّل الخريطة" else "نحمّل الطبقة", size = 12)
            }
            if (failed) Box(Modifier.fillMaxSize().background(p.sheet.copy(alpha = .95f)), Alignment.Center) {
                Note(R.drawable.ic_offline, "ما تحمّلت الخريطة", "تأكد من الإنترنت وجرّب مرة ثانية", "حاول مرة ثانية") { tries++; reload++ }
            }
            Column(Modifier.align(Alignment.BottomCenter).widthIn(max = MAX_W).fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tap?.let { t -> g?.uv(t.latitude, t.longitude)?.let { (u, w) -> TapCard(g, h, u, w, fmt, { tap = null }) { vm.choosePoint(t.latitude, t.longitude) { nav.home() } } } }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.sheet.copy(alpha = .93f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    if (err != null) Row(verticalAlignment = Alignment.CenterVertically) { Dim("الطبقة ما تحمّلت: $err", Modifier.weight(1f)); IconBtn(R.drawable.ic_refresh, "إعادة تحميل الطبقة") { reload++ } }
                    else if (g != null && hours > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBtn(if (playing) R.drawable.ic_pause else R.drawable.ic_play, if (playing) "إيقاف" else "تشغيل") { playing = !playing }
                            Slider(h.toFloat(), { val n = it.roundToInt(); if (n != h) { playing = false; hour = n } }, Modifier.weight(1f).semantics { contentDescription = "الساعة المعروضة" }, valueRange = 0f..(hours - 1).toFloat())
                            Text(if (h == 0) "الحين" else "${fmt.day(g.times[h], g.times[0]).let { if (it == "اليوم") "" else "$it " }}${fmt.hour(g.times[h])}", Modifier.widthIn(min = 74.dp).padding(start = 8.dp), fontSize = 13.sp, maxLines = 1)
                        }
                    }
                    Dim("توقعات نموذج Open-Meteo وليست رادارًا مباشرًا. © OpenFreeMap، OpenMapTiles، OpenStreetMap", size = 10)
                }
            }
        }
    }
}

private fun h0(h: Int, n: Int) = h.coerceIn(0, n - 1)

@Composable private fun ZoomBtn(i: Int, d: String, f: () -> Unit) = androidx.compose.material3.IconButton(f) { Ic(i, d, 24.dp) }

@Composable
private fun MapLife(v: MapView) {
    val o = LocalLifecycleOwner.current
    DisposableEffect(o, v) {
        // نتابع حالة الصفحة، ونقفل الخريطة مرة وحدة بالترتيب الصحيح
        var started = false; var resumed = false
        fun up(to: Lifecycle.State) {
            if (to.isAtLeast(Lifecycle.State.STARTED) && !started) { v.onStart(); started = true }
            if (to.isAtLeast(Lifecycle.State.RESUMED) && !resumed) { v.onResume(); resumed = true }
            if (!to.isAtLeast(Lifecycle.State.RESUMED) && resumed) { v.onPause(); resumed = false }
            if (!to.isAtLeast(Lifecycle.State.STARTED) && started) { v.onStop(); started = false }
        }
        val l = LifecycleEventObserver { _, e -> up(e.targetState) }
        o.lifecycle.addObserver(l)
        onDispose { o.lifecycle.removeObserver(l); up(Lifecycle.State.CREATED); v.onDestroy() }
    }
}

@Composable
private fun TapCard(g: Grid, h: Int, u: Double, w: Double, fmt: Fmt, close: () -> Unit, open: () -> Unit) {
    val p = LocalPal.current
    val (ws, wd) = g.windAt(h, u, w)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.sheet.copy(alpha = .96f)).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Strong("المكان اللي ضغطته", Modifier.weight(1f), 15); IconBtn(R.drawable.ic_close, "إغلاق", onClick = close) }
        Dim("الحرارة ${fmt.temp(g.at(Layer.TEMP, h, u, w).toDouble())}، المطر ${fmt.mm(g.at(Layer.RAIN, h, u, w).toDouble())}، الغيوم ${fmt.pct(g.at(Layer.CLOUD, h, u, w).toDouble())}، الرياح ${fmt.wind(ws.toDouble())} ${Fmt.dir(wd.toDouble())}", size = 14)
        Gap(8); MainBtn("افتح طقس هذا المكان", modifier = Modifier.fillMaxWidth(), onClick = open)
    }
}

/** مفتاح ألوان الطبقة */
@Composable
private fun Legend(l: Layer, fmt: Fmt, m: Modifier) {
    val p = LocalPal.current
    val st = Ramp.stops(l)
    fun num(x: Float) = when (l) {
        Layer.TEMP -> fmt.temp(x.toDouble()); Layer.WIND -> fmt.windNum(x.toDouble()); else -> if (x < 1 && x > 0) "$x" else "${x.toInt()}"
    }
    val unit = when (l) { Layer.WIND -> fmt.s.wind.short; Layer.TEMP -> if (fmt.s.temp == sa.abunawaf.shita.data.TempUnit.F) "°ف" else "°م"; else -> l.unit }
    Column(m.clip(RoundedCornerShape(14.dp)).background(p.sheet.copy(alpha = .92f)).padding(10.dp, 7.dp).semantics { contentDescription = "مفتاح ألوان ${l.label}" }) {
        Dim("${l.label}، $unit", size = 11)
        st.reversed().forEach { (x, c) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(16.dp).height(13.dp).background(Color(c.toInt()).copy(alpha = if (x == st[0].first && l != Layer.TEMP && l != Layer.WIND) .12f else 1f)))
                Text(num(x), Modifier.padding(start = 7.dp), fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
    }
}

/** نحمّل أوسع شوي من الظاهر، عشان التحريك البسيط ما يطلب بيانات جديدة */
private fun around(v: GeoBox): GeoBox {
    val dw = maxOf(v.w * .22, (1.6 - v.w) / 2); val dh = maxOf(v.h * .22, (1.6 - v.h) / 2)
    return GeoBox((v.south - dh).coerceAtLeast(-84.0), v.west - dw, (v.north + dh).coerceAtMost(84.0), v.east + dw)
}

private fun pin(st: Style, lat: Double, lon: Double, dark: Boolean) = runCatching {
    val s = st.getSourceAs<GeoJsonSource>(PIN)
    if (s != null) s.setGeoJson(Point.fromLngLat(lon, lat)) else {
        st.addSource(GeoJsonSource(PIN, Point.fromLngLat(lon, lat)))
        st.addLayer(CircleLayer(PIN, PIN).withProperties(PropertyFactory.circleRadius(7f), PropertyFactory.circleColor(if (dark) "#FFCB7D" else "#B8322A"), PropertyFactory.circleStrokeWidth(3f), PropertyFactory.circleStrokeColor("#FFFFFF")))
    }
}

private const val NAMES = "names"

private fun label(t: String, face: Typeface?, den: Float, dark: Boolean): Bitmap {
    val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 13.5f * den; typeface = face; color = if (dark) 0xFFFFFFFF.toInt() else 0xFF0A1B38.toInt(); textAlign = Paint.Align.CENTER }
    val h = Paint(f).apply { style = Paint.Style.STROKE; strokeWidth = 3.2f * den; strokeJoin = Paint.Join.ROUND; color = if (dark) 0xE6081629.toInt() else 0xF2FFFFFF.toInt() }
    val w = f.measureText(t) + 10 * den
    // الاسم فوق، ونقطة المدينة في منتصف الصورة بالضبط
    val half = 24 * den
    val b = Bitmap.createBitmap(w.toInt().coerceAtLeast(1), (half * 2).toInt(), Bitmap.Config.ARGB_8888)
    b.density = (den * 160).toInt()
    val c = Canvas(b)
    val y = half - 8 * den
    c.drawText(t, w / 2, y, h); c.drawText(t, w / 2, y, f)
    c.drawCircle(w / 2, half, 3.4f * den, Paint(h).apply { style = Paint.Style.FILL }); c.drawCircle(w / 2, half, 2.1f * den, Paint(f))
    return b
}

private fun names(st: Style, l: List<CityDb.City>, img: Map<String, Bitmap>) {
    img.forEach { (k, v) -> if (st.getImage("n_$k") == null) st.addImage("n_$k", v) }
    val fc = FeatureCollection.fromFeatures(l.map { x -> Feature.fromGeometry(Point.fromLngLat(x.lon, x.lat)).apply { addStringProperty("i", "n_${x.ar}") } })
    val s = st.getSourceAs<GeoJsonSource>(NAMES)
    if (s != null) { s.setGeoJson(fc); return }
    st.addSource(GeoJsonSource(NAMES, fc))
    val y = SymbolLayer(NAMES, NAMES).withProperties(PropertyFactory.iconImage(Expression.get("i")), PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true))
    if (st.getLayer(PIN) != null) st.addLayerBelow(y, PIN) else st.addLayer(y)
}

private fun overlay(st: Style, b: GeoBox, bmp: Bitmap) {
    val q = LatLngQuad(LatLng(b.north, b.west), LatLng(b.north, b.east), LatLng(b.south, b.east), LatLng(b.south, b.west))
    val s = st.getSourceAs<ImageSource>(WX)
    if (s != null) { s.setCoordinates(q); s.setImage(bmp); return }
    st.addSource(ImageSource(WX, q, bmp))
    val l = RasterLayer(WX, WX).withProperties(PropertyFactory.rasterFadeDuration(0f))
    // تحت الطرق والحدود والأسماء
    if (st.getLayer("road") != null) st.addLayerBelow(l, "road") else st.addLayer(l)
}

private const val W = 160
private const val H = 180

private fun paint(g: Grid, l: Layer, t: Int, dark: Boolean): Bitmap {
    val px = IntArray(W * H)
    val st = Ramp.stops(l)
    for (y in 0 until H) for (x in 0 until W) px[y * W + x] = Ramp.color(st, g.at(l, t, x / (W - 1.0), y / (H - 1.0)))
    val small = Bitmap.createBitmap(px, W, H, Bitmap.Config.ARGB_8888)
    if (l != Layer.WIND) return small
    // أسهم الرياح فوق الألوان
    val k = 5
    val out = Bitmap.createBitmap(W * k, H * k, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    c.drawBitmap(small, null, RectF(0f, 0f, out.width.toFloat(), out.height.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
    val pt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) 0xE6FFFFFF.toInt() else 0xD90A1B38.toInt() }
    val nx = 15; val ny = 17
    for (j in 0 until ny) for (i in 0 until nx) {
        val u = (i + .5) / nx; val w = (j + .5) / ny
        val (s, d) = g.windAt(t, u, w)
        if (s.isNaN() || d.isNaN() || s < 1f) continue
        val r = 9f + (s / 6f).coerceAtMost(9f)
        c.save(); c.translate((u * out.width).toFloat(), (w * out.height).toFloat()); c.rotate(d + 180f)
        c.drawPath(Path().apply { moveTo(0f, -r); lineTo(r * .6f, r); lineTo(0f, r * .55f); lineTo(-r * .6f, r); close() }, pt)
        c.restore()
    }
    return out
}
