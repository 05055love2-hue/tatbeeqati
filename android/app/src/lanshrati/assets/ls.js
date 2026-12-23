/* إعدادات لانشراتي العامة: تشتغل على كل اللانشرات • برمجة أبو نواف */
(function () {
  if (window.__ls) return; window.__ls = 1;
  var DEF = { night: 'off', nightLvl: 'low', icon: 'mid', zoom: 'auto' };
  function get() { try { return Object.assign({}, DEF, JSON.parse(localStorage.getItem('LS_set') || '{}')) } catch (e) { return Object.assign({}, DEF) } }
  window.LS_get = get;
  // مرة وحدة: نطفي التخفيف الليلي عشان الشاشة تكون منوّرة (يقدر يرجّعه من الإعدادات)
  try { if (!localStorage.getItem('LS_mig1')) { var m = get(); m.night = 'off'; m.nightLvl = 'low'; localStorage.setItem('LS_set', JSON.stringify(m)); localStorage.setItem('LS_mig1', '1') } } catch (e) {}
  window.LS_set = function (k, v) { var s = get(); s[k] = v; try { localStorage.setItem('LS_set', JSON.stringify(s)) } catch (e) {} apply(); };

  /* وقت الشروق والمغرب حسب مكانك */
  function sunTimes(d, lat, lon) {
    var rad = Math.PI / 180, day = Math.floor((d - new Date(d.getFullYear(), 0, 0)) / 864e5);
    var g = 2 * Math.PI / 365 * (day - 1);
    var eq = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g) - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g));
    var dec = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g) + 0.000907 * Math.sin(2 * g) - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g);
    var ha = Math.acos(Math.cos(90.833 * rad) / (Math.cos(lat * rad) * Math.cos(dec)) - Math.tan(lat * rad) * Math.tan(dec)) / rad;
    var tz = -d.getTimezoneOffset();
    return { rise: 720 - 4 * (lon + ha) - eq + tz, set: 720 - 4 * (lon - ha) - eq + tz };
  }
  function loc() {
    var l = null;
    try { l = JSON.parse(localStorage.getItem('L_loc') || 'null') } catch (e) {}
    return l ? [+l[0], +l[1]] : [24.71, 46.68];
  }
  function isNight() {
    var d = new Date(), l = loc(), t = sunTimes(d, l[0], l[1]), m = d.getHours() * 60 + d.getMinutes();
    return m >= t.set || m < t.rise;
  }

  /* الوضع الليلي حسب الساعة اللي تختارها */
  function byTime(s) {
    var h = new Date().getHours(), a = +s.nightOn, b = +s.nightOff;
    if (isNaN(a)) a = 19; if (isNaN(b)) b = 6;
    return a > b ? (h >= a || h < b) : (h >= a && h < b);
  }
  var dim, styleEl, obs, busy = false;
  function ensure() {
    if (!document.body) return false;
    if (!dim) {
      dim = document.createElement('div');
      dim.id = 'lsDim';
      dim.style.cssText = 'position:fixed;top:0;right:0;bottom:0;left:0;background:#000;pointer-events:none;z-index:' + (window.__lsOwnZoom ? 15 : 2147483000) + ';opacity:0;transition:opacity 1.5s';
      // في لانشراتي نفسه: التخفيف على الواجهة بس، والإعدادات ومركز الواجهات تبقى فاتحة وواضحة
      document.body.appendChild(dim);
    }
    if (!styleEl) { styleEl = document.createElement('style'); styleEl.id = 'lsStyle'; document.head.appendChild(styleEl); }
    return true;
  }

  /* حجم الأيقونات: نكبّر الأيقونات والصور الصغيرة بدون ما نخرّب ترتيب الشاشة */
  var ICON = { small: 0.85, mid: 1, big: 1.22 };
  function scaleIcons(f) {
    if (busy) return;
    if (f === 1 && !document.querySelector('[data-ls-i]')) return; /* الحجم العادي: ما فيه شي نغيّره */
    busy = true;
    var els = document.querySelectorAll('svg,img,.ic,i');
    for (var i = 0; i < els.length; i++) {
      var e = els[i];
      if (e.closest && (e.closest('#lnSwitch') || e.closest('.ov') || e.closest('.ytHost') || e.closest('iframe'))) continue;
      var r = e.getBoundingClientRect();
      if (!r.width || r.width > 90 || r.height > 90) continue; // الأيقونات بس، مو الصور الكبيرة
      if (f === 1) { if (e.dataset.lsI) { e.style.transform = e.dataset.lsT || ''; delete e.dataset.lsI } continue }
      if (!e.dataset.lsI) { e.dataset.lsI = '1'; e.dataset.lsT = e.style.transform || '' }
      e.style.transform = (e.dataset.lsT ? e.dataset.lsT + ' ' : '') + 'scale(' + f + ')';
    }
    setTimeout(function () { busy = false }, 50);
  }

  function apply() {
    if (!ensure()) return;
    var s = get();
    // الوضع الليلي
    var on = s.night === 'on' || (s.night === 'auto' && isNight()) || (s.night === 'time' && byTime(s));
    var lv = { low: 0.15, mid: 0.27, high: 0.42 }[s.nightLvl] || 0.15;
    dim.style.opacity = on ? lv : 0;
    document.documentElement.classList.toggle('lsNight', on);
    // تكبير الواجهة
    var auto = s.zoom === 'auto' || !s.zoom;
    var z = auto ? 1 : Math.max(70, Math.min(130, +s.zoom || 100)) / 100;
    document.documentElement.style.zoom = window.__lsOwnZoom ? '' : (z === 1 ? '' : z);
    if (window.__lsOwnZoom) window.__lsOwnZoom(z, auto);
    // الأيقونات
    scaleIcons(ICON[s.icon] || 1);
  }
  window.LS_apply = apply;

  /* لو انتهى الاشتراك أو التجربة نرجع لصفحة لانشراتي الرئيسية */
  function guard() {
    var u = 0; try { u = +JSON.parse(localStorage.getItem('L_until') || '0') } catch (e) {}
    var h = 0; try { h = Math.max(+JSON.parse(localStorage.getItem('L_hwm') || '0') || 0, +JSON.parse(localStorage.getItem('L_srvNow') || '0') || 0) } catch (e) {}
    var now = Math.max(Date.now(), h); /* التاريخ لو رجع لورا ما يمدد الاشتراك */
    if (u && now > u && !/\/index\.html$/.test(location.pathname.replace(/\/o\/[^/]+\/index\.html$/, '/x')) ) {
      var root = location.pathname.indexOf('/o/') >= 0 ? '../../index.html' : 'index.html';
      location.replace(root);
    }
  }
  function start() {
    guard(); setInterval(guard, 60000);
    apply();
    setInterval(apply, 60000);
    if (window.MutationObserver) {
      var t; obs = new MutationObserver(function () { if (busy) return; clearTimeout(t); t = setTimeout(function () { scaleIcons(ICON[get().icon] || 1) }, 400) });
      obs.observe(document.body, { childList: true, subtree: true });
    }
    document.addEventListener('visibilitychange', function () { if (!document.hidden) apply() });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();

/* ⚡ سلاسة: وقت ما تسحب أو تلمس الشاشة، نوقف الحركات الزخرفية لحظة عشان السحب يكون ناعم، وترجع بعدها • برمجة أبو نواف */
(function () {
  if (window.__lsPerf) return; window.__lsPerf = 1;
  try {
    var st = document.createElement('style');
    st.textContent = 'html.lsbusy *,html.lsbusy *:before,html.lsbusy *:after{animation-play-state:paused!important}';
    (document.head || document.documentElement).appendChild(st);
  } catch (e) {}
  var t = 0, H = document.documentElement;
  window.LS_BUSY = false;
  function on() {
    if (!window.LS_BUSY) { window.LS_BUSY = true; H.classList.add('lsbusy'); }
    clearTimeout(t);
    t = setTimeout(function () { window.LS_BUSY = false; H.classList.remove('lsbusy'); }, 350);
  }
  ['touchmove', 'scroll', 'wheel'].forEach(function (e) { document.addEventListener(e, on, { passive: true, capture: true }); });
  // الصور تنفك في الخلفية بدل ما توقف الشاشة
  try {
    var fix = function (r) { (r.querySelectorAll ? r.querySelectorAll('img:not([decoding])') : []).forEach(function (i) { i.decoding = 'async'; }); };
    fix(document);
    new MutationObserver(function (m) { m.forEach(function (x) { x.addedNodes.forEach(function (n) { if (n.nodeType === 1) { if (n.tagName === 'IMG' && !n.hasAttribute('decoding')) n.decoding = 'async'; else fix(n); } }); }); })
      .observe(document.documentElement, { childList: true, subtree: true });
  } catch (e) {}
})();

/* الواجهات اللي لها صفحة خاصة (هادي، الجو، فخامة…): تقول لموقع أبو نواف إنها شغالة وأي واجهة، مرة باليوم • برمجة أبو نواف */
(function () {
  var A = window.Android; if (!A || !A.deviceId) return;
  setTimeout(function () {
    if (typeof window.pingInstall === 'function') return; // الصفحة الرئيسية ترسل بنفسها
    function g(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v) } catch (e) { return d } }
    function s(k, v) { try { localStorage.setItem('L_' + k, JSON.stringify(v)) } catch (e) {} }
    var dev = A.deviceId(); if (dev === 'VETW5XPWJZ' || dev === '624VRCV7DR') return;
    var d = new Date().toISOString().slice(0, 10), th = g('theme', ''), L = g('lic', null);
    var lc = L && L.code || ''; if (g('pingDay', '') === d && g('pingTh', '') === th && g('pingCode', '') === lc) return;
    var sub = L && L.dev === dev && new Date(L.exp + 'T23:59:59').getTime() >= Date.now() ? 1 : 0;
    fetch('https://tatbeeqati-app.pages.dev/api/installs', { method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ dev: dev, ver: A.version ? A.version() : '', sub: sub, th: th, code: L && L.code || '', inst: g('inst', ''), model: (/Android [^;)]*;\s*([^;)]*?)(?:\s+Build\/|\))/.exec(navigator.userAgent || '') || ['', ''])[1].trim().slice(0, 40) }) }) /* inst: بدونها حماية «كود واحد = شاشة وحدة» ما كانت تشتغل في الواجهات اللي لها صفحة خاصة */
      .then(function (r) { return r.ok ? r.json() : null }).then(function (j) {
        if (!j) return; s('pingDay', d); s('pingTh', th); s('pingCode', lc); if (j.first) s('srvFirst', j.first);
        if (j.now) { s('srvNow', +j.now); if ((+g('hwm', 0) || 0) > +j.now + 2 * 864e5) s('hwm', +j.now); } // وقت الموقع هو الصح
        if (!j.revoked && L && j.exp && L.exp !== j.exp) { L.exp = j.exp; s('lic', L); var nu = new Date(j.exp + 'T23:59:59').getTime(); s('until', nu); }
        if (j.revoked && L) { s('lic', null); s('until', 1); location.replace(location.pathname.indexOf('/o/') >= 0 ? '../../index.html#pick' : 'index.html#pick') }
      }).catch(function () {});
  }, 9000);
})();


