/* لانشراتي: أشكال أيقونات التطبيقات — حزمة من المتجر، أو صورة لكل تطبيق، وتطلع في كل الواجهات • برمجة أبو نواف */
(function () {
  if (window.LNICO) return;
  var EN = window.LANG === 'en', t = function (a, e) { return EN ? e : a; };
  var ok = typeof ICO !== 'undefined';
  function msg(m) { try { if (typeof toast === 'function') return toast(m); Android.toast(m); } catch (e) {} }

  /* بعض الواجهات تحفظ صورة الأيقونة مع التطبيق اللي تختاره للشريط: نبدّلها بالجديدة */
  function refresh() {
    var L = {}, base = {}, hit = false;
    try { JSON.parse(Android.listApps()).forEach(function (a) { if (!a.img) return; L[a.pkg] = a.img; var b = a.pkg.split('/')[0]; if (!base[b]) base[b] = a.img; }); } catch (e) { return false; }
    function walk(o) {
      var ch = false, k;
      if (!o || typeof o !== 'object') return false;
      if (typeof o.pkg === 'string' && typeof o.img === 'string' && o.img.indexOf('data:image') === 0) {
        var n = L[o.pkg] || base[o.pkg.split('/')[0]]; if (n && n !== o.img) { o.img = n; ch = true; }
      }
      for (k in o) if (o[k] && typeof o[k] === 'object' && walk(o[k])) ch = true;
      return ch;
    }
    var keys = [], i; for (i = 0; i < localStorage.length; i++) keys.push(localStorage.key(i));
    keys.forEach(function (k) {
      try { var v = localStorage.getItem(k); if (!v || v.indexOf('data:image') < 0 || v.indexOf('"pkg"') < 0) return; var o = JSON.parse(v); if (walk(o)) { localStorage.setItem(k, JSON.stringify(o)); hit = true; } } catch (e) {}
    });
    return hit;
  }
  function sync() { /* يرجع true إذا تغيّر شي محفوظ */
    var s = ''; try { s = ICO.sig(); } catch (e) { return false; }
    var o = ''; try { o = localStorage.getItem('L_icoSig') || ''; } catch (e) {}
    if (s === o) return false;
    var h = refresh(); try { localStorage.setItem('L_icoSig', s); } catch (e) {}
    return h;
  }

  /* الأشكال الجاهزة: تصميم خاص بلانشراتي، تنرسم على تطبيقات الشاشة نفسها */
  var ST = [['soft', 'ناعمة', 'Soft'], ['color', 'ملوّنة', 'Colourful'], ['glass', 'زجاجية', 'Glass'], ['night', 'ليلية', 'Night'], ['gold', 'ذهبية', 'Gold'], ['neon', 'نيون', 'Neon'], ['round', 'دائرية', 'Round'], ['gray', 'رمادية', 'Grey']], PV = {};
  window.onIcoPrev = function (o) { PV = o || {}; if (up()) looks(); };
  function pick(p) { if (busy || p === ICO.pack()) return; wait(1); ICO.setPack(p); }
  function looks() {
    var E = $('.sl'), cur = ICO.pack(); E.innerHTML = '';
    [['', 'الأصلية', 'Original']].concat(ST).forEach(function (s) {
      var id = s[0] ? 'in:' + s[0] : '', b = document.createElement('button'); b.setAttribute('data-s', s[0]); b.className = id === cur ? 'on' : '';
      b.innerHTML = (s[0] ? (PV[s[0]] ? '<img alt="" src="' + PV[s[0]] + '">' : '<u></u>') : '<u>' + t('بدون تغيير', 'No change') + '</u>') + '<span>' + t(s[1], s[2]) + '</span>';
      b.onclick = function () { pick(id); }; E.appendChild(b);
    });
  }

  /* ===== أزرار الواجهة نفسها: شريط التطبيقات في كل واجهة ياخذ الشكل المختار ===== */
  var K = null, BN = [['maps', 'خرائط', 'Maps'], ['phone', 'الهاتف', 'Phone'], ['music', 'الموسيقى', 'Music'], ['bt', 'بلوتوث', 'Bluetooth'], ['yt', 'يوتيوب', 'YouTube'], ['radio', 'الراديو', 'Radio'], ['set', 'الإعدادات', 'Settings'], ['apps', 'التطبيقات', 'Apps'], ['recent', 'المفتوحة', 'Running'], ['files', 'الملفات', 'Files'], ['cam', 'الكاميرا', 'Camera'], ['web', 'المتصفح', 'Browser'],
    /* أزرار الواجهات الخاصة: لها رسمات بنفس ستايل الباقي، عشان ما يبقى زر شكله غير */
    ['car', 'القيادة', 'Driving'], ['home', 'الرئيسية', 'Home'], ['salati', 'الصلاة', 'Prayer'], ['wx', 'الطقس', 'Weather'], ['sport', 'رياضي', 'Sport'], ['earth', 'الأرض', 'Earth'], ['taq', 'شاشة سودا', 'Black screen'], ['look', 'شكل الواجهة', 'Look'], ['add', 'أضف', 'Add']];
  var GO = { nav: 'maps', maps: 'maps', phone: 'phone', music: 'music', media: 'music', bt: 'bt', yt: 'yt', radio: 'radio', set: 'set', settings: 'set', apps: 'apps', all: 'apps', files: 'files', map: 'maps', recent: 'recent', sys: 'set', q: '', web: 'web', cam: 'cam', drive: 'car', car: 'car', home: 'home', today: 'salati', wx: 'wx', sport: 'sport' };
  var RX = [['recent', /المفتوحة|running/i], ['car', /سيارتك/], ['yt', /يوتيوب|youtube/i], ['apps', /تطبيقات|\bapps\b/i], ['bt', /بلوتوث|bluetooth/i], ['radio', /راديو|radio/i], ['music', /موسيق|الوسائط|\bmusic\b|\bmedia\b/i], ['maps', /خرائط|ملاحة|\bmaps\b|navigation/i], ['phone', /هاتف|اتصال|\bphone\b/i], ['set', /إعدادات|الضبط|\bsettings\b/i], ['files', /الملفات|\bfiles\b/i], ['web', /متصفح|browser/i], ['cam', /كاميرا|camera/i],
    ['look', /شكل الواجهة|الثيمات|^\W*(themes?|look|theme style)\W*$/i], ['taq', /شاشة سودا|black screen/i], ['salati', /الصلاة|صلاتي|^\s*اليوم\s*$|prayer|^\s*today\s*$/i], ['wx', /الطقس|weather/i], ['sport', /رياضي|\bsport\b/i], ['earth', /الأرض|\bearth\b/i], ['car', /القيادة|سيارتك|سيارتي|السيارة|\bdriv(e|ing)\b|\b(my|your) car\b/i], ['home', /الرئيسية|\bhome\b/i], ['add', /أضف|^\W*add\W*$/i]];
  /* أزرار التطبيقات المعروفة (واتساب، ويز...): تاخذ أيقونة التطبيق نفسه بعد ما تشكّلت */
  var AP = [['com.waze', /^\W*(ويز|waze)\W*$/i], ['com.spotify.music', /سبوتيفاي|spotify/i], ['com.whatsapp', /واتس|whatsapp/i], ['com.anghami', /أنغامي|anghami/i], ['org.telegram.messenger', /تيليجرام|تلقرام|telegram/i]];
  function kinds() {
    if (!K || !Object.keys(K).length) {
      try { K = JSON.parse(ICO.kinds() || '{}'); } catch (e) { K = {}; }
      if (K._tile) try { JSON.parse(Android.listApps()).forEach(function (a) { AP.forEach(function (p) { if (a.pkg.split('/')[0] === p[0] && a.img) K['p:' + p[0]] = a.img; }); }); } catch (e) {}
    }
    return K;
  }
  function kindOf(b) {
    var d = b.dataset, x = (b.getAttribute('aria-label') || '') + ' ' + b.textContent + ' ' + (b.title || '');
    if (d.lnbtn) return '';
    for (var i = 0; i < RX.length; i++) if (RX[i][1].test(x)) return RX[i][0];
    for (i = 0; i < AP.length; i++) if (K['p:' + AP[i][0]] && AP[i][1].test(b.textContent.trim())) return 'p:' + AP[i][0];
    if (x.replace(/\s|=/g, '').length > 2) return '';
    if (d.dock !== undefined && !x.trim()) try { var n = [].indexOf.call(b.parentNode.querySelectorAll('[data-dock]'), b), q = S.dock[n]; if (q) { if (GO[q.k]) return GO[q.k]; for (i = 0; i < RX.length; i++) if (RX[i][1].test(q.n)) return RX[i][0]; } } catch (e) {}
    return GO[d.go] || GO[d.id] || GO[d.tgt] || GO[d.lnsc] || '';
  }
  function clear(b) { [].forEach.call(b.querySelectorAll('[data-icod]'), function (x) { x.remove(); }); [].forEach.call(b.querySelectorAll('[data-icoh]'), function (x) { x.style.cssText = x.getAttribute('data-icoh'); x.removeAttribute('data-icoh'); }); delete b.dataset.icok; }
  function css(e, o) { if (!e.hasAttribute('data-icoh')) e.setAttribute('data-icoh', e.style.cssText); for (var k in o) e.style.setProperty(k, o[k], 'important'); }
  function dress(b) {
    var k = kindOf(b), im = K[k] || '', key = (im ? k : K._tile ? '_t' : '');
    if (b.dataset.icok === key && (!key || b.querySelector('[data-icod]'))) return;
    if (b.dataset.icok !== undefined || b.querySelector('[data-icod]')) clear(b);
    b.dataset.icok = key; if (!key) return;
    var ic = b.querySelector('svg') || b.querySelector('.ti,i') || (k === 'add' && [].filter.call(b.querySelectorAll('span,b,div'), function (s) { return /^[+＋]$/.test(s.textContent.trim()); })[0]); if (!ic || b.querySelector('img:not([data-icod])')) return; /* تطبيق أضافه السايق: أيقونته تبدّلت أصلًا */
    var B = b.getBoundingClientRect(), z = b.offsetWidth ? B.width / b.offsetWidth : 1; if (B.width < 10) { delete b.dataset.icok; return; }
    /* مربّع الأيقونة الملوّن حق الواجهة، إذا فيه */
    var h = ic.nodeName.toLowerCase() === 'svg' ? ic.parentNode : ic, hb = h.getBoundingClientRect();
    var sq = h !== b && hb.width > 20 && Math.abs(hb.width - hb.height) < 14 && !(h.textContent.trim().length > 3), size;
    var txt = 0; [].forEach.call(b.childNodes, function (n) { if (n === ic || n === h) return; var t = n.textContent.trim(); if (!t || n.nodeType === 1 && (n.classList.contains('vh') || n.classList.contains('del'))) return; var g = document.createRange(); g.selectNodeContents(n); txt = Math.max(txt, g.getBoundingClientRect().height); });
    var bs = getComputedStyle(b), row = bs.flexDirection.indexOf('row') === 0 && bs.display.indexOf('flex') >= 0;
    if (sq) size = Math.max(hb.width, hb.height) / z;
    else {
      size = Math.max(26, Math.min(46, (B.height / z) - (row ? 22 : txt / z + 12), B.width / z - 8));
    }
    var i = document.createElement(im ? 'img' : 'span'); i.setAttribute('data-icod', '1');
    var img = im || K._tile;
    if (im) { i.src = im; if (!sq && !row) i.setAttribute('data-icos', size); }
    i.style.cssText = 'pointer-events:none;flex:none;display:block;padding:0;border:0;border-radius:0;box-shadow:none;max-width:none;filter:none;width:' + size + 'px;height:' + size + 'px;' + (im ? 'background:none;' : 'background:url(' + img + ') center/100% 100%;');
    if (sq) {
      css(h, { flex: 'none', background: 'none', 'box-shadow': 'none', border: '0', 'backdrop-filter': 'none', '-webkit-backdrop-filter': 'none', 'font-size': im ? '0' : '' });
      if (getComputedStyle(h).position === 'static') css(h, { position: 'relative' });
      i.style.position = 'absolute'; i.style.left = i.style.top = '0'; i.style.width = i.style.height = '100%';
      if (im) { if (ic !== h) css(ic, { visibility: 'hidden' }); } else { css(h, { background: 'url(' + img + ') center/100% 100%' }); i.style.display = 'none'; }
      h.appendChild(i);
      /* الاسم طويل والمكان ضيق: نصغّر المربّع شوي بدل ما يطلع برا الزر */
      if (Math.abs(hb.width - hb.height) >= 2) css(h, { width: size + 'px', height: size + 'px' });
      var over = function () { var l = b.getBoundingClientRect(); return [].some.call(b.children, function (c) { var q = c.getBoundingClientRect(); return q.width && (q.left < l.left + 4 || q.right > l.right - 4); }); };
      if (row) for (var g = Math.min(size, 40); g > 22 && over(); g -= 3) css(h, { width: g + 'px', height: g + 'px' });
    } else if (im) { css(ic, { display: 'none' }); ic.parentNode.insertBefore(i, ic.nextSibling); if (!row && ic.parentNode === b && getComputedStyle(b).display.indexOf('flex') < 0) i.style.margin = '0 auto 2px'; }
    else { var s2 = size * .56; css(ic, { width: size + 'px', height: size + 'px', padding: (size - s2) / 2 + 'px', background: 'url(' + img + ') center/100% 100%', 'box-sizing': 'border-box', flex: 'none' }); i.style.display = 'none'; b.appendChild(i); }
    if (!im && K._tint !== '#ffffff') css(ic, { stroke: K._tint });
  }
  function dock() {
    if (!kinds()._tile && !Object.keys(K).length || window.ED || document.hidden) return;
    var L = [], ln = document.querySelector('[data-lnbtn]');
    [ln && ln.parentNode].concat([].slice.call(document.querySelectorAll('.dock,#dock,#dk'))).forEach(function (d) { if (d && L.indexOf(d) < 0) L.push(d); });
    var it = [].slice.call(document.querySelectorAll('[data-dock],#fav button,.apb,.qb'));
    L.forEach(function (d) { [].forEach.call(d.children, function (b) { if (it.indexOf(b) < 0) it.push(b); }); });
    it.forEach(function (b) { try { if (b.id !== 'dkBar' && !b.hidden && (b.nodeName === 'BUTTON' || b.classList.contains('tap') || b.hasAttribute('data-dock'))) dress(b); } catch (e) {} });
    /* كل أيقونات الشريط الواحد بنفس المقاس (قبل كانت أول وحدتين تطلع أصغر) */
    L.forEach(function (d) { var m = 0, q = [].slice.call(d.querySelectorAll('[data-icos]')); q.forEach(function (i) { m = Math.max(m, +i.getAttribute('data-icos')); }); q.forEach(function (i) { if (parseFloat(i.style.width) !== m) i.style.width = i.style.height = m + 'px'; }); });
  }
  var dt = 0; function soon() { if (!dt) dt = setTimeout(function () { dt = 0; dock(); }, 120); }
  if (ok) { try { if (ICO.kinds && ICO.sig()) { dock(); new MutationObserver(soon).observe(document.body, { childList: true, subtree: true }); setInterval(dock, 2500); } } catch (e) {} }

  var box, apps = [], dirty = false, busy = false, target = null;
  function esc(s) { return String(s).replace(/[&<>"]/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]; }); }
  function $(s) { return box.querySelector(s); }
  function build() {
    var st = document.createElement('style');
    st.textContent = '#lnIco{position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147483006;background:#0a1020;color:#fff;font-family:sans-serif;display:none;flex-direction:column;padding:14px 18px;direction:' + t('rtl', 'ltr') + '}' +
      '#lnIco *{box-sizing:border-box}#lnIco button{font:700 16px sans-serif;color:#fff;border:0}#lnIco .h{display:flex;align-items:center;margin-bottom:10px}#lnIco .h b{font-size:22px;flex:1}' +
      '#lnIco .x{width:48px;height:48px;border-radius:24px;background:#26324a;font-size:20px}#lnIco .bd{flex:1;overflow:auto;-webkit-overflow-scrolling:touch}' +
      '#lnIco .sl{display:grid;grid-template-columns:repeat(auto-fill,minmax(210px,1fr));grid-gap:10px}#lnIco .sl button{display:flex;flex-direction:column;align-items:center;justify-content:space-between;min-height:104px;padding:12px 10px 8px;border-radius:18px;background:linear-gradient(135deg,#2c5a86,#5b3f7d);border:3px solid transparent}#lnIco .sl button.on{border-color:#fff}#lnIco .sl img{width:100%;max-width:200px;height:auto}#lnIco .sl u{text-decoration:none;font-weight:400;font-size:14px;opacity:.85;height:46px;line-height:46px}#lnIco .sl span{margin-top:8px}' +
      '#lnIco h3{font-size:16px;margin:14px 2px 8px;color:#9fc4ff}#lnIco p{font-size:15px;line-height:1.7;margin:4px 2px 10px;color:#c3d0e6}' +
      '#lnIco .pk{display:flex;flex-wrap:wrap}#lnIco .pk button{display:flex;align-items:center;min-height:56px;padding:6px 16px;margin:0 0 8px 8px;border-radius:16px;background:#16233b;border:2px solid #23375a;max-width:300px}' +
      '#lnIco .pk button.on{border-color:#2f8cff;background:#17345f}#lnIco .pk img{width:40px;height:40px;margin:0 0 0 10px}#lnIco .pk span{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}#lnIco .pk .icS{background:#2f8cff;border-color:#2f8cff}' +
      '#lnIco .g{display:grid;grid-template-columns:repeat(auto-fill,minmax(108px,1fr));grid-gap:10px}#lnIco .g button{background:transparent;display:flex;flex-direction:column;align-items:center;padding:8px 4px;border-radius:14px;font-size:14px;font-weight:400;min-width:0}' +
      '#lnIco .g img{width:56px;height:56px;margin-bottom:6px}#lnIco .g span{max-width:100%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}' +
      '#lnIco .as,#lnIco .w{position:absolute;top:0;right:0;bottom:0;left:0;background:rgba(4,8,18,.82);display:none;align-items:center;justify-content:center}#lnIco .as>div{width:380px;max-width:92%;background:#121d33;border:1px solid #2a3e60;border-radius:22px;padding:18px;text-align:center}' +
      '#lnIco .as img{width:84px;height:84px}#lnIco .as strong{display:block;font-size:19px;margin:8px 0 12px}#lnIco .as button{display:block;width:100%;height:52px;border-radius:15px;background:#22314f;margin-top:8px}#lnIco .as .go{background:#2f8cff}#lnIco .w{font-size:19px;font-weight:700}#lnIco .pk .del{padding:0;width:48px;justify-content:center;background:#3a1f2a;border-color:#6b2f3f}#lnIco .gl{position:absolute;top:0;right:0;bottom:0;left:0;background:#0a1020;display:none;flex-direction:column;padding:14px 18px}#lnIco .g2{display:grid;grid-template-columns:repeat(auto-fill,minmax(92px,1fr));grid-gap:8px}#lnIco .g2 button{background:transparent;padding:6px 2px;font-size:12px;font-weight:400;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}#lnIco .g2 img{display:block;width:60px;height:60px;margin:0 auto 4px}#lnIco .mr{display:block;margin:14px auto;height:48px;padding:0 30px;border-radius:24px;background:#26324a}#lnIco .x2{width:48px;height:48px;border-radius:24px;background:#26324a;font-size:20px}';
    document.head.appendChild(st);
    box = document.createElement('div'); box.id = 'lnIco'; box.setAttribute('translate', 'no');
    box.innerHTML = '<i data-m style="display:none!important"></i><div class="h"><b>' + t('أشكال الأيقونات', 'App icon styles') + '</b><button class="x">✕</button></div><div class="bd"><h3>' + t('اختر شكل جاهز، ويتطبّق على كل الواجهات', 'Pick a ready style, it applies to every theme') + '</h3><div class="sl"></div><h3>' + t('أو أضف أيقوناتك: ملف مضغوط أو مجلد صور', 'Or add your own icons: a zip file or a folder of pictures') + '</h3><p>' + t('نزّل مجموعة الأيقونات على الشاشة، واخترها من هنا. أوزّعها لك على التطبيقات حسب أسمائها.', 'Download an icon set to this screen and choose it here. Icons are matched to apps by name.') + '</p><div class="pk my"></div><h3>' + t('أو حزمة أيقونات من المتجر', 'Or an icon pack from the store') + '</h3><p class="no"></p><div class="pk sh"></div><h3>' +
      t('أو غيّر أيقونة تطبيق واحد: اضغط عليه', 'Or change one app: tap it') + '</h3><div class="g ap"></div><h3>' + t('أزرار الواجهة: اضغط الزر وغيّر أيقونته', 'Theme buttons: tap one to change its icon') + '</h3><div class="g bn"></div></div><div class="as"><div><img alt=""><strong></strong><button class="go">' + t('اختر صورة من الشاشة', 'Choose a picture') + '</button><button class="fs">' + t('اختر من مجموعة الأيقونات', 'Choose from my icon set') + '</button><button class="rs">' +
      t('رجّع أيقونته الأصلية', 'Restore its icon') + '</button><button class="cn">' + t('إلغاء', 'Cancel') + '</button></div></div><div class="gl"><div class="h"><b></b><button class="x2">✕</button></div><div class="bd"><div class="g2"></div><button class="mr">' + t('المزيد', 'More') + '</button></div></div><div class="w">' + t('لحظة، أبدّل الأيقونات…', 'One moment, changing icons…') + '</div><input type="file" accept="image/*" style="display:none">';
    document.body.appendChild(box);
    ['click', 'pointerdown', 'pointerup', 'touchstart', 'touchmove', 'touchend'].forEach(function (n) { box.addEventListener(n, function (e) { e.stopPropagation(); }, { passive: true }); });
    $('.x').onclick = close; $('.cn').onclick = function () { $('.as').style.display = 'none'; };
    $('.go').onclick = function () { $('input').value = ''; $('input').click(); };
    $('.x2').onclick = function () { $('.gl').style.display = 'none'; };
    $('.fs').onclick = gallery; $('.mr').onclick = more;
    $('.rs').onclick = function () { wait(1); ICO.clearIcon(target.pkg); };
    $('input').onchange = function () { if (this.files && this.files[0]) picture(this.files[0]); };
  }
  function wait(on) { busy = !!on; $('.w').style.display = on ? 'flex' : 'none'; if (on) $('.as').style.display = 'none'; }
  /* المجموعات اللي أضافها السايق */
  var SETS = [], gid = '', gn = 0;
  function add(tree) { wait(1); ICO.addSet(tree); }
  function mysets() {
    var E = $('.my'), cur = ICO.pack(); E.innerHTML = ''; try { SETS = JSON.parse(ICO.sets()); } catch (e) { SETS = []; }
    function b(h, c, fn) { var x = document.createElement('button'); x.innerHTML = h; x.className = c; x.onclick = fn; E.appendChild(x); }
    SETS.forEach(function (s) {
      var on = cur === 'my:' + s.id; b('<img alt="" src="' + s.img + '"><span>' + esc(s.n) + ' · ' + s.c + '</span>', on ? 'on' : '', function () { pick('my:' + s.id); });
      if (on) b('🗑', 'del', function () { if (confirm(t('تحذف مجموعة «', 'Delete the set “') + s.n + t('»؟', '”?'))) { wait(1); ICO.dropSet(s.id); } });
    });
    b('<span>' + t('أضف ملف مضغوط (ZIP)', 'Add a ZIP file') + '</span>', 'icS zp', function () { add(false); });
    b('<span>' + t('أضف مجلد', 'Add a folder') + '</span>', 'icS dr', function () { add(true); });
  }
  window.onIcoSet = function (r) {
    if (!box) return; wait(0);
    if (r.id) { dirty = true; sync(); if (up()) paint(); msg(t('تم ✅ انضافت ' + r.n + ' أيقونة، وتبدّل منها ' + r.m + ' من تطبيقاتك', 'Done ✅ ' + r.n + ' icons added, ' + r.m + ' of your apps matched')); }
    else if (r.err === 'empty') msg(t('ما لقيت صور أيقونات فيه', 'No icon pictures found in it'));
    else if (r.err === 'nopick') msg(t('شاشتك ما فيها مستعرض ملفات', 'This screen has no file browser'));
  };
  function gallery() { var c = ICO.pack(), s = SETS.filter(function (x) { return 'my:' + x.id === c; })[0] || SETS[0]; if (!s) return; gid = s.id; gn = 0; $('.gl b').textContent = target.n; $('.g2').innerHTML = ''; $('.as').style.display = 'none'; $('.gl').style.display = 'flex'; more(); }
  function more() {
    var l = []; try { l = JSON.parse(ICO.setPage(gid, gn, 60)); } catch (e) {} gn += 60;
    l.forEach(function (i) { var x = document.createElement('button'); x.innerHTML = '<img alt="" src="' + i.img + '">' + esc(i.n); x.onclick = function () { $('.gl').style.display = 'none'; wait(1); ICO.setFrom(target.pkg, gid, i.f); }; $('.g2').appendChild(x); });
    $('.mr').style.display = l.length < 60 ? 'none' : 'block';
  }
  function picture(f) {
    wait(1);
    var im = new Image(), u = URL.createObjectURL(f);
    var bad = function () { URL.revokeObjectURL(u); wait(0); msg(t('ما قدرت أقرأ هالصورة، جرّب صورة ثانية', 'Could not read this picture, try another')); };
    im.onerror = bad;
    im.onload = function () {
      try {
        var S = 288, c = document.createElement('canvas'), x = c.getContext('2d'), W = im.naturalWidth, H = im.naturalHeight; c.width = c.height = S;
        var put = function (k) { x.clearRect(0, 0, S, S); x.drawImage(im, (S - W * k) / 2, (S - H * k) / 2, W * k, H * k); };
        /* شعار شفاف: يطلع كامل. صورة عادية: نقصّها مربّع من النص */
        put(S / Math.min(W, H));
        var d = x.getImageData(0, 0, S, S).data, clear = 0; for (var i = 3; i < d.length; i += 64) if (d[i] < 40) clear++;
        if (clear > 20) put(S / Math.max(W, H));
        URL.revokeObjectURL(u); ICO.setIcon(target.pkg, c.toDataURL('image/png'));
      } catch (e) { bad(); }
    };
    im.src = u;
  }
  function paint() {
    var ps = [], cur = ICO.pack(), P = $('.sh'), G = $('.g.ap');
    try { ps = JSON.parse(ICO.packs()); } catch (e) {}
    try { apps = JSON.parse(Android.listApps()).sort(function (a, b) { return (b.pkg==='sa.abunawaf.lanshrati')-(a.pkg==='sa.abunawaf.lanshrati')||a.n.localeCompare(b.n,'ar'); }); } catch (e) { apps = []; }
    looks(); mysets(); if (!PV.soft) ICO.styles();
    $('.no').textContent = ps.length ? t('اختر الحزمة، وتتبدّل الأيقونات في كل الواجهات.', 'Pick a pack and the icons change in every theme.') : t('لو تبي أشكال أكثر، ثبّت حزمة من المتجر وارجع هنا، تطلع لك على طول.', 'Want more? Install a pack from the store and come back, it shows up here.');
    P.innerHTML = '';
    function chip(h, cls, fn) { var b = document.createElement('button'); b.innerHTML = h; b.className = cls; b.onclick = fn; P.appendChild(b); }
    ps.forEach(function (p) { chip('<img alt="" src="' + p.img + '"><span>' + esc(p.n) + '</span>', p.pkg === cur ? 'on' : '', function () { if (p.pkg !== cur) { wait(1); ICO.setPack(p.pkg); } }); });
    chip('<span>' + t('دوّر حزم في المتجر', 'Find packs in the store') + '</span>', 'icS', function () {
      var q = 'ios%20icon%20pack';
      Android.openIntent('market://search?q=' + q + '&c=apps') || Android.openIntent('https://play.google.com/store/search?q=' + q + '&c=apps') || msg(t('ما لقيت متجر في شاشتك', 'No store on this screen'));
    });
    G.innerHTML = ''; $('.g.bn').innerHTML = ''; K = null; var kk = {}; try { kk = JSON.parse(ICO.kinds()); } catch (e) {}
    BN.map(function (b) { return { n: t(b[1], b[2]), pkg: 'kind:' + b[0], img: kk[b[0]] || 'https://appassets.androidplatform.net/assets/ic/' + b[0] + '.webp', b: 1 }; }).concat(apps).forEach(function (a) {
      var b = document.createElement('button'); b.innerHTML = (a.img ? '<img alt="" src="' + a.img + '">' : '') + '<span></span>'; b.lastChild.textContent = a.n;
      b.onclick = function () { target = a; $('.as img').src = a.img || ''; $('.as strong').textContent = a.n; $('.rs').style.display = ICO.has(a.pkg) ? 'block' : 'none'; $('.fs').style.display = SETS.length ? 'block' : 'none'; $('.as').style.display = 'flex'; };
      (a.b ? $('.g.bn') : G).appendChild(b);
    });
  }
  window.onIcons = function (good) {
    if (!box) return;
    if (good) { dirty = true; sync(); }
    wait(0); if (box.style.display !== 'none') paint();
    msg(good ? t('تم ✅ تبدّلت الأيقونات', 'Done ✅ icons changed') : t('ما قدرت أقرأ هالصورة، جرّب صورة ثانية', 'Could not read this picture, try another'));
  };
  /* اليوتيوب والخريطة فوق الصفحة: هذي العلامة تخليهم يختفون والصفحة مفتوحة */
  function mark(on) { $('[data-m]').className = on ? 'ov show' : ''; try { if (typeof syncYT === 'function') syncYT(); } catch (e) {} }
  function open() {
    if (!ok) { msg(t('يشتغل في شاشة السيارة', 'Works on the car screen')); return; }
    if (!box) build();
    box.style.display = 'flex'; mark(1); $('.g.bn').innerHTML = ''; $('.g.ap').innerHTML = '<p>' + t('لحظة…', 'One moment…') + '</p>'; setTimeout(paint, 60);
  }
  function up() { return !!box && box.style.display !== 'none'; }
  /* نقفل: ولو تبدّل شي نعيد فتح الواجهة عشان تاخذ الأيقونات الجديدة */
  function close() { if (busy) return; box.style.display = 'none'; mark(0); if (dirty) { dirty = false; location.reload(); } }
  function back() { if (!up()) return false; if ($('.gl').style.display === 'flex') $('.gl').style.display = 'none'; else if ($('.as').style.display === 'flex') $('.as').style.display = 'none'; else close(); return true; }
  /* رجع من المتجر بعد ما ثبّت حزمة: نجدد القائمة */
  document.addEventListener('visibilitychange', function () { if (!document.hidden && up() && !busy && $('.as').style.display !== 'flex') setTimeout(function () { if (up() && !busy) paint(); }, 1500); });
  window.LNICO = { clean: clear, open: open, back: back, up: up };
  if (ok) setTimeout(function () { if (!up() && sync()) location.reload(); }, 1200);
})();
