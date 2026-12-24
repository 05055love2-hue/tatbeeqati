package sa.abunawaf.shita.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sa.abunawaf.shita.MainViewModel
import sa.abunawaf.shita.R
import sa.abunawaf.shita.UiState
import sa.abunawaf.shita.data.Day
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Forecast
import sa.abunawaf.shita.data.Hour
import sa.abunawaf.shita.data.Wmo

/** يعرض المحتوى إذا فيه بيانات، وإلا التحميل أو الخطأ مع زر المحاولة */
private fun LazyListScope.guard(s: UiState, now: Long, vm: MainViewModel, content: LazyListScope.(Forecast) -> Unit) {
    val f = s.forecast
    when {
        f != null -> { if (s.error != null) item { StaleBanner(s, f, now, vm::refresh) }; content(f) }
        s.error != null -> item { Note(R.drawable.ic_offline, s.error, "ما عندنا بيانات محفوظة لهذي المدينة. اتصل بالإنترنت وجرّب مرة ثانية", "حاول مرة ثانية", s.loading, vm::refresh) }
        else -> item { Loading("نجيب طقس ${s.place?.name.orEmpty()}…") }
    }
}

@Composable
private fun RefreshBtn(s: UiState, vm: MainViewModel) = IconBtn(R.drawable.ic_refresh, "تحديث", enabled = !s.loading, onClick = vm::refresh)

@Composable
fun DetailsScreen(vm: MainViewModel, s: UiState, fmt: Fmt, now: Long, nav: Nav) =
    Page("تفاصيل الطقس", nav::back, s.place?.name, { RefreshBtn(s, vm) }) {
        guard(s, now, vm) { f ->
            val c = f.current; val h = f.hoursFrom(now, 1).firstOrNull(); val d = f.daysFrom(now).firstOrNull()
            item {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    WxIcon(c.code, c.isDay, 60.dp); Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) { Strong("${fmt.temp(c.temp)}  ${Wmo.text(c.code, c.isDay)}", size = 24, lines = 2); Dim("المحسوسة ${fmt.temp(c.feels)}", size = 15) }
                }
            }
            item {
                CellSheet(listOf(
                    Cell(R.drawable.ic_thermo, "الحرارة المحسوسة", fmt.temp(c.feels), feels(c.temp, c.feels)),
                    Cell(R.drawable.ic_dew, "نقطة الندى", fmt.temp(h?.dew ?: Double.NaN), "الحرارة اللي يبدأ عندها الندى"),
                    Cell(R.drawable.ic_humidity, "الرطوبة", fmt.pct(c.humidity), Fmt.humidity(c.humidity)) { nav.go(Go.WIND) },
                    Cell(R.drawable.ic_wind, "الرياح", fmt.wind(c.wind), "الهبات ${fmt.wind(c.gust)}") { nav.go(Go.WIND) },
                    Cell(R.drawable.ic_umbrella, "احتمال المطر", fmt.pct(h?.pop ?: Double.NaN), "لهذي الساعة"),
                    Cell(R.drawable.ic_rain, "كمية الأمطار", fmt.mm(d?.precip ?: Double.NaN), "مجموع اليوم المتوقع"),
                    Cell(R.drawable.ic_cloud, "الغيوم", fmt.pct(c.cloud), "نسبة تغطية السماء"),
                    Cell(R.drawable.ic_eye, "الرؤية", fmt.km(h?.visibility ?: Double.NaN), h?.visibility?.let { if (it.isNaN()) null else if (it < 1000) "ضعيفة، انتبه في الطريق" else if (it < 5000) "متوسطة" else "جيدة" }),
                    Cell(R.drawable.ic_pressure, "الضغط الجوي", fmt.hpa(c.pressure), "عند مستوى سطح البحر"),
                    Cell(R.drawable.ic_cold, "الثلوج", fmt.cm(d?.snow ?: Double.NaN), "مجموع اليوم المتوقع"),
                ))
            }
            item {
                Glass { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row { Strong("الأشعة فوق البنفسجية", Modifier.weight(1f)); Strong("${fmt.num(h?.uv ?: Double.NaN)}  ${Fmt.uv(h?.uv ?: Double.NaN)}") }
                    UvBar(h?.uv ?: Double.NaN)
                    Dim("أعلى قيمة اليوم ${fmt.num(d?.uv ?: Double.NaN)}، ${Fmt.uv(d?.uv ?: Double.NaN)}")
                } }
            }
            if (d != null && d.sunrise > 0) item {
                Glass { Column(Modifier.padding(16.dp)) {
                    Strong("الشمس"); SunArc(d.sunrise, d.sunset, now)
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Column(Modifier.weight(1f)) { Dim("الشروق"); Strong(fmt.clock(d.sunrise)) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { Dim("طول النهار"); val m = (d.sunset - d.sunrise) / 60; Strong("${m / 60} س و${m % 60} د") }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) { Dim("الغروب"); Strong(fmt.clock(d.sunset)) }
                    }
                } }
            }
        }
    }