/* 🖥️ إعدادات الشاشة: تحريك الواجهة وهوامش الحواف، السطوع، الشاشة منوّرة، التباين، تباعد الأزرار، تقريب الخلفية، سبات الشاشة، والسحب للصوت والإضاءة • برمجة أبو نواف */
(function () {
  if (window.__lsScr) return; window.__lsScr = 1;
  var D = { sbX: 0, sbY: 0, sbM: 0, sbScope: 'all', bright: -1, keep: false, hc: false, dockGap: 0, wpZoom: 100,
    slp: 0, slpMode: '', slpClr: '#ffffff', slpBg: 'black', slpDim: 0.55, slpImgDim: 0.58, slpDate: true, slpSize: 'm', slpPos: 'c', slpFace: 'digital',
    slpLogo: false, slpSide: 'none', slpRot: 60, slpNote: '', slpTapIn: false, slpTapOut: 'one', swVol: false, swBr: false };
  function raw() { var s = {}; try { s = JSON.parse(localStorage.getItem('LS_set') || '{}') || {} } catch (e) {} return s; }
  function get() { var s = raw(); for (var k in D) if (!(k in s)) s[k] = D[k]; return s; }
  function put(k, v) { var s = raw(); s[k] = v; try { localStorage.setItem('LS_set', JSON.stringify(s)) } catch (e) {} }
  function R() { return window.RUN || null; }
  function theme() { try { return JSON.parse(localStorage.getItem('L_theme') || '"darbi"') || 'darbi'; } catch (e) { return 'darbi'; } }
  window.LS_scr = get;

  /* موازنة الشاشة: لكل الواجهات، أو لهذي الواجهة بس */
  var SBK = ['sbX', 'sbY', 'sbM', 'sbMX', 'sbMY'];
  function sbAll() {
    var s = get(), o = {}, t = s.sbScope === 'theme' && s.sbT && s.sbT[theme()];
    SBK.forEach(function (k) { o[k] = t ? (+t[k] || 0) : (+s[k] || 0); });
    if (!t) { if (s.sbMX === undefined) o.sbMX = o.sbM; if (s.sbMY === undefined) o.sbMY = o.sbM; }
    return o;
  }
  window.LS_sb = sbAll;
  window.LS_sbSet = function (k, v) {
    var s = raw();
    if ((s.sbScope || 'all') === 'theme') { var T = s.sbT || {}, th = theme(), c = T[th] || {}; c[k] = v; T[th] = c; s.sbT = T; }
    else s[k] = v;
    try { localStorage.setItem('LS_set', JSON.stringify(s)) } catch (e) {}
    bal = null; balance();
  };
  window.LS_sbScope = function (v) {
    var s = raw(); s.sbScope = v;
    if (v === 'theme') { var T = s.sbT || {}, th = theme(); if (!T[th]) { T[th] = { sbX: +s.sbX || 0, sbY: +s.sbY || 0, sbMX: +(s.sbMX === undefined ? s.sbM : s.sbMX) || 0, sbMY: +(s.sbMY === undefined ? s.sbM : s.sbMY) || 0 }; } s.sbT = T; }
    try { localStorage.setItem('LS_set', JSON.stringify(s)) } catch (e) {}
    bal = null; balance();
  };
  window.LS_sbReset = function () {
    var s = raw();
    if ((s.sbScope || 'all') === 'theme' && s.sbT) delete s.sbT[theme()];
    else SBK.forEach(function (k) { s[k] = 0; });
    try { localStorage.setItem('LS_set', JSON.stringify(s)) } catch (e) {}
    if ((s.sbScope || 'all') === 'theme') window.LS_sbScope('theme');
    bal = null; balance();
  };
  /* الموضع والهوامش فوق تحجيم الواجهة نفسها: ما نمسح تحجيم الواجهة أبد، نضيف حقنا قدّامه بس */
  var bal = null, mine = null, base = '', ownO = null, ownH = null;
  var sent = '';
  function balance() {
    var o = sbAll(), x = o.sbX, y = o.sbY, mx = o.sbMX, my = o.sbMY, b = document.body;
    if (!b) return;
    var cur = b.style.transform || '';
    if (mine === null || cur !== mine) { base = cur; if (mine !== null) { ownO = null; ownH = null; } mine = null; }
    if (!x && !y && !mx && !my) {
      if (mine !== null) { b.style.transform = base; if (ownO !== null) b.style.transformOrigin = ownO; if (ownH !== null) b.style.minHeight = ownH; }
      mine = null; ownO = null; ownH = null; bal = null; return;
    }
    var w = window.innerWidth || 1024, h = window.innerHeight || 600;
    var sx = Math.max(0.8, (w - 2 * mx) / w), sy = Math.max(0.8, (h - 2 * my) / h);
    var tx = x + (w - w * sx) / 2, ty = y + (h - h * sy) / 2;
    var t = 'translate(' + tx.toFixed(1) + 'px,' + ty.toFixed(1) + 'px)' + ((mx || my) ? ' scale(' + sx.toFixed(4) + ',' + sy.toFixed(4) + ')' : '');
    var full = base ? t + ' ' + base : t;
    if (mine !== null && full === sent) return;
    if (mine === null) { ownO = b.style.transformOrigin || ''; ownH = b.style.minHeight || ''; }
    if (!base) { b.style.transformOrigin = '0 0'; b.style.minHeight = '100vh'; }
    else {
      var og = ''; try { og = getComputedStyle(b).transformOrigin || ''; } catch (e) {}
      if (og && !/^0px 0px/.test(og)) b.style.transformOrigin = '0 0';
    }
    // المتصفح يعيد كتابة القيمة بصيغته (مسافات وأصفار)، فنحفظ صيغته هو. قبل كنا نقارنها بصيغتنا فما تتطابق أبد، ويظل يعدّلها بدون نهاية وتعلّق الشاشة
    b.style.transform = full; sent = full; mine = b.style.transform; bal = t;
  }
  /* تصليح: لو انحفظ موضع أو هامش برا الحدود نرجّعه لحدوده */
  (function fixSaved() {
    var s = raw(), ch = false;
    function cl(v, lo, hi) { v = +v || 0; return Math.max(lo, Math.min(hi, v)); }
    function fx(o) { if (!o) return; ['sbX', 'sbY'].forEach(function (k) { if (k in o) { var v = cl(o[k], -60, 60); if (v !== o[k]) { o[k] = v; ch = true; } } });
      ['sbM', 'sbMX', 'sbMY'].forEach(function (k) { if (k in o) { var v = cl(o[k], 0, 40); if (v !== o[k]) { o[k] = v; ch = true; } } }); }
    fx(s); if (s.sbT && typeof s.sbT === 'object') for (var k in s.sbT) fx(s.sbT[k]);
    if (ch) try { localStorage.setItem('LS_set', JSON.stringify(s)) } catch (e) {}
  })();

  /* تباين الكتابة، وتباعد أزرار الشريط اللي تحت */
  var look = null;
  function looks() {
    var s = get(), H = document.documentElement;
    H.classList.toggle('lsHc', !!s.hc);
    if (!look) { look = document.createElement('style'); look.id = 'lsLook'; (document.head || H).appendChild(look); }
    var g = +s.dockGap || 0;
    look.textContent =
      'html.lsHc body *{text-shadow:0 1px 2px rgba(0,0,0,.7),0 0 1px rgba(0,0,0,.9)}html.lsHc .ov *,html.lsHc #lsSleep *{text-shadow:none}' +
      (g ? '[data-dock]{margin-left:' + g + 'px!important;margin-right:' + g + 'px!important}' : '');
  }

  /* السطوع والشاشة منوّرة (دايم، أو وقت القيادة بس) */
  var curBr = null, curKeep = null, lastMove = 0;
  function speed() { try { return window.MZ_speed ? +window.MZ_speed() || 0 : 0; } catch (e) { return 0; } }
  function light() {
    var s = get(), r = R();
    if (!r) return;
    try { if (r.bright && curBr !== s.bright) { r.bright(+s.bright); curBr = s.bright; } } catch (e) {}
    var k = s.keep === true || s.keep === 'on' || (s.keep === 'drive' && Date.now() - lastMove < 5 * 60e3);
    try { if (r.keepOn && curKeep !== k) { r.keepOn(k); curKeep = k; } } catch (e) {}
  }

  /* شريط صغير يبيّن الصوت أو الإضاءة وقت السحب */
  var hud = null, hudT = 0;
  function showHud(txt) {
    if (!document.body) return;
    if (!hud) {
      hud = document.createElement('div');
      hud.style.cssText = 'position:fixed;top:50%;left:50%;transform:translate(-50%,-50%);z-index:2147483007;background:rgba(10,16,28,.86);color:#fff;font:700 26px sans-serif;padding:16px 26px;border-radius:20px;pointer-events:none;opacity:0;transition:opacity .2s;direction:rtl';
      document.body.appendChild(hud);
    }
    hud.textContent = txt; hud.style.opacity = 1; clearTimeout(hudT);
    hudT = setTimeout(function () { hud.style.opacity = 0; }, 900);
  }
  window.LS_hud = showHud;

  /* السحب على يمين الشاشة للصوت، وعلى يسارها للإضاءة */
  var sw = null, EDGE = 44;
  function tStart(e) {
    var s = get(), p = e.touches && e.touches[0]; sw = null;
    if (!p || (!s.swVol && !s.swBr) || document.getElementById('lsSleep')) return;
    if (window.ED || document.querySelector('.ov.show')) return;
    var w = window.innerWidth || 1024, side = p.clientX >= w - EDGE ? 'r' : p.clientX <= EDGE ? 'l' : '';
    if (side === 'r' && s.swVol) sw = { k: 'v', y: p.clientY, x: p.clientX, on: false };
    else if (side === 'l' && s.swBr) sw = { k: 'b', y: p.clientY, x: p.clientX, on: false, v: (+s.bright > 0 ? +s.bright : 0.6) };
  }
  function tMove(e) {
    if (!sw) return; var p = e.touches && e.touches[0]; if (!p) return;
    var dy = sw.y - p.clientY, dx = Math.abs(p.clientX - sw.x);
    if (!sw.on) { if (dx > 40) { sw = null; return; } if (Math.abs(dy) < 22) return; sw.on = true; }
    if (e.cancelable) e.preventDefault(); e.stopPropagation();
    if (sw.k === 'v') {
      var steps = Math.trunc(dy / 34);
      if (steps) { var n = Native(); for (var i = 0; i < Math.abs(steps); i++) try { n && n.vol(steps > 0 ? 1 : -1); } catch (x) {} sw.y -= steps * 34; showHud((steps > 0 ? '🔊 ' : '🔉 ') + (steps > 0 ? 'الصوت أعلى' : 'الصوت أقل')); }
    } else {
      var nv = Math.max(0.05, Math.min(1, sw.v + dy / 400));
      if (Math.abs(nv - sw.v) >= 0.02) { sw.v = nv; sw.y = p.clientY; put('bright', Math.round(nv * 100) / 100); light(); showHud('🔆 ' + Math.round(nv * 100) + '%'); }
    }
  }
  function tEnd(e) { if (sw && sw.on) { e.stopPropagation(); } sw = null; }
  function Native() { return window.Native || null; }

  /* ===== سبات الشاشة ===== */
  var last = Date.now(), sl = null, slT = 0, sideI = 0, sideAt = 0;
  function poke() { last = Date.now(); }
  function two(n) { return (n < 10 ? '0' : '') + n; }
  function is24() { var f = '12'; try { f = String(JSON.parse(localStorage.getItem('L_fmt') || '"12"')); } catch (e) {} return f === '24'; }
  function clockTxt() {
    var d = new Date(), h = d.getHours();
    if (!is24()) { h = h % 12 || 12; return h + ':' + two(d.getMinutes()); }
    return two(h) + ':' + two(d.getMinutes());
  }
  function dateTxt() {
    var d = new Date(), a = '', b = '', en = window.LANG === 'en';
    try { a = d.toLocaleDateString(en ? 'en-GB' : 'ar-SA-u-ca-gregory-nu-latn', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }); } catch (e) { a = d.toDateString(); }
    try { b = new Intl.DateTimeFormat(en ? 'en-u-ca-islamic-umalqura' : 'ar-SA-u-ca-islamic-umalqura-nu-latn', { day: 'numeric', month: 'long', year: 'numeric' }).format(d); } catch (e) {}
    return a + (b ? ' · ' + b : '');
  }
  function root() { return location.pathname.indexOf('/o/') >= 0 ? '../../' : ''; }
  function bgImg(s) {
    if (s.slpBg === 'custom') { var c = localStorage.getItem('LS_slpImg'); if (c) return 'url("' + c + '")'; }
    if (s.slpBg === 'theme') return 'url("' + root() + (window.LANG === 'en' ? 'pv-en/' : 'pv/') + theme() + '.jpg")';
    return 'none';
  }
  function carLogo() {
    var l = '';
    try { l = JSON.parse(localStorage.getItem('L_mzCarLogo') || '""') || ''; } catch (e) {}
    if (!l) try { l = JSON.parse(localStorage.getItem('JB_logo') || '""') || ''; } catch (e) {}
    return l ? root() + 'logos/' + l + '.webp' : '';
  }
  /* محتوى جنب الساعة: مواقيت الصلاة، أدعية، حِكم، أمثال، نصائح، أو ملاحظتك */
  var TXT = {
    dua: ['اللهم إني أسألك العفو والعافية في الدنيا والآخرة', 'ربنا آتنا في الدنيا حسنة وفي الآخرة حسنة وقنا عذاب النار', 'اللهم بارك لنا فيما رزقتنا', 'حسبي الله لا إله إلا هو عليه توكلت', 'اللهم اجعل هذا اليوم خيرًا لنا', 'سبحان الله وبحمده، سبحان الله العظيم', 'اللهم احفظنا في سفرنا وردّنا سالمين', 'لا حول ولا قوة إلا بالله'],
    hikma: ['العقل زينة، والصبر مفتاح كل خير', 'من عرف قدر نفسه ما ضيّع وقته', 'الكلمة الطيبة تفتح الأبواب المقفلة', 'قليل دائم خير من كثير منقطع', 'اللي يتأنّى ينال ما تمنّى', 'الوقت أغلى من الذهب، فلا تضيّعه'],
    mathal: ['الصبر مفتاح الفرج', 'من جدّ وجد، ومن زرع حصد', 'في التأنّي السلامة وفي العجلة الندامة', 'الجار قبل الدار، والرفيق قبل الطريق', 'اللي ما يعرف الصقر يشويه', 'كل تأخيرة فيها خيرة'],
    tip: ['خفّف السرعة قبل الدوّارات والتقاطعات', 'خلّ مسافة أمان بينك وبين السيارة اللي قدامك', 'لا تمسك الجوال وأنت تسوق', 'إذا حسيت بالنعاس، وقّف في مكان آمن وارتاح', 'افحص ضغط الكفرات كل أسبوعين', 'شغّل الإشارة قبل ما تغيّر المسار بوقت كافي']
  };
  function sideTxt(s, adv) {
    var k = s.slpSide; if (!k || k === 'none') return '';
    if (k === 'note') return s.slpNote || '';
    if (k === 'pray') { try { return window.prLine ? window.prLine() : ''; } catch (e) { return ''; } }
    var L;
    if (k === 'mix') { L = TXT.dua.concat(TXT.hikma, TXT.mathal, TXT.tip); try { if (window.prLine && window.prLine()) L = L.concat([window.prLine()]); } catch (e) {} }
    else L = TXT[k] || [];
    if (!L.length) return '';
    if (adv) sideI++;
    return L[sideI % L.length];
  }
  var SZ = { s: 110, m: 150, l: 196 };
  function faceHtml(s) {
    var c = s.slpClr || '#fff', f = s.slpFace || 'digital', z = SZ[s.slpSize] || 150;
    if (f === 'analog' || f === 'thin') {
      var d = Math.round(z * 2.1), tk = '';
      for (var i = 0; i < 12; i++) { var a = i * 30 * Math.PI / 180, r1 = i % 3 ? 88 : 82, x1 = 100 + Math.sin(a) * r1, y1 = 100 - Math.cos(a) * r1, x2 = 100 + Math.sin(a) * 94, y2 = 100 - Math.cos(a) * 94;
        tk += '<line x1="' + x1.toFixed(1) + '" y1="' + y1.toFixed(1) + '" x2="' + x2.toFixed(1) + '" y2="' + y2.toFixed(1) + '" stroke="' + c + '" stroke-width="' + (i % 3 ? 2 : 4) + '" stroke-linecap="round" opacity="' + (i % 3 ? .55 : .95) + '"/>'; }
      return '<svg id="lsSlpA" width="' + d + '" height="' + d + '" viewBox="0 0 200 200" style="display:block;margin:0 auto">' +
        '<circle cx="100" cy="100" r="97" fill="' + (f === 'thin' ? 'none' : 'rgba(255,255,255,.04)') + '" stroke="' + c + '" stroke-width="' + (f === 'thin' ? 1.2 : 3) + '" opacity=".8"/>' + tk +
        '<line id="lsSlpH" x1="100" y1="100" x2="100" y2="52" stroke="' + c + '" stroke-width="' + (f === 'thin' ? 4 : 6) + '" stroke-linecap="round"/>' +
        '<line id="lsSlpM" x1="100" y1="100" x2="100" y2="28" stroke="' + c + '" stroke-width="' + (f === 'thin' ? 2.5 : 4) + '" stroke-linecap="round"/>' +
        '<circle cx="100" cy="100" r="5" fill="' + c + '"/></svg>';
    }
    if (f === 'ring') {
      var rd = Math.round(z * 2.2);
      return '<div style="position:relative;width:' + rd + 'px;height:' + rd + 'px;margin:0 auto"><svg width="' + rd + '" height="' + rd + '" viewBox="0 0 200 200" style="position:absolute;top:0;left:0;transform:rotate(-90deg)">' +
        '<circle cx="100" cy="100" r="92" fill="none" stroke="' + c + '" stroke-opacity=".15" stroke-width="6"/>' +
        '<circle id="lsSlpR" cx="100" cy="100" r="92" fill="none" stroke="' + c + '" stroke-width="6" stroke-linecap="round" stroke-dasharray="578" stroke-dashoffset="578"/></svg>' +
        '<div id="lsSlpC" translate="no" style="position:absolute;top:0;right:0;bottom:0;left:0;display:flex;align-items:center;justify-content:center;font-size:' + Math.round(z * .62) + 'px;font-weight:300;letter-spacing:1px"></div></div>';
    }
    var st = 'font-size:' + z + 'px;line-height:1;letter-spacing:2px;text-shadow:0 4px 30px rgba(0,0,0,.5);';
    if (f === 'wide') st += 'font-weight:800;letter-spacing:10px;';
    else if (f === 'grad') st += 'font-weight:600;background:linear-gradient(180deg,#fff 0%,' + c + ' 55%,rgba(255,255,255,.35) 100%);-webkit-background-clip:text;background-clip:text;-webkit-text-fill-color:transparent;text-shadow:none;';
    else st += 'font-weight:300;';
    return '<div id="lsSlpC" translate="no" style="' + st + '"></div>';
  }
  function sleepOn() {
    if (sl || !document.body) return;
    var s = get(), pos = s.slpPos || 'c', lg = s.slpLogo ? carLogo() : '';
    sl = document.createElement('div'); sl.id = 'lsSleep';
    var just = pos === 'r' ? 'flex-start' : pos === 'l' ? 'flex-end' : 'center';
    sl.style.cssText = 'position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147483006;background:#000;color:' + (s.slpClr || '#fff') + ';display:flex;flex-direction:row;align-items:center;justify-content:' + just + ';padding:0 7%;font-family:sans-serif;direction:rtl;opacity:0;transition:opacity .6s';
    var bg = bgImg(s), dim = Math.max(0.05, 1 - (+s.slpImgDim || 0.58));
    var side = s.slpSide && s.slpSide !== 'none';
    sl.innerHTML = '<div style="position:absolute;top:0;right:0;bottom:0;left:0;background:' + (bg === 'none' ? '#000' : bg + ' center/cover no-repeat') + ';filter:brightness(' + dim.toFixed(2) + ') blur(' + (s.slpBg === 'theme' ? 2 : 0) + 'px)"></div>' +
      '<div id="lsSlpIn" style="position:relative;text-align:center;opacity:' + (+s.slpDim || 0.55) + ';transition:transform 2s;flex:none">' +
      (lg ? '<img alt="" src="' + lg + '" style="display:block;margin:0 auto 14px;max-width:150px;max-height:64px;filter:drop-shadow(0 2px 8px rgba(0,0,0,.6))">' : '') +
      faceHtml(s) + (s.slpDate ? '<div id="lsSlpD" style="font-size:26px;margin-top:18px;opacity:.85"></div>' : '') + '</div>' +
      (side ? '<div id="lsSlpS" style="position:relative;flex:0 1 34%;max-width:34%;' + (pos === 'c' ? 'display:none;' : '') + 'margin:0 5%;font-size:24px;line-height:1.6;text-align:center;opacity:' + Math.min(1, (+s.slpDim || .55) + .1) + ';transition:opacity .8s"></div>' : '');
    if (side && pos === 'c') {
      var b = document.createElement('div'); b.id = 'lsSlpS';
      b.style.cssText = 'position:absolute;left:10%;right:10%;bottom:7%;font-size:22px;line-height:1.6;text-align:center;opacity:' + Math.min(1, (+s.slpDim || .55) + .1) + ';transition:opacity .8s';
      var old = sl.querySelector('#lsSlpS'); if (old) old.remove(); sl.appendChild(b);
    }
    if (pos === 'l') { var cin = sl.querySelector('#lsSlpIn'), sd = sl.querySelector('#lsSlpS'); if (sd && cin) sl.insertBefore(sd, cin); }
    var taps = 0, tapT = 0, lt = 0;
    var stop = function (e) {
      e.preventDefault(); e.stopPropagation();
      if (e.type === 'touchstart') lt = Date.now(); else if (Date.now() - lt < 800) return;
      if ((get().slpTapOut || 'one') === 'two') { taps++; clearTimeout(tapT); if (taps >= 2) { taps = 0; sleepOff(); return; } tapT = setTimeout(function () { taps = 0; }, 450); return; }
      sleepOff();
    };
    sl.addEventListener('touchstart', stop, { passive: false }); sl.addEventListener('mousedown', stop); sl.addEventListener('click', function (e) { e.preventDefault(); e.stopPropagation(); });
    document.body.appendChild(sl);
    sideAt = 0; paint(); setTimeout(function () { if (sl) sl.style.opacity = 1; }, 30);
    slT = setInterval(paint, 5000);
  }
  var drift = 0, dAt = 0;
  function paint() {
    if (!sl) return; var s = get(), now = new Date();
    var c = document.getElementById('lsSlpC'), d = document.getElementById('lsSlpD'), i = document.getElementById('lsSlpIn');
    if (c) c.textContent = clockTxt(); if (d) d.textContent = dateTxt();
    var hh = document.getElementById('lsSlpH'), mm = document.getElementById('lsSlpM');
    if (hh && mm) {
      var ma = now.getMinutes() * 6 + now.getSeconds() / 10, ha = (now.getHours() % 12) * 30 + now.getMinutes() / 2;
      hh.setAttribute('transform', 'rotate(' + ha.toFixed(1) + ' 100 100)'); mm.setAttribute('transform', 'rotate(' + ma.toFixed(1) + ' 100 100)');
    }
    var rg = document.getElementById('lsSlpR');
    if (rg) rg.setAttribute('stroke-dashoffset', (578 * (1 - (now.getMinutes() * 60 + now.getSeconds()) / 3600)).toFixed(1));
    var sd = document.getElementById('lsSlpS');
    if (sd) {
      var rot = (+s.slpRot || 60) * 1000;
      if (!sideAt || Date.now() - sideAt >= rot || s.slpSide === 'pray') { var t = sideTxt(s, !!sideAt && s.slpSide !== 'pray'); sd.textContent = t; sideAt = Date.now(); }
    }
    // نحرّك الساعة شوي كل فترة عشان ما تعلّم على الشاشة
    if (i && Date.now() - dAt > 15000) { dAt = Date.now(); drift = (drift + 1) % 4; i.style.transform = 'translate(' + [0, 24, 0, -24][drift] + 'px,' + [-14, 0, 14, 0][drift] + 'px)'; }
  }
  function sleepOff() { if (!sl) return; clearInterval(slT); var x = sl; sl = null; x.remove(); poke(); }
  window.LS_sleepNow = function () { poke(); sleepOn(); };
  function mode(s) { return s.slpMode || (+s.slp ? 'idle' : 'off'); }
  function idle() {
    var s = get(), v = speed();
    if (v > 3) lastMove = Date.now();
    if (s.keep === 'drive') light();
    var m = mode(s), n = +s.slp || 60;
    if (m === 'off' || m === 'manual' || sl || document.hidden) return;
    if (document.querySelector('.ov.show') || window.ED || v > 8) { poke(); return; }
    if (m === 'stop' && Date.now() - lastMove < 20000) { poke(); return; }
    if (Date.now() - last >= n * 1000) sleepOn();
  }
  /* ضغطتين على مكان فاضي في الواجهة = سبات الشاشة */
  var t1 = 0, p1 = null;
  function empty(el) {
    for (var e = el; e && e !== document.body; e = e.parentNode) {
      if (e.nodeType !== 1) continue;
      var n = e.nodeName;
      if (n === 'BUTTON' || n === 'A' || n === 'INPUT' || n === 'SELECT' || n === 'TEXTAREA' || n === 'IFRAME' || n === 'VIDEO' || n === 'CANVAS') return false;
      if (e.classList && (e.classList.contains('tap') || e.classList.contains('ov') || e.classList.contains('dock'))) return false;
      if (e.onclick || e.getAttribute('onclick') || e.hasAttribute('data-dock') || e.hasAttribute('data-go') || e.hasAttribute('data-pg') || e.hasAttribute('data-k')) return false;
      if (e.id === 'lsSleep') return false;
    }
    return true;
  }
  function dbl(e) {
    var s = get(); if (!s.slpTapIn || sl || window.ED || document.querySelector('.ov.show')) return;
    var p = e.changedTouches ? e.changedTouches[0] : e; if (!p) return;
    if (!empty(e.target)) { t1 = 0; return; }
    var now = Date.now();
    if (t1 && now - t1 < 380 && p1 && Math.abs(p.clientX - p1.x) < 40 && Math.abs(p.clientY - p1.y) < 40) { t1 = 0; sleepOn(); return; }
    t1 = now; p1 = { x: p.clientX, y: p.clientY };
  }

  /* التحديث التلقائي: الأندرويد يطلب ضغطة «تثبيت»، فنطلعها والسيارة واقفة بس */
  var updW = 0;
  window.LS_updAsk = function (ver) {
    if (updW) return;
    var tick = function () {
      if (speed() < 3 && !document.getElementById('lsSleep')) {
        clearInterval(updW); updW = 0;
        var en = document.documentElement.classList.contains('i18n-en');
        showHud(en ? '⬆️ Lanshrati update v' + ver + ' is ready, tap «Install»' : '⬆️ تحديث لانشراتي v' + ver + ' جاهز، اضغط «تثبيت»');
        setTimeout(function () { try { window.RUN && RUN.updGo(); } catch (e) {} }, 1500);
      }
    };
    updW = setInterval(tick, 20000); tick();
  };
  /* أول مرة بس: لازم إذن «تثبيت التحديثات» */
  window.LS_updPerm = function (ver) {
    var k = 'LS_updPermAt'; if (Date.now() - (+localStorage.getItem(k) || 0) < 24 * 3600e3 || !document.body) return;
    try { localStorage.setItem(k, Date.now()); } catch (e) {}
    var d = document.createElement('div');
    d.style.cssText = 'position:fixed;top:14px;left:50%;transform:translateX(-50%);z-index:2147483006;background:rgba(10,16,28,.92);color:#fff;font:700 17px sans-serif;padding:12px 16px;border-radius:16px;direction:rtl;display:flex;gap:10px;align-items:center;box-shadow:0 6px 24px rgba(0,0,0,.4)';
    var en = document.documentElement.classList.contains('i18n-en'), vv = String(ver).replace(/[^0-9.]/g, '');
    d.innerHTML = '<span>' + (en ? '⬆️ Lanshrati update v' + vv + '. Allow it once to install updates by itself' : '⬆️ فيه تحديث للانشراتي v' + vv + '. اسمح له مرة وحدة يثبّت التحديثات لحاله') + '</span>';
    var b = document.createElement('button'); b.textContent = en ? 'Allow' : 'اسمح';
    b.style.cssText = 'font:inherit;border:0;border-radius:10px;padding:8px 14px;background:#2f8cff;color:#fff';
    var x = document.createElement('button'); x.textContent = en ? 'Later' : 'بعدين';
    x.style.cssText = 'font:inherit;border:0;border-radius:10px;padding:8px 12px;background:rgba(255,255,255,.15);color:#fff';
    b.onclick = function () { d.remove(); try { Android.allowInstall(); } catch (e) {} };
    x.onclick = function () { d.remove(); };
    d.appendChild(b); d.appendChild(x); document.body.appendChild(d);
    setTimeout(function () { if (d.parentNode) d.remove(); }, 30000);
  };

  function applyAll() { balance(); looks(); light(); }
  window.LS_scrApply = function () { curBr = null; curKeep = null; applyAll(); };
  function start() {
    applyAll();
    window.addEventListener('resize', function () { setTimeout(balance, 60); });
    /* لو الواجهة غيّرت تحجيمها (مثل سيارتي) نرجّع الموضع فوقه على طول */
    try { if (window.MutationObserver && document.body) new MutationObserver(function () { if (document.body.style.transform !== (mine || '') ) balance(); }).observe(document.body, { attributes: true, attributeFilter: ['style'] }); } catch (e) {}
    ['touchstart', 'mousedown', 'keydown', 'wheel'].forEach(function (k) { document.addEventListener(k, poke, { passive: true, capture: true }); });
    document.addEventListener('touchstart', tStart, { passive: true, capture: true });
    document.addEventListener('touchmove', tMove, { passive: false, capture: true });
    document.addEventListener('touchend', tEnd, { capture: true });
    document.addEventListener('touchend', dbl, { passive: true });
    setInterval(idle, 5000);
    document.addEventListener('visibilitychange', function () { if (!document.hidden) { poke(); curBr = null; curKeep = null; light(); } });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();

/* 🪶 خفة لكل الواجهات: الضبابية ورا البطاقات أثقل شي على كرت الشاشة، نشيلها (إلا إذا المستخدم طفّى «الوضع الخفيف») • برمجة أبو نواف */
(function () {
  if (window.__lsLight) return; window.__lsLight = 1;
  try { if (localStorage.getItem('lite') === '0') return; } catch (e) {}
  var st = document.createElement('style');
  st.textContent = '*,*:before,*:after{-webkit-backdrop-filter:none!important;backdrop-filter:none!important}' +
    '.dk svg,.dock svg,[data-dock] svg{filter:none!important}' +
    'button{touch-action:manipulation}button:active{filter:brightness(1.3)}';
  (document.head || document.documentElement).appendChild(st);
})();
