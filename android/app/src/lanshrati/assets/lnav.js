/* لانشراتي: خريطة حقيقية داخل الواجهة • برمجة أبو نواف
   الخريطة: OpenStreetMap • البحث: Nominatim • المسار والوقت: OSRM
   تفتح من زر الخرائط في كل الواجهات (LNAV.take)، وفيها زر يفتح قوقل ماب أو ويز مثل قبل.
   مصدر البلاطات قابل للتغيير (L_navTiles) عشان نقدر نضيف خرائط بدون نت لاحقًا. */
(function () {
  if (window.LNAV) return;
  var me = document.currentScript && document.currentScript.src || '';
  var BASE = me ? me.replace(/[^\/]*$/, '') : '';
  var A = window.Android, APP = !!A;
  var KEY = 'L_nav';
  function g(k, d) { try { var v = localStorage.getItem(KEY + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }
  function s(k, v) { try { localStorage.setItem(KEY + k, JSON.stringify(v)); } catch (e) {} }
  var TILES = g('Tiles', null) || { url: 'https://tile.openstreetmap.org/{z}/{x}/{y}.png', max: 19, att: '© OpenStreetMap' };
  var SEARCH = 'https://nominatim.openstreetmap.org/search';
  var ROUTERS = ['https://router.project-osrm.org/route/v1/driving/', 'https://routing.openstreetmap.de/routed-car/route/v1/driving/'];

  var box, map, me1, meIco, destM, line, fix = null, head = null, follow = true, watchId = null, dest = null, route = null, navOn = false;
  var tileFail = 0, tileOk = 0, lastRoute = 0, busy = false, loading = null, cmpHead = null, slow = true; // slow = السيارة واقفة، فالاتجاه من البوصلة

  function esc(t) { return String(t == null ? '' : t).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function $(id) { return box && box.querySelector('[data-n="' + id + '"]'); }
  function toast(t) { var e = $('msg'); if (!e) return; e.textContent = t; e.style.display = t ? '' : 'none'; clearTimeout(toast.t); if (t) toast.t = setTimeout(function () { e.style.display = 'none'; }, 4500); }
  function status(t) { var e = $('st'); if (e) { e.textContent = t || ''; e.style.display = t ? '' : 'none'; } }

  function load(cb) {
    if (window.L && L.map) return cb();
    if (loading) { loading.push(cb); return; }
    loading = [cb];
    var c = document.createElement('link'); c.rel = 'stylesheet'; c.href = BASE + 'leaflet/leaflet.css'; document.head.appendChild(c);
    var j = document.createElement('script'); j.src = BASE + 'leaflet/leaflet.js';
    j.onload = function () { var l = loading; loading = null; l.forEach(function (f) { try { f(); } catch (e) {} }); };
    j.onerror = function () { loading = null; toast('ما قدرت أفتح الخريطة، جرّب مرة ثانية'); };
    document.head.appendChild(j);
  }

  var CSS = '.lnv{position:fixed;left:0;top:0;width:100vw;height:100vh;z-index:2147483000;background:#0e141c;color:#f3f6fa;font-family:CairoF,ReadexF,Tajawal,system-ui,sans-serif;direction:rtl;display:none}' +
    '.lnv.lv-on{display:block}.lnv .lv-m{position:absolute;top:0;right:0;bottom:0;left:0;width:100%;height:100%;direction:ltr;background:#1a2230}' +
    '.lnv .lv-tp{position:absolute;top:10px;right:10px;left:10px;display:flex;gap:8px;z-index:1000;align-items:flex-start}' +
    '.lnv .lv-sb{flex:1;max-width:560px;display:flex;flex-direction:column;gap:6px}' +
    '.lnv .lv-sr{display:flex;background:rgba(18,24,34,.92);border:1px solid rgba(255,255,255,.14);border-radius:16px;overflow:hidden;box-shadow:0 6px 20px rgba(0,0,0,.35)}' +
    '.lnv input{all:unset;box-sizing:border-box;flex:1;min-width:0;background:none;border:0;color:#fff;font:inherit;font-size:18px;padding:12px 14px;outline:none}' +
    '.lnv button{all:unset;box-sizing:border-box;font:inherit;cursor:pointer;color:#fff;text-align:center}' +
    '.lnv .lv-b{background:rgba(18,24,34,.92);border:1px solid rgba(255,255,255,.14);border-radius:14px;min-width:52px;height:50px;font-size:17px;padding:0 14px;box-shadow:0 6px 20px rgba(0,0,0,.35);display:flex;align-items:center;justify-content:center;gap:6px}' +
    '.lnv .lv-b.lv-p{background:#2f7bff;border-color:#2f7bff}.lnv .lv-b.lv-g{background:#1f9d55;border-color:#1f9d55}.lnv .lv-b.lv-on{background:#2f7bff}' +
    '.lnv .lv-rs{background:rgba(18,24,34,.96);border:1px solid rgba(255,255,255,.14);border-radius:14px;max-height:52vh;overflow:auto;display:none}' +
    '.lnv .lv-rs div{padding:11px 14px;border-bottom:1px solid rgba(255,255,255,.08);font-size:16px;line-height:1.35}.lnv .lv-rs div small{display:block;color:#9fb0c4;font-size:13px}' +
    '.lnv .lv-sd{position:absolute;left:10px;bottom:120px;display:flex;flex-direction:column;gap:8px;z-index:1000}' +
    '.lnv .lv-bt{position:absolute;right:10px;left:10px;bottom:10px;z-index:1000;display:none;background:rgba(18,24,34,.95);border:1px solid rgba(255,255,255,.14);border-radius:18px;padding:12px 14px;gap:12px;align-items:center;flex-wrap:wrap;box-shadow:0 6px 20px rgba(0,0,0,.4)}' +
    '.lnv .lv-bt .lv-i{flex:1;min-width:220px}.lnv .lv-bt .lv-d{font-size:15px;color:#9fb0c4;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.lnv .lv-bt .lv-v{font-size:24px;font-weight:700;direction:rtl}.lnv .lv-bt .lv-v span{font-size:15px;font-weight:400;color:#9fb0c4}' +
    '.lnv .lv-bt .lv-k{display:flex;gap:8px;flex-wrap:wrap}.lnv .lv-nx{font-size:16px;color:#cfe0ff;margin-top:2px}' +
    '.lnv .lv-msg,.lnv .lv-st{position:absolute;left:50%;transform:translateX(-50%);z-index:1001;background:rgba(10,14,20,.92);border:1px solid rgba(255,255,255,.18);padding:10px 16px;border-radius:14px;font-size:16px;max-width:80vw;text-align:center}' +
    '.lnv .lv-msg{top:76px}.lnv .lv-st{bottom:96px;display:none}' +
    '.lnv .leaflet-control-attribution{font-size:10px;background:rgba(255,255,255,.7)}' +
    '.lnv .lv-me{width:44px;height:44px;margin:-22px 0 0 -22px;transition:transform .4s}' +
    '.lnv .lv-set{position:absolute;top:70px;left:10px;z-index:1002;background:rgba(18,24,34,.97);border:1px solid rgba(255,255,255,.16);border-radius:16px;padding:14px;display:none;width:320px;font-size:16px}' +
    '.lnv .lv-set .lv-r{display:flex;gap:8px;margin-top:8px}.lnv .lv-set .lv-r button{flex:1;padding:10px;border-radius:12px;background:rgba(255,255,255,.08)}.lnv .lv-set .lv-r button.lv-on{background:#2f7bff}' +
    '.lnv .lv-dk .leaflet-tile-pane{filter:brightness(.78) contrast(1.05) saturate(.85)}';

  function build() {
    if (box) return;
    var st = document.createElement('style'); st.textContent = CSS; document.head.appendChild(st);
    box = document.createElement('div'); box.className = 'lnv'; box.setAttribute('data-lnav', '1');
    box.innerHTML =
      '<i class="ov show" data-lnav-mark style="display:none!important"></i>' +
      '<div class="lv-m lv-dk" data-n="map"></div>' +
      '<div class="lv-tp">' +
      ' <button class="lv-b" data-n="x" aria-label="رجوع">✕ رجوع</button>' +
      ' <div class="lv-sb"><div class="lv-sr"><input data-n="q" placeholder="وين رايح؟ اكتب اسم مكان" enterkeyhint="search"><button class="lv-b lv-p" data-n="go" style="border-radius:0;box-shadow:none">بحث</button></div><div class="lv-rs" data-n="rs"></div></div>' +
      ' <button class="lv-b" data-n="cfg" aria-label="إعدادات الخريطة">⚙</button>' +
      '</div>' +
      '<div class="lv-set" data-n="set"><div>زر الخرائط في الواجهة يفتح:</div><div class="lv-r"><button data-mode="in">خريطة لانشراتي</button><button data-mode="ext">قوقل ماب أو ويز</button></div></div>' +
      '<div class="lv-sd"><button class="lv-b" data-n="zi" aria-label="تكبير">＋</button><button class="lv-b" data-n="zo" aria-label="تصغير">－</button><button class="lv-b" data-n="me" aria-label="موقعي">◎ موقعي</button></div>' +
      '<div class="lv-msg" data-n="msg" style="display:none"></div><div class="lv-st" data-n="st"></div>' +
      '<div class="lv-bt" data-n="bt"><div class="lv-i"><div class="lv-d" data-n="dn"></div><div class="lv-v" data-n="dv"></div><div class="lv-nx" data-n="nx"></div></div>' +
      ' <div class="lv-k"><button class="lv-b lv-g" data-n="start">▶ ابدأ</button><button class="lv-b" data-n="gm">قوقل ماب</button><button class="lv-b" data-n="wz">ويز</button><button class="lv-b" data-n="cl">إلغاء</button></div></div>';
    document.body.appendChild(box);
    ['touchstart', 'touchmove', 'touchend', 'mousedown', 'mousemove', 'mouseup', 'click', 'wheel', 'contextmenu', 'keydown'].forEach(function (ev) {
      box.addEventListener(ev, function (e) {
        // السحب والتكبير بإصبعين: مكتبة الخريطة تسمع حركة الإصبع من الصفحة كلها، فلو وقّفناها هنا ما تتحرك الخريطة
        if (/move|up|end/.test(ev) && $('map').contains(e.target)) return;
        e.stopPropagation();
      }, { passive: ev !== 'contextmenu' && ev !== 'wheel' });
    });
    $('x').onclick = close;
    $('go').onclick = function () { search($('q').value); };
    $('q').addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); search($('q').value); } });
    $('me').onclick = function () { follow = true; $('me').classList.add('lv-on'); if (fix) map.setView(fix, Math.max(map.getZoom(), 16)); else waitMsg(); };
    $('zi').onclick = function () { map && map.zoomIn(); };
    $('zo').onclick = function () { map && map.zoomOut(); };
    $('cfg').onclick = function () { var e = $('set'); e.style.display = e.style.display === 'block' ? 'none' : 'block'; paintMode(); };
    box.querySelectorAll('[data-mode]').forEach(function (b) { b.onclick = function () { s('Mode', b.getAttribute('data-mode')); paintMode(); try { dispatchEvent(new CustomEvent('lnavmode')); } catch (e) {} toast(b.getAttribute('data-mode') === 'in' ? 'زر الخرائط يفتح خريطة لانشراتي' : 'زر الخرائط يفتح قوقل ماب أو ويز'); }; });
    $('start').onclick = function () { navOn = !navOn; follow = true; paintPanel(); if (navOn && fix) map.setView(fix, 17); };
    $('cl').onclick = clearDest;
    $('gm').onclick = function () { ext('g'); };
    $('wz').onclick = function () { ext('w'); };
    addEventListener('online', function () { if (!on()) return; toast('رجع الإنترنت'); if (map) map.eachLayer(function (l) { if (l.redraw) l.redraw(); }); if (dest && !route) getRoute(true); });
    addEventListener('offline', function () { if (on()) toast('ما فيه إنترنت: الخريطة والبحث يحتاجون نت'); });
  }
  function paintMode() { var m = mode(); box.querySelectorAll('[data-mode]').forEach(function (b) { b.classList.toggle('lv-on', b.getAttribute('data-mode') === m); }); }
  function mode() { return g('Mode', 'in'); }
  function on() { return box && box.classList.contains('lv-on'); }

  function initMap() {
    if (map) return;
    var last = g('Last', null);
    map = L.map($('map'), { zoomControl: false, attributionControl: true, zoomSnap: 0.5, tap: true, worldCopyJump: true });
    map.setView(last || [24.7136, 46.6753], last ? 15 : 5);
    var tl = L.tileLayer(TILES.url, { maxZoom: TILES.max || 19, attribution: TILES.att || '', crossOrigin: false });
    tl.on('tileerror', function () { tileFail++; if (tileFail >= 4 && tileOk === 0) toast(navigator.onLine === false ? 'ما فيه إنترنت: الخريطة ما تحمّلت' : 'الخريطة ما تحمّلت، تأكد من الإنترنت'); });
    tl.on('tileload', function () { tileOk++; });
    tl.addTo(map);
    map.on('dragstart', function () { follow = false; $('me').classList.remove('lv-on'); });
    map.on('contextmenu', function (e) { setDest({ lat: e.latlng.lat, lng: e.latlng.lng, n: 'النقطة اللي اخترتها' }); });
    meIco = L.divIcon({ className: '', iconSize: [0, 0], html: '<svg class="lv-me" viewBox="-22 -22 44 44"><circle r="20" fill="#5aa8ff" opacity=".25"/><circle r="9" fill="#2f7bff" stroke="#fff" stroke-width="3" data-dot/><path data-arr d="M0 -15 L9 9 L0 4 L-9 9Z" fill="#fff" stroke="#2f7bff" stroke-width="2" stroke-linejoin="round" style="display:none"/></svg>' });
  }

  function waitMsg() { status(navigator.onLine === false ? 'ما فيه إنترنت، والموقع ننتظره من GPS…' : 'ننتظر موقعك من GPS…'); }
  function startGps() {
    if (watchId !== null || !navigator.geolocation) { if (!navigator.geolocation) status('الجهاز ما يعطي الموقع'); return; }
    if (!fix) waitMsg();
    watchId = navigator.geolocation.watchPosition(onPos, function (e) {
      if (fix) return;
      status(e && e.code === 1 ? 'ما فيه إذن للموقع: اسمح للانشراتي بالموقع من إعدادات الشاشة' : 'ما وصلني موقع من GPS، تأكد إن الموقع شغّال');
    }, { enableHighAccuracy: true, maximumAge: 2000, timeout: 30000 });
  }
  function stopGps() { if (watchId !== null) { try { navigator.geolocation.clearWatch(watchId); } catch (e) {} watchId = null; } }

  function bearing(a, b) {
    var r = Math.PI / 180, y = Math.sin((b.lng - a.lng) * r) * Math.cos(b.lat * r),
      x = Math.cos(a.lat * r) * Math.sin(b.lat * r) - Math.sin(a.lat * r) * Math.cos(b.lat * r) * Math.cos((b.lng - a.lng) * r);
    return (Math.atan2(y, x) / r + 360) % 360;
  }
  function onPos(p) {
    var c = p.coords, ll = L.latLng(c.latitude, c.longitude), sp = c.speed || 0;
    slow = sp <= 1.5;
    status('');
    if (typeof c.heading === 'number' && !isNaN(c.heading) && sp > 1.5) head = c.heading;
    else if (fix && sp > 1.5 && fix.distanceTo(ll) > 4) head = bearing(fix, ll);
    else if (cmpHead !== null && sp <= 1.5) head = cmpHead;
    fix = ll; s('Last', [ll.lat, ll.lng]);
    if (!map) return;
    if (!me1) me1 = L.marker(ll, { icon: meIco, interactive: false, keyboard: false, zIndexOffset: 1000 }).addTo(map); else me1.setLatLng(ll);
    paintHead();
    if (follow) map.setView(ll, map.getZoom() < 12 ? 16 : map.getZoom(), { animate: true });
    // وصل الموقع بعد ما اخترت الوجهة؟ نحسب المسار الحين (ومو أكثر من مرة كل 8 ثواني لو النت ضعيف)
    if (dest && !route) { if (Date.now() - lastRoute > 8000) getRoute(false); }
    else if (dest) progress(sp);
  }
  function paintHead() {
    var el = me1 && me1.getElement && me1.getElement(); if (!el) return;
    var sv = el.querySelector('svg'), ar = el.querySelector('[data-arr]'), dot = el.querySelector('[data-dot]');
    if (head === null) { ar.style.display = 'none'; dot.style.display = ''; return; }
    ar.style.display = ''; dot.style.display = 'none'; sv.style.transform = 'rotate(' + head + 'deg)';
  }
  // البوصلة (lcmp.js) تعطينا الاتجاه وأنت واقف
  addEventListener('lcmp', function (e) { if (!e.detail || typeof e.detail.deg !== 'number') return; cmpHead = e.detail.deg; if (on() && fix && slow) { head = cmpHead; paintHead(); } });

  function search(q) {
    q = (q || '').trim(); var rs = $('rs');
    if (!q) { toast('اكتب اسم المكان'); return; }
    if (navigator.onLine === false) { toast('البحث يحتاج إنترنت'); return; }
    if (busy) return; busy = true;
    rs.style.display = 'block'; rs.innerHTML = '<div>أدوّر…</div>';
    var u = SEARCH + '?format=jsonv2&limit=8&accept-language=ar&q=' + encodeURIComponent(q);
    var c = fix || (map && map.getCenter());
    if (c) u += '&viewbox=' + [c.lng - 1.5, c.lat + 1.5, c.lng + 1.5, c.lat - 1.5].join(',');
    get(u, function (err, d) {
      busy = false;
      if (err || !Array.isArray(d)) { rs.innerHTML = '<div>البحث ما اشتغل، تأكد من الإنترنت وجرّب ثانية</div>'; return; }
      if (!d.length) { rs.innerHTML = '<div>ما لقيت مكان بهالاسم، جرّب كلمة ثانية</div>'; return; }
      rs.innerHTML = '';
      d.forEach(function (r) {
        var it = document.createElement('div'), nm = (r.name || r.display_name || '').split('،')[0].split(',')[0];
        var dd = fix ? ' · ' + km(fix.distanceTo([+r.lat, +r.lon])) : '';
        it.innerHTML = esc(nm) + '<small>' + esc(r.display_name) + dd + '</small>';
        it.onclick = function () { rs.style.display = 'none'; setDest({ lat: +r.lat, lng: +r.lon, n: nm }); };
        rs.appendChild(it);
      });
    });
  }
  function get(u, cb) {
    var x = new XMLHttpRequest(), done = false;
    x.open('GET', u, true); x.timeout = 15000;
    x.onload = function () { if (done) return; done = true; if (x.status !== 200) return cb(x.status); try { cb(null, JSON.parse(x.responseText)); } catch (e) { cb(e); } };
    x.onerror = x.ontimeout = function () { if (done) return; done = true; cb('net'); };
    try { x.send(); } catch (e) { done = true; cb(e); }
  }

  function setDest(d) {
    dest = d; route = null; navOn = false; s('Dest', d);
    if (destM) destM.setLatLng([d.lat, d.lng]); else destM = L.marker([d.lat, d.lng], { keyboard: false }).addTo(map);
    if (line) { map.removeLayer(line); line = null; }
    follow = false; $('me').classList.remove('lv-on');
    map.setView([d.lat, d.lng], Math.max(map.getZoom(), 14));
    paintPanel(); getRoute(true);
  }
  function clearDest() {
    dest = null; route = null; navOn = false; s('Dest', null);
    if (destM) { map.removeLayer(destM); destM = null; } if (line) { map.removeLayer(line); line = null; }
    paintPanel(); follow = true; $('me').classList.add('lv-on'); if (fix) map.setView(fix, 16);
  }
  function getRoute(fit, i) {
    if (!dest) return;
    if (!fix) { route = null; paintPanel('ننتظر موقعك عشان أحسب المسار'); return; }
    if (navigator.onLine === false) { paintPanel('المسار يحتاج إنترنت'); return; }
    i = i || 0; lastRoute = Date.now();
    var u = ROUTERS[i] + fix.lng + ',' + fix.lat + ';' + dest.lng + ',' + dest.lat + '?overview=full&geometries=geojson&steps=true';
    if (i === 0) paintPanel('أحسب المسار…');
    get(u, function (err, d) {
      if (err || !d || d.code !== 'Ok' || !d.routes || !d.routes[0]) {
        if (i + 1 < ROUTERS.length) return getRoute(fit, i + 1);
        route = null; paintPanel('ما قدرت أحسب المسار الحين' + (navigator.onLine === false ? '، ما فيه إنترنت' : '، جرّب بعد شوي')); return;
      }
      var r = d.routes[0], pts = r.geometry.coordinates.map(function (c) { return L.latLng(c[1], c[0]); });
      var cum = [0]; for (var k = 1; k < pts.length; k++) cum.push(cum[k - 1] + pts[k - 1].distanceTo(pts[k]));
      var steps = []; (r.legs || []).forEach(function (l) { (l.steps || []).forEach(function (st) { steps.push(st); }); });
      route = { pts: pts, ptsA: pts.map(function (q) { return [q.lat, q.lng]; }), cum: cum, len: cum[cum.length - 1] || r.distance, dist: r.distance, dur: r.duration, left: r.distance, tleft: r.duration, steps: steps, at: 0 };
      if (line) line.setLatLngs(pts); else line = L.polyline(pts, { color: '#3d8bff', weight: 7, opacity: .9 }).addTo(map);
      if (fit) map.fitBounds(line.getBounds(), { padding: [70, 70] });
      progress(0); paintPanel();
    });
  }
  function progress(sp) {
    if (!route || !fix) return;
    var best = 1e12, pts = route.pts;
    var R = 111320, cs = Math.cos(fix.lat * Math.PI / 180), gone = 0;
    function xy(q) { return [(q.lng - fix.lng) * R * cs, (q.lat - fix.lat) * R]; }
    var a = xy(pts[0]); best = Math.sqrt(a[0] * a[0] + a[1] * a[1]);
    for (var k = 1; k < pts.length; k++) {
      var b = xy(pts[k]), dx = b[0] - a[0], dy = b[1] - a[1], l2 = dx * dx + dy * dy;
      var t = l2 ? Math.max(0, Math.min(1, -(a[0] * dx + a[1] * dy) / l2)) : 0, px = a[0] + t * dx, py = a[1] + t * dy, dd = Math.sqrt(px * px + py * py);
      if (dd < best) { best = dd; gone = route.cum[k - 1] + t * (route.cum[k] - route.cum[k - 1]); }
      a = b;
    }
    var f = route.len ? Math.max(0, 1 - gone / route.len) : 1;
    route.left = route.dist * f + Math.min(best, 400); route.tleft = route.dur * f;
    route.at = gone;
    if (fix.distanceTo([dest.lat, dest.lng]) < 40) { paintPanel('وصلت 🎉'); navOn = false; return; }
    // طلعت عن المسار؟ نعيد الحساب (مو أكثر من مرة كل 30 ثانية)
    if (best > 90 && sp > 2 && Date.now() - lastRoute > 30000) { getRoute(false); return; }
    paintPanel();
  }
  var TURN = { left: 'لف يسار', right: 'لف يمين', 'slight left': 'خذ يسار شوي', 'slight right': 'خذ يمين شوي', 'sharp left': 'لف يسار حاد', 'sharp right': 'لف يمين حاد', uturn: 'ارجع (يو تيرن)', straight: 'سيدا' };
  function nextStep() {
    if (!route || !route.steps.length) return '';
    var acc = 0;
    for (var k = 0; k < route.steps.length; k++) {
      var st = route.steps[k], at0 = acc; acc += st.distance;
      if (at0 > route.at + 15 && st.maneuver && st.maneuver.type !== 'depart') {
        var m = st.maneuver, t = m.type === 'arrive' ? 'توصل' : m.type === 'roundabout' || m.type === 'rotary' ? 'الدوّار' + (m.exit ? '، المخرج ' + m.exit : '') : TURN[m.modifier] || 'كمّل';
        var nm = st.name ? ' على ' + st.name : '';
        return 'بعد ' + km(at0 - route.at) + ': ' + t + nm;
      }
    }
    return '';
  }
  function km(m) { return m >= 1000 ? (m / 1000).toFixed(m >= 10000 ? 0 : 1) + ' كم' : Math.round(m / 10) * 10 + ' م'; }
  function mins(sec) { var m = Math.round(sec / 60); return m < 60 ? m + ' دقيقة' : Math.floor(m / 60) + ' س ' + (m % 60) + ' د'; }
  function clock(t) { var d = new Date(t), h = d.getHours(), m = d.getMinutes(), ap = h < 12 ? 'ص' : 'م'; h = h % 12 || 12; return h + ':' + (m < 10 ? '0' : '') + m + ' ' + ap; }
  function paintPanel(note) {
    // نبلّغ الخريطة الصغيرة في الشاشة الرئيسية (lmap.js) إن المسار تغيّر
    try { dispatchEvent(new CustomEvent('lnav')); } catch (e) {}
    var bt = $('bt'); if (!bt) return;
    bt.style.display = dest ? 'flex' : 'none'; if (!dest) return;
    $('dn').textContent = 'إلى: ' + (dest.n || 'الوجهة');
    if (route && !note) {
      $('dv').innerHTML = esc(km(route.left)) + ' <span>·</span> ' + esc(mins(route.tleft)) + ' <span>· توصل ' + esc(clock(Date.now() + route.tleft * 1000)) + '</span>';
      $('nx').textContent = navOn ? nextStep() : '';
    } else { $('dv').innerHTML = '<span>' + esc(note || '') + '</span>'; $('nx').textContent = ''; }
    $('start').textContent = navOn ? '⏸ وقّف' : '▶ ابدأ';
    $('start').style.display = route ? '' : 'none';
  }

  function ext(w) {
    var d = dest, u;
    if (w === 'w') u = d ? 'https://waze.com/ul?ll=' + d.lat + ',' + d.lng + '&navigate=yes' : 'https://waze.com/ul';
    else u = d ? 'google.navigation:q=' + d.lat + ',' + d.lng : 'geo:0,0?q=';
    if (!APP) { window.open(w === 'w' ? u : (d ? 'https://www.google.com/maps/dir/?api=1&destination=' + d.lat + ',' + d.lng : 'https://www.google.com/maps'), '_blank'); return; }
    var pkg = w === 'w' ? 'com.waze' : 'com.google.android.apps.maps', ok = false;
    try {
      if (w === 'w') ok = A.openIntent('intent://ul' + u.replace('https://waze.com/ul', '') + '#Intent;scheme=waze;package=com.waze;end') || A.openIntent(u);
      else ok = A.openIntent(u) || (A.openApp && A.openApp(pkg));
    } catch (e) {}
    if (!ok) toast(w === 'w' ? 'ويز مو موجود في الشاشة' : 'قوقل ماب مو موجود في الشاشة');
  }

  function open(q) {
    build();
    try { window.LCMP && LCMP.hold(true); } catch (e) {}
    box.classList.add('lv-on'); box.querySelector('[data-lnav-mark]').className = 'ov show';
    load(function () {
      try { initMap(); } catch (e) { status('الخريطة ما اشتغلت: ' + (e && e.message || e)); return; }
      // الشاشات القديمة تاخذ وقت لين تعرف مقاس الخريطة، فنعيد الحساب أكثر من مرة
      [60, 400, 1200].forEach(function (t) { setTimeout(function () { try { map.invalidateSize(); } catch (e) {} }, t); });
      startGps();
      var d = g('Dest', null);
      if (q && typeof q === 'object' && q.lat) setDest(q);
      else if (q && typeof q === 'string') { $('q').value = q; search(q); }
      else if (d && !dest) setDest(d);
      else if (fix) { follow = true; map.setView(fix, 16); }
      $('me').classList.toggle('lv-on', follow);
      if (navigator.onLine === false) toast('ما فيه إنترنت: الخريطة تحتاج نت');
    });
  }
  function close() {
    if (!box) return;
    try { window.LCMP && LCMP.hold(false); } catch (e) {}
    box.classList.remove('lv-on'); box.querySelector('[data-lnav-mark]').className = ''; $('rs').style.display = 'none'; $('set').style.display = 'none';
    // فيه وجهة؟ نخلي الموقع شغّال عشان الخريطة الصغيرة في الشاشة الرئيسية تتابع المسار
    if (!navOn && !dest) stopGps();
  }
  addEventListener('pagehide', stopGps);
  document.addEventListener('visibilitychange', function () { if (document.hidden && !navOn) stopGps(); else if (!document.hidden && (on() || dest)) startGps(); });
  // زر الرجوع في الشاشة
  addEventListener('keydown', function (e) { if (on() && (e.key === 'Escape' || e.key === 'Backspace' && document.activeElement !== $('q'))) close(); }, true);

  window.LNAV = {
    open: open, close: close, isOpen: on,
    /** زر الخرائط في أي واجهة: يفتح خريطة لانشراتي إذا هذا الاختيار، وإلا يرجّع false ويكمّل الزر مثل قبل */
    take: function (q) { if (mode() !== 'in') return false; open(q || null); return true; },
    mode: mode,
    /** حالة المسار للخريطة الصغيرة في الشاشة الرئيسية */
    state: function () {
      if (!dest) return null;
      return { dest: { lat: dest.lat, lng: dest.lng, n: dest.n }, pts: route ? route.ptsA : [], nav: navOn,
        next: route ? nextStep() : '', info: route ? km(route.left) + ' · ' + mins(route.tleft) + ' · توصل ' + clock(Date.now() + route.tleft * 1000) : '' };
    }
  };
})();
