package sa.abunawaf.shita

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sa.abunawaf.shita.alerts.AlertWorker
import sa.abunawaf.shita.alerts.Notifier
import sa.abunawaf.shita.data.AlertCfg
import sa.abunawaf.shita.data.CityDb
import sa.abunawaf.shita.data.Forecast
import sa.abunawaf.shita.data.LocError
import sa.abunawaf.shita.data.Locator
import sa.abunawaf.shita.data.NowBrief
import sa.abunawaf.shita.data.Place
import sa.abunawaf.shita.data.Settings
import sa.abunawaf.shita.data.WxError
import sa.abunawaf.shita.data.place
import kotlin.math.round

data class UiState(
    val ready: Boolean = false,
    val place: Place? = null,
    val forecast: Forecast? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val locating: Boolean = false,
    val locError: String? = null,
    val favorites: List<Place> = emptyList(),
    val favNow: Map<String, NowBrief> = emptyMap(),
    val favLoading: Boolean = false,
    val favError: String? = null,
    val settings: Settings = Settings(),
    val alerts: AlertCfg = AlertCfg(),
)

data class SearchState(val query: String = "", val results: List<Place> = emptyList(), val searching: Boolean = false, val note: String? = null)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val a = app as App
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui
    private val _search = MutableStateFlow(SearchState())
    val search: StateFlow<SearchState> = _search
    /** رسالة قصيرة تطلع أسفل الشاشة */
    val message = MutableStateFlow<String?>(null)

    /** يزيد كل ما رجع النت، عشان الخريطة تعيد المحاولة لحالها */
    val online = MutableStateFlow(0)

    private var loadJob: Job? = null
    private var searchJob: Job? = null
    private var lastTry = 0L
    private val cm = app.getSystemService(ConnectivityManager::class.java)
    private val net = object : ConnectivityManager.NetworkCallback() {
        // رجع النت: نحدّث لحالنا إذا كنا نعرض بيانات محفوظة
        override fun onAvailable(network: Network) {
            viewModelScope.launch { delay(1200); online.value++; if (_ui.value.offline || _ui.value.error != null) refresh() }
        }
    }

    init {
        viewModelScope.launch {
            val s = withContext(Dispatchers.IO) {
                val st = a.store
                val p = st.place
                UiState(true, p, p?.let(st::load), favorites = st.favorites, settings = st.settings, alerts = st.alerts)
            }
            _ui.value = s
            if (s.place != null) refreshIfStale()
            if (s.place?.isCurrent == true && Locator.allowed(a)) locate(quiet = true)
        }
        runCatching { cm.registerDefaultNetworkCallback(net) }
    }

    override fun onCleared() { runCatching { cm.unregisterNetworkCallback(net) } }

    fun choose(p: Place) {
        val same = _ui.value.place?.id == p.id
        if (same && _ui.value.forecast != null) { _ui.update { it.copy(place = p, forecast = it.forecast?.copy(place = p)) }; a.store.place = p; return }
        loadJob?.cancel()
        a.store.place = p
        _ui.update { it.copy(place = p, forecast = null, loading = true, error = null, offline = false, locError = null) }
        loadJob = viewModelScope.launch {
            val old = withContext(Dispatchers.IO) { a.store.load(p) }
            _ui.update { if (it.place?.id == p.id && it.forecast == null) it.copy(forecast = old) else it }
            load(p)
        }
    }

    fun refresh() {
        val p = _ui.value.place ?: return
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch { load(p) }
    }

    fun refreshIfStale() {
        val s = _ui.value
        if (s.place == null) return
        val now = System.currentTimeMillis()
        val old = s.forecast == null || s.forecast.ageMinutes(now) >= s.settings.refreshMin
        // إذا فشلت المحاولة ننتظر 3 دقايق قبل اللي بعدها، عشان البطارية والنت
        if (old && now - lastTry > 180_000) refresh()
    }

    private suspend fun load(p: Place) {
        lastTry = System.currentTimeMillis()
        _ui.update { it.copy(loading = true) }
        try {
            val f = a.repo.fetch(p)
            _ui.update { if (it.place?.id == p.id) it.copy(forecast = f.copy(place = it.place), loading = false, error = null, offline = false) else it }
            withContext(Dispatchers.Default) { if (a.store.alerts.any) Notifier.send(a, a.store, f, System.currentTimeMillis()) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = (e as? WxError)?.message ?: "صار خطأ غير متوقع"
            _ui.update { if (it.place?.id == p.id) it.copy(loading = false, error = msg, offline = e is WxError.Offline) else it }
        }
    }

    /** يحدد مكانك، ويعرف اسم مدينتك من القائمة اللي داخل التطبيق */
    fun locate(quiet: Boolean = false, done: () -> Unit = {}) {
        if (_ui.value.locating) return
        _ui.update { it.copy(locating = true, locError = null) }
        viewModelScope.launch {
            try {
                val l = Locator.find(a)
                val la = round(l.latitude * 100) / 100
                val lo = round(l.longitude * 100) / 100
                val c = a.cities.nearest(la, lo)
                _ui.update { it.copy(locating = false) }
                // في التحديث الصامت: ما نغيّر المدينة إذا المستخدم اختار غيرها وإحنا نبحث
                if (!quiet || _ui.value.place?.isCurrent == true) {
                    choose(Place(c?.ar?.ifEmpty { c.en } ?: "موقعي", c?.let { CityDb.country(it.cc) } ?: "", la, lo, true))
                    done()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val m = (e as? LocError)?.message ?: "ما قدرت أحدد موقعك"
                _ui.update { it.copy(locating = false, locError = if (quiet) null else m) }
                if (!quiet) message.value = m
            }
        }
    }

    fun locationDenied() { val m = LocError.NoPermission().message; _ui.update { it.copy(locError = m) }; message.value = "$m. تقدر تختار مدينتك بالبحث" }

    /** نقطة من الخريطة: نسميها باسم أقرب مدينة */
    fun choosePoint(lat: Double, lon: Double, done: () -> Unit) {
        viewModelScope.launch {
            val la = round(lat * 100) / 100; val lo = round(lon * 100) / 100
            val c = a.cities.nearest(la, lo)
            choose(Place(c?.let { "قرب ${it.ar.ifEmpty { it.en }}" } ?: "نقطة على الخريطة", c?.let { CityDb.country(it.cc) } ?: Net2.coords(la, lo), la, lo))
            done()
        }
    }

    // ——— المفضلة ———
    fun isFavorite(p: Place?) = p != null && _ui.value.favorites.any { it.id == p.id }

    fun toggleFavorite(p: Place) {
        val l = _ui.value.favorites
        val has = l.any { it.id == p.id }
        if (!has && l.size >= MAX_FAV) { message.value = "المفضلة تكفي $MAX_FAV مدينة. احذف وحدة أول"; return }
        setFavorites(if (has) l.filter { it.id != p.id } else l + p.copy(isCurrent = false))
        message.value = if (has) "انحذفت ${p.name} من المفضلة" else "انضافت ${p.name} للمفضلة"
        if (!has) loadFavorites(true)
    }

    private fun setFavorites(l: List<Place>) { a.store.favorites = l; _ui.update { it.copy(favorites = l) } }

    private var favAt = 0L
    fun loadFavorites(force: Boolean = false) {
        val s = _ui.value
        if (s.favorites.isEmpty() || s.favLoading) return
        val now = System.currentTimeMillis()
        if (!force && now - favAt < 10 * 60_000 && s.favNow.isNotEmpty()) return
        _ui.update { it.copy(favLoading = true, favError = null) }
        viewModelScope.launch {
            try {
                val m = a.repo.briefs(s.favorites)
                favAt = now
                _ui.update { it.copy(favNow = it.favNow + m, favLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // ما نترك حرارة قديمة على إنها الحين
                _ui.update { it.copy(favNow = emptyMap(), favLoading = false, favError = e.message) }
            }
        }
    }

    // ——— البحث ———
    fun warmSearch() { viewModelScope.launch { a.cities.warm() } }
    fun query(q: String) {
        _search.update { it.copy(query = q, note = null) }
        searchJob?.cancel()
        if (q.trim().length < 2) { _search.update { it.copy(results = emptyList(), searching = false) }; return }
        searchJob = viewModelScope.launch {
            _search.update { it.copy(searching = true) }
            delay(220)
            val local = a.cities.search(q)
            _search.update { it.copy(results = local) }
            if (local.size >= 5) { _search.update { it.copy(searching = false) }; return@launch }
            delay(350)
            try {
                val more = a.repo.searchOnline(q.trim()).filter { n -> local.none { kotlin.math.abs(it.lat - n.lat) < 0.08 && kotlin.math.abs(it.lon - n.lon) < 0.08 } }
                val all = local + more
                _search.update { it.copy(results = all, searching = false, note = if (all.isEmpty()) "ما لقينا «${q.trim()}». جرّب كتابة ثانية أو أقرب مدينة" else null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _search.update { it.copy(searching = false, note = if (local.isEmpty()) "ما لقيناها في القائمة المحفوظة، و${e.message}" else null) }
            }
        }
    }

    // ——— الإعدادات والتنبيهات ———
    fun set(s: Settings) { a.store.settings = s; _ui.update { it.copy(settings = s) } }
    fun set(c: AlertCfg) {
        a.store.alerts = c
        _ui.update { it.copy(alerts = c) }
        AlertWorker.sync(a, c.any && Notifier.allowed(a))
    }
    fun syncAlerts() = AlertWorker.sync(a, a.store.alerts.any && Notifier.allowed(a))
    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { a.store.clearCache() }
            message.value = "انمسحت البيانات المحفوظة"
            refresh()
        }
    }

    companion object { const val MAX_FAV = 20 }
}

private object Net2 { fun coords(la: Double, lo: Double) = "\u200E${sa.abunawaf.shita.data.Net.co(la)}, ${sa.abunawaf.shita.data.Net.co(lo)}\u200E" }