private fun feels(t: Double, f: Double): String? = when {
    t.isNaN() || f.isNaN() -> null
    f <= t - 3 -> "أبرد من الحرارة الفعلية"
    f >= t + 3 -> "أحر من الحرارة الفعلية"
    else -> "قريبة من الحرارة الفعلية"
}

@Composable
fun HourlyScreen(vm: MainViewModel, s: UiState, fmt: Fmt, now: Long, nav: Nav) {
    var m by rememberSaveable { mutableStateOf(Metric.TEMP) }
    Page("توقعات الساعات", nav::back, s.place?.name, { RefreshBtn(s, vm) }) {
        guard(s, now, vm) { f ->
            val hours = f.hoursFrom(now, 48)
            item { Pick(Metric.entries.map { it to it.label }, m) { m = it } }
            item { Glass { HourRibbon(hours, fmt, now, m) } }
            hours.groupBy { fmt.dayKey(it.time) }.forEach { (k, l) ->
                item(key = "t$k") { SectionTitle("${fmt.day(l[0].time, now)}، ${fmt.date(l[0].time)}") }
                item(key = "l$k") { Glass { l.forEachIndexed { i, h -> if (i > 0) Line(); HourRow(h, fmt, now) } } }
            }
        }
    }
}

@Composable
private fun HourRow(h: Hour, fmt: Fmt, now: Long) = Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(if (h.time <= now) "الحين" else fmt.hour(h.time), Modifier.width(50.dp), fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    WxIcon(h.code, h.isDay, 30.dp); Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f)) {
        Strong(Wmo.text(h.code, h.isDay), size = 14)
        Dim(if (h.precip > 0) "مطر ${fmt.pct(h.pop)}، ${fmt.mm(h.precip)}" else "مطر ${fmt.pct(h.pop)}، رطوبة ${fmt.pct(h.humidity)}", size = 12, lines = 1)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) { WindArrow(h.windDir, 14.dp); Dim(fmt.wind(h.wind), size = 11, lines = 1) }
    Text(fmt.temp(h.temp), Modifier.widthIn(min = 54.dp), fontSize = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, maxLines = 1)
}

@Composable
fun DailyScreen(vm: MainViewModel, s: UiState, fmt: Fmt, now: Long, nav: Nav) =
    Page("الأيام القادمة", null, s.place?.name, { IconBtn(R.drawable.ic_clock, "توقعات الساعات") { nav.go(Go.HOURLY) }; RefreshBtn(s, vm) }) {
        guard(s, now, vm) { f ->
            item { Dim("اضغط على أي يوم تشوف تفاصيله", Modifier.padding(horizontal = 6.dp)) }
            item { DaysSheet(f.daysFrom(now), f, fmt, now) }
            item { Dim("التوقعات بعد اليوم السابع أقل دقة", Modifier.padding(horizontal = 6.dp), 12) }
        }
    }

