package com.abunawaf.ioslauncher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** الخلفية ونسختها الضبابية: كل لوح زجاج يرسم الجزء اللي وراه بالضبط */
class Backdrop(val w: Int, val h: Int, val sharp: ImageBitmap, val soft: Bitmap) {
    val softImage = soft.asImageBitmap()
}

val LocalBackdrop = compositionLocalOf<Backdrop?> { null }
/** وقت فتح قائمة: نخلي الزجاج يرسم فوق خلفية مظلّلة */
val LocalDim = compositionLocalOf { false }

object Walls {
    fun load(c: Context, w: Int, h: Int): Bitmap {
        val f = File(c.filesDir, "wall.jpg")
        val src = (if (Prefs.wall.isNotEmpty() && f.exists()) decode(f, w, h) else null)
            ?: BitmapFactory.decodeResource(c.resources, R.drawable.wall)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val s = max(w / src.width.toFloat(), h / src.height.toFloat())
        val m = Matrix().apply {
            setScale(s, s)
            postTranslate((w - src.width * s) / 2, (h - src.height * s) / 2)
        }
        Canvas(out).drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG))
        src.recycle()
        return out
    }

    private fun decode(f: File, w: Int, h: Int): Bitmap? = runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var n = 1
        while (o.outWidth / (n * 2) >= w && o.outHeight / (n * 2) >= h) n *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = n })
    }.getOrNull()

    /** ضباب ناعم على نسخة مصغّرة: سريع وما ياكل بطارية */
    fun soften(src: Bitmap, amount: Float): Bitmap {
        val w = src.width / 6
        val h = src.height / 6
        val half = Bitmap.createScaledBitmap(src, src.width / 3, src.height / 3, true)
        val small = Bitmap.createScaledBitmap(half, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
        val r = (amount / 100f * w / 16f).roundToInt()
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        if (r > 0) repeat(3) { box(px, w, h, r) }
        for (i in px.indices) { // ألوان أقوى شوي ورا الزجاج
            val p = px[i]
            val rr = p shr 16 and 255; val g = p shr 8 and 255; val b = p and 255
            val l = 0.3f * rr + 0.59f * g + 0.11f * b
            fun s(v: Int) = (l + (v - l) * 1.4f).toInt().coerceIn(0, 255)
            px[i] = (255 shl 24) or (s(rr) shl 16) or (s(g) shl 8) or s(b)
        }
        small.setPixels(px, 0, w, 0, 0, w, h)
        return small
    }

    private fun box(p: IntArray, w: Int, h: Int, r: Int) {
        pass(p, w, h, r, 1, w)
        pass(p, h, w, r, w, 1)
    }

    private fun pass(p: IntArray, n: Int, lines: Int, r: Int, step: Int, next: Int) {
        val t = IntArray(n)
        val d = 2 * r + 1
        for (y in 0 until lines) {
            val o = y * next
            var a = 0; var g = 0; var b = 0
            for (i in -r..r) {
                val c = p[o + i.coerceIn(0, n - 1) * step]
                a += c shr 16 and 255; g += c shr 8 and 255; b += c and 255
            }
            for (x in 0 until n) {
                t[x] = (255 shl 24) or (a / d shl 16) or (g / d shl 8) or (b / d)
                val c1 = p[o + min(x + r + 1, n - 1) * step]
                val c0 = p[o + max(x - r, 0) * step]
                a += (c1 shr 16 and 255) - (c0 shr 16 and 255)
                g += (c1 shr 8 and 255) - (c0 shr 8 and 255)
                b += (c1 and 255) - (c0 and 255)
            }
            for (x in 0 until n) p[o + x * step] = t[x]
        }
    }
}

