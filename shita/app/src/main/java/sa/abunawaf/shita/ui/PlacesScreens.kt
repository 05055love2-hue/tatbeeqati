package sa.abunawaf.shita.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sa.abunawaf.shita.MainViewModel
import sa.abunawaf.shita.R
import sa.abunawaf.shita.UiState
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Place
import sa.abunawaf.shita.data.Wmo

@Composable
fun SearchScreen(vm: MainViewModel, s: UiState, back: () -> Unit, done: () -> Unit) {
    val q by vm.search.collectAsStateWithLifecycle()
    val p = LocalPal.current
    val focus = LocalFocusManager.current
    val locate = rememberLocate(vm, done)
    val choose: (Place) -> Unit = { focus.clearFocus(); vm.choose(it); done() }
    LaunchedEffect(Unit) { vm.warmSearch() }
    DisposableEffect(Unit) { onDispose { vm.query("") } }
    Page("اختر مدينة", back) {
        item {
            OutlinedTextField(q.query, vm::query, Modifier.fillMaxWidth(), singleLine = true, textStyle = TextStyle(fontFamily = Plex, fontSize = 16.sp, color = p.ink),
                placeholder = { Dim("اكتب اسم المدينة", size = 15, lines = 1) }, leadingIcon = { Ic(R.drawable.ic_search) },
                trailingIcon = { if (q.searching) CircularProgressIndicator(Modifier.size(20.dp), p.ice, 2.dp) else if (q.query.isNotEmpty()) IconBtn(R.drawable.ic_close, "مسح") { vm.query("") } },
                shape = RoundedCornerShape(18.dp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = p.glass, unfocusedContainerColor = p.glass, focusedBorderColor = p.ice, unfocusedBorderColor = p.line, cursorColor = p.ice))
        }
        item { Glass { LinkRow(R.drawable.ic_locate, if (s.locating) "أحدد موقعك…" else "موقعي الحالي", s.locError ?: "موقع تقريبي، ويبقى في جوالك", chevron = false) { if (!s.locating) locate() } } }
        if (q.query.trim().length < 2) {
            item { SectionTitle("مدن سعودية") }
            item { Glass { QUICK.forEachIndexed { i, c -> if (i > 0) Line(); PlaceRow(c, s.place?.id == c.id) { choose(c) } } } }
        } else {
            if (q.note != null) item { Note(R.drawable.ic_search, "ما فيه نتائج", q.note!!) }
            if (q.results.isNotEmpty()) item { Glass { q.results.forEachIndexed { i, c -> if (i > 0) Line(); PlaceRow(c, s.place?.id == c.id) { choose(c) } } } }
        }
    }
}

private val QUICK = listOf(
    Place("الرياض", "المملكة العربية السعودية", 24.688, 46.722), Place("مكة المكرمة", "المملكة العربية السعودية", 21.427, 39.826),
    Place("المدينة المنورة", "المملكة العربية السعودية", 24.469, 39.614), Place("جدة", "المملكة العربية السعودية", 21.490, 39.186),
    Place("الدمام", "المملكة العربية السعودية", 26.434, 50.103), Place("تبوك", "المملكة العربية السعودية", 28.400, 36.572),
    Place("أبها", "المملكة العربية السعودية", 18.216, 42.505), Place("طريف", "المملكة العربية السعودية", 31.673, 38.664),
)

@Composable
private fun PlaceRow(c: Place, on: Boolean, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(onClick = once(onClick = onClick), role = Role.Button).heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Ic(R.drawable.ic_pin, null, 20.dp, LocalPal.current.ice); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Strong(c.name, size = 15); if (c.region.isNotEmpty()) Dim(c.region, size = 12, lines = 1) }
        if (on) Ic(R.drawable.ic_check, "المدينة الحالية", 20.dp, LocalPal.current.ice)
    }

@Composable
fun FavoritesScreen(vm: MainViewModel, s: UiState, fmt: Fmt, nav: Nav) {
    LaunchedEffect(s.favorites.size) { vm.loadFavorites() }
    Page("المدن المفضلة", null, if (s.favorites.isEmpty()) null else "${s.favorites.size} من ${MainViewModel.MAX_FAV}", {
        if (s.favorites.isNotEmpty()) IconBtn(R.drawable.ic_refresh, "تحديث المدن", enabled = !s.favLoading) { vm.loadFavorites(true) }
        IconBtn(R.drawable.ic_search, "بحث عن مدينة") { nav.go(Go.SEARCH) }
    }) {
        val cur = s.place
        if (cur != null && !vm.isFavorite(cur)) item { SideBtn("أضف ${cur.name} للمفضلة", R.drawable.ic_star, Modifier.fillMaxWidth()) { vm.toggleFavorite(cur) } }
        if (s.favError != null) item { Dim("ما قدرنا نجيب حرارة المدن: ${s.favError}", Modifier.padding(horizontal = 6.dp)) }
        if (s.favorites.isEmpty()) item { Note(R.drawable.ic_star, "ما عندك مدن مفضلة", "ابحث عن مدينة، ثم اضغط النجمة فوق عشان تنحفظ هنا", "ابحث عن مدينة") { nav.go(Go.SEARCH) } }
        else item {
            Glass {
                s.favorites.forEachIndexed { i, c ->
                    if (i > 0) Line()
                    val b = s.favNow[c.id]
                    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "عرض طقس ${c.name}", role = Role.Button, onClick = once { vm.choose(c); nav.home() }).heightIn(min = 72.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Strong(c.name, size = 17); Dim(if (b != null) Wmo.text(b.code, b.isDay) else c.region, size = 13, lines = 1) }
                        if (b != null) { WxIcon(b.code, b.isDay, 30.dp); Text(fmt.temp(b.temp), Modifier.padding(horizontal = 10.dp), fontSize = 24.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
                        else if (s.favLoading) CircularProgressIndicator(Modifier.padding(horizontal = 12.dp).size(18.dp), LocalPal.current.ice, 2.dp)
                        else Text(Fmt.NONE, Modifier.padding(horizontal = 14.dp), color = LocalPal.current.dim)
                        IconBtn(R.drawable.ic_delete, "حذف ${c.name}", tint = LocalPal.current.dim) { vm.toggleFavorite(c) }
                    }
                }
            }
        }
    }
}
