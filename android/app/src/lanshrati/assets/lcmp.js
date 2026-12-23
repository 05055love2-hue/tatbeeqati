/* لانشراتي: بوصلة حقيقية مكان العداد • برمجة أبو نواف
   اضغط العداد تطلع البوصلة بنفس مكانه وحجمه، واضغط البوصلة يرجع العداد. الاختيار ينحفظ لكل واجهة.
   الاتجاه من حساس الشاشة (window.CMP)، وإذا السيارة ماشية نأخذه من GPS لأنه أدق داخل السيارة.
   العداد يتعلّم بـ data-gauge (أو data-gauge="pill" إذا العداد له ضغطة خاصة فيه، فيطلع زر صغير) */
(function () {
  if (window.LCMP) return;
  var CSS = '.lcm{position:absolute;display:flex;align-items:center;justify-content:center;box-sizing:border-box;cursor:pointer;-webkit-tap-highlight-color:transparent;' +
    'transition:opacity .35s ease,transform .35s ease;opacity:0;transform:scale(.92);z-index:3;direction:ltr;pointer-events:auto}' +
    '.lcm.lcm-on{opacity:1;transform:none}.lcm svg{width:100%;height:100%;overflow:visible;display:block}' +
    '.lcm text{font-family:inherit}.lcm-tip{position:fixed;z-index:2147482000;padding:6px 12px;border-radius:14px;background:rgba(0,0,0,.72);color:#fff;font-size:13px;white-space:nowrap;pointer-events:none;transition:opacity .4s;direction:rtl}' +
    '.lcm-pill{position:absolute;z-index:4;width:38px;height:38px;border-radius:19px;border:1px solid rgba(255,255,255,.35);background:rgba(0,0,0,.35);color:#fff;font-size:19px;line-height:36px;text-align:center;cursor:pointer;padding:0;-webkit-tap-highlight-color:transparent}';
  var NAMES = [['N', 'شمال'], ['NE', 'شمال شرق'], ['E', 'شرق'], ['SE', 'جنوب شرق'], ['S', 'جنوب'], ['SW', 'جنوب غرب'], ['W', 'غرب'], ['NW', 'شمال غرب']];
  var items = []; // {g, box, pill, on}
  var head = null, shown = 0, acc = -1, sensorAt = 0, sensorDeg = null, gpsAt = 0, gpsDeg = null;
  var sentAt = 0, held = false; // held = خريطة لانشراتي مفتوحة وتحتاج الاتجاه
  var hw = null, running = false, watchId = null, raf = 0;

  function key() {
    var p = (location.pathname.split('/').slice(-2).join('/') || 'index').replace(/\.html$/, '');
    var t = '';
    try { if (/(^|\/)index$/.test(p) && typeof S !== 'undefined' && S.theme) t = '_' + S.theme; } catch (e) {}
    return 'L_cmp_' + p.replace(/[^\w]/g, '_') + t;
  }
  function saved() { try { return JSON.parse(localStorage.getItem(key()) || 'false') === true; } catch (e) { return false; } }
  function save(v) { try { localStorage.setItem(key(), JSON.stringify(!!v)); } catch (e) {} }
  function editing() {
    try { if (typeof ED !== 'undefined' && ED) return true; } catch (e) {}
    var b = document.body;
    return !!(b && (b.classList.contains('ed') || b.classList.contains('edit')));
  }

  function sensors() {
    if (hw) return hw;
    hw = { ok: false };
    try { if (window.CMP) hw = JSON.parse(CMP.has()) || hw; } catch (e) {}
    return hw;
  }

  // لون العداد نفسه عشان البوصلة تطلع بنفس الستايل
  function accent(g) {
    var els = [g].concat([].slice.call(g.querySelectorAll('[data-arc],[data-sarc],path,circle,line')));
    for (var i = 0; i < els.length && i < 80; i++) {
      var s = getComputedStyle(els[i]).stroke;
      if (!s || s === 'none' || /url\(/.test(s)) continue;
      var m = s.match(/rgba?\(([\d.]+),\s*([\d.]+),\s*([\d.]+)(?:,\s*([\d.]+))?/);
      if (!m || (m[4] !== undefined && +m[4] < .3)) continue;
      var r = +m[1], gg = +m[2], b = +m[3], mx = Math.max(r, gg, b), mn = Math.min(r, gg, b);
      if (mx - mn > 50) return 'rgb(' + r + ',' + gg + ',' + b + ')';
    }
    return '#4fc3ff';
  }

  function dial(a, fg) {
    var t = '';
    for (var d = 0; d < 360; d += 5) {
      var big = d % 30 === 0, r1 = big ? 80 : 85, ra = d * Math.PI / 180;
      t += '<line x1="' + (100 + r1 * Math.sin(ra)).toFixed(1) + '" y1="' + (100 - r1 * Math.cos(ra)).toFixed(1) + '" x2="' + (100 + 90 * Math.sin(ra)).toFixed(1) + '" y2="' + (100 - 90 * Math.cos(ra)).toFixed(1) +
        '" stroke="' + fg + '" stroke-opacity="' + (big ? .85 : .35) + '" stroke-width="' + (big ? 2 : 1) + '"/>';
    }
    var L = [['N', 0], ['E', 90], ['S', 180], ['W', 270]].map(function (x) {
      var ra = x[1] * Math.PI / 180, X = (100 + 68 * Math.sin(ra)).toFixed(1), Y = (100 - 68 * Math.cos(ra)).toFixed(1);
      return '<text x="' + X + '" y="' + (+Y + 6).toFixed(1) + '" text-anchor="middle" font-size="17" font-weight="800" fill="' + (x[0] === 'N' ? a : fg) + '" transform="rotate(' + x[1] + ' ' + X + ' ' + Y + ')">' + x[0] + '</text>';
    }).join('');
    var nums = [30, 60, 120, 150, 210, 240, 300, 330].map(function (d) {
      var ra = d * Math.PI / 180, X = (100 + 67 * Math.sin(ra)).toFixed(1), Y = (100 - 67 * Math.cos(ra)).toFixed(1);
      return '<text x="' + X + '" y="' + (+Y + 3.5).toFixed(1) + '" text-anchor="middle" font-size="9" fill="' + fg + '" fill-opacity=".6" transform="rotate(' + d + ' ' + X + ' ' + Y + ')">' + d + '</text>';
    }).join('');
    return '<svg viewBox="0 0 200 200" aria-label="البوصلة">' +
      '<circle cx="100" cy="100" r="97" fill="rgba(0,0,0,.18)" stroke="' + a + '" stroke-opacity=".45" stroke-width="2"/>' +
      '<g data-rose>' + t + L + nums + '<path d="M100 14 L106 26 L94 26 Z" fill="' + a + '"/></g>' +
      '<path d="M100 2 L108 16 L92 16 Z" fill="' + fg + '"/>' +
      '<circle cx="100" cy="100" r="52" fill="rgba(0,0,0,.3)" stroke="' + a + '" stroke-opacity=".35" stroke-width="1"/>' +
      '<text data-deg x="100" y="97" text-anchor="middle" font-size="26" font-weight="800" fill="' + fg + '">—</text>' +
      '<text data-nm x="100" y="113" text-anchor="middle" font-size="11" fill="' + fg + '" fill-opacity=".85" direction="rtl"></text>' +
      '<text data-st x="100" y="128" text-anchor="middle" font-size="7.5" fill="' + fg + '" fill-opacity=".75" direction="rtl"></text>' +
      '<text data-st2 x="100" y="138" text-anchor="middle" font-size="7.5" fill="' + fg + '" fill-opacity=".75" direction="rtl"></text>' +
      '</svg>';
  }

  // مكان العداد بالضبط، حتى لو الواجهة مكبّرة أو العداد متحرّك من وضع التعديل
  function cbOf(el) {
    for (var p = el.parentElement; p && p !== document.documentElement; p = p.parentElement) {
      if (p === document.body) return p;
      var cs = getComputedStyle(p);
      if (cs.position !== 'static' || cs.transform !== 'none' || cs.filter !== 'none' || cs.perspective !== 'none' || /paint|layout|strict|content/.test(cs.contain || '')) return p;
    }
    return document.body;
  }
  function place(it) {
    var g = it.g, r = g.getBoundingClientRect();
    if (!r.width || !r.height) return false;
    var cb = cbOf(g), body = cb === document.body, cr = body ? { left: -scrollX, top: -scrollY, width: 1 } : cb.getBoundingClientRect();
    var sc = body || !cb.offsetWidth ? 1 : cr.width / cb.offsetWidth;
    if (!sc) sc = 1;
    var cl = body ? 0 : cb.clientLeft - cb.scrollLeft, ct = body ? 0 : cb.clientTop - cb.scrollTop;
    var w = r.width / sc, h = r.height / sc, s = Math.min(w, h);
    var x = (r.left - cr.left) / sc - cl, y = (r.top - cr.top) / sc - ct;
    if (it.box) {
      var b = it.box.style;
      b.left = (x + (w - s) / 2) + 'px'; b.top = (y + (h - s) / 2) + 'px'; b.width = s + 'px'; b.height = s + 'px';
    }
    if (it.pill) { it.pill.style.left = (x + w - 42) + 'px'; it.pill.style.top = (y + 4) + 'px'; }
    return true;
  }

  function showCompass(it, anim) {
    if (it.on) return;
    it.on = true;
    var box = it.box = document.createElement('div');
    box.className = 'lcm';
    box.innerHTML = dial(accent(it.g), getComputedStyle(it.g).color || '#fff');
    box.addEventListener('click', function (e) { e.stopPropagation(); e.preventDefault(); toggle(it, false); });
    it.g.parentElement.insertBefore(box, it.g.nextSibling);
    place(it);
    it.prevOp = it.g.style.opacity; it.prevTr = it.g.style.transition; it.prevPe = it.g.style.pointerEvents;
    it.g.style.transition = anim ? 'opacity .3s ease' : 'none';
    it.g.style.opacity = '0';
    it.g.style.pointerEvents = 'none';
    clearTimeout(it.hideT);
    it.hideT = setTimeout(function () { if (it.on) it.g.style.visibility = 'hidden'; }, anim ? 320 : 0);
    if (anim) requestAnimationFrame(function () { requestAnimationFrame(function () { box.classList.add('lcm-on'); }); });
    else { box.style.transition = 'none'; box.classList.add('lcm-on'); setTimeout(function () { box.style.transition = ''; }, 50); }
    paint(true);
    sync();
  }
  function hideCompass(it, anim) {
    if (!it.on) return;
    it.on = false;
    clearTimeout(it.hideT);
    var g = it.g, box = it.box;
    it.box = null;
    g.style.visibility = '';
    g.style.transition = anim ? 'opacity .3s ease' : 'none';
    requestAnimationFrame(function () {
      g.style.opacity = it.prevOp || '';
      setTimeout(function () { g.style.transition = it.prevTr || ''; g.style.pointerEvents = it.prevPe || ''; }, anim ? 330 : 0);
    });
    if (box) {
      if (anim) { box.classList.remove('lcm-on'); setTimeout(function () { box.remove(); }, 360); }
      else box.remove();
    }
    sync();
  }
  function toggle(it, v) {
    if (editing()) return;
    if (it.tipEl) { it.tipEl.remove(); it.tipEl = null; }
    // كل عدادات الصفحة تمشي مع بعض (الاختيار واحد للواجهة)
    items.forEach(function (x) { if (v) showCompass(x, true); else hideCompass(x, true); });
    save(v);
    try { dispatchEvent(new CustomEvent('lcmp', { detail: { on: !!v } })); } catch (e) {}
  }

  function tip(it) {
    try { if (localStorage.getItem('L_cmpTip')) return; } catch (e) { return; }
    var r = it.g.getBoundingClientRect();
    if (!r.width || it.on) return;
    // بس إذا العداد ظاهر فعلًا (مو في صفحة مخفية ورا الواجهة)
    var at = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
    if (!at || !(it.g === at || it.g.contains(at))) return;
    try { localStorage.setItem('L_cmpTip', '1'); } catch (e) {}
    var d = document.createElement('div');
    d.className = 'lcm-tip';
    d.textContent = '🧭 اضغط على العداد تطلع لك البوصلة';
    d.style.left = (r.left + r.width / 2) + 'px'; d.style.top = Math.max(4, r.bottom - 34) + 'px'; d.style.transform = 'translateX(-50%)';
    document.body.appendChild(d);
    it.tipEl = d;
    setTimeout(function () { d.style.opacity = '0'; setTimeout(function () { d.remove(); }, 450); }, 4500);
  }

  function adopt(g) {
    for (var i = 0; i < items.length; i++) if (items[i].g === g) return;
    var it = { g: g, on: false };
    items.push(it);
    if (g.getAttribute('data-gauge') === 'pill') {
      var p = it.pill = document.createElement('button');
      p.className = 'lcm-pill'; p.type = 'button'; p.textContent = '🧭'; p.setAttribute('aria-label', 'البوصلة');
      p.addEventListener('click', function (e) { e.stopPropagation(); e.preventDefault(); toggle(it, !it.on); });
      g.parentElement.insertBefore(p, g.nextSibling);
    } else {
      if (!g.style.cursor) g.style.cursor = 'pointer';
      g.addEventListener('click', function (e) {
        if (it.on || editing()) return;
        // ضغطة على زر داخل العداد (مثل الحد) تبقى لزرها
        var t = e.target && e.target.closest ? e.target.closest('button,a,input,.tap,[data-act]') : null;
        if (t && g.contains(t) && t !== g) return;
        e.stopPropagation();
        toggle(it, true);
      });
    }
    place(it);
    if (saved()) showCompass(it, false); else setTimeout(function () { tip(it); }, 1500);
  }

  function scan() {
    // العدادات اللي انشالت (الواجهة انرسمت من جديد) نشيل بوصلتها
    items = items.filter(function (it) {
      if (document.contains(it.g)) return true;
      if (it.box) it.box.remove();
      if (it.pill) it.pill.remove();
      return false;
    });
    [].forEach.call(document.querySelectorAll('[data-gauge]'), adopt);
    items.forEach(function (it) {
      if (!it.on && !it.pill) return;
      var ok = place(it);
      if (it.box) it.box.style.display = ok ? '' : 'none';
      if (it.pill) it.pill.style.display = ok && !editing() ? '' : 'none';
    });
    sync();
  }

  // الحساس و GPS يشتغلون بس لما البوصلة ظاهرة، عشان ما نتعب الجهاز
  function sync() {
    var want = (held || items.some(function (it) { return it.on; })) && !document.hidden;
    if (want === running) return;
    running = want;
    if (want) {
      try { if (window.CMP) CMP.start(); } catch (e) {}
      try {
        if (navigator.geolocation && watchId == null) watchId = navigator.geolocation.watchPosition(function (p) {
          var c = p.coords;
          if (typeof c.heading === 'number' && !isNaN(c.heading) && (c.speed || 0) > 4) { gpsDeg = c.heading; gpsAt = Date.now(); }
        }, function () {}, { enableHighAccuracy: true, maximumAge: 2000 });
      } catch (e) {}
      tick();
    } else {
      try { if (window.CMP) CMP.stop(); } catch (e) {}
      try { if (watchId != null) navigator.geolocation.clearWatch(watchId); } catch (e) {}
      watchId = null;
      cancelAnimationFrame(raf);
    }
  }

  window.__cmp = function (deg, a) {
    if (typeof deg !== 'number' || isNaN(deg)) return;
    sensorDeg = deg; sensorAt = Date.now(); acc = typeof a === 'number' ? a : -1;
    // نوصل الاتجاه للخريطة (سهم السيارة وأنت واقف)، 4 مرات بالثانية بالكثير
    if (sensorAt - sentAt > 250) { sentAt = sensorAt; try { dispatchEvent(new CustomEvent('lcmp', { detail: { deg: deg } })); } catch (e) {} }
  };

  function target() {
    var now = Date.now();
    // السيارة ماشية: GPS أدق (حديد السيارة يأثر على حساس المغناطيس)
    if (gpsDeg != null && now - gpsAt < 4000) return { d: gpsDeg, by: 'gps' };
    if (sensorDeg != null && now - sensorAt < 3000) return { d: sensorDeg, by: 'sensor' };
    return null;
  }
  function status(t) {
    // سطرين قصار عشان يدخلون داخل الدائرة
    if (t && t.by === 'gps') return 'الاتجاه من GPS~وأنت ماشي';
    if (t) return acc === 0 || acc === 1 ? '⚠ تحتاج معايرة~لف بالسيارة دورة ببطء' : 'من حساس الشاشة~';
    if (!sensors().ok) return 'الشاشة ما فيها حساس~تشتغل من GPS وأنت ماشي';
    return 'ننتظر الحساس…~';
  }

  var lastTxt = '';
  function paint(force) {
    var t = target();
    if (t) {
      if (head == null) head = t.d;
      var diff = ((t.d - head + 540) % 360) - 180;
      head = (head + diff * (force ? 1 : .18) + 360) % 360;
      shown = Math.round(t.d) % 360;
    }
    var nm = t ? NAMES[Math.round(shown / 45) % 8] : null;
    var txt = (t ? shown + '°' : '—') + '|' + (nm ? nm[1] + ' ' + nm[0] : '') + '|' + status(t);
    var p = txt.split('|');
    items.forEach(function (it) {
      if (!it.box) return;
      var rose = it.box.querySelector('[data-rose]');
      if (rose && head != null) rose.setAttribute('transform', 'rotate(' + (-head).toFixed(1) + ' 100 100)');
      if (force || txt !== lastTxt) {
        it.box.querySelector('[data-deg]').textContent = p[0];
        it.box.querySelector('[data-nm]').textContent = p[1];
        var q = p[2].split('~');
        it.box.querySelector('[data-st]').textContent = q[0];
        it.box.querySelector('[data-st2]').textContent = q[1] || '';
      }
    });
    lastTxt = txt;
  }
  function tick() {
    if (!running) return;
    paint(false);
    raf = requestAnimationFrame(function () { setTimeout(tick, 33); });
  }

  function init() {
    var s = document.createElement('style');
    s.textContent = CSS;
    (document.head || document.documentElement).appendChild(s);
    scan();
    setInterval(scan, 600);
    addEventListener('resize', function () { items.forEach(place); });
    document.addEventListener('visibilitychange', sync);
  }

  window.LCMP = {
    isOn: function () { return items.some(function (it) { return it.on; }); },
    set: function (v) { items.forEach(function (it) { toggle(it, !!v); }); },
    hold: function (v) { held = !!v; sync(); },
    heading: function () { var t = target(); return t ? { deg: shown, by: t.by, acc: acc } : null; },
    scan: scan
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
})();
