package sa.abunawaf.shita

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import sa.abunawaf.shita.data.ThemeMode
import sa.abunawaf.shita.ui.AppUi
import sa.abunawaf.shita.update.Updater

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !vm.ui.value.ready }
        enableEdgeToEdge()
        setContent {
            val s by vm.ui.collectAsStateWithLifecycle()
            val dark = when (s.settings.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(dark) {
                val b = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(b, b)
            }
            if (s.ready) AppUi(vm, s, dark)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.syncAlerts()
                // التحديث التلقائي يشتغل والتطبيق مفتوح بس
                while (true) {
                    vm.refreshIfStale()
                    if (vm.ui.value.ready && vm.ui.value.settings.autoUpdate) Updater.check(applicationContext, manual = false)
                    delay(60_000)
                }
            }
        }
    }
}
