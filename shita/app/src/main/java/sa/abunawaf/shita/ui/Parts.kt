package sa.abunawaf.shita.ui

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** يتجاهل الضغطة المكررة السريعة */
@Composable
fun once(gapMs: Long = 450, onClick: () -> Unit): () -> Unit {
    var last by remember { mutableLongStateOf(0L) }
    val cur by rememberUpdatedState(onClick)
    return remember { { val n = SystemClock.elapsedRealtime(); if (n - last > gapMs) { last = n; cur() } } }
}

@Composable
fun Ic(@DrawableRes id: Int, desc: String? = null, size: Dp = 22.dp, tint: Color = LocalPal.current.ink, modifier: Modifier = Modifier) =
    Icon(painterResource(id), desc, modifier.size(size), tint)

@Composable
fun IconBtn(@DrawableRes id: Int, desc: String, enabled: Boolean = true, tint: Color = LocalPal.current.ink, onClick: () -> Unit) =
    IconButton(once(onClick = onClick), enabled = enabled) { Ic(id, desc, 24.dp, if (enabled) tint else tint.copy(alpha = .4f)) }

@Composable
fun Glass(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, radius: Dp = 22.dp, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current
    val sh = RoundedCornerShape(radius)
    if (onClick == null) Surface(modifier.fillMaxWidth(), sh, p.glass, p.ink, border = BorderStroke(.8.dp, p.line)) { Column(content = content) }
    else Surface(once(onClick = onClick), modifier.fillMaxWidth(), shape = sh, color = p.glass, contentColor = p.ink, border = BorderStroke(.8.dp, p.line)) { Column(content = content) }
}

@Composable fun Dim(t: String, modifier: Modifier = Modifier, size: Int = 13, align: TextAlign? = null, lines: Int = Int.MAX_VALUE) =
    Text(t, modifier, LocalPal.current.dim, size.sp, lineHeight = (size * 1.55f).sp, textAlign = align, maxLines = lines, overflow = TextOverflow.Ellipsis)

@Composable fun Strong(t: String, modifier: Modifier = Modifier, size: Int = 16, lines: Int = 1, color: Color = LocalPal.current.ink) =
    Text(t, modifier, color, size.sp, fontWeight = FontWeight.SemiBold, lineHeight = (size * 1.45f).sp, maxLines = lines, overflow = TextOverflow.Ellipsis)

@Composable
fun SectionTitle(t: String, action: String? = null, onAction: () -> Unit = {}) = Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 2.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
    Strong(t, Modifier.weight(1f).semantics { heading() }, 17)
    if (action != null) Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = once(onClick = onAction), role = Role.Button).heightIn(min = 44.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(action, color = LocalPal.current.ice, fontSize = 14.sp, fontWeight = FontWeight.Medium); Ic(sa.abunawaf.shita.R.drawable.ic_chev, null, 20.dp, LocalPal.current.ice)
    }
}

/** شكل موحّد لكل الصفحات: عنوان وزر رجوع ومحتوى ما يتمدد على الشاشات العريضة */
@Composable
fun Page(title: String, back: (() -> Unit)?, sub: String? = null, actions: @Composable RowScope.() -> Unit = {}, content: LazyListScope.() -> Unit) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars), horizontalAlignment = Alignment.CenterHorizontally) {
        TopRow(title, back, sub, actions)
        LazyColumn(Modifier.widthIn(max = MAX_W).fillMaxSize(), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun TopRow(title: String, back: (() -> Unit)?, sub: String? = null, actions: @Composable RowScope.() -> Unit = {}) =
    Row(Modifier.widthIn(max = MAX_W).fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) IconBtn(sa.abunawaf.shita.R.drawable.ic_back, "رجوع", onClick = back) else Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
            Strong(title, Modifier.semantics { heading() }, 21)
            if (sub != null) Dim(sub, lines = 1)
        }
        actions()
    }

val MAX_W = 720.dp

class Cell(val icon: Int, val label: String, val value: String, val note: String? = null, val onClick: (() -> Unit)? = null)

