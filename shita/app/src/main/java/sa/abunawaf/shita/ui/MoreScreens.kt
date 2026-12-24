package sa.abunawaf.shita.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as Sys
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sa.abunawaf.shita.BuildConfig
import sa.abunawaf.shita.MainViewModel
import sa.abunawaf.shita.R
import sa.abunawaf.shita.UiState
import sa.abunawaf.shita.alerts.AlertEngine
import sa.abunawaf.shita.alerts.Notifier
import sa.abunawaf.shita.data.AlertCfg
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.TempUnit
import sa.abunawaf.shita.data.ThemeMode
import sa.abunawaf.shita.data.WindUnit
import sa.abunawaf.shita.update.UpdateState
import sa.abunawaf.shita.update.Updater

private fun open(c: Context, vararg l: Intent): Boolean = l.any { i -> runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
private fun appSettings(c: Context) = Intent(Sys.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))
private fun notifSettings(c: Context) = if (Build.VERSION.SDK_INT >= 26) Intent(Sys.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Sys.EXTRA_APP_PACKAGE, c.packageName) else appSettings(c)
private fun web(u: String) = Intent(Intent.ACTION_VIEW, Uri.parse(u))

@Composable
fun AlertsScreen(vm: MainViewModel, s: UiState, fmt: Fmt, now: Long, nav: Nav) {
    val c = LocalContext.current
    var allowed by remember { mutableStateOf(Notifier.allowed(c)) }
    // لو غيّر الإذن من إعدادات الجوال ورجع
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = Notifier.allowed(c); vm.syncAlerts() }
    var pending by remember { mutableStateOf<AlertCfg?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        allowed = Notifier.allowed(c)
        val x = pending; pending = null
        if (ok) { if (x != null) vm.set(x) } else {
            vm.message.value = "بدون إذن الإشعارات ما نقدر ننبهك"
            // رفضه مرتين: أندرويد ما يعيد السؤال، فنفتح له الإعدادات
            val a = c as? Activity
            if (Build.VERSION.SDK_INT >= 33 && a != null && !ActivityCompat.shouldShowRequestPermissionRationale(a, Manifest.permission.POST_NOTIFICATIONS) && x == null) open(c, notifSettings(c), appSettings(c))
        }
    }
    fun allow(then: AlertCfg?) { pending = then; if (Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else open(c, notifSettings(c), appSettings(c)) }
    fun set(x: AlertCfg, on: Boolean) { if (on && !allowed) allow(x) else vm.set(x) }
    val a = s.alerts
    Page("التنبيهات", nav::back, s.place?.name) {
        if (!allowed) item {
            Glass { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Strong("الإشعارات مقفلة", size = 16); Dim("اسمح بالإشعارات عشان توصلك التنبيهات", size = 14)
                MainBtn("اسمح بالإشعارات", R.drawable.ic_bell) { allow(null) }
            } }
        }
        item {
            Glass {
                SwitchRow(R.drawable.ic_umbrella, "المطر", "إذا وصل الاحتمال ${a.rainPop}% أو أكثر وفيه كمية متوقعة", a.rainOn && allowed) { set(a.copy(rainOn = it), it) }
                if (a.rainOn && allowed) Stepper("أقل احتمال", fmt.pct(a.rainPop.toDouble()), a.rainPop > 40, a.rainPop < 90, { vm.set(a.copy(rainPop = a.rainPop - 10)) }) { vm.set(a.copy(rainPop = a.rainPop + 10)) }
                Line()
                SwitchRow(R.drawable.ic_cold, "انخفاض الحرارة", "إذا نزلت الحرارة إلى ${fmt.temp(a.coldTemp.toDouble())} أو أقل", a.coldOn && allowed) { set(a.copy(coldOn = it), it) }
                if (a.coldOn && allowed) Stepper("درجة التنبيه", fmt.temp(a.coldTemp.toDouble()), a.coldTemp > -10, a.coldTemp < 20, { vm.set(a.copy(coldTemp = a.coldTemp - 1)) }) { vm.set(a.copy(coldTemp = a.coldTemp + 1)) }
                Line()
                SwitchRow(R.drawable.ic_wind, "الرياح القوية", "إذا وصلت الهبات ${fmt.wind(a.windKmh.toDouble())} أو أكثر", a.windOn && allowed) { set(a.copy(windOn = it), it) }
                if (a.windOn && allowed) Stepper("سرعة التنبيه", fmt.wind(a.windKmh.toDouble()), a.windKmh > 25, a.windKmh < 100, { vm.set(a.copy(windKmh = a.windKmh - 5)) }) { vm.set(a.copy(windKmh = a.windKmh + 5)) }
            }
        }
        val f = s.forecast
        if (a.any && allowed && f != null) {
            item { SectionTitle("حسب آخر تحديث") }
            item {
                val l = AlertEngine.evaluate(f, a, fmt, now * 1000)
                Glass { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (f.ageMinutes(now * 1000) > AlertEngine.MAX_AGE_MIN) Dim("البيانات قديمة، وما نبني عليها تنبيه. حدّث الطقس أول", size = 14)
                    else if (l.isEmpty()) Dim("ما فيه شي يستاهل تنبيه خلال ${AlertEngine.AHEAD_HOURS} ساعة الجاية", size = 14)
                    else l.forEach { Strong(it.title, size = 15, lines = 2); Dim(it.body, size = 14) }
                } }
            }
        }
        item { SideBtn("جرّب إشعار", R.drawable.ic_bell, Modifier.fillMaxWidth(), enabled = allowed) { vm.message.value = if (Notifier.post(c, 99, "test", "إشعار تجريبي", "الإشعارات شغّالة. هذا تجريبي ومو تنبيه طقس")) "أرسلنا إشعار تجريبي" else "ما قدرنا نرسل الإشعار" } }
        item { Dim("نفحص توقعات ${s.place?.name.orEmpty()} كل 3 ساعات تقريبًا، وأندرويد ممكن يأخر الفحص توفيرًا للبطارية. ما نرسل تنبيه إلا من بيانات حديثة، والتنبيه توقع وليس تحذيرًا رسميًا. للتحذيرات الرسمية تابع المركز الوطني للأرصاد", Modifier.padding(horizontal = 6.dp), 12) }
    }
}

