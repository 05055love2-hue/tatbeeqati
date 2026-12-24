package sa.abunawaf.shita.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sa.abunawaf.shita.MainViewModel
import sa.abunawaf.shita.R
import sa.abunawaf.shita.UiState
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Forecast
import sa.abunawaf.shita.data.Locator
import sa.abunawaf.shita.data.Sky
import sa.abunawaf.shita.data.Wmo
import sa.abunawaf.shita.update.UpdateState
import sa.abunawaf.shita.update.Updater

/** يطلب إذن الموقع وقت الضغط بس، ثم يحدد المكان */
@Composable
fun rememberLocate(vm: MainViewModel, done: () -> Unit = {}): () -> Unit {
    val c = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) vm.locate(done = done) else vm.locationDenied() }
    return { if (Locator.allowed(c)) vm.locate(done = done) else ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
}

@Composable
fun WelcomeScreen(vm: MainViewModel, s: UiState, onSearch: () -> Unit) {
    val locate = rememberLocate(vm)
    Box(Modifier.fillMaxSize()) {
        WeatherFx(Sky.SNOW, true, false, s.settings.effects)
        Ridge(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(210.dp), true)
        Column(Modifier.align(Alignment.Center).widthIn(max = 460.dp).fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.statusBars).navigationBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Ic(R.drawable.ic_cold, null, 56.dp)
            Text("الشتاء", fontSize = 52.sp, fontWeight = FontWeight.SemiBold, lineHeight = 76.sp)
            Dim("طقس مدينتك بالساعة واليوم، مع خريطة المطر والسحب والرياح", size = 16, align = TextAlign.Center)
            Spacer(Modifier.height(36.dp))
            MainBtn(if (s.locating) "أحدد موقعك…" else "استخدم موقعي", R.drawable.ic_locate, Modifier.fillMaxWidth(), busy = s.locating, onClick = locate)
            Spacer(Modifier.height(10.dp))
            SideBtn("أختار مدينتي", R.drawable.ic_search, Modifier.fillMaxWidth(), enabled = !s.locating, onClick = onSearch)
            Spacer(Modifier.height(16.dp))
            Dim(s.locError ?: "نحتاج موقعك التقريبي بس، وما نحفظه إلا في جوالك", size = 13, align = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: MainViewModel, s: UiState, fmt: Fmt, now: Long, nav: Nav) {
    val f = s.forecast
    val place = s.place ?: return
    val locate = rememberLocate(vm)
    val list = rememberLazyListState()
    // مدينة جديدة: نبدأ من أعلى الصفحة
    var shown by rememberSaveable { mutableStateOf(place.id) }
    LaunchedEffect(place.id) { if (shown != place.id) { shown = place.id; list.scrollToItem(0) } }
    if (f != null) WeatherFx(Wmo.sky(f.current.code), f.current.isDay, f.current.code in setOf(55, 65, 67, 75, 82, 86, 96, 99), s.settings.effects)
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = MAX_W).fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "تغيير المدينة", role = Role.Button, onClick = once { nav.go(Go.SEARCH) }).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic(if (place.isCurrent) R.drawable.ic_locate else R.drawable.ic_pin, null, 20.dp, LocalPal.current.ice)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f, false)) { Strong(place.name, size = 18); if (place.region.isNotEmpty()) Dim(place.region, size = 12, lines = 1) }
                Ic(R.drawable.ic_down, null, 20.dp)
            }
            val fav = vm.isFavorite(place)
            IconBtn(if (fav) R.drawable.ic_star_fill else R.drawable.ic_star, if (fav) "إزالة من المفضلة" else "إضافة للمفضلة", tint = if (fav) LocalPal.current.warm else LocalPal.current.ink) { vm.toggleFavorite(place) }
            if (s.locating) Box(Modifier.width(48.dp), Alignment.Center) { CircularProgressIndicator(Modifier.width(22.dp).height(22.dp), LocalPal.current.ice, 2.dp) }
            else IconBtn(R.drawable.ic_locate, "موقعي", onClick = locate)
            IconBtn(R.drawable.ic_bell, "التنبيهات") { nav.go(Go.ALERTS) }
        }
        PullToRefreshBox(s.loading, vm::refresh, Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(Modifier.widthIn(max = MAX_W).fillMaxSize(), list, contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { UpdateBanner() }
                if (f == null) {
                    item { if (s.error != null) Note(R.drawable.ic_offline, s.error, "ما عندنا بيانات محفوظة لهذي المدينة. اتصل بالإنترنت وجرّب مرة ثانية", "حاول مرة ثانية", s.loading, vm::refresh) else Loading("نجيب طقس ${place.name}…") }
                } else {
                    if (s.error != null) item { StaleBanner(s, f, now, vm::refresh) }
                    item { Hero(f, fmt, now) { nav.go(Go.DETAILS) } }
                    item { Glass { HourRibbon(f.hoursFrom(now, 24), fmt, now) } }
                    item { SideBtn("تفاصيل الساعات", R.drawable.ic_clock, Modifier.fillMaxWidth()) { nav.go(Go.HOURLY) } }
                    item {
                        val h = f.hoursFrom(now, 1).firstOrNull()
                        CellSheet(listOf(
                            Cell(R.drawable.ic_wind, "الرياح", fmt.wind(f.current.wind), "${Fmt.dir(f.current.windDir)}، ${Fmt.beaufort(f.current.wind)}") { nav.go(Go.WIND) },
                            Cell(R.drawable.ic_humidity, "الرطوبة", fmt.pct(f.current.humidity), Fmt.humidity(f.current.humidity)) { nav.go(Go.WIND) },
                            Cell(R.drawable.ic_umbrella, "احتمال المطر", fmt.pct(h?.pop ?: Double.NaN), "الكمية هالساعة: ${fmt.mm(h?.precip ?: Double.NaN)}") { nav.go(Go.HOURLY) },
                            Cell(R.drawable.ic_uv, "الأشعة فوق البنفسجية", fmt.num(h?.uv ?: Double.NaN), Fmt.uv(h?.uv ?: Double.NaN)) { nav.go(Go.DETAILS) },
                        ))
                    }
                    item { SectionTitle("الأيام القادمة", "كل الأيام") { nav.tab(Go.DAILY) } }
                    item { DaysSheet(f.daysFrom(now).take(5), f, fmt, now) }
                    item { SectionTitle("الخرائط") }
                    item { Glass { LinkRow(R.drawable.ic_rain, "الأمطار والسحب", "شوف وين المطر خلال 24 ساعة") { nav.go(Go.RADAR) }; Line(); LinkRow(R.drawable.ic_map, "خريطة الطقس", "الحرارة والأمطار والسحب والرياح") { nav.tab(Go.MAP) } } }
                    item { Dim("آخر تحديث ${Fmt.ago(f.ageMinutes(now * 1000))}، البيانات من Open-Meteo", Modifier.fillMaxWidth(), 12, TextAlign.Center) }
                }
            }
        }
    }
}

