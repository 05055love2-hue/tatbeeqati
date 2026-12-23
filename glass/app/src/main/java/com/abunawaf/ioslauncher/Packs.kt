package com.abunawaf.ioslauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Row1(val pkg: String, val label: String, val img: ImageBitmap?)

/** اختيار حزمة أيقونات من الحزم المثبتة في الجوال */
@Composable
fun Packs() {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf<List<Row1>?>(null) }
    // قائمة التطبيقات تتغير إذا ثبّت حزمة جديدة، فتطلع هنا على طول
    LaunchedEffect(Apps.list) {
        list = withContext(Dispatchers.IO) { IconPack.installed(ctx).map { i -> Row1(i.pkg, i.label, runCatching { i.icon?.toBitmap(144, 144)?.asImageBitmap() }.getOrNull()) } }
    }
    fun use(style: String, pkg: String, name: String) {
        Prefs.pack = pkg; Prefs.packName = name; Prefs.iconStyle = style; Prefs.save(); Apps.restyle(); Nav.goHome()
    }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { Nav.goHome() } }, Alignment.Center) {
        Column(Modifier.width(320.dp).pointerInput(Unit) { detectTapGestures { } }, Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
            T(stringResource(R.string.packs), 20.sp, w = 600)
            val l = list
            if (l != null && l.isEmpty()) T(stringResource(R.string.packs_none), 14.sp, Modifier.fillMaxWidth(), lines = 4, align = TextAlign.Center, c = Mist)
            val on = Prefs.iconStyle == "pack"
            if (!l.isNullOrEmpty()) LazyColumn(Modifier.fillMaxWidth().glass(30.dp).heightIn(max = 380.dp).padding(vertical = 6.dp)) {
                items(l, key = { it.pkg }) { p ->
                    Line(p.label, p.img, on && Prefs.pack == p.pkg) { use("pack", p.pkg, p.label) }
                }
                if (on) item("off") { Line(stringResource(R.string.packs_off), null, false) { use("own", "", "") } }
            }
            GlassButton(stringResource(R.string.packs_store), solid = true) { store(ctx) }
        }
    }
}

@Composable
private fun Line(t: String, img: ImageBitmap?, on: Boolean, tap: () -> Unit) =
    Row(Modifier.fillMaxWidth().press(onClick = tap).height(60.dp).padding(horizontal = 18.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        if (img != null) Image(img, null, Modifier.size(40.dp))
        T(t, 15.sp, Modifier.weight(1f), w = 500)
        if (on) Spacer(Modifier.size(20.dp).glyph("M5 12.500l4.500 4.500L19 7.500", Amber, 2.4f))
    }

private fun store(c: Context) {
    val q = "ios icon pack"
    fun go(u: String) = runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    if (!go("market://search?q=${Uri.encode(q)}&c=apps") && !go("https://play.google.com/store/search?q=${Uri.encode(q)}&c=apps"))
        Toast.makeText(c, R.string.cant_open, Toast.LENGTH_SHORT).show()
}