@Composable
private fun Stepper(label: String, value: String, canLess: Boolean, canMore: Boolean, less: () -> Unit, more: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(start = 52.dp, end = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Dim(label, Modifier.weight(1f), 14)
        StepBtn(R.drawable.ic_remove, "أنقص $label", canLess, less)
        Text(value, Modifier.widthIn(min = 76.dp), textAlign = TextAlign.Center, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        StepBtn(R.drawable.ic_add, "زد $label", canMore, more)
    }

@Composable
private fun StepBtn(icon: Int, d: String, on: Boolean, f: () -> Unit) =
    androidx.compose.material3.IconButton(f, enabled = on) { Ic(icon, d, 22.dp, LocalPal.current.ink.copy(alpha = if (on) 1f else .35f)) }

@Composable
fun SettingsScreen(vm: MainViewModel, s: UiState, nav: Nav) {
    val c = LocalContext.current
    val x = s.settings
    var loc by remember { mutableStateOf(sa.abunawaf.shita.data.Locator.allowed(c)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { loc = sa.abunawaf.shita.data.Locator.allowed(c) }
    Page("الإعدادات", null) {
        item { Labeled("المظهر") { Pick(ThemeMode.entries.map { it to it.label }, x.theme) { vm.set(x.copy(theme = it)) } } }
        item { Labeled("وحدة الحرارة") { Pick(TempUnit.entries.map { it to it.label }, x.temp) { vm.set(x.copy(temp = it)) } } }
        item { Labeled("وحدة الرياح") { Pick(WindUnit.entries.map { it to it.label }, x.wind) { vm.set(x.copy(wind = it)) } } }
        item { Labeled("تحديث الطقس والتطبيق مفتوح") { Pick(listOf(30 to "كل نص ساعة", 60 to "كل ساعة", 180 to "كل 3 ساعات"), x.refreshMin) { vm.set(x.copy(refreshMin = it)) } } }
        item {
            Glass {
                SwitchRow(R.drawable.ic_fx, "مؤثرات المطر والثلج والضباب", "إيقافها يوفر البطارية", x.effects) { vm.set(x.copy(effects = it)) }
                if (Updater.ENABLED) { Line(); SwitchRow(R.drawable.ic_update, "التحقق من التحديثات تلقائيًا", "نعلمك في الشاشة الرئيسية إذا نزل تحديث", x.autoUpdate) { vm.set(x.copy(autoUpdate = it)) } }
            }
        }
        item {
            Glass {
                LinkRow(R.drawable.ic_bell, "التنبيهات", "المطر والبرودة والرياح") { nav.go(Go.ALERTS) }; Line()
                LinkRow(R.drawable.ic_locate, "إذن الموقع", if (loc) "مسموح، موقع تقريبي" else "غير مسموح") { open(c, appSettings(c)) }; Line()
                LinkRow(R.drawable.ic_delete, "مسح البيانات المحفوظة", "تنمسح توقعات المدن، وتبقى المفضلة", chevron = false) { vm.clearCache() }; Line()
                LinkRow(R.drawable.ic_info, "معلومات التطبيق", "الإصدار ومصادر البيانات والخصوصية") { nav.go(Go.ABOUT) }
            }
        }
        item { Credit() }
    }
}

@Composable private fun Labeled(t: String, content: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Strong(t, Modifier.padding(start = 6.dp, top = 4.dp), 15); content() }
@Composable private fun Credit() = Dim("الشتاء ${BuildConfig.VERSION_NAME}، برمجة أبو نواف", Modifier.fillMaxWidth().padding(top = 6.dp), 13, TextAlign.Center)

@Composable
fun AboutScreen(nav: Nav) {
    val c = LocalContext.current
    val u by Updater.state.collectAsStateWithLifecycle()
    Page("معلومات التطبيق", nav::back) {
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Ic(R.drawable.ic_cold, null, 52.dp)
                Text("الشتاء", fontSize = 34.sp, lineHeight = 50.sp, fontWeight = FontWeight.SemiBold)
                Dim("الإصدار ${BuildConfig.VERSION_NAME}", size = 14); Dim("برمجة أبو نواف", size = 14)
            }
        }
        if (Updater.ENABLED) item {
            Glass {
                val x = u
                LinkRow(R.drawable.ic_update, when (x) {
                    is UpdateState.Available -> "ركّب التحديث ${x.version}"
                    is UpdateState.Downloading -> "ينزل التحديث ${x.percent}%"
                    is UpdateState.Installing -> "يتركّب التحديث…"
                    is UpdateState.Checking -> "أتحقق من التحديث…"
                    else -> "تحقق من التحديث"
                }, when (x) {
                    is UpdateState.Latest -> "عندك آخر نسخة"
                    is UpdateState.Failed -> x.why
                    is UpdateState.Available -> x.notes.ifEmpty { null }
                    else -> null
                }, chevron = false) { if (x is UpdateState.Available) Updater.install(c) else Updater.check(c, true) }
            }
        }
        item { SectionTitle("مصادر البيانات") }
        item {
            Glass {
                LinkRow(R.drawable.ic_cloud, "Open-Meteo", "بيانات الطقس، بترخيص CC BY 4.0") { open(c, web("https://open-meteo.com/")) }; Line()
                LinkRow(R.drawable.ic_map, "OpenFreeMap و OpenStreetMap", "الخرائط، © المساهمون في OpenStreetMap و OpenMapTiles") { open(c, web("https://openfreemap.org/")) }; Line()
                LinkRow(R.drawable.ic_city, "GeoNames", "أسماء المدن وإحداثياتها، بترخيص CC BY 4.0") { open(c, web("https://www.geonames.org/")) }
            }
        }
        item { SectionTitle("الخصوصية") }
        item {
            Glass { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("نطلب الموقع التقريبي بس، ووقت ما تضغط زر الموقع.", "إحداثيات مدينتك تنرسل لـ Open-Meteo عشان يرجع لنا الطقس، ومقرّبة لحوالي كيلو.", "اسم مدينتك نعرفه من داخل التطبيق.", "ما فيه حساب ولا إعلانات ولا تتبع، وبياناتك محفوظة في جوالك بس.").forEach { Dim(it, size = 14) }
            } }
        }
        item { Dim("التوقعات تقديرية وممكن تتغير. لا تعتمد عليها وحدها في قرارات السلامة", Modifier.padding(horizontal = 6.dp), 12) }
        item { Dim("الخط: IBM Plex Sans Arabic بترخيص SIL OFL، والخرائط بمكتبة MapLibre، والأيقونات Material Symbols بترخيص Apache 2.0", Modifier.padding(horizontal = 6.dp), 12) }
    }
}