@Composable
fun DaysSheet(days: List<Day>, f: Forecast, fmt: Fmt, now: Long) {
    if (days.isEmpty()) { Note(R.drawable.ic_offline, "البيانات المحفوظة قديمة", "اتصل بالإنترنت عشان نجيب توقعات الأيام الجديدة"); return }
    val lo = days.minOf { it.min }; val hi = days.maxOf { it.max }
    var open by rememberSaveable { mutableStateOf(-1) }
    Glass {
        days.forEachIndexed { i, d ->
            if (i > 0) Line()
            val k = fmt.dayKey(d.time)
            Column(Modifier.clickable(onClickLabel = if (open == k) "إخفاء التفاصيل" else "تفاصيل اليوم", role = Role.Button) { open = if (open == k) -1 else k }) {
                Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(72.dp)) { Strong(fmt.day(d.time, now), size = 15); Dim(fmt.date(d.time), size = 11, lines = 1) }
                    Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        WxIcon(d.code, true, 30.dp)
                        if (d.pop >= 10) Text(fmt.pct(d.pop), color = LocalPal.current.ice, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                    Text(fmt.temp(d.min), Modifier.width(44.dp), color = LocalPal.current.dim, fontSize = 15.sp, textAlign = TextAlign.Center, maxLines = 1)
                    RangeBar(d.min, d.max, lo, hi, Modifier.weight(1f))
                    Text(fmt.temp(d.max), Modifier.width(44.dp), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1)
                }
                AnimatedVisibility(open == k) {
                    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Strong(Wmo.text(d.code), size = 15)
                        Pair2("المحسوسة", "${fmt.temp(d.feelsMin)} إلى ${fmt.temp(d.feelsMax)}")
                        Pair2("كمية الأمطار", fmt.mm(d.precip))
                        if (d.snow > 0) Pair2("الثلوج", fmt.cm(d.snow))
                        Pair2("أقوى رياح", "${fmt.wind(d.wind)}، ${Fmt.dir(d.windDir)}")
                        Pair2("أقوى هبات", fmt.wind(d.gust))
                        Pair2("الأشعة فوق البنفسجية", "${fmt.num(d.uv)}، ${Fmt.uv(d.uv)}")
                        Pair2("الشروق والغروب", "${fmt.clock(d.sunrise)} و ${fmt.clock(d.sunset)}")
                    }
                }
            }
        }
    }
}

@Composable private fun Pair2(a: String, b: String) = Row(Modifier.fillMaxWidth()) { Dim(a, Modifier.weight(1f), 14); Text(b, fontSize = 14.sp, textAlign = TextAlign.End) }

@Composable
fun WindScreen(vm: MainViewModel, s: UiState, fmt: Fmt, now: Long, nav: Nav) =
    Page("الرياح والرطوبة", nav::back, s.place?.name, { RefreshBtn(s, vm) }) {
        guard(s, now, vm) { f ->
            val c = f.current; val hours = f.hoursFrom(now, 24); val h = hours.firstOrNull(); val d = f.daysFrom(now).firstOrNull()
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Compass(c.windDir, { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(fmt.windNum(c.wind), fontSize = 46.sp, lineHeight = 54.sp, fontWeight = FontWeight.Light); Dim(fmt.s.wind.short, size = 13) } }, Modifier.widthIn(max = 270.dp).fillMaxWidth())
                    Gap(8); Strong("رياح ${Fmt.dir(c.windDir)}، ${Fmt.beaufort(c.wind)}", size = 18); Dim("السهم يشير لوين رايحة الرياح")
                }
            }
            item { CellSheet(listOf(Cell(R.drawable.ic_wind, "الهبات الحين", fmt.wind(c.gust)), Cell(R.drawable.ic_warn, "أقوى هبات اليوم", fmt.wind(d?.gust ?: Double.NaN)))) }
            item { SectionTitle("الرياح خلال 24 ساعة") }
            item { Glass { HourRibbon(hours, fmt, now, Metric.WIND) } }
            item { SectionTitle("الرطوبة خلال 24 ساعة") }
            item { CellSheet(listOf(Cell(R.drawable.ic_humidity, "الرطوبة الحين", fmt.pct(c.humidity), Fmt.humidity(c.humidity)), Cell(R.drawable.ic_dew, "نقطة الندى", fmt.temp(h?.dew ?: Double.NaN), dew(h?.dew ?: Double.NaN)))) }
            item { Glass { HourRibbon(hours, fmt, now, Metric.HUM) } }
        }
    }

private fun dew(v: Double): String? = when { v.isNaN() -> null; v < 10 -> "هواء جاف"; v < 16 -> "مريح"; v < 21 -> "فيه كتمة خفيفة"; else -> "كتمة واضحة" }
