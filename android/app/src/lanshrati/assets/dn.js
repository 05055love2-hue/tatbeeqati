/* لانشراتي: نهاري وليلي لكل الواجهات من زر واحد في الإعدادات • برمجة أبو نواف
   LS_set.dn: def = كل واجهة بلونها الأصلي، day = نهاري، night = ليلي، auto = نهاري من الشروق إلى المغرب وليلي بعده
   - الواجهات اللي عندها نهاري وليلي من نفسها (الصفاء، الزجاج، الجبل، مشغّلي، فخامة، سيارتي): نضبط خيارها هي، وتقدر تغيّره من داخلها بعدين
   - الواجهات اللي لها صفحة بلون واحد: كلاس dnD أو dnN على الصفحة، وألوانها في نفس ملفها
   - واجهات الصفحة الرئيسية: ندوّر ألوانها وقت الرسم ونحفظ الأصل، فترجع مثل ما كانت بالضبط */
(function () {
  if (window.LNDN) return;
  var H = document.documentElement, subs = [], last;
  function J(k, d) { try { var v = localStorage.getItem(k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }
  function mode() { var m = (J('LS_set', {}) || {}).dn; return m === 'day' || m === 'night' || m === 'auto' ? m : 'def'; }
  function sunUp() {
    var l = J('L_loc', null) || [24.71, 46.68], d = new Date(), rad = Math.PI / 180, lat = +l[0], lon = +l[1];
    var g = 2 * Math.PI / 365 * (Math.floor((d - new Date(d.getFullYear(), 0, 0)) / 864e5) - 1);
    var eq = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g) - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g));
    var dec = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g) + 0.000907 * Math.sin(2 * g);
    var ha = Math.acos(Math.cos(90.833 * rad) / (Math.cos(lat * rad) * Math.cos(dec)) - Math.tan(lat * rad) * Math.tan(dec)) / rad;
    var tz = -d.getTimezoneOffset(), m = d.getHours() * 60 + d.getMinutes(), r = 720 - 4 * (lon + ha) - eq + tz, s = 720 - 4 * (lon - ha) - eq + tz;
    if (isNaN(r)) { r = 360; s = 1080; }
    return m >= r && m < s;
  }
  function day() { var m = mode(); return m === 'def' ? null : m === 'auto' ? sunUp() : m === 'day'; }
  function check() {
    var d = day(); if (d === last) return; last = d;
    H.classList.toggle('dnD', d === true); H.classList.toggle('dnN', d === false);
    subs.forEach(function (f) { try { f(d); } catch (e) {} });
  }

  /* خيار كل واجهة عندها نهاري وليلي من نفسها: [المفتاح، القيمة للنهاري، لليلي، للتلقائي] */
  var OWN = [
    ['SF_mode', '1', '2', '0'], ['ZJ_mode', '"day"', '"night"', '"auto"'],
    ['m_dn', 'day', 'off', 'auto'], ['f_night', 'day', 'night', '1']
  ];
  function raw(k, v) { try { if (v === null || v === undefined) localStorage.removeItem(k); else localStorage.setItem(k, v); } catch (e) {} }
  function cur(k) { try { return localStorage.getItem(k); } catch (e) { return null; } }
  function own(m, was) {
    var K = ['JB_auto', 'JB_pal', 'm_theme'].concat(OWN.map(function (o) { return o[0]; })), sy = J('sayarati', null) || {};
    if (was === 'def' && m !== 'def') { /* نحفظ اختياراتك قبل، عشان «الأصلي» يرجّعها */
      var b = { sy: sy.theme || 'auto' }; K.forEach(function (k) { b[k] = cur(k); }); raw('LS_dnBak', JSON.stringify(b));
    }
    if (m === 'def') {
      var o = J('LS_dnBak', null); if (!o) return;
      K.forEach(function (k) { raw(k, o[k]); }); sy.theme = o.sy; raw('sayarati', JSON.stringify(sy)); raw('LS_dnBak', null); return;
    }
    var i = m === 'day' ? 1 : m === 'night' ? 2 : 3;
    OWN.forEach(function (r) { raw(r[0], r[i]); });
    if (cur('m_theme') === 'T-day' && m !== 'day') raw('m_theme', ''); /* ثيم «النهاري» في مشغّلي ما يصير ليلي */
    sy.theme = m; raw('sayarati', JSON.stringify(sy));
    var pal = +(cur('JB_pal') || 0), li = +(cur('JB_lastLight') || 0);
    if (pal !== 4) { li = pal; raw('JB_lastLight', String(pal)); }
    raw('JB_auto', m === 'auto' ? 'true' : 'false'); raw('JB_pal', m === 'night' ? '4' : String(li));
  }

  /* ---------- الألوان ---------- */
  function hsl(r, g, b) {
    r /= 255; g /= 255; b /= 255; var a = Math.max(r, g, b), i = Math.min(r, g, b), l = (a + i) / 2, d = a - i, h = 0, s = 0;
    if (d) { s = l > .5 ? d / (2 - a - i) : d / (a + i); h = a === r ? (g - b) / d + (g < b ? 6 : 0) : a === g ? (b - r) / d + 2 : (r - g) / d + 4; h /= 6; }
    return [h, s, l];
  }
  function rgb(h, s, l) {
    function f(n) { var k = (n + h * 12) % 12, a = s * Math.min(l, 1 - l); return Math.round(255 * (l - a * Math.max(-1, Math.min(k - 3, 9 - k, 1)))); }
    return [f(0), f(8), f(4)];
  }
  function lum(c) { function f(v) { v /= 255; return v <= .03928 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4); } return .2126 * f(c[0]) + .7152 * f(c[1]) + .0722 * f(c[2]); }
  function parse(t) {
    var m = /^#([0-9a-f]{3,8})$/i.exec(t), x;
    if (m) { x = m[1]; if (x.length < 6) x = x.replace(/./g, '$&$&'); return [parseInt(x.substr(0, 2), 16), parseInt(x.substr(2, 2), 16), parseInt(x.substr(4, 2), 16), x.length > 6 ? parseInt(x.substr(6, 2), 16) / 255 : 1]; }
    m = /^rgba?\(([^)]+)\)$/i.exec(t); if (!m) return null;
    x = m[1].split(/[\s,\/]+/).map(parseFloat); return [x[0], x[1], x[2], x[3] === undefined ? 1 : x[3]];
  }
  var RX = /#[0-9a-f]{3,8}\b|rgba?\([^)]*\)/gi;
  function out(c, a) { return a >= 1 ? 'rgb(' + c.join(',') + ')' : 'rgba(' + c.join(',') + ',' + (+a.toFixed(3)) + ')'; }
  /* يبدّل كل الألوان في القيمة، ويرجّع القيمة ومتوسط الأصل ومتوسط الجديد */
  function map(v, fn) {
    var o = [0, 0, 0, 0], n = [0, 0, 0, 0], cnt = 0;
    var s = String(v).replace(RX, function (t) {
      var c = parse(t); if (!c || isNaN(c[0])) return t;
      var r = c[3] > 0 ? fn(c, hsl(c[0], c[1], c[2])) : [c[0], c[1], c[2], 0]; cnt++;
      for (var i = 0; i < 3; i++) { o[i] += c[i] * c[3]; n[i] += r[i] * r[3]; } o[3] += c[3]; n[3] += r[3];
      return out([r[0], r[1], r[2]], r[3]);
    });
    function av(x) { return x[3] ? [x[0] / x[3], x[1] / x[3], x[2] / x[3], x[3] / cnt] : null; }
    return { v: s, o: av(o), n: av(n) };
  }
  function over(c, base) { return c ? [0, 1, 2].map(function (i) { return c[i] * c[3] + base[i] * (1 - c[3]); }) : base; }

  /* خلفية عنصر. d = عمقه: 0 الشاشة كلها، 1 بطاقة، 2 وفوق = داخل البطاقة */
  function bgFn(D, d) {
    return function (c, q) {
      var h = q[0], s = q[1], l = q[2], a = c[3], r;
      if (D) {
        if (d && s > .55 && l > (LIGHT[TH] ? .25 : .45) && (l < .62 || LIGHT[TH] && l < .9)) return [c[0], c[1], c[2], a];   /* لون قوي يبقى */
        if (a < .5 && l > .75) return [255, 255, 255, d ? Math.min(.75, .42 + a) : a];            /* زجاج أبيض خفيف */
        if (l >= .5 && d) return a < .5 ? [c[0], c[1], c[2], a] : l > .85 && s < .5 || s < .12 ? [30, 44, 72, a] : (r = rgb(h, Math.min(s, .72), Math.min(l, .4)), [r[0], r[1], r[2], a]); /* زر فاتح يصير غامق */
        l = d === 0 ? .92 - l * .16 : d === 1 ? .985 - l * .06 : .94 - l * .12;
        r = rgb(h, Math.min(s, .6) * .8, l); return [r[0], r[1], r[2], a < 1 ? Math.max(a, .72) : 1];
      }
      if (a < .5 && l > .75) return [c[0], c[1], c[2], a * .4];
      if (l < .22) return [c[0], c[1], c[2], a];
      l = d === 0 ? (s > .4 && l < .85 ? l * .34 : .06 + (1 - l) * .08) : l > .85 ? (d === 1 ? .13 : .2) : Math.min(.25, l * .42);
      r = rgb(h, Math.min(s, s < .3 ? .22 : .7), l); return [r[0], r[1], r[2], a];
    };
  }
  function lineFn(D) { return function (c, q) { if (q[1] > .45 && q[2] < .8 && q[2] > .3) { var r = rgb(q[0], q[1] * .8, D ? .5 : .35); return [r[0], r[1], r[2], c[3] * (D ? .45 : .8)]; } return D ? [24, 44, 86, .15] : [255, 255, 255, .12]; }; }
  /* كتابة وأيقونات: نشوف خلفيتها الأصلية والجديدة، وإذا انقلبت نقلب لونها */
  function inkFn(x) {
    var o = lum(x.o) > .4, n = lum(x.n) > .36;
    return function (c, q) {
      var h = q[0], s = q[1], l = q[2], r;
      if (o === n) { if (!n && lum(x.n) < .2 && lum(c) < .04 && lum(x.o) > .06) return [244, 247, 252, c[3]]; return c; }
      if (n) {
        if (l < .5 && s < .7) l = 1 - l * .72;                                    /* خط خافت يبقى خافت */
        else if (s > .4 && l < .93) { l = h > .08 && h < .52 ? .27 : .4; s = Math.min(s, .85); }
        else { l = l > .88 ? .13 : .34; s = .38; if (q[1] < .2) h = .61; }
        r = rgb(h, s, l); return [r[0], r[1], r[2], c[3] < .35 ? c[3] * 1.5 : c[3] < 1 ? Math.max(c[3], .62) : 1];
      }
      if (s > .4 && l > .2) { r = rgb(h, s, .72); return [r[0], r[1], r[2], c[3]]; }
      return l < .32 ? [238, 242, 250, c[3]] : [186, 196, 214, c[3]];
    };
  }

  /* ---------- الدهان ---------- */
  var root = null, D = null;
  var SHAPE = /^(circle|rect|ellipse|polygon)$/i;
  function put(e, k, orig, neu, attr) {
    var t = e.__dn || (e.__dn = {});
    if (attr) { if (neu !== orig) e.setAttribute(k, neu); t[k] = [orig, e.getAttribute(k), 1]; }
    else { if (neu !== orig) e.style[k] = neu; t[k] = [orig, e.style[k], 0]; }
  }
  /* اللون الأصلي: لو الواجهة غيّرته من بعدنا ناخذ الجديد حقها */
  function orig(e, k, attr) { var v = attr ? e.getAttribute(k) : e.style[k], t = e.__dn && e.__dn[k]; return t && t[1] === v ? t[0] : v; }
  function skip(e) { return e.hasAttribute('data-lmap') || /^(IFRAME|CANVAS|IMG|VIDEO)$/.test(e.nodeName) || e.id === 'lnSwitch'; }
  function one(e, p) {
    var s = e.style, x = { o: p.o, n: p.n, d: p.d, c: p.c }, v, r, ink, svg = e.namespaceURI !== 'http://www.w3.org/1999/xhtml';
    if (e.classList && e.classList.contains('ytEmpty') && !e.dataset.c0) e.dataset.c0 = orig(e, 'color') || '#fff';
    if (e.classList && e.classList.contains('ytHost') && !e.dataset.bg) e.dataset.bg = orig(e, 'background') || '-';
    if (svg) {
      /* مسار كبير معبّى (جبال، كثبان) نعامله كخلفية مو كأيقونة */
      var sv = e.ownerSVGElement, vb = sv && sv.viewBox && sv.viewBox.baseVal, shape = SHAPE.test(e.nodeName) || !!(vb && vb.width > 500 && e.nodeName === 'path');
      ['fill', 'stroke', 'stop-color'].forEach(function (k) {
        v = orig(e, k, 1); if (!v || v === 'none' || v.indexOf('url') === 0) return;
        if (k === 'stop-color' || (k === 'fill' && shape)) {
          var tiny = shape && +(e.getAttribute('r') || 99) < 12;
          r = tiny ? map(v, inkFn(x)) : map(v, bgFn(D, Math.max(1, p.d))); put(e, k, v, r.v, 1);
          if (!tiny && k === 'fill' && r.o && e.nodeName !== 'path') { p.o = over(r.o, p.o); p.n = over(r.n, p.n); }      /* الكتابة بعد الدائرة تكون فوقها */
        } else put(e, k, v, map(v, inkFn(x)).v, 1);
      });
    }
    v = orig(e, 'background');
    if (v && v !== 'none' && v !== 'transparent') {
      if (v.indexOf('url(') >= 0) {
        if (p.d === 0) { /* خلفية من صورك: نبدّل الطبقة الغامقة بفاتحة عشان الكتابة تبان */
          put(e, 'background', v, v.replace(/rgba?\(0, 0, 0(, [\d.]+)?\)/g, D ? 'rgba(255,255,255,.7)' : 'rgba(4,8,18,.55)'));
          x.o = [20, 24, 34]; x.n = D ? [232, 238, 246] : [14, 18, 28];
        } else { x.keep = 1; put(e, 'background', v, v); }
      } else { r = map(v, bgFn(D, p.d)); put(e, 'background', v, r.v); if (r.o) { x.o = over(r.o, p.o); x.n = over(r.n, p.n); } if (r.o && r.o[3] > .15) x.d = p.d + 1; }
    }
    if (p.d === 0 && x.d === 0) x.d = 1;
    ink = inkFn(x);
    v = orig(e, 'color'); if (v && v !== 'inherit') { x.c = v; put(e, 'color', v, x.keep ? v : map(v, ink).v); }
    else if (x.o !== p.o || x.keep) put(e, 'color', '', x.keep ? x.c : map(x.c, ink).v); /* الكتابة الموروثة تتبع خلفية العنصر نفسه */
    ['borderTopColor', 'borderRightColor', 'borderBottomColor', 'borderLeftColor'].forEach(function (k) { v = orig(e, k); if (v && v !== 'transparent' && v !== 'initial') put(e, k, v, map(v, D || lum(x.o) > .3 ? lineFn(D) : function (c) { return c; }).v); });
    if ((v = orig(e, 'boxShadow')) && v !== 'none' && D) put(e, 'boxShadow', v, '0 8px 22px rgba(30,56,104,.13)');
    if ((v = orig(e, 'textShadow')) && v !== 'none' && D) put(e, 'textShadow', v, 'none');
    e.__dnx = x; return x;
  }
  /* عنصر منسوخ من عنصر ملوّن (مثل زر لانشراتي في الشريط): ناخذ الأصل من اللي انتسخ منه */
  function twin(e) {
    if (e.__dn || !e.hasAttribute('dn')) return;
    for (var q = e.previousElementSibling; q; q = q.previousElementSibling) if (q.hasAttribute('dn') && q.style.background === e.style.background && q.nodeName === e.nodeName && q.childElementCount === e.childElementCount) { (function cp(a, b) { if (!a || !b || a.nodeName !== b.nodeName) return; if (a.__dn) { b.__dn = {}; for (var k in a.__dn) b.__dn[k] = a.__dn[k].slice(); } for (var i = 0; i < b.children.length; i++) cp(a.children[i], b.children[i]); })(q, e); return; }
  }
  function walk(e, p) {
    if (e.nodeType !== 1 || skip(e) || (e.nodeName === 'svg' && e.closest('[data-lnbtn]'))) return; /* شعار لانشراتي يبقى بألوانه */
    twin(e); if (e.hasAttribute('data-dock') || e.hasAttribute('data-lnbtn')) e.setAttribute('dn', '');
    var x = one(e, p); if (x.keep) return;
    if (/^svg$/i.test(e.nodeName)) x = { o: x.o, n: x.n, d: x.d, c: x.c };
    for (var c = e.firstElementChild; c; c = c.nextElementSibling) walk(c, x);
  }
  function restore(e) {
    var A = e.querySelectorAll('*');
    for (var i = 0; i < A.length; i++) { var t = A[i].__dn; if (t) for (var k in t) { if (t[k][2]) { if (A[i].getAttribute(k) === t[k][1]) A[i].setAttribute(k, t[k][0]); } else if (A[i].style[k] === t[k][1]) A[i].style[k] = t[k][0]; } A[i].__dn = A[i].__dnx = null; }
  }
  function base() { return { o: D ? [10, 14, 24] : [240, 240, 240], n: D ? [236, 241, 248] : [14, 18, 28], d: 0, c: '#fff' }; }
  function skipAll() { return !root.firstElementChild || (D ? LIGHT[TH] === 2 : !LIGHT[TH] && TH !== 'haval') || (TH === 'haval' && (J('L_hvPal', '') === 'day') === D); }
  /* الواجهات الفاتحة أو الملوّنة أصلاً: هي اللي تتغير بالليل. والغامقة ليلها هو لونها الأصلي */
  var LIGHT = { lanshari: 1, pearl: 2, mosaic: 2, harir: 2, ghurub: 2 }, TH = ''; /* 2 = نهارها هو لونها الأصلي */
  var mo = null, busy = false;
  function all() {
    if (!root) return; busy = true; TH = J('L_theme', '');
    try { restore(root); H.classList.toggle('dnP', false);
      if (D !== null && !skipAll()) { H.classList.add('dnP'); for (var c = root.firstElementChild; c; c = c.nextElementSibling) walk(c, base()); } } catch (e) { try { restore(root); } catch (z) {} }
    if (mo) mo.takeRecords(); busy = false;
  }
  function changed(ms) {
    if (busy || D === null || skipAll()) return;
    var L = [];
    for (var i = 0; i < ms.length; i++) {
      var m = ms[i], t = m.target;
      if (m.type === 'childList') {
        if (t === root) { all(); return; }
        for (var j = 0; j < m.addedNodes.length; j++) if (m.addedNodes[j].nodeType === 1 && L.indexOf(t) < 0) L.push(t);
      } else {
        var r = t.__dn, k = m.attributeName, hit = !r;
        if (k === 'style') { hit = ['background', 'color', 'boxShadow', 'textShadow', 'borderTopColor'].some(function (p) { var v = t.style[p]; return v && !(r && r[p] && r[p][1] === v) || !v && r && r[p] && r[p][1]; }); }
        else hit = !(r && r[k] && r[k][1] === t.getAttribute(k));
        if (hit && L.indexOf(t) < 0) L.push(t);
      }
    }
    if (!L.length) return; busy = true;
    try {
      L.forEach(function (e) {
        if (!root.contains(e) || L.some(function (q) { return q !== e && q.contains(e); })) return;
        var p = e.parentElement; for (var q = e; q && q !== root; q = q.parentElement) if (skip(q)) return;
        while (p && !p.__dnx && p !== root) p = p.parentElement;
        var x = p && p !== root ? p.__dnx : base(); if (x.keep) return;
        walk(e, { o: x.o, n: x.n, d: x.d, c: x.c });
      });
    } catch (e) {}
    mo.takeRecords(); busy = false;
  }
  function screen_(e) { /* الصفحة الرئيسية بس */
    root = e; D = last === undefined ? day() : last;
    mo = new MutationObserver(changed);
    mo.observe(root, { childList: true, subtree: true, attributes: true, attributeFilter: ['style', 'fill', 'stroke'] });
    subs.push(function (d) { D = d; all(); }); all();
  }

  window.LNDN = {
    mode: mode, day: day, on: function (f) { subs.push(f); }, screen: screen_,
    set: function (m) { var w = mode(); if (w === m) return; own(m, w); var s = J('LS_set', {}) || {}; s.dn = m; raw('LS_set', JSON.stringify(s)); check(); },
    /* درجة فاتحة أو غامقة من نفس اللون */
    tone: function (hex, l, k) { var c = parse(hex), q = hsl(c[0], c[1], c[2]); return out(rgb(q[0], Math.min(1, q[1] * (k || 1)), l), 1); }
  };
  check(); setInterval(check, 30000);
  document.addEventListener('visibilitychange', function () { if (!document.hidden) check(); });
})();
