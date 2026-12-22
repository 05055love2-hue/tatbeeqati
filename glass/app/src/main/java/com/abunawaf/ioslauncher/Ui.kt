package com.abunawaf.ioslauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Amber = Color(0xFFFFD08A)
val Ink = Color(0xFF12303F)
val Mist = Color(0xFFEAF2F4)

@OptIn(ExperimentalTextApi::class)
val Alex = FontFamily(listOf(200, 300, 400, 500, 600, 700).map {
    Font(R.font.alexandria, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
})

@Composable
fun T(s: String, size: TextUnit, m: Modifier = Modifier, w: Int = 400, c: Color = Color.White, lines: Int = 1, align: TextAlign = TextAlign.Start, shadow: Boolean = false, lh: TextUnit = size * 1.45f) =
    BasicText(
        s, m, maxLines = lines, overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = c, fontSize = size, fontFamily = Alex, fontWeight = FontWeight(w), lineHeight = lh, textAlign = align,
            shadow = if (shadow) Shadow(Color(0xBF140A0C), Offset(0f, 2f), 9f) else null
        )
    )

/** لمسة تنضغط بنعومة */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.press(label: String? = null, onLong: (() -> Unit)? = null, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    val k by animateFloatAsState(if (down) 0.92f else 1f, spring(0.55f, 700f), label = "press")
    this.graphicsLayer { scaleX = k; scaleY = k }
        .combinedClickable(src, null, onClick = onClick, onLongClick = onLong)
        .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
}

/** رسمة خطية من مسار 24×24 */
fun Modifier.glyph(d: String, c: Color = Color.White, w: Float = 2f, fill: Boolean = false): Modifier = composed {
    val p = remember(d) { PathParser().parsePathString(d).toPath() }
    drawBehind {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            if (fill) drawPath(p, c) else drawPath(p, c, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun Slider(v: Float, label: String, m: Modifier = Modifier, on: (Float) -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val cb by rememberUpdatedState(on)
    fun at(x: Float, w: Int): Float { val k = (x / w).coerceIn(0f, 1f); return (if (rtl) 1 - k else k) * 100 }
    Box(
        m.height(32.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(v, 0f..100f)
                setProgress { cb(it.coerceIn(0f, 100f)); true }
            }
            .pointerInput(rtl) { detectTapGestures { cb(at(it.x, size.width)) } }
            .pointerInput(rtl) { detectHorizontalDragGestures { ch, _ -> ch.consume(); cb(at(ch.position.x, size.width)) } }
            .drawBehind {
                val h = 6.dp.toPx(); val y = size.height / 2; val r = 11.dp.toPx()
                val x = r + (size.width - 2 * r) * (if (rtl) 1 - v / 100 else v / 100)
                drawRoundRect(Color.White.copy(alpha = .22f), Offset(0f, y - h / 2), Size(size.width, h), CornerRadius(h))
                if (rtl) drawRoundRect(Amber, Offset(x, y - h / 2), Size(size.width - x, h), CornerRadius(h))
                else drawRoundRect(Amber, Offset(0f, y - h / 2), Size(x, h), CornerRadius(h))
                drawCircle(Color.Black.copy(alpha = .25f), r + 1.dp.toPx(), Offset(x, y + 1.dp.toPx()))
                drawCircle(Color.White, r, Offset(x, y))
            }
    )
}

@Composable
fun <K> Segments(items: List<Pair<K, String>>, sel: K, m: Modifier = Modifier, on: (K) -> Unit) {
    val r = androidx.compose.foundation.shape.RoundedCornerShape(50)
    Row(m.background(Color.White.copy(alpha = .13f), r).padding(4.dp), Arrangement.spacedBy(2.dp)) {
        items.forEach { (k, t) -> Seg(t, k == sel) { on(k) } }
    }
}

@Composable
private fun RowScope.Seg(t: String, on: Boolean, tap: () -> Unit) {
    val r = androidx.compose.foundation.shape.RoundedCornerShape(50)
    Box(Modifier.weight(1f).height(42.dp).press(onClick = tap).background(if (on) Color.White else Color.Transparent, r), Alignment.Center) {
        T(t, 13.sp, w = 500, c = if (on) Ink else Color.White)
    }
}

@Composable
fun GlassButton(t: String, m: Modifier = Modifier, solid: Boolean = false, tap: () -> Unit) {
    val r = androidx.compose.foundation.shape.RoundedCornerShape(50)
    Box(m.press(onClick = tap).then(if (solid) Modifier.background(Color.White, r) else Modifier.glass(22.dp)).height(44.dp).padding(horizontal = 22.dp), Alignment.Center) {
        T(t, 13.sp, w = 600, c = if (solid) Ink else Color.White)
    }
}

