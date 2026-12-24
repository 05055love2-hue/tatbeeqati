package sa.abunawaf.shita.update

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** نسخة المتجر: قوقل بلاي هو اللي يحدّث، وما يسمح للتطبيق يحدّث نفسه */
object Updater {
    const val ENABLED = false
    val state: StateFlow<UpdateState> = MutableStateFlow(UpdateState.Idle)
    fun check(c: Context, manual: Boolean) = Unit
    fun install(ctx: Context) = Unit
}
