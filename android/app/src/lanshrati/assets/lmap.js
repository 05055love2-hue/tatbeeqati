/* لانشراتي: خريطة حية صغيرة في الشاشة الرئيسية (OpenStreetMap) • برمجة أبو نواف
   أي عنصر فيه data-lmap يصير خريطة تتبع السيارة: السهم يتحرك مع الموقع ويلف مع الاتجاه،
   وإذا فيه مسار من خريطة لانشراتي (lnav.js) يبان خط المسار والوجهة والمنعطف الجاي والوقت.
   الموقع يجي من الواجهة (LMap.set) أو من GPS مباشرة إذا الواجهة ما أرسلته. */
(function () {
  if (window.LMap) return;
  var Z = 16, last = null, head = 0, KEY = 'lmapPos', fed = 0, watch = null, cmp = null;
  try { last = JSON.parse(localStorage.getItem(KEY)); } catch (e) {}
  function world(lat, lon, z) {
    var n = 256 * Math.pow(2, z || Z), s = Math.sin(lat * Math.PI / 180);
    return [(lon + 180) / 360 * n, (0.5 - Math.log((1 + s) / (1 - s)) / (4 * Math.PI)) * n];
  }
  function esc(t) { return String(t == null ? '' : t).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function nav() { try { return window.LNAV && LNAV.state ? LNAV.state() : null; } catch (e) { return null; } }

  function build(box) {
    box.style.cssText += ';overflow:hidden;direction:ltr;background:#0f151e;border-radius:inherit';
    box.innerHTML = '<div class="lm-t" style="position:absolute;top:0;left:0;filter:invert(1) hue-rotate(180deg) brightness(.9) contrast(.9)"></div>' +
      '<svg class="lm-r" style="position:absolute;top:0;left:0;width:100%;height:100%;overflow:visible;pointer-events:none"><path fill="none" stroke="#3d8bff" stroke-width="7" stroke-linecap="round" stroke-linejoin="round" opacity=".95"/><circle r="8" fill="#ff5a5f" stroke="#fff" stroke-width="3" style="display:none"/></svg>' +
      '<svg class="lm-a" width="44" height="44" viewBox="-22 -22 44 44" style="position:absolute;left:50%;top:60%;margin:-22px 0 0 -22px;transition:transform .5s"><circle r="20" fill="#86c8ff" opacity=".25"/><path d="M0 -13 L10 11 L0 5 L-10 11Z" fill="#fff" stroke="#2b6fd6" stroke-width="2" stroke-linejoin="round"/></svg>' +
      '<div class="lm-w" style="position:absolute;left:0;right:0;top:45%;text-align:center;direction:rtl;font-size:14px;color:#98a4b4">بانتظار الموقع…</div>' +
      '<div class="lm-n" style="display:none;position:absolute;left:8px;right:8px;bottom:16px;direction:rtl;background:rgba(10,16,26,.88);border:1px solid rgba(255,255,255,.16);border-radius:12px;padding:7px 10px;color:#fff;font-size:14px;line-height:1.35;text-align:right;pointer-events:none"></div>' +
      '<div style="position:absolute;left:6px;bottom:3px;font-size:9px;color:#cfd6e0;opacity:.75">© OpenStreetMap</div>';
  }
  function paint(box) {
    var w = box.clientWidth, h = box.clientHeight;
    if (!w || !h) return;
    if (!box.querySelector('.lm-t')) build(box);
    var st = nav();
    box.querySelector('.lm-w').style.display = last ? 'none' : '';
    box.querySelector('.lm-a').style.display = last ? '' : 'none';
    paintInfo(box, st);
    if (!last) return;
    var c = world(last[0], last[1]), ox = c[0] - w / 2, oy = c[1] - h * 0.6, layer = box.querySelector('.lm-t'), keep = {};
    for (var tx = Math.floor(ox / 256); tx * 256 < ox + w; tx++)
      for (var ty = Math.floor(oy / 256); ty * 256 < oy + h; ty++) {
        var k = tx + '_' + ty, im = layer.querySelector('[data-k="' + k + '"]');
        if (!im) {
          im = document.createElement('img');
          im.alt = ''; im.setAttribute('data-k', k);
          im.style.cssText = 'position:absolute;width:256px;height:256px;max-width:none';
          im.onerror = function () { this.parentNode && this.parentNode.removeChild(this); };
          im.src = 'https://tile.openstreetmap.org/' + Z + '/' + tx + '/' + ty + '.png';
          layer.appendChild(im);
        }
        im.style.left = Math.round(tx * 256 - ox) + 'px';
        im.style.top = Math.round(ty * 256 - oy) + 'px';
        keep[k] = 1;
      }
    [].slice.call(layer.children).forEach(function (i) { if (!keep[i.getAttribute('data-k')]) layer.removeChild(i); });
    paintRoute(box, st, ox, oy, w, h);
    box.querySelector('.lm-a').style.transform = 'rotate(' + head + 'deg)';
  }
  // خط المسار والوجهة فوق الخريطة
  function paintRoute(box, st, ox, oy, w, h) {
    var sv = box.querySelector('.lm-r'), p = sv.querySelector('path'), dm = sv.querySelector('circle');
    if (!st || !st.dest) { p.setAttribute('d', ''); dm.style.display = 'none'; return; }
    var d = '', lx = null, ly = null, pts = st.pts || [], m = 6000;
    for (var i = 0; i < pts.length; i++) {
      var q = world(pts[i][0], pts[i][1]), x = q[0] - ox, y = q[1] - oy;
      // نقاط قريبة من اللي قبلها أو بعيدة جدًا عن الشاشة ما نرسمها (أخف على الشاشة)
      if (lx !== null && Math.abs(x - lx) < 3 && Math.abs(y - ly) < 3 && i < pts.length - 1) continue;
      if (x < -m || x > w + m || y < -m || y > h + m) { lx = null; continue; }
      d += (lx === null ? 'M' : 'L') + x.toFixed(1) + ' ' + y.toFixed(1);
      lx = x; ly = y;
    }
    p.setAttribute('d', d);
    var dq = world(st.dest.lat, st.dest.lng);
    dm.setAttribute('cx', (dq[0] - ox).toFixed(1)); dm.setAttribute('cy', (dq[1] - oy).toFixed(1));
    dm.style.display = '';
  }
  // سطر المنعطف الجاي والمسافة والوقت
  function paintInfo(box, st) {
    var e = box.querySelector('.lm-n');
    if (!st || !st.dest) { e.style.display = 'none'; return; }
    var t = '';
    if (st.next) t += '<div style="font-weight:700;font-size:15px">' + esc(st.next) + '</div>';
    t += '<div style="color:#cfd8e6">' + esc('إلى ' + (st.dest.n || 'الوجهة')) + (st.info ? ' · ' + esc(st.info) : '') + '</div>';
    e.innerHTML = t; e.style.display = '';
  }
  function draw() { [].forEach.call(document.querySelectorAll('[data-lmap]'), paint); }
  function move(lat, lon, gpsHead, speed) {
    var gh = typeof gpsHead === 'number' && !isNaN(gpsHead) && speed > 1.5;
    if (last) {
      var a = world(last[0], last[1]), b = world(lat, lon), dx = b[0] - a[0], dy = b[1] - a[1];
      // أقل من 3 بكسل (حوالي 7 متر) ما نحرّك، عشان ما ترقص وأنت واقف
      if (dx * dx + dy * dy < 9) {
        if (gh) head = gpsHead; else if (cmp !== null && !(speed > 1.5)) head = cmp;
        return draw();
      }
      head = gh ? gpsHead : Math.atan2(dx, -dy) * 180 / Math.PI;
    }
    last = [lat, lon];
    try { localStorage.setItem(KEY, JSON.stringify(last)); } catch (e) {}
    draw();
  }
  // GPS مباشرة: بس إذا فيه خريطة صغيرة بالصفحة والواجهة ما ترسل الموقع بنفسها
  function selfGps() {
    if (watch !== null || !navigator.geolocation || !document.querySelector('[data-lmap]')) return;
    if (Date.now() - fed < 6000) return;
    try {
      watch = navigator.geolocation.watchPosition(function (p) {
        if (Date.now() - fed < 6000) return;
        move(p.coords.latitude, p.coords.longitude, p.coords.heading, p.coords.speed || 0);
      }, function () {}, { enableHighAccuracy: true, maximumAge: 2000, timeout: 30000 });
    } catch (e) {}
  }
  addEventListener('lnav', draw);
  addEventListener('lcmp', function (e) { if (e.detail && typeof e.detail.deg === 'number') cmp = e.detail.deg; else if (e.detail && e.detail.on === false) cmp = null; });
  addEventListener('resize', function () { setTimeout(draw, 200); });
  setTimeout(function () { selfGps(); draw(); }, 4000);
  setInterval(selfGps, 15000);
  window.LMap = {
    draw: draw,
    set: function (lat, lon, gpsHead, speed) { fed = Date.now(); move(lat, lon, gpsHead, speed); }
  };
})();