@Composable
private fun Hero(f: Forecast, fmt: Fmt, now: Long, onClick: () -> Unit) {
    val c = f.current
    val d = f.daysFrom(now).firstOrNull()
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClickLabel = "تفاصيل الطقس", role = Role.Button, onClick = once(onClick = onClick))) {
        Ridge(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(120.dp), Wmo.sky(c.code) == Sky.SNOW)
        Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 98.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(fmt.temp(c.temp), Modifier.weight(1f), fontSize = 104.sp, lineHeight = 124.sp, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Visible, softWrap = false)
                WxIcon(c.code, c.isDay, 84.dp)
            }
            Text(Wmo.text(c.code, c.isDay), fontSize = 24.sp, lineHeight = 34.sp, fontWeight = FontWeight.Medium)
            Dim("المحسوسة ${fmt.temp(c.feels)}" + if (d != null) "، العظمى ${fmt.temp(d.max)} والصغرى ${fmt.temp(d.min)}" else "", size = 15)
        }
    }
}

@Composable
fun StaleBanner(s: UiState, f: Forecast, now: Long, retry: () -> Unit) = Glass(radius = 16.dp) {
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Ic(R.drawable.ic_offline, null, 22.dp, LocalPal.current.warm); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { Strong(s.error ?: "", size = 14, lines = 2); Dim("تشوف بيانات محفوظة ${Fmt.ago(f.ageMinutes(now * 1000))}", size = 12) }
        IconBtn(R.drawable.ic_refresh, "تحديث", enabled = !s.loading, onClick = retry)
    }
}

@Composable
fun UpdateBanner() {
    if (!Updater.ENABLED) return
    val u by Updater.state.collectAsStateWithLifecycle()
    val c = LocalContext.current
    var hide by remember { mutableStateOf(false) }
    val x = u
    if (hide || !(x is UpdateState.Available || x is UpdateState.Downloading || x is UpdateState.Installing)) return
    Glass(radius = 16.dp) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Ic(R.drawable.ic_update, null, 22.dp, LocalPal.current.ice); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Strong(when (x) { is UpdateState.Available -> "نزل تحديث ${x.version}"; is UpdateState.Downloading -> "ينزل التحديث ${x.percent}%"; else -> "يتركّب التحديث…" }, size = 14)
                if (x is UpdateState.Available && x.notes.isNotEmpty()) Dim(x.notes, size = 12, lines = 3)
            }
            if (x is UpdateState.Available) { MainBtn("حدّث") { Updater.install(c) }; IconBtn(R.drawable.ic_close, "إخفاء") { hide = true } }
        }
    }
}
