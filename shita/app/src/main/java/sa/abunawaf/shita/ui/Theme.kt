package sa.abunawaf.shita.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import sa.abunawaf.shita.R
import sa.abunawaf.shita.data.Sky

val Plex = FontFamily(
    Font(R.font.plex_light, FontWeight.Light), Font(R.font.plex_regular, FontWeight.Normal),
    Font(R.font.plex_medium, FontWeight.Medium), Font(R.font.plex_semibold, FontWeight.SemiBold),
)

/** ألوان الشاشة كلها تطلع من حالة الجو: السماء فوق، والحبر فوقها */
@Immutable
data class Pal(
    val dark: Boolean, val top: Color, val mid: Color, val bottom: Color,
    val ink: Color, val dim: Color, val glass: Color, val line: Color,
    val ice: Color, val warm: Color, val ridgeFar: Color, val ridgeNear: Color, val sheet: Color, val onIce: Color,
) {
    /** لون الحرارة في الرسوم، أفتح من لون النص في الوضع النهاري */
    val heat: Color get() = if (dark) warm else Color(0xFFDB7D0C)
}

val LocalPal = staticCompositionLocalOf<Pal> { error("no palette") }

fun palette(sky: Sky, day: Boolean, dark: Boolean): Pal {
    fun c(v: Long) = Color(0xFF000000 or v)
    val g = if (dark) when (sky) {
        Sky.CLEAR, Sky.PARTLY -> if (day) listOf(0x0A2147L, 0x174A80L, 0x3B75AEL) else listOf(0x050E24L, 0x0D2247L, 0x21426FL)
        Sky.CLOUDY -> listOf(0x0A1526L, 0x1A2B42L, 0x344A64L)
        Sky.RAIN -> listOf(0x07111FL, 0x12263EL, 0x294661L)
        Sky.SNOW -> listOf(0x0C1A31L, 0x24405FL, 0x4F6F92L)
        Sky.FOG -> listOf(0x101A29L, 0x28374BL, 0x4A5B70L)
        Sky.THUNDER -> listOf(0x090B1FL, 0x1A1D42L, 0x353A68L)
    } else when (sky) {
        Sky.CLEAR, Sky.PARTLY -> if (day) listOf(0xA9D1F2L, 0xD3E7F7L, 0xF2F7FBL) else listOf(0xB4C3E3L, 0xD6DFF0L, 0xF1F4F9L)
        Sky.CLOUDY -> listOf(0xBFCBD8L, 0xD9E1E9L, 0xF0F3F6L)
        Sky.RAIN -> listOf(0xA9BED1L, 0xCAD8E4L, 0xEAF0F5L)
        Sky.SNOW -> listOf(0xC9DAEBL, 0xE2ECF5L, 0xFAFCFEL)
        Sky.FOG -> listOf(0xC6CDD5L, 0xDDE2E7L, 0xF1F3F5L)
        Sky.THUNDER -> listOf(0xB3B9D4L, 0xD0D4E5L, 0xEDEFF6L)
    }
    return if (dark) Pal(true, c(g[0]), c(g[1]), c(g[2]), Color.White, Color(0xFFC3D1E2), Color(0x24FFFFFF), Color(0x2EDCE8F5),
        Color(0xFFA9D3FA), Color(0xFFFFCB7D), Color(0x5C5A86BA), Color(0xBF1B3D68), Color(0xFF10233F), Color(0xFF07122B))
    else Pal(false, c(g[0]), c(g[1]), c(g[2]), Color(0xFF0A1B38), Color(0xFF41546F), Color(0xB3FFFFFF), Color(0x330A2A55),
        Color(0xFF14569B), Color(0xFF8F5200), Color(0x33426A96), Color(0x59355C88), Color(0xFFFDFEFF), Color.White)
}

@Composable
fun ShitaTheme(p: Pal, content: @Composable () -> Unit) {
    val scheme = if (p.dark) darkColorScheme(primary = p.ice, onPrimary = p.onIce, background = p.top, onBackground = p.ink, surface = p.sheet, onSurface = p.ink, onSurfaceVariant = p.dim, outline = p.dim, surfaceVariant = Color(0xFF24405F), secondaryContainer = Color(0xFF2B5588), onSecondaryContainer = Color.White, surfaceContainer = p.sheet, surfaceContainerHigh = p.sheet, surfaceContainerHighest = Color(0xFF24405F))
    else lightColorScheme(primary = p.ice, onPrimary = p.onIce, background = p.top, onBackground = p.ink, surface = p.sheet, onSurface = p.ink, onSurfaceVariant = p.dim, outline = p.dim, surfaceVariant = Color(0xFFDCE6F1), secondaryContainer = Color(0xFFCFE2F6), onSecondaryContainer = p.ink, surfaceContainer = p.sheet, surfaceContainerHigh = p.sheet, surfaceContainerHighest = Color(0xFFDCE6F1))
    val base = TextStyle(fontFamily = Plex)
    val d = Typography()
    val type = Typography(
        bodyLarge = d.bodyLarge.merge(base), bodyMedium = d.bodyMedium.merge(base), bodySmall = d.bodySmall.merge(base),
        labelLarge = d.labelLarge.merge(base), labelMedium = d.labelMedium.merge(base), labelSmall = d.labelSmall.merge(base),
        titleLarge = d.titleLarge.merge(base), titleMedium = d.titleMedium.merge(base), titleSmall = d.titleSmall.merge(base),
        headlineSmall = d.headlineSmall.merge(base),
    )
    MaterialTheme(colorScheme = scheme, typography = type) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl, LocalPal provides p,
            LocalTextStyle provides TextStyle(fontFamily = Plex, fontSize = 15.sp, lineHeight = 23.sp), LocalContentColor provides p.ink, content = content,
        )
    }
}
