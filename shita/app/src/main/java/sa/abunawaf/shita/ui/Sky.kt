package sa.abunawaf.shita.ui

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import sa.abunawaf.shita.data.Sky
import kotlin.math.sin
import kotlin.random.Random

/** خلفية ثابتة خفيفة لكل الشاشات */
@Composable
fun SkyBackground(content: @Composable () -> Unit) {
    val p = LocalPal.current
    val a by animateColorAsState(p.top, tween(900), label = "top")
    val b by animateColorAsState(p.mid, tween(900), label = "mid")
    val c by animateColorAsState(p.bottom, tween(900), label = "bottom")
    Box(Modifier.fillMaxSize().drawBehind { drawRect(Brush.verticalGradient(0f to a, .45f to b, 1f to c)) }) { content() }
}

private class P(val x: Float, val y: Float, val k: Float, val s: Float)

/** المطر والثلج والضباب والنجوم. الحركة تشتغل بس وقت الحاجة، وتوقف مع قفل التطبيق. */
@Composable
fun WeatherFx(sky: Sky, day: Boolean, heavy: Boolean, enabled: Boolean) {
    val p = LocalPal.current
    val cr = LocalContext.current.contentResolver
    val motion = remember { Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    val moving = enabled && motion && sky in setOf(Sky.RAIN, Sky.SNOW, Sky.FOG, Sky.THUNDER)
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { t = (it - start) / 1000f }
    }
    val pts = remember(sky, heavy) {
        val r = Random(7)
        val n = when (sky) { Sky.RAIN, Sky.THUNDER -> if (heavy) 95 else 55; Sky.SNOW -> if (heavy) 85 else 55; Sky.FOG -> 6; else -> 46 }
        List(n) { P(r.nextFloat(), r.nextFloat(), .5f + r.nextFloat() * .5f, r.nextFloat()) }
    }
    if (!enabled) return
    Canvas(Modifier.fillMaxSize()) {
        when (sky) {
            Sky.CLEAR, Sky.PARTLY -> if (day) sun(p) else stars(pts, p)
            Sky.RAIN, Sky.THUNDER -> rain(pts, t, p)
            Sky.SNOW -> snow(pts, t, p)
            Sky.FOG -> fog(pts, t, p)
            Sky.CLOUDY -> Unit
        }
    }
}

private fun DrawScope.sun(p: Pal) {
    val c = Offset(size.width * .16f, size.height * .13f)
    val r = size.width * .62f
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE3AE).copy(alpha = if (p.dark) .34f else .75f), Color.Transparent), c, r), r, c)
}

private fun DrawScope.stars(l: List<P>, p: Pal) {
    val col = if (p.dark) Color.White else Color(0xFF41608F)
    l.forEach { drawCircle(col.copy(alpha = .18f + it.s * .5f), (.6f + it.k).dp.toPx() * .8f, Offset(it.x * size.width, it.y * size.height * .5f)) }
}

private fun DrawScope.rain(l: List<P>, t: Float, p: Pal) {
    val col = if (p.dark) Color(0xFFBBDDFF) else Color(0xFF2F6093)
    l.forEach {
        val len = 16.dp.toPx() * it.k
        val y = ((it.y + t * (.75f + it.k * .55f)) % 1f) * (size.height + len) - len
        val x = ((it.x - y / size.height * .06f + 1f) % 1f) * size.width
        drawLine(col.copy(alpha = .16f + .3f * it.s), Offset(x, y), Offset(x - len * .12f, y + len), 1.3.dp.toPx() * it.k, StrokeCap.Round)
    }
}

private fun DrawScope.snow(l: List<P>, t: Float, p: Pal) {
    val col = if (p.dark) Color.White else Color(0xFF6E93BC)
    l.forEach {
        val y = ((it.y + t * .055f * (1f + it.k)) % 1f) * (size.height + 12f) - 6f
        val x = it.x * size.width + sin(t * .8f + it.s * 6.28f) * 14.dp.toPx() * it.k
        drawCircle(col.copy(alpha = .3f + .5f * it.s), 2.4.dp.toPx() * it.k, Offset(x, y))
    }
}

private fun DrawScope.fog(l: List<P>, t: Float, p: Pal) {
    val col = if (p.dark) Color(0xFFD6E0EA) else Color.White
    l.forEachIndexed { i, q ->
        val w = size.width * 1.5f; val h = 70.dp.toPx() * (1f + q.k)
        val x = -size.width * .25f + sin(t * .12f + i) * size.width * .16f
        val y = size.height * (.12f + .13f * i)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, col.copy(alpha = if (p.dark) .1f else .4f), Color.Transparent), y, y + h), Offset(x, y), Size(w, h))
    }
}

/** جبال طويق: توقيع التطبيق. تبيضّ قممها إذا الجو ثلج. */
@Composable
fun Ridge(modifier: Modifier, snow: Boolean) {
    val p = LocalPal.current
    val far = remember { floatArrayOf(0f, .5f, .13f, .47f, .17f, .27f, .35f, .24f, .4f, .42f, .52f, .4f, .57f, .2f, .76f, .17f, .82f, .36f, 1f, .33f) }
    val near = remember { floatArrayOf(0f, .72f, .1f, .7f, .15f, .54f, .27f, .52f, .33f, .7f, .47f, .68f, .53f, .5f, .69f, .47f, .75f, .66f, .88f, .64f, .93f, .52f, 1f, .51f) }
    Canvas(modifier) {
        fun path(a: FloatArray, close: Boolean) = Path().apply {
            moveTo(0f, a[1] * size.height)
            for (i in 2 until a.size step 2) lineTo(a[i] * size.width, a[i + 1] * size.height)
            if (close) { lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        }
        drawPath(path(far, true), Brush.verticalGradient(listOf(p.ridgeFar, p.ridgeFar, Color.Transparent)))
        drawPath(path(near, true), Brush.verticalGradient(listOf(p.ridgeNear, p.ridgeNear, Color.Transparent), size.height * .4f, size.height))
        val edge = if (snow) Color.White else p.ink.copy(alpha = .16f)
        val w = if (snow) 4.dp.toPx() else 1.dp.toPx()
        drawPath(path(far, false), edge.copy(alpha = edge.alpha * .6f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * .7f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawPath(path(near, false), edge, style = androidx.compose.ui.graphics.drawscope.Stroke(w, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}
