package com.abunawaf.ioslauncher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** مكان الشريط والكاميرا: الشريط يتوسّط حول كاميرا الجوال نفسه */
class BarSpot(val top: Dp, val padStart: Dp, val padEnd: Dp) {
    val bottom = top + 44.dp
}

/** الشريط العلوي الزجاجي */
@Composable
fun GlassBar(spot: BarSpot) {
    val v = LocalView.current
    val split = Prefs.bar == "split"
    val full = Prefs.bar == "full"
    val body: @Composable (Modifier) -> Unit = { m ->
        Row(m, Arrangement.SpaceBetween, Alignment.CenterVertically) {
            val side = if (split) Modifier.glass(22.dp) else Modifier
            Row(
                Modifier.padding(start = if (split) spot.padStart else 0.dp).press(stringResource(R.string.open_notif)) { Status.expand(v, false) }.then(side).fillMaxHeight()
                    .padding(start = if (split) 16.dp else 16.dp + spot.padStart, end = 16.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically
            ) { T(Status.time, 16.sp, w = 600) }
            Row(
                Modifier.padding(end = if (split) spot.padEnd else 0.dp).press(stringResource(R.string.open_quick)) { Status.expand(v, true) }.then(side).fillMaxHeight()
                    .padding(start = 16.dp, end = if (split) 16.dp else 16.dp + spot.padEnd),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically
            ) { Battery(); if (Status.wifi >= 0) Wifi(Status.wifi); if (Status.cell >= 0) Cell(Status.cell) }
        }
    }
    when {
        full -> Box(Modifier.fillMaxWidth().glass(26.dp, 0.dp).padding(top = spot.top).height(50.dp)) { body(Modifier.fillMaxWidth().height(44.dp)) }
        split -> Box(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = spot.top)) { body(Modifier.fillMaxWidth().height(44.dp)) }
        else -> Box(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = spot.top).glass(22.dp)) { body(Modifier.fillMaxWidth().height(44.dp)) }
    }
}

@Composable
private fun Battery() {
    val low = Status.battery <= 15 && !Status.charging
    val c = when { Status.charging -> Color(0xFF8FE0B4); low -> Color(0xFFFF8A78); Status.saver -> Amber; else -> Color.White }
    Box(Modifier.width(33.dp).height(18.dp).drawBehind {
        val r = CornerRadius(6.dp.toPx())
        val p = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), r)) }
        clipPath(p) {
            drawRect(Color.White.copy(alpha = .34f))
            drawRect(c, size = Size(size.width * Status.battery / 100f, size.height))
        }
    }, Alignment.Center) {
        T("${Status.battery}", 11.sp, w = 700, c = if (Status.battery < 45) Color.White else Ink, lh = 14.sp)
    }
}

@Composable
private fun Wifi(l: Int) = Spacer(Modifier.size(18.dp, 14.dp).drawBehind {
    val u = size.width / 18f
    val s = Stroke(2f * u, cap = StrokeCap.Round)
    fun arc(r: Float, on: Boolean) = drawArc(Color.White.copy(alpha = if (on) 1f else .35f), 225f, 90f, false, Offset((9 - r) * u, (12.6f - r) * u), Size(2 * r * u, 2 * r * u), style = s)
    arc(10.6f, l >= 3); arc(6.2f, l >= 2)
    drawCircle(Color.White, 1.7f * u, Offset(9 * u, 11.6f * u))
})

@Composable
private fun Cell(l: Int) = Spacer(Modifier.size(18.dp, 13.dp).drawBehind {
    val u = size.width / 18f
    for (i in 0..3) {
        val h = (4 + i * 3) * u
        drawRoundRect(Color.White.copy(alpha = if (l > i) 1f else .35f), Offset(i * 5 * u, size.height - h), Size(3 * u, h), CornerRadius(u))
    }
})