private const val LENS = """
uniform shader bg;
uniform float2 size;
uniform float2 off;
uniform float2 scale;
uniform float rad;
uniform float topR;
uniform float edge;
uniform float dp;
uniform float4 tint;
uniform float dim;
uniform float shine;
float sd(float2 p, float2 h) {
    float r = p.y < 0.0 ? topR : rad;
    float2 q = abs(p) - h + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
}
half4 main(float2 c) {
    float2 h = size * 0.5;
    float2 p = c - h;
    float d = sd(p, h);
    float2 g = float2(sd(p + float2(1.0, 0.0), h) - sd(p - float2(1.0, 0.0), h),
                      sd(p + float2(0.0, 1.0), h) - sd(p - float2(0.0, 1.0), h));
    float2 n = g / max(length(g), 0.001);
    float t = clamp(1.0 + d / edge, 0.0, 1.0);
    float k = t * t * t;
    float2 s = (c + off - n * k * edge * 1.7) * scale;
    float3 col = float3(bg.eval(s).rgb);
    col = mix(col, float3(0.035, 0.094, 0.141), dim);
    col = mix(col, tint.rgb, tint.a);
    float rim = smoothstep(-1.6 * dp, -0.5 * dp, d);
    float l = dot(n, normalize(float2(-0.45, -0.9)));
    float lit = 0.16 + 0.95 * pow(max(l, 0.0), 1.6) + 0.5 * pow(max(-l, 0.0), 2.4);
    col += float3(shine) * (k * 0.13 + rim * lit * 0.8);
    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

@RequiresApi(33)
private class Lens {
    val shader = RuntimeShader(LENS)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var bound: Bitmap? = null
    fun bind(b: Bitmap) {
        if (bound === b) return
        bound = b
        shader.setInputShader("bg", BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            filterMode = BitmapShader.FILTER_MODE_LINEAR
        })
    }
}

/** لوح زجاج: انكسار على الحواف + لمعة + ضباب الخلفية الحقيقي */
fun Modifier.glass(radius: Dp, topRadius: Dp = radius, extra: Float = 0f): Modifier = composed {
    val bd = LocalBackdrop.current
    val dim = LocalDim.current
    var at by remember { mutableStateOf(Offset.Zero) }
    val co = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val lens = remember { if (Build.VERSION.SDK_INT >= 33) Lens() else null }
    val path = remember { Path() }
    val sh = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    this
        .onGloballyPositioned { co[0] = it; at = it.positionInRoot() }
        .drawBehind {
            if (bd == null || size.width < 1f) return@drawBehind
            val here = co[0]?.takeIf { it.isAttached }?.positionInRoot() ?: at
            at // نعيد الرسم إذا تحرك
            val r = min(radius.toPx(), size.minDimension / 2)
            val tr = min(topRadius.toPx(), size.minDimension / 2)
            val a = (100 - Prefs.clear) / 100f
            val alpha = (0.05f + a * 0.42f + extra).coerceAtMost(0.85f)
            val tint = if (a > 0.5f) Color(0xFF142C3C) else Color(0xFFE8F4F8)
            val shine = Prefs.shine / 100f
            path.reset()
            path.addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(tr), CornerRadius(tr), CornerRadius(r), CornerRadius(r)))
            sh.color = 0xFF10202B.toInt()
            sh.setShadowLayer(12.dp.toPx(), 0f, 5.dp.toPx(), 0x55060E16)
            if (tr == r) drawIntoCanvas {
                it.nativeCanvas.drawRoundRect(1.5f, 1.5f, size.width - 1.5f, size.height - 1.5f, r, r, sh)
            }
            if (Build.VERSION.SDK_INT >= 33 && lens != null) lensed(lens, bd, here, r, tr, tint, alpha, shine, dim)
            else plain(bd, path, here, tint, alpha, shine, dim)
        }
}

@RequiresApi(33)
private fun DrawScope.lensed(l: Lens, bd: Backdrop, at: Offset, r: Float, tr: Float, tint: Color, alpha: Float, shine: Float, dim: Boolean) {
    l.bind(bd.soft)
    val s = l.shader
    s.setFloatUniform("size", size.width, size.height)
    s.setFloatUniform("off", at.x, at.y)
    s.setFloatUniform("scale", bd.soft.width / bd.w.toFloat(), bd.soft.height / bd.h.toFloat())
    s.setFloatUniform("rad", r)
    s.setFloatUniform("topR", tr)
    s.setFloatUniform("edge", min(16.dp.toPx(), size.minDimension / 2.4f))
    s.setFloatUniform("dp", 1.dp.toPx())
    s.setFloatUniform("tint", tint.red, tint.green, tint.blue, alpha)
    s.setFloatUniform("dim", if (dim) 0.42f else 0f)
    s.setFloatUniform("shine", shine)
    l.paint.shader = s
    drawIntoCanvas {
        if (tr == r) it.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, l.paint)
        else {
            val p = android.graphics.Path()
            p.addRoundRect(0f, 0f, size.width, size.height, floatArrayOf(tr, tr, tr, tr, r, r, r, r), android.graphics.Path.Direction.CW)
            it.nativeCanvas.drawPath(p, l.paint)
        }
    }
}

private fun DrawScope.plain(bd: Backdrop, path: Path, at: Offset, tint: Color, alpha: Float, shine: Float, dim: Boolean) {
    clipPath(path) {
        drawImage(bd.softImage, dstOffset = IntOffset(-at.x.roundToInt(), -at.y.roundToInt()), dstSize = IntSize(bd.w, bd.h), filterQuality = FilterQuality.Medium)
        if (dim) drawRect(Color(0xFF091824), alpha = 0.42f)
        drawRect(tint, alpha = alpha)
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = shine * 0.16f), Color.Transparent), endY = min(size.height, 40.dp.toPx())))
    }
    drawPath(
        path,
        Brush.linearGradient(
            0f to Color.White.copy(alpha = shine * 0.95f), 0.45f to Color.White.copy(alpha = shine * 0.18f),
            0.7f to Color.White.copy(alpha = shine * 0.12f), 1f to Color.White.copy(alpha = shine * 0.5f),
            start = Offset.Zero, end = Offset(size.width * 0.6f, size.height)
        ),
        style = Stroke(1.2.dp.toPx())
    )
}
