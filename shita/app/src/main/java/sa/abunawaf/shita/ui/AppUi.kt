package sa.abunawaf.shita.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import sa.abunawaf.shita.MainViewModel
import sa.abunawaf.shita.R
import sa.abunawaf.shita.UiState
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Layer
import sa.abunawaf.shita.data.Sky
import sa.abunawaf.shita.data.Wmo

object Go {
    const val WELCOME = "welcome"; const val HOME = "home"; const val DETAILS = "details"; const val HOURLY = "hourly"
    const val DAILY = "daily"; const val MAP = "map"; const val RADAR = "radar"; const val WIND = "wind"
    const val SEARCH = "search"; const val FAVS = "favs"; const val ALERTS = "alerts"; const val SETTINGS = "settings"; const val ABOUT = "about"
}

private class Tab(val route: String, val label: String, val icon: Int)
private val TABS = listOf(
    Tab(Go.HOME, "الطقس", R.drawable.ic_home), Tab(Go.DAILY, "الأيام", R.drawable.ic_days), Tab(Go.MAP, "الخريطة", R.drawable.ic_map),
    Tab(Go.FAVS, "المدن", R.drawable.ic_city), Tab(Go.SETTINGS, "الإعدادات", R.drawable.ic_settings),
)

/** ما ينتقل إلا والصفحة ثابتة، فالضغطات المتكررة ما تفتح الصفحة مرتين */
class Nav(private val c: NavHostController) {
    private fun ok() = c.currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != false
    fun go(r: String) { if (ok()) c.navigate(r) { launchSingleTop = true } }
    fun back() { if (ok() && c.previousBackStackEntry != null) c.popBackStack() }
    fun tab(r: String) = c.navigate(r) { popUpTo(c.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }
    fun home() { c.popBackStack(c.graph.findStartDestination().id, false); if (c.currentDestination?.route != Go.HOME) tab(Go.HOME) }
}

/** الوقت الحالي بالثواني، يتحدث كل نص دقيقة */
@Composable
fun nowSec(): Long = produceState(System.currentTimeMillis() / 1000) { while (true) { delay(30_000); value = System.currentTimeMillis() / 1000 } }.value

@Composable
fun AppUi(vm: MainViewModel, s: UiState, dark: Boolean) {
    val f = s.forecast
    val sky = f?.let { Wmo.sky(it.current.code) } ?: Sky.SNOW
    val pal = remember(sky, f?.current?.isDay, dark) { palette(sky, f?.current?.isDay ?: !dark, dark) }
    ShitaTheme(pal) {
        SkyBackground {
            if (s.place == null) WelcomeFlow(vm, s) else MainNav(vm, s)
        }
    }
}

/** أول تشغيل: ترحيب ثم موقعك أو بحث */
@Composable
private fun WelcomeFlow(vm: MainViewModel, s: UiState) {
    val c = rememberNavController()
    val nav = remember(c) { Nav(c) }
    WithMessages(vm) {
        NavHost(c, Go.WELCOME) {
            composable(Go.WELCOME) { WelcomeScreen(vm, s) { nav.go(Go.SEARCH) } }
            composable(Go.SEARCH) { SearchScreen(vm, s, nav::back) {} }
        }
    }
}

@Composable
private fun WithMessages(vm: MainViewModel, content: @Composable () -> Unit) {
    val host = remember { SnackbarHostState() }
    val msg by vm.message.collectAsStateWithLifecycle()
    LaunchedEffect(msg) { msg?.let { vm.message.value = null; host.currentSnackbarData?.dismiss(); host.showSnackbar(it, duration = SnackbarDuration.Short) } }
    Box(Modifier.fillMaxSize()) { content(); SnackbarHost(host, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(8.dp)) }
}

@Composable
private fun MainNav(vm: MainViewModel, s: UiState) {
    val c = rememberNavController()
    val nav = remember(c) { Nav(c) }
    val entry by c.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val p = LocalPal.current
    var last = remember { mutableLongStateOf(0L) }
    val pick: (String) -> Unit = { r -> val n = android.os.SystemClock.elapsedRealtime(); if (r != route && n - last.longValue > 250) { last.longValue = n; nav.tab(r) } }
    fun on(t: Tab) = entry?.destination?.hierarchy?.any { it.route == t.route } == true
    BoxWithConstraints {
        val wide = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize()) {
            if (wide) NavigationRail(containerColor = p.glass, contentColor = p.ink) {
                TABS.forEach { t -> NavigationRailItem(on(t), { pick(t.route) }, { Icon(painterResource(t.icon), null) }, label = { TabLabel(t.label) },
                    colors = NavigationRailItemDefaults.colors(p.onIce, p.ink, p.ice, p.dim, p.dim)) }
            }
            Column(Modifier.weight(1f)) {
                Box(Modifier.weight(1f)) { WithMessages(vm) { Graph(c, nav, vm, s) } }
                if (!wide) NavigationBar(containerColor = p.sheet.copy(alpha = if (p.dark) .78f else .9f), contentColor = p.ink, tonalElevation = 0.dp) {
                    TABS.forEach { t -> NavigationBarItem(on(t), { pick(t.route) }, { Icon(painterResource(t.icon), null) }, label = { TabLabel(t.label) },
                        colors = NavigationBarItemDefaults.colors(p.onIce, p.ink, p.ice, p.dim, p.dim)) }
                }
            }
        }
    }
}

@Composable private fun TabLabel(t: String) = Text(t, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
private fun Graph(c: NavHostController, nav: Nav, vm: MainViewModel, s: UiState) {
    val fmt = remember(s.settings, s.forecast?.offset) { Fmt(s.settings, s.forecast?.offset ?: 0) }
    val now = nowSec()
    NavHost(c, Go.HOME, Modifier.fillMaxSize(),
        enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it / 12 } }, exitTransition = { fadeOut(tween(140)) },
        popEnterTransition = { fadeIn(tween(220)) }, popExitTransition = { fadeOut(tween(140)) }) {
        composable(Go.HOME) { HomeScreen(vm, s, fmt, now, nav) }
        composable(Go.DETAILS) { DetailsScreen(vm, s, fmt, now, nav) }
        composable(Go.HOURLY) { HourlyScreen(vm, s, fmt, now, nav) }
        composable(Go.DAILY) { DailyScreen(vm, s, fmt, now, nav) }
        composable(Go.WIND) { WindScreen(vm, s, fmt, now, nav) }
        composable(Go.MAP) { MapScreen("خريطة الطقس", listOf(Layer.TEMP, Layer.RAIN, Layer.CLOUD, Layer.WIND), null, vm, s, fmt, nav, onRadar = { nav.go(Go.RADAR) }) }
        composable(Go.RADAR) { MapScreen("الأمطار والسحب", listOf(Layer.RAIN, Layer.CLOUD), nav::back, vm, s, fmt, nav, onRadar = null) }
        composable(Go.SEARCH) { SearchScreen(vm, s, nav::back) { nav.home() } }
        composable(Go.FAVS) { FavoritesScreen(vm, s, fmt, nav) }
        composable(Go.ALERTS) { AlertsScreen(vm, s, fmt, now, nav) }
        composable(Go.SETTINGS) { SettingsScreen(vm, s, nav) }
        composable(Go.ABOUT) { AboutScreen(nav) }
    }
}
