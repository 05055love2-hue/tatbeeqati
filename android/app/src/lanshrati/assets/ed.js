/* ✏️ تعديل الواجهة: تحكم كامل بكل جزء في الشاشة (حرّك، كبّر، صغّر، أخفِ) — يشتغل على كل لانشرات لانشراتي • برمجة أبو نواف */
(function () {
  if (window.LSED) return;
  var Z = 2147483600, NS = 'LSED:';
  var hasProp = !!(window.CSS && CSS.supports && CSS.supports('translate', '1px 1px') && CSS.supports('scale', '1'));

  /* اسم الواجهة الحالية: كل واجهة لها تعديلها الخاص */
  function pageKey() {
    var p = location.pathname, m = p.match(/\/o\/([^/]+)\/index\.html$/);
    if (m) return 'o:' + m[1];
    var f = p.split('/').pop() || 'index.html';
    if (f === 'index.html') { var t = 'x'; try { t = JSON.parse(localStorage.getItem('L_theme') || '"x"') } catch (e) {} return 'i:' + t; }
    return 'p:' + f;
  }
  function load(k) { try { return JSON.parse(localStorage.getItem(NS + (k || pageKey())) || '{}') || {} } catch (e) { return {} } }
  function save(d) { try { localStorage.setItem(NS + pageKey(), JSON.stringify(d)) } catch (e) {} }

  /* عنوان ثابت لكل جزء عشان يرجع له التعديل حتى لو الشاشة انرسمت من جديد */
  function isOurs(el) { return el && el.closest && el.closest('#lsedUI,#lsedAsk,#lsedCap,#lsedBox,#lsDim,#lnPill'); }
  function selOf(el) {
    var parts = [];
    while (el && el.nodeType === 1 && el !== document.body && el !== document.documentElement) {
      if (el.id && !/^lsed/.test(el.id) && document.querySelectorAll('#' + cssEsc(el.id)).length === 1) { parts.unshift('#' + cssEsc(el.id)); return parts.join('>'); }
      var i = 1, s = el; while ((s = s.previousElementSibling)) i++;
      parts.unshift(el.tagName.toLowerCase() + ':nth-child(' + i + ')');
      el = el.parentElement;
    }
    return 'body>' + parts.join('>');
  }
  function cssEsc(s) { return window.CSS && CSS.escape ? CSS.escape(s) : s.replace(/([^\w-])/g, '\\$1'); }
  function find(sel) { try { return document.querySelector(sel) } catch (e) { return null } }

  /* نكتب التعديلات كقواعد ستايل، فتبقى ثابتة مهما تغيّرت الشاشة */
  var styleEl;
  function css() {
    if (!styleEl) { styleEl = document.createElement('style'); styleEl.id = 'lsedStyle'; (document.head || document.documentElement).appendChild(styleEl); }
    var d = load(), out = [];
    for (var sel in d) {
      var v = d[sel] || {}, r = [];
      if (v.ib) r.push('display:inline-block!important');
      if (v.x || v.y || (v.s && v.s !== 1)) {
        var x = (v.x || 0) + 'px', y = (v.y || 0) + 'px', s = v.s || 1;
        if (hasProp) r.push('translate:' + x + ' ' + y + '!important', 'scale:' + s + '!important');
        else r.push('transform:translate(' + x + ',' + y + ') scale(' + s + ')' + (v.b && v.b !== 'none' ? ' ' + v.b : '') + '!important');
        r.push('z-index:' + (v.zi || 5) + '!important');
        if (v.rel) r.push('position:relative!important');
      }
      if (v.o != null && v.o < 1) r.push('opacity:' + v.o + '!important');
      if (r.length) out.push(sel + '{' + r.join(';') + '}');
      if (v.h) { out.push('html:not(.lsedOn) ' + sel + '{visibility:hidden!important;pointer-events:none!important}'); out.push('html.lsedOn ' + sel + '{opacity:.3!important;outline:2px dashed #ff5a5a!important}'); }
    }
    styleEl.textContent = out.join('\n');
  }
  window.LSED_css = css;

  /* ═════ وضع التعديل ═════ */
  var on = false, cap, box, ui, cur = null, last = pageKey();
  var B = 'font:800 14px system-ui,sans-serif;border:0;border-radius:12px;min-width:42px;height:42px;padding:0 9px;white-space:nowrap;background:#eef2f7;color:#0f172a;touch-action:manipulation';
  function mk(tag, cssTxt, html) { var e = document.createElement(tag); if (cssTxt) e.style.cssText = cssTxt; if (html != null) e.innerHTML = html; return e; }
  function toast(m) {
    var t = document.getElementById('lsedT');
    if (!t) { t = mk('div', 'position:fixed;left:50%;bottom:18px;transform:translateX(-50%);z-index:' + (Z + 5) + ';background:rgba(15,23,42,.92);color:#fff;font:700 15px system-ui,sans-serif;padding:10px 18px;border-radius:14px;pointer-events:none;transition:opacity .3s;direction:rtl'); t.id = 'lsedT'; document.body.appendChild(t); }
    t.textContent = m; t.style.opacity = '1'; var ub = ui && ui.style.bottom; t.style.bottom = ub ? '' : '18px'; t.style.top = ub ? '14px' : ''; clearTimeout(t._t); t._t = setTimeout(function () { t.style.opacity = '0' }, 2600);
  }

  function buildUI() {
    cap = mk('div', 'position:fixed;top:0;right:0;bottom:0;left:0;z-index:' + Z + ';touch-action:none;background:rgba(0,0,0,.001)'); cap.id = 'lsedCap';
    box = mk('div', 'position:fixed;z-index:' + (Z + 1) + ';pointer-events:none;border:3px solid #2f8cff;border-radius:10px;box-shadow:0 0 0 3000px rgba(0,0,0,.25);display:none'); box.id = 'lsedBox';
    box.innerHTML = '<span style="position:absolute;right:-16px;bottom:-16px;width:30px;height:30px;border-radius:50%;background:#2f8cff;border:3px solid #fff;box-shadow:0 2px 8px rgba(0,0,0,.4)"></span>' +
      '<span style="position:absolute;left:-16px;top:-16px;width:30px;height:30px;border-radius:50%;background:#2f8cff;border:3px solid #fff;box-shadow:0 2px 8px rgba(0,0,0,.4)"></span>' +
      '<em id="lsedPct" style="position:absolute;top:-30px;right:0;font:800 14px system-ui;color:#fff;background:#2f8cff;border-radius:8px;padding:2px 8px;font-style:normal"></em>';
    ui = mk('div', 'position:fixed;left:50%;top:8px;transform:translateX(-50%);z-index:' + (Z + 2) + ';display:flex;flex-wrap:nowrap;justify-content:center;align-items:center;gap:5px;max-width:99vw;background:#fff;color:#0f172a;border-radius:18px;padding:7px 9px;box-shadow:0 12px 30px rgba(0,0,0,.4);direction:rtl;font:800 15px system-ui,sans-serif'); ui.id = 'lsedUI';
    document.body.appendChild(cap); document.body.appendChild(box); document.body.appendChild(ui);
    cap.addEventListener('pointerdown', down);
    cap.addEventListener('contextmenu', function (e) { e.preventDefault() });
    ['click', 'touchstart', 'touchmove', 'touchend'].forEach(function (n) { cap.addEventListener(n, function (e) { e.stopPropagation() }) });
  }
  function bar() {
    var h = [];
    if (!cur) h.push('<b style="padding:0 8px">✏️ المس أي شي في الشاشة تبي تعدّله</b>');
    else h.push('<button data-a="sm" style="' + B + '">－</button><button data-a="bg" style="' + B + '">＋</button>',
      '<button data-a="up" style="' + B + '" title="حدّد الجزء كامل">⬚ كامل</button>',
      '<span style="display:inline-flex;gap:3px"><button data-a="r" style="' + B + ';padding:0;min-width:40px">→</button><button data-a="u" style="' + B + ';padding:0;min-width:40px">↑</button><button data-a="d" style="' + B + ';padding:0;min-width:40px">↓</button><button data-a="l" style="' + B + ';padding:0;min-width:40px">←</button></span>',
      '<button data-a="op" style="' + B + '">◐ شفاف</button>',
      '<button data-a="h" style="' + B + '">' + ((load()[cur] || {}).h ? '👁 أظهر' : '🙈 أخفِ') + '</button>',
      '<button data-a="one" style="' + B + '">↺ أصله</button>');
    (window.LSED_extra || []).forEach(function (x, i) { h.push('<button data-x="' + i + '" style="' + B + '">' + x[0] + '</button>') });
    h.push('<button data-a="all" style="' + B + '">↺ رجّع الكل</button><button data-a="done" style="' + B + ';background:#2f8cff;color:#fff">تم ✓</button>');
    ui.innerHTML = h.join('');
    ui.querySelectorAll('button').forEach(function (b) {
      b.onpointerdown = function (e) { e.stopPropagation() };
      b.onclick = function (e) { e.stopPropagation(); act(b.dataset.a, b.dataset.x) };
    });
    place();
  }
  function place() {
    var el = cur && find(cur);
    if (!el) { box.style.display = 'none'; ui.style.top = '8px'; ui.style.bottom = ''; return; }
    var r = el.getBoundingClientRect();
    box.style.display = 'block';
    box.style.left = (r.left - 4) + 'px'; box.style.top = (r.top - 4) + 'px'; box.style.width = (r.width + 8) + 'px'; box.style.height = (r.height + 8) + 'px';
    var p = document.getElementById('lsedPct'); if (p) { p.textContent = Math.round(((load()[cur] || {}).s || 1) * 100) + '%'; p.style.top = r.top < 34 ? 'auto' : '-30px'; p.style.bottom = r.top < 34 ? '-30px' : ''; }
    // الشريط يروح بعيد عن الجزء المحدد عشان ما يغطيه
    if (r.top < 90 && r.bottom < innerHeight - 90) { ui.style.top = ''; ui.style.bottom = '8px'; } else { ui.style.bottom = ''; ui.style.top = '8px'; }
    var t = document.getElementById('lsedT'); if (t) { var ub = !!ui.style.bottom; t.style.bottom = ub ? '' : '18px'; t.style.top = ub ? '14px' : ''; }
  }

  /* نلقى الجزء اللي تحت الإصبع */
  var hitCss;
  function pick(x, y) {
    if (!hitCss) { hitCss = document.createElement('style'); hitCss.textContent = 'html.lsedHit *:not(#lsedCap):not(#lsedBox):not(#lsedUI):not(#lsedUI *){pointer-events:auto!important}html.lsedHit #lsedCap,html.lsedHit #lsedBox,html.lsedHit #lsedUI,html.lsedHit #lsDim{pointer-events:none!important}'; document.head.appendChild(hitCss); }
    var H = document.documentElement; H.classList.add('lsedHit');
    var list = document.elementsFromPoint ? document.elementsFromPoint(x, y) : [document.elementFromPoint(x, y)];
    H.classList.remove('lsedHit');
    var A = innerWidth * innerHeight;
    for (var i = 0; i < list.length; i++) {
      var e = list[i];
      if (!e || isOurs(e) || e === document.body || e === H || e.id === 'lsDim') continue;
      if (e.ownerSVGElement) { while (e.ownerSVGElement) e = e.ownerSVGElement; }
      var cs = getComputedStyle(e);
      if (cs.visibility === 'hidden' && !(load()[selOf(e)] || {}).h) continue;
      if (+cs.opacity === 0) continue;
      // نطلع لفوق لين نلقى شي له حجم يتلمس
      while (e.parentElement && e.parentElement !== document.body) { var r0 = e.getBoundingClientRect(); if (r0.width >= 22 && r0.height >= 18) break; e = e.parentElement; }
      var r = e.getBoundingClientRect();
      if (r.width * r.height > A * 0.8) continue; // الخلفية نفسها ما نحددها
      return e;
    }
    return null;
  }

  /* كم بكسل يتحرك الجزء على الشاشة لكل بكسل نعطيه (عشان التكبير حق الشاشة) */
  function ratio(el, sel) {
    var d = load(), v = d[sel] || {}, r0 = el.getBoundingClientRect();
    var t = Object.assign({}, v, { x: (v.x || 0) + 100, y: (v.y || 0) + 100 }); d[sel] = t; save(d); prep(el, sel); css();
    var r1 = el.getBoundingClientRect();
    d[sel] = v; save(d); css();
    var kx = (r1.left - r0.left) / 100, ky = (r1.top - r0.top) / 100;
    return { kx: Math.abs(kx) > 0.05 ? kx : 1, ky: Math.abs(ky) > 0.05 ? ky : 1 };
  }
  /* أول مرة نعدّل جزء: نجهّزه عشان الحركة تنطبق عليه صح */
  function prep(el, sel) {
    var d = load(), v = d[sel] || {};
    if (v._p) return;
    var cs = getComputedStyle(el);
    if (cs.display === 'inline') v.ib = 1;
    if (cs.position === 'static') v.rel = 1;
    var zi = parseInt(cs.zIndex, 10); v.zi = isNaN(zi) ? 5 : Math.max(5, zi);
    if (!hasProp) v.b = cs.transform;
    v._p = 1; d[sel] = v; save(d);
  }
  /* الأجزاء اللي ما تغيّر فيها شي نشيلها من الحفظ */
  function clean() { var d = load(), ch = 0; for (var k in d) { var v = d[k] || {}; if (!v.x && !v.y && (!v.s || v.s === 1) && !v.h && (v.o == null || v.o === 1)) { delete d[k]; ch = 1; } } if (ch) { save(d); css(); } }
  function upd(fn) { var d = load(), v = d[cur] || {}; fn(v); d[cur] = v; save(d); css(); place(); }
  function clamp(s) { return Math.max(0.3, Math.min(3, Math.round(s * 100) / 100)); }

  function act(a, x) {
    if (x != null) { var f = (window.LSED_extra || [])[+x]; stop(true); if (f) f[1](); return; }
    if (a === 'done') { stop(); return; }
    if (a === 'all') { if (!confirmTwice()) return; save({}); if (window.LSED_onReset) try { window.LSED_onReset() } catch (e) {} css(); cur = null; bar(); toast('رجعت الواجهة كلها مثل الأصل ✓'); return; }
    if (!cur) return;
    var el = find(cur); if (!el) { cur = null; bar(); return; }
    if (a === 'sm' || a === 'bg') { prep(el, cur); upd(function (v) { v.s = clamp((v.s || 1) + (a === 'bg' ? 0.05 : -0.05)) }); }
    else if (a === 'u' || a === 'd' || a === 'l' || a === 'r') {
      prep(el, cur); var k = ratio(el, cur), st = 4;
      upd(function (v) { if (a === 'u') v.y = Math.round((v.y || 0) - st / k.ky); if (a === 'd') v.y = Math.round((v.y || 0) + st / k.ky); if (a === 'l') v.x = Math.round((v.x || 0) - st / k.kx); if (a === 'r') v.x = Math.round((v.x || 0) + st / k.kx); });
    }
    else if (a === 'op') { upd(function (v) { var o = v.o == null ? 1 : v.o; o = o <= 0.3 ? 1 : Math.round((o - 0.25) * 100) / 100; v.o = o; }); toast('الشفافية: ' + Math.round(((load()[cur] || {}).o == null ? 1 : load()[cur].o) * 100) + '%'); }
    else if (a === 'h') { upd(function (v) { v.h = v.h ? 0 : 1 }); bar(); toast((load()[cur] || {}).h ? 'انخفى ✓ (يبان باهت وقت التعديل عشان تقدر ترجّعه)' : 'رجع يبان ✓'); }
    else if (a === 'one') { var d = load(); delete d[cur]; save(d); css(); place(); bar(); toast('رجع مثل الأصل'); }
    else if (a === 'up') {
      var p = el.parentElement;
      while (p && p !== document.body) { var r = p.getBoundingClientRect(), r2 = el.getBoundingClientRect(); if (r.width * r.height > innerWidth * innerHeight * 0.8) { p = null; break; } if (r.width > r2.width + 2 || r.height > r2.height + 2) break; p = p.parentElement; }
      if (!p || p === document.body) { toast('هذا أكبر جزء'); return; }
      cur = selOf(p); bar();
    }
  }
  var rq = 0;
  function confirmTwice() { if (Date.now() - rq < 3000) { rq = 0; return true; } rq = Date.now(); toast('اضغط «رجّع الكل» مرة ثانية للتأكيد'); return false; }

  /* اللمس: ضغطة تحدد، سحب يحرّك، إصبعين أو الدائرة يكبّر ويصغّر */
  var P = {}, g = null;
  function inBox(x, y) { if (!cur || box.style.display === 'none') return false; var r = box.getBoundingClientRect(); return x >= r.left - 10 && x <= r.right + 10 && y >= r.top - 10 && y <= r.bottom + 10; }
  function nearHandle(x, y) { var r = box.getBoundingClientRect(); return (Math.hypot(x - r.right, y - r.bottom) < 34) || (Math.hypot(x - r.left, y - r.top) < 34); }
  function down(e) {
    e.preventDefault(); e.stopPropagation();
    try { cap.setPointerCapture(e.pointerId) } catch (x) {}
    P[e.pointerId] = { x: e.clientX, y: e.clientY };
    var ids = Object.keys(P);
    if (ids.length === 2 && cur) { // إصبعين = تكبير
      var a = P[ids[0]], b = P[ids[1]], v = load()[cur] || {};
      g = { m: 'pinch', d0: Math.max(20, Math.hypot(a.x - b.x, a.y - b.y)), s0: v.s || 1 }; return;
    }
    if (ids.length > 1) return;
    var x = e.clientX, y = e.clientY;
    if (cur && nearHandle(x, y)) {
      var el = find(cur); prep(el, cur); var r = el.getBoundingClientRect(), cx = r.left + r.width / 2, cy = r.top + r.height / 2;
      g = { m: 'size', cx: cx, cy: cy, d0: Math.max(20, Math.hypot(x - cx, y - cy)), s0: (load()[cur] || {}).s || 1 }; return;
    }
    var inside = inBox(x, y);
    if (!inside) { var t = pick(x, y); if (!t) { cur = null; bar(); place(); return; } cur = selOf(t); bar(); }
    var el2 = find(cur); if (!el2) return;
    prep(el2, cur);
    var v2 = load()[cur] || {};
    g = { m: 'move', x0: x, y0: y, vx: v2.x || 0, vy: v2.y || 0, k: ratio(el2, cur), moved: false, inside: inside };
  }
  function move(e) {
    if (!on || !P[e.pointerId]) return;
    P[e.pointerId] = { x: e.clientX, y: e.clientY };
    if (!g) return;
    if (g.m === 'pinch') { var ids = Object.keys(P); if (ids.length < 2) return; var a = P[ids[0]], b = P[ids[1]]; var s = clamp(g.s0 * Math.hypot(a.x - b.x, a.y - b.y) / g.d0); upd(function (v) { v.s = s }); return; }
    if (g.m === 'size') { var s2 = clamp(g.s0 * Math.hypot(e.clientX - g.cx, e.clientY - g.cy) / g.d0); upd(function (v) { v.s = s2 }); return; }
    var dx = e.clientX - g.x0, dy = e.clientY - g.y0;
    if (!g.moved && Math.hypot(dx, dy) < 8) return;
    g.moved = true;
    upd(function (v) { v.x = Math.round(g.vx + dx / g.k.kx); v.y = Math.round(g.vy + dy / g.k.ky); });
  }
  function up(e) {
    if (!P[e.pointerId]) return;
    var wasG = g; delete P[e.pointerId];
    if (Object.keys(P).length) { g = null; return; }
    g = null;
    // ضغطة بدون سحب داخل الجزء المحدد = نحدد الشي اللي تحته بالضبط (أصغر)
    if (wasG && wasG.m === 'move' && !wasG.moved && wasG.inside) { var t = pick(e.clientX, e.clientY); if (t) { var s = selOf(t); if (s !== cur) { cur = s; bar(); } } }
    clean(); place();
  }

  function start() {
    if (on) return; on = true;
    hush(); if (ask) ask.style.display = 'none';
    document.querySelectorAll('.ov.show').forEach(function (o) { o.classList.remove('show') });
    if (!cap) buildUI();
    cap.style.display = ''; ui.style.display = 'flex'; document.documentElement.classList.add('lsedOn');
    cur = null; P = {}; g = null; bar(); css();
    toast('المس أي شي: اسحبه تحرّكه، وكبّره من الدائرة الزرقا أو بإصبعين');
    clearInterval(start._i); start._i = setInterval(function () { if (on) place() }, 400);
  }
  function stop(silent) {
    if (!on) return; on = false; cur = null; P = {}; g = null;
    cap.style.display = 'none'; box.style.display = 'none'; ui.style.display = 'none';
    document.documentElement.classList.remove('lsedOn'); clearInterval(start._i); clean(); css();
    if (!silent) toast('تم حفظ الواجهة ✓');
  }
  window.LSED = { start: start, stop: stop, css: css, isOn: function () { return on } };

  /* نوقف التعديل القديم حق الصفحة لو كان بيشتغل من نفس الضغطة الطويلة */
  function hush() { try { document.dispatchEvent(new PointerEvent('pointermove', { clientX: -9999, clientY: -9999, bubbles: true })); window.dispatchEvent(new PointerEvent('pointermove', { clientX: -9999, clientY: -9999 })); } catch (x) {} }
  /* الضغطة الطويلة ما تقفل الشاشة: يطلع زر صغير، واللي يبي التعديل يضغطه، وغيره يختفي لحاله والشاشة شغّالة */
  var ask;
  function offer() {
    hush();
    if (!ask) {
      ask = mk('button', 'position:fixed;left:50%;top:14px;transform:translateX(-50%);z-index:' + (Z + 3) + ';display:none;font:800 17px system-ui,sans-serif;border:0;border-radius:28px;height:56px;padding:0 26px;background:#2f8cff;color:#fff;box-shadow:0 10px 30px rgba(0,0,0,.5);white-space:nowrap;touch-action:manipulation', '✏️ افتح تعديل الواجهة');
      ask.id = 'lsedAsk'; document.body.appendChild(ask);
      ['pointerdown', 'touchstart'].forEach(function (n) { ask.addEventListener(n, function (e) { e.stopPropagation() }, { passive: true }) });
      ask.onclick = function (e) { e.stopPropagation(); ask.style.display = 'none'; start(); };
    }
    ask.style.display = 'block'; clearTimeout(ask._t); ask._t = setTimeout(function () { ask.style.display = 'none' }, 4000);
  }

  /* ضغطة طويلة على مكان فاضي في الشاشة = نعرض التعديل */
  function longPress() {
    var t = null, x0 = 0, y0 = 0;
    var bad = 'button,a,input,select,textarea,iframe,video,[onclick],[data-dock],[data-go],.tap,.dk-b,.ytHost,.ov,[role=button],#spl,#dk,#dock,.dk,.dock';
    addEventListener('pointerdown', function (e) {
      if (on || e.isPrimary === false) return;
      var tg = e.target; if (!tg || !tg.closest || tg.closest(bad) || isOurs(tg)) return;
      if (document.querySelector('.ov.show')) return;
      try { if (getComputedStyle(tg).cursor === 'pointer') return; } catch (x) {}
      x0 = e.clientX; y0 = e.clientY; clearTimeout(t); t = setTimeout(function () { t = null; offer(); }, 600);
    }, true);
    addEventListener('pointermove', function (e) { if (t && Math.hypot(e.clientX - x0, e.clientY - y0) > 12) { clearTimeout(t); t = null; } }, true);
    ['pointerup', 'pointercancel'].forEach(function (n) { addEventListener(n, function () { clearTimeout(t); t = null; }, true) });
  }

  function init() {
    css(); longPress();
    addEventListener('pointermove', move, true);
    addEventListener('pointerup', up, true); addEventListener('pointercancel', up, true);
    addEventListener('resize', function () { if (on) place() });
    // لما تتغير الواجهة نطبّق تعديلاتها هي
    setInterval(function () { var k = pageKey(); if (k !== last) { last = k; if (on) stop(true); css(); } }, 1000);
    if (/lsedit/.test(location.hash)) { try { history.replaceState(null, '', location.pathname) } catch (e) {} setTimeout(start, 900); }
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
})();
