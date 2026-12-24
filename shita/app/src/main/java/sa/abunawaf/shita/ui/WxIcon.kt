package sa.abunawaf.shita.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sa.abunawaf.shita.data.Sky
import sa.abunawaf.shita.data.Wmo
import kotlin.math.cos
import kotlin.math.sin

/** أيقونات الطقس مرسومة كلها على شبكة وحدة 24×24 */
@Composable
fun WxIcon(code: Int, day: Boolean, size: Dp = 28.dp, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    val label = Wmo.text(code, day)
    Canvas(modifier.size(size).semantics { contentDescription = label }) {
        val u = this.size.width / 24f
        val sunC = if (p.dark) Color(0xFFFFCB7D) else Color(0xFFE59A1C)
        val moonC = if (p.dark) Color(0xFFDCE8F7) else Color(0xFF56759F)
        val cloud = if (p.dark) Color(0xFFE6EEF7) else Color(0xFF7D93AE)
        val water = if (p.dark) Color(0xFF7FC0FF) else Color(0xFF1F6FC4)
        when (Wmo.sky(code)) {
            Sky.CLEAR -> if (day) sunShape(12f, 12f, 4.6f, u, sunC) else moonShape(12f, 12f, 7f, u, moonC)
            Sky.PARTLY -> { if (day) sunShape(9f, 8.6f, 3.4f, u, sunC) else moonShape(9f, 8f, 4.8f, u, moonC); cloudShape(8f, 10f, .82f, u, cloud) }
            Sky.CLOUDY -> { cloudShape(8.6f, 4.4f, .68f, u, cloud.copy(alpha = .5f)); cloudShape(3f, 8f, .92f, u, cloud) }
            Sky.FOG -> { cloudShape(4.5f, 3.4f, .8f, u, cloud); listOf(16f to 4f, 19f to 6.5f, 22f to 4.5f).forEach { (y, x) -> line(x, y - .4f, 24 - x, y - .4f, 1.5f, u, cloud.copy(alpha = .75f)) } }
            Sky.RAIN -> { cloudShape(3.4f, 3f, .9f, u, cloud); listOf(8f, 12f, 16f).forEachIndexed { i, x -> line(x, 17f + i % 2, x - 1.1f, 20.4f + i % 2, 1.7f, u, water) } }
            Sky.SNOW -> { cloudShape(3.4f, 3f, .9f, u, cloud); listOf(8f to 18f, 12f to 21f, 16f to 18f).forEach { (x, y) -> flake(x, y, 1.7f, u, if (p.dark) Color.White else water) } }
            Sky.THUNDER -> {
                cloudShape(3.4f, 3f, .9f, u, cloud)
                drawPath(Path().apply { moveTo(13f * u, 14.4f * u); lineTo(9.2f * u, 19f * u); lineTo(11.8f * u, 19f * u); lineTo(10.6f * u, 23f * u); lineTo(15f * u, 17.6f * u); lineTo(12.3f * u, 17.6f * u); close() }, sunC)
                line(17.4f, 16.6f, 16.4f, 19.8f, 1.6f, u, water); line(7f, 16.6f, 6f, 19.8f, 1.6f, u, water)
            }
        }
    }
}

private fun DrawScope.line(x: Float, y: Float, x2: Float, y2: Float, w: Float, u: Float, c: Color) = drawLine(c, Offset(x * u, y * u), Offset(x2 * u, y2 * u), w * u, StrokeCap.Round)

private fun DrawScope.sunShape(x: Float, y: Float, r: Float, u: Float, c: Color) {
    drawCircle(c, r * u, Offset(x * u, y * u))
    for (i in 0 until 8) {
        val a = i * Math.PI / 4
        val cx = cos(a).toFloat(); val sy = sin(a).toFloat()
        line(x + cx * r * 1.5f, y + sy * r * 1.5f, x + cx * r * 1.95f, y + sy * r * 1.95f, r * .34f, u, c)
    }
}

private fun DrawScope.moonShape(x: Float, y: Float, r: Float, u: Float, c: Color) {
    fun circle(cx: Float, cy: Float, rr: Float) = Path().apply { addOval(Rect(Offset(cx * u, cy * u), rr * u)) }
    drawPath(Path.combine(PathOperation.Difference, circle(x, y, r), circle(x + r * .55f, y - r * .42f, r * .86f)), c)
}

private fun DrawScope.cloudShape(x: Float, y: Float, k: Float, u: Float, c: Color) {
    fun o(cx: Float, cy: Float, r: Float) = Path().apply { addOval(Rect(Offset((x + cx * k) * u, (y + cy * k) * u), r * k * u)) }
    val base = Path().apply { addRoundRect(RoundRect(Rect(Offset((x + .4f * k) * u, (y + 6.4f * k) * u), Size(18.4f * k * u, 6.6f * k * u)), CornerRadius(3.3f * k * u))) }
    val a = Path.combine(PathOperation.Union, base, o(7f, 6f, 4.3f))
    drawPath(Path.combine(PathOperation.Union, a, o(12.8f, 7f, 3.7f)), c)
}

private fun DrawScope.flake(x: Float, y: Float, r: Float, u: Float, c: Color) {
    for (i in 0 until 3) {
        val a = i * Math.PI / 3 + Math.PI / 6
        val dx = cos(a).toFloat() * r; val dy = sin(a).toFloat() * r
        line(x - dx, y - dy, x + dx, y + dy, .8f, u, c)
    }
}