/** لوح واحد مقسّم بخطوط رفيعة بدل بطاقات كثيرة متشابهة */
@Composable
fun CellSheet(cells: List<Cell>, cols: Int = 2) {
    val p = LocalPal.current
    Glass {
        cells.chunked(cols).forEachIndexed { r, row ->
            if (r > 0) Line()
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                row.forEachIndexed { i, c ->
                    if (i > 0) Box(Modifier.width(.8.dp).fillMaxHeight().background(p.line))
                    val m = if (c.onClick != null) Modifier.clickable(onClick = once(onClick = c.onClick), role = Role.Button) else Modifier
                    Column(m.weight(1f).heightIn(min = 92.dp).padding(horizontal = 16.dp, vertical = 13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Ic(c.icon, null, 18.dp, p.ice); Spacer(Modifier.width(7.dp)); Dim(c.label, lines = 1) }
                        Text(c.value, fontSize = 20.sp, fontWeight = FontWeight.Medium, lineHeight = 29.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                        if (c.note != null) Dim(c.note, size = 12, lines = 3)
                    }
                }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable fun Line() = Box(Modifier.fillMaxWidth().height(.8.dp).background(LocalPal.current.line))

@Composable
fun <T> Pick(options: List<Pair<T, String>>, value: T, modifier: Modifier = Modifier, onPick: (T) -> Unit) {
    val p = LocalPal.current
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.glass).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (v, l) ->
            val on = v == value
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) p.ice else Color.Transparent).selectable(on, role = Role.RadioButton) { onPick(v) }.heightIn(min = 44.dp).padding(horizontal = 4.dp, vertical = 6.dp), Alignment.Center) {
                Text(l, color = if (on) p.onIce else p.ink, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun SwitchRow(icon: Int, title: String, note: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().toggleable(on, enabled, Role.Switch, onChange).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Ic(icon, null, 22.dp, LocalPal.current.ice); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { Strong(title, size = 15, lines = 2); if (note != null) Dim(note, size = 12) }
        Spacer(Modifier.width(10.dp)); Switch(on, null, enabled = enabled)
    }

@Composable
fun LinkRow(icon: Int, title: String, note: String? = null, chevron: Boolean = true, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(onClick = once(onClick = onClick), role = Role.Button).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Ic(icon, null, 22.dp, LocalPal.current.ice); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { Strong(title, size = 15, lines = 2); if (note != null) Dim(note, size = 12) }
        if (chevron) Ic(sa.abunawaf.shita.R.drawable.ic_chev, null, 22.dp, LocalPal.current.dim)
    }

@Composable
fun MainBtn(text: String, icon: Int? = null, modifier: Modifier = Modifier, enabled: Boolean = true, busy: Boolean = false, onClick: () -> Unit) =
    Button(once(onClick = onClick), modifier.heightIn(min = 50.dp), enabled = enabled && !busy, shape = RoundedCornerShape(16.dp)) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = LocalPal.current.ink, strokeWidth = 2.dp) else if (icon != null) Icon(painterResource(icon), null, Modifier.size(20.dp))
        if (busy || icon != null) Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }

@Composable
fun SideBtn(text: String, icon: Int? = null, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    OutlinedButton(once(onClick = onClick), modifier.heightIn(min = 50.dp), enabled = enabled, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, LocalPal.current.line)) {
        if (icon != null) { Icon(painterResource(icon), null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }

/** حالة فاضية أو خطأ: وش صار ووش تسوي */
@Composable
fun Note(icon: Int, title: String, body: String, action: String? = null, busy: Boolean = false, onAction: () -> Unit = {}) =
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Ic(icon, null, 44.dp, LocalPal.current.ice)
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, lineHeight = 28.sp)
        Dim(body, size = 14, align = TextAlign.Center)
        if (action != null) MainBtn(action, busy = busy, onClick = onAction)
    }

@Composable
fun Loading(text: String) = Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
    CircularProgressIndicator(color = LocalPal.current.ice, strokeWidth = 3.dp); Dim(text, size = 14)
}
