/* لانشراتي: شاشات السيارة القديمة • برمجة أبو نواف
   كثير من شاشات أندرويد 9 وتحت محرّك الصفحات فيها قديم (2018) وما يفهم أشياء في التصميم (min و clamp و gap)،
   فكانت الواجهات الجديدة تتكسّر عليها. هنا نترجمها له. على الشاشات الحديثة هذا الملف ما يسوي شي. */
(function () {
  // محرّكات قبل 2023 تلصق محتوى الأزرار على جنب، فكانت صور الواجهات في القائمة تختفي. نخليها مثل الحديثة
  try { var bs = document.createElement('style'); bs.textContent = 'button{align-items:normal}'; document.head.insertBefore(bs, document.head.firstChild); } catch (e) {}
  if (!Object.fromEntries) Object.fromEntries = function (it) { var o = {}; Array.from(it).forEach(function (p) { o[p[0]] = p[1]; }); return o; };
  if (!Array.prototype.flat) Array.prototype.flat = function (d) { d = d === undefined ? 1 : d; return this.reduce(function (a, x) { return a.concat(Array.isArray(x) && d > 1 ? x.flat(d - 1) : x); }, []); };
  if (!Array.prototype.flatMap) Array.prototype.flatMap = function (f, t) { return this.map(f, t).flat(); };
  // التاريخ الهجري: المحرّك القديم يكتب «14 يوليو 1448» بدل «14 رجب» (يحط اسم الشهر الميلادي). نصلّح الاسم
  try {
    var GM = ['يناير', 'فبراير', 'مارس', 'أبريل', 'مايو', 'يونيو', 'يوليو', 'أغسطس', 'سبتمبر', 'أكتوبر', 'نوفمبر', 'ديسمبر'],
      HM = ['محرم', 'صفر', 'ربيع الأول', 'ربيع الآخر', 'جمادى الأولى', 'جمادى الآخرة', 'رجب', 'شعبان', 'رمضان', 'شوال', 'ذو القعدة', 'ذو الحجة'];
    var LOC = 'ar-SA-u-ca-islamic-umalqura-nu-latn', probe = new Intl.DateTimeFormat(LOC, { day: 'numeric', month: 'long' }).format(new Date());
    if (window.__oldHijri || GM.some(function (m) { return probe.indexOf(m) >= 0; })) {
      var fixM = function (s) { return String(s).replace(/[\u0621-\u064a]+/g, function (w) { var i = GM.indexOf(w); return i < 0 ? w : HM[i]; }); };
      var isH = function (f) { return /^islamic/.test(f.resolvedOptions().calendar); };
      var FP = Intl.DateTimeFormat.prototype, gd = Object.getOwnPropertyDescriptor(FP, 'format');
      Object.defineProperty(FP, 'format', { configurable: true, get: function () { var f = gd.get.call(this), h = isH(this); return h ? function (d) { return fixM(f(d)); } : f; } });
      if (FP.formatToParts) { var op = FP.formatToParts; FP.formatToParts = function (d) { var p = op.call(this, d); if (isH(this)) p.forEach(function (x) { if (x.type === 'month') x.value = fixM(x.value); }); return p; }; }
      var ld = Date.prototype.toLocaleDateString;
      Date.prototype.toLocaleDateString = function (l, o) { var s = ld.call(this, l, o); return /islamic/.test(String(l)) || (/^ar-SA/.test(String(l)) && !/ca-/.test(String(l)) && isH(new Intl.DateTimeFormat(l))) ? fixM(s) : s; };
    }
  } catch (e) {}
  if (!window.CSS || !CSS.supports || !Element.prototype.replaceWith) return;
  var FN = !CSS.supports('width', 'min(1px,2px)') || !!window.__oldTest, GAP = false, raw = [];
  function args(s) { var o = [], d = 0, c = ''; for (var i = 0; i < s.length; i++) { var h = s[i]; if (h === '(') d++; if (h === ')') d--; if (h === ',' && !d) { o.push(c.trim()); c = ''; } else c += h; } o.push(c.trim()); return o; }
  // يحسب مقاس من بكسل ونسب الشاشة. يرجّع null إذا فيه شي ما ينحسب هنا (مثل % أو var)
  function num(e) {
    var unit = false, x = e.replace(/calc\(/g, '(').replace(/(\d*\.?\d+)(px|vw|vh|vmin|vmax)?(?![\w%])/g, function (m, n, u) {
      if (u) unit = true;
      var k = u === 'vw' ? innerWidth / 100 : u === 'vh' ? innerHeight / 100 : u === 'vmin' ? Math.min(innerWidth, innerHeight) / 100 : u === 'vmax' ? Math.max(innerWidth, innerHeight) / 100 : 1;
      return '(' + (n * k) + ')';
    });
    if (!/^[\d\s.()+*\/-]+$/.test(x)) return null;
    var p = 0, bad = false;
    function sp() { while (x[p] === ' ') p++; }
    function atom() { sp(); if (x[p] === '-') { p++; return -atom(); } if (x[p] === '+') { p++; return atom(); } if (x[p] === '(') { p++; var v = add(); sp(); if (x[p] !== ')') bad = true; p++; return v; } var m = /^[\d.]+/.exec(x.slice(p)); if (!m) { bad = true; p++; return 0; } p += m[0].length; return +m[0]; }
    function mul() { var v = atom(); for (;;) { sp(); if (x[p] === '*') { p++; v *= atom(); } else if (x[p] === '/') { p++; v /= atom(); } else return v; } }
    function add() { var v = mul(); for (;;) { sp(); if (x[p] === '+') { p++; v += mul(); } else if (x[p] === '-') { p++; v -= mul(); } else return v; } }
    var r = add(); sp(); return bad || p < x.length || !isFinite(r) ? null : { v: r, u: unit };
  }
  function one(f, a) {
    var n = a.map(num);
    if (n.every(function (x) { return x; })) { var v = n.map(function (x) { return x.v; }), r = f === 'min' ? Math.min.apply(0, v) : f === 'max' ? Math.max.apply(0, v) : Math.max(v[0], Math.min(v[1], v[2])); return +r.toFixed(3) + (n.some(function (x) { return x.u; }) ? 'px' : ''); }
    var k = f === 'clamp' ? a[1] : f === 'min' ? (a.filter(function (x) { return /%/.test(x); })[0] || a[a.length - 1]) : a[0];
    return /[\s*\/+]/.test(k) && !/^(calc|var)\(/.test(k) ? 'calc(' + k + ')' : k;
  }
  function css(t) {
    for (var g = 0; g < 4000; g++) {
      var m, re = /(^|[^\w-])(min|max|clamp)\(/g, last = null;
      while ((m = re.exec(t))) last = m; // آخر وحدة = أعمق وحدة
      if (!last) break;
      var s = last.index + last[1].length, p = s + last[2].length + 1, d = 1, q = p;
      while (q < t.length && d) { if (t[q] === '(') d++; if (t[q] === ')') d--; q++; }
      if (d) break;
      t = t.slice(0, s) + one(last[2], args(t.slice(p, q - 1))) + t.slice(q);
    }
    return t;
  }
  var HAS = /(^|[^\w-])(min|max|clamp)\(/;
  function sheets() {
    [].forEach.call(document.querySelectorAll('style'), function (s) {
      if (s.__o === undefined) { var t = s.textContent; s.__o = HAS.test(t) ? t : null; if (s.__o) raw.push(s); else return; } else if (!s.__o || s.__w === innerWidth + 'x' + innerHeight) return;
      s.__w = innerWidth + 'x' + innerHeight; s.textContent = css(s.__o);
    });
  }
  function inline(r) {
    [].forEach.call(r.querySelectorAll('[style*="min("],[style*="max("],[style*="clamp("]'), function (e) { var a = e.getAttribute('style'); if (HAS.test(a)) e.setAttribute('style', css(a)); });
  }
  var sel = '', seen = -1;
  function gapSel() {
    var n = document.styleSheets.length; if (n === seen) return; seen = n; var o = ['[style*="gap"]'];
    [].forEach.call(document.styleSheets, function (s) { (function w(rs) { [].forEach.call(rs || [], function (r) { if (r.cssRules) return w(r.cssRules); if (r.style && r.selectorText && /gap:/.test(r.style.cssText)) o.push(r.selectorText); }); })((function () { try { return s.cssRules; } catch (e) { return []; } })()); });
    sel = o.join(',');
  }
  function gaps() {
    gapSel(); var L; try { L = document.querySelectorAll(sel); } catch (e) { return; }
    [].forEach.call(L, function (b) {
      var c = getComputedStyle(b); if (!/flex/.test(c.display)) return;
      var cg = parseFloat(c.getPropertyValue('column-gap')) || 0, rg = parseFloat(c.getPropertyValue('row-gap')) || 0; if (!cg && !rg) return;
      var col = /column/.test(c.flexDirection), rev = /reverse/.test(c.flexDirection), wrap = c.flexWrap !== 'nowrap', rtl = c.direction === 'rtl';
      var side = col ? (rev ? 'marginBottom' : 'marginTop') : rtl !== rev ? 'marginRight' : 'marginLeft', first = true;
      [].forEach.call(b.children, function (k) {
        var kc = getComputedStyle(k); if (kc.display === 'none' || kc.position === 'absolute' || kc.position === 'fixed') return;
        if (!k.__gm) k.__gm = { s: side, v: k.style[side], b: k.style[side] === 'auto' ? 0 : parseFloat(kc[side]) || 0 };
        if (k.__gm.s !== side || k.__gm.v === 'auto') { first = false; return; }
        var g = first ? 0 : col ? rg : cg, w = g ? (k.__gm.b + g) + 'px' : k.__gm.v;
        if (k.style[side] !== w) k.style[side] = w;
        if (wrap && !col && rg && k.style.marginBottom !== rg + 'px') k.style.marginBottom = rg + 'px';
        first = false;
      });
    });
  }
  // العناصر اللي لها نسبة ثابتة (عداد دائري، شاشة الفيديو): المحرّك القديم ما يعرف aspect-ratio فتطلع مفعوصة
  var AR = !CSS.supports('aspect-ratio', '1'), ratios = null;
  function ratio() {
    if (!ratios) {
      ratios = {};
      [].forEach.call(document.querySelectorAll('style'), function (s) {
        var t = (s.__o || s.textContent).replace(/\/\*[\s\S]*?\*\//g, '').replace(/@supports not[^{]*\{(?:[^{}]*\{[^{}]*\})*[^{}]*\}/g, ''), m, re = /([^{}]+)\{([^{}]*aspect-ratio:\s*([^;}]+)[^{}]*)\}/g;
        while ((m = re.exec(t))) { var r = /^([\d.]+)(?:\s*\/\s*([\d.]+))?/.exec(m[3]), k = m[1].trim(); if (/(^|;)\s*width:auto/.test(m[2]) && r) continue; ratios[k] = r ? r[1] / (r[2] || 1) : 0; }
      });
      if (document.querySelector('.grid3')) ratios = {}; // الصفحة الرئيسية عندها حلها
    }
    for (var k in ratios) try { [].forEach.call(document.querySelectorAll(k), function (e) {
      var v = ratios[k]; if (!v) { if (e.__ar) { e.style.height = ''; e.__ar = 0; } return; }
      var w = e.offsetWidth, h = Math.round(w / v); if (!w || Math.abs(e.offsetHeight - h) < 2) return;
      var ph = e.parentElement ? e.parentElement.clientHeight : 0; if (k === '.ytbox' && ph > 60 && h > ph) { h = ph; e.style.width = Math.round(h * v) + 'px'; }
      e.style.height = h + 'px'; e.style.minHeight = '0'; e.__ar = 1;
    }); } catch (e) {}
  }
  var t = 0, busy = false;
  function run() { busy = true; try { if (FN) { sheets(); inline(document); } if (GAP) gaps(); if (AR) ratio(); } catch (e) {} setTimeout(function () { busy = false; }, 0); }
  function later() { clearTimeout(t); t = setTimeout(run, 120); }
  function start() {
    var d = document.createElement('div'); d.style.cssText = 'display:flex;flex-direction:column;row-gap:1px;position:absolute;visibility:hidden'; d.innerHTML = '<i></i><i></i>'; document.body.appendChild(d); GAP = d.scrollHeight !== 1 || !!window.__oldTest; d.remove();
    if (!FN && !GAP && !AR) return;
    document.documentElement.classList.add('oldwv'); run(); dispatchEvent(new Event('resize'));
    new MutationObserver(function () { if (!busy) later(); }).observe(document.documentElement, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
    addEventListener('resize', later);
  }
  if (FN) sheets(); // قبل ما تترسم الصفحة
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();
