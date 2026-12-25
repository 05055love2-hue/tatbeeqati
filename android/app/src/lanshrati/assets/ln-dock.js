/* لانشراتي: صار تطبيق داخل صفحة التطبيقات (طلب أبو نواف)، وما له زر على أي واجهة.
   زره القديم يبقى مخفي في الشريط لأن باقي أزرار الشريط تنبني على مكانه وشكله • برمجة أبو نواف */
(function () {
  if (window.__lnDock) return; window.__lnDock = 1;
  /* الضغطة المطوّلة على أيقونة: أندرويد يبدأ «سحب» للصورة ويمسك اللمس، فما تستجيب الشاشة. نمنعه */
  addEventListener('dragstart', function (e) { e.preventDefault(); }, true);
  addEventListener('contextmenu', function (e) { if (!(e.target.closest && e.target.closest('input,textarea'))) e.preventDefault(); }, true);
  (function () { var s = document.createElement('style'); s.textContent = 'img,a,svg{-webkit-user-drag:none;-webkit-touch-callout:none}'; document.head.appendChild(s); })();
  /* الأوامر الصوتية في كل الواجهات */
  var vs = document.createElement('script'); vs.src = (location.pathname.indexOf('/o/') >= 0 ? '../../' : '') + 'voice.js'; document.body.appendChild(vs);
  /* أشكال أيقونات التطبيقات */
  var ij = document.createElement('script'); ij.src = (location.pathname.indexOf('/o/') >= 0 ? '../../' : '') + 'ico.js'; document.body.appendChild(ij);
  /* دقة اللمس: مساحة ضغط أكبر للأزرار الصغيرة */
  /* مركز التحكم: اسحب من فوق لتحت */
  /* الجزيرة فوق الشاشة (الأغنية ووقت الأذان) */
  var il = document.createElement('script'); il.src = (location.pathname.indexOf('/o/') >= 0 ? '../../' : '') + 'lisl.js'; document.body.appendChild(il);
  var cc = document.createElement('script'); cc.src = (location.pathname.indexOf('/o/') >= 0 ? '../../' : '') + 'lcc.js'; document.body.appendChild(cc);
  var tp = document.createElement('script'); tp.src = (location.pathname.indexOf('/o/') >= 0 ? '../../' : '') + 'ltap.js'; document.body.appendChild(tp);
  var home = location.pathname.indexOf('/o/') >= 0 ? '../../index.html#pick' : 'index.html#pick';
  var LOGO = '<svg viewBox="0 0 200 200" width="26" height="26"><defs><linearGradient id="lnG" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#0a84ff"/><stop offset="1" stop-color="#8e44ff"/></linearGradient></defs><rect x="44" y="44" width="112" height="112" rx="26" transform="rotate(45 100 100)" fill="url(#lnG)"/><path d="M66 100 A34 34 0 0 0 134 100" fill="none" stroke="#fff" stroke-width="16" stroke-linecap="round"/><circle cx="100" cy="74" r="10" fill="#fff"/></svg>';
  /* زر «لانشراتي» يفتح الإعدادات على طول (والواجهات داخلها بضغطة) */
  /* تنبيه رد أبو نواف في الواجهات اللي لها صفحة لحالها (الرئيسية فيها المساعد نفسه) */
  if (!/(^|\/)(index\.html)?$/.test(location.pathname) || location.pathname.indexOf('/o/') >= 0) {
    var check = function () {
      var d = ''; try { d = Android.deviceId() } catch (e) { return }
      fetch('https://tatbeeqati-app.pages.dev/api/messages?dev=' + encodeURIComponent(d)).then(function (r) { return r.json() }).then(function (j) {
        if (!j.ok || document.getElementById('replyNote')) return;
        var seen = []; try { seen = JSON.parse(localStorage.getItem('askSeen')) || [] } catch (e) { }
        if (!j.items.some(function (r) { return seen.indexOf(r.id + ':' + r.rt) < 0 })) return;
        var n = document.createElement('button'); n.id = 'replyNote';
        n.textContent = window.LANG === 'en' ? '📩 Abu Nawaf replied — tap to read' : '📩 وصلك رد من أبو نواف — اضغط تشوفه';
        n.style.cssText = 'position:fixed;top:14px;left:50%;transform:translateX(-50%);z-index:9999;font:inherit;font-weight:800;font-size:17px;border:0;border-radius:30px;padding:13px 24px;background:#16a34a;color:#fff;box-shadow:0 8px 28px rgba(0,0,0,.45);white-space:nowrap';
        n.onclick = function () { location.href = (location.pathname.indexOf('/o/') >= 0 ? '../../' : '') + 'index.html#reply' };
        document.body.appendChild(n);
      }).catch(function () { });
    };
    setTimeout(check, 6000); setInterval(check, 180000);
  }
  var setUrl = location.pathname.indexOf('/o/') >= 0 ? '../../index.html#set' : 'index.html#set';
  function go(e) { if (e) { e.preventDefault(); e.stopPropagation(); } if (location.pathname.indexOf('/o/') < 0 && /(^|\/)index\.html$/.test(location.pathname) && typeof openSet === 'function') { try { var t = document.getElementById('themeOv'); if (t) t.classList.remove('show'); } catch (x) {} openSet(); return; } location.href = setUrl; }
  window.lnOpen = function () { var o = document.getElementById('appsOv'); if (o) o.classList.remove('show'); go(); };  /* ينادَى لما يضغط «لانشراتي» من صفحة التطبيقات */
  var hs = document.createElement('style'); hs.textContent = '[data-lnbtn]{display:none!important}'; document.head.appendChild(hs);
  function items(el) { return [].filter.call(el.children, function (c) { return c.tagName === 'BUTTON' || c.tagName === 'A' || c.getAttribute('onclick') || (c.dataset && (c.dataset.go || c.dataset.pg || c.dataset.dock !== undefined)); }); }
  /* ننسخ الزر برسمته الأصلية، مو بالأيقونة اللي لبّسناه */
  function copy(x) { var c = x.cloneNode(true); if (window.LNICO && LNICO.clean) LNICO.clean(c); return c; }
  function findDock() {
    var m = document.querySelector('#screen .dock'); if (m && m.offsetParent !== null && items(m).length) return m;
    var best = null, bn = 0, H = innerHeight, W = innerWidth;
    document.querySelectorAll('nav,div,footer').forEach(function (el) {
      if (el.offsetParent === null) return;
      var r = el.getBoundingClientRect();
      if (r.width < W * 0.4 || r.bottom < H - 150 || r.bottom > H + 20 || r.top < H * 0.45 || r.height > 180 || r.height < 30) return;
      var n = items(el).length; if (n >= 4 && n > bn && !/ترجيع|تقديم/.test(el.textContent) && shown(el)) { bn = n; best = el; }
    });
    return best;
  }
  function label(b) {
    var w = document.createTreeWalker(b, NodeFilter.SHOW_TEXT), t, last = null;
    while ((t = w.nextNode())) if (t.nodeValue.trim()) last = t;
    if (last) last.nodeValue = 'لانشراتي'; else b.appendChild(document.createTextNode('لانشراتي'));
  }
  function add() {
    if (document.querySelector('[data-lnbtn]')) { shortcuts(); cap(); needApps(); return true; }
    var d = findDock(); if (!d) return false;
    var list = items(d), real = list.filter(function (x) { return x.textContent.indexOf('أضف') < 0 && x.textContent.indexOf('Add') < 0 && +getComputedStyle(x).opacity > 0.9; });
    var src = (real.length ? real : list)[(real.length ? real : list).length - 1], b = copy(src);
    b.style.opacity = '1';
    b.removeAttribute('id'); b.removeAttribute('onclick'); b.removeAttribute('href');
    for (var k in b.dataset) delete b.dataset[k];
    ['act', 'on', 'active', 'sel', 'cur'].forEach(function (c) { b.classList.remove(c); });
    b.setAttribute('data-lnbtn', '1');
    b.querySelectorAll('[id]').forEach(function (x) { x.removeAttribute('id'); });
    b.querySelectorAll('button,a,.del,[aria-label]').forEach(function (x) { x.remove(); });
    var ic = b.querySelector('svg,i,img');
    if (ic) { var s = document.createElement('span'); s.innerHTML = LOGO; var sv = s.firstChild; var cl = ic.getAttribute('class'); if (cl) sv.setAttribute('class', cl); ic.parentNode.replaceChild(sv, ic); }
    if (!ic) { var sp = [].filter.call(b.querySelectorAll('span,i,b'), function (x) { return !x.children.length && x.textContent.trim().length <= 2; })[0]; if (sp) sp.innerHTML = LOGO; }
    label(b);
    b.addEventListener('click', go, true); b.addEventListener('pointerup', function (e) { e.stopPropagation(); }, true);
    d.appendChild(b);
    fitDock(d);
    var p = document.getElementById('lnPill'); if (p) p.remove();
    shortcuts(); cap(); needApps();
    return true;
  }

  /* أزرار ثابتة في كل الواجهات: التطبيقات، بلوتوث، الموسيقى، خرائط (إذا مو موجودة أصلاً) */
  function fitDock(d) {
    var cs = getComputedStyle(d), n = items(d).filter(function (x) { return getComputedStyle(x).display !== 'none'; }).length;
    if (cs.display.indexOf('grid') >= 0) { var cols = cs.gridTemplateColumns.split(' ').length; if (n > cols || (d.style.getPropertyValue('grid-template-columns') && n !== cols)) d.style.setProperty('grid-template-columns', 'repeat(' + n + ',minmax(0,1fr))', 'important'); }
    else if (cs.display.indexOf('flex') >= 0) { d.style.flexWrap = 'nowrap'; items(d).forEach(function (x) { x.style.minWidth = '0'; }); }
  }
  var I = function (p) { return '<svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">' + p + '</svg>'; };
  var SC = [
    { k: 'apps', n: 'التطبيقات', re: /تطبيقات|\bapps\b/i, ic: I('<rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="7" height="7" rx="2"/><rect x="14" y="14" width="7" height="7" rx="2"/>') },
    { k: 'bt', n: 'بلوتوث', re: /بلوتوث|bluetooth/i, ic: I('<path d="M7 7l10 10-5 5V2l5 5L7 17"/>') },
    { k: 'music', n: 'الموسيقى', re: /موسيق|أغاني|اغاني|الوسائط|سبوتيفاي|music|media|spotify/i, ic: I('<path d="M9 18V5l11-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="17" cy="16" r="3"/>') },
    { k: 'nav', n: 'خرائط', re: /خرائط|الملاحة|ملاحة|ويز|maps|navigation|waze/i, ic: I('<path d="M12 21s-7-6-7-11a7 7 0 0 1 14 0c0 5-7 11-7 11z"/><circle cx="12" cy="10" r="2.5"/>') }
  ];
  function ls(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }
  function lsSet(k, v) { try { localStorage.setItem('L_' + k, JSON.stringify(v)); } catch (e) {} }
  function msg(t) { try { if (typeof toast === 'function') return toast(t); Android.toast(t); } catch (e) {} }
  function A() { return typeof Android !== 'undefined' && Android; }
  function tryPkgs(l) { for (var i = 0; i < l.length; i++) try { if (Android.openApp(l[i])) return true; } catch (e) {} return false; }
  var DEV = null;
  function apps() { if (DEV) return DEV; try { DEV = JSON.parse(Android.listApps()).sort(function (a, b) { return (b.pkg==='sa.abunawaf.lanshrati')-(a.pkg==='sa.abunawaf.lanshrati')||a.n.localeCompare(b.n,'ar'); }); } catch (e) { DEV = []; } return DEV; }
  function run(k) {
    if (!A()) { msg('يشتغل في شاشة السيارة'); return; }
    if (k === 'apps') return drawer();
    if (k === 'recent') return recents();
    if (k === 'bt') {
      if (window.LBT && LBT.take(function () { run('bt'); })) return;
      var p = ls('btPkg', '');
      if (!p) { var best = apps().filter(function (a) { return /بلوتوث|bluetooth|\bbt\b|蓝牙/i.test(a.n) || /bt.?music|btmusic|bluetooth|\.bt\b|\.bt\./i.test(a.pkg); })[0]; if (best) p = best.pkg; }
      if (p && Android.openApp(p)) { lsSet('btPkg', p); return; }
      return Android.openSettings('android.settings.BLUETOOTH_SETTINGS');
    }
    if (k === 'music') { if (!tryPkgs(['com.spotify.music', 'com.anghami', 'com.google.android.apps.youtube.music', 'com.android.music'])) Android.openIntent('intent:#Intent;action=android.intent.action.MAIN;category=android.intent.category.APP_MUSIC;end') || msg('ما لقيت تطبيق موسيقى'); return; }
    if (k === 'nav') { if (window.LNAV && LNAV.take()) return; if (!tryPkgs(['com.google.android.apps.maps', 'com.waze'])) Android.openIntent('geo:0,0?q=') || msg('ما لقيت تطبيق خرائط'); return; }
  }
  function drawer() {
    var o = document.getElementById('lnApps');
    if (!o) {
      o = document.createElement('div'); o.id = 'lnApps';
      o.style.cssText = 'position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147483002;background:rgba(6,10,20,.94);color:#fff;font-family:sans-serif;display:flex;flex-direction:column;padding:14px 18px;direction:rtl';
      o.innerHTML = '<div style="display:flex;align-items:center;gap:10px;margin-bottom:10px"><b style="font-size:22px;flex:1">كل التطبيقات</b><input placeholder="ابحث…" style="flex:1;max-width:340px;height:40px;border-radius:12px;border:1px solid #39465e;background:#121a2b;color:#fff;font-size:17px;padding:0 12px"><button style="width:44px;height:44px;border-radius:22px;border:0;background:#26324a;color:#fff;font-size:20px">✕</button></div><div style="flex:1;overflow:auto;display:grid;grid-template-columns:repeat(auto-fill,minmax(108px,1fr));gap:10px;align-content:start"></div>';
      document.body.appendChild(o);
      var inp = o.querySelector('input'), g = o.lastChild;
      o.querySelector('button').onclick = function () { o.style.display = 'none'; };
      var fill = function () {
        var q = inp.value.trim().toLowerCase(); g.innerHTML = '';
        apps().filter(function (a) { return !q || a.n.toLowerCase().indexOf(q) >= 0; }).forEach(function (a) {
          var b = document.createElement('button');
          b.style.cssText = 'background:transparent;border:0;color:#fff;display:flex;flex-direction:column;align-items:center;gap:6px;padding:8px 4px;font-size:14px';
          b.innerHTML = (a.img ? '<img src="' + a.img + '" style="width:52px;height:52px">' : SC[0].ic) + '<span style="max-width:100%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap"></span>';
          b.lastChild.textContent = a.n;
          b.onclick = function () { o.style.display = 'none'; Android.openApp(a.pkg) || msg(a.n + ' مو موجود'); };
          g.appendChild(b);
        });
        if (!g.children.length) g.innerHTML = '<p style="opacity:.7">ما فيه تطبيقات</p>';
      };
      inp.oninput = fill; o._fill = fill;
    }
    o.querySelector('input').value = ''; o.style.display = 'flex'; o._fill();
  }

  /* ═══ حجم الأيقونات داخل صفحة «كل التطبيقات» (في كل الواجهات، ويبقى محفوظ) ═══ */
  var GRIDS = '#lnApps>div:last-child,#appsGrid,#agrid,#alla,#allList,#apG';
  function isz() { var v = +ls('iconScale', 1); return v >= 0.6 && v <= 2 ? v : 1; }
  // بطاقة «التطبيقات» الصغيرة في الشاشة الرئيسية (مثل فخامة) مو صفحة كل التطبيقات: حجمها من الإعدادات، والشريط ما يطلع عليها
  function homeCard(g) { return !!(g.closest && g.closest('section.cd')); }
  function applySize() {
    var s = isz();
    document.querySelectorAll(GRIDS).forEach(function (g) {
      if (homeCard(g)) return;
      if (s === 1) { if (g.dataset.lnz) { g.style.zoom = ''; g.style.gridTemplateColumns = ''; g.style.gridAutoRows = ''; delete g.dataset.lnz; } return; }
      g.dataset.lnz = 1; g.style.zoom = s;
      g.style.setProperty('grid-template-columns', 'repeat(auto-fill,minmax(' + (g.id === 'apG' ? 96 : 104) + 'px,1fr))', 'important');
      if (g.id === 'agrid') g.style.gridAutoRows = 'auto';
    });
  }
  // الصفحة مفتوحة فعلًا؟ لازم تكون داخل الشاشة، ولا هي ولا أي شي فوقها مخفي أو شفاف (بعض الواجهات تخفيها بالشفافية أو تحطها برا الشاشة)
  function shown(g) {
    if (homeCard(g)) return false;
    var b = g.getBoundingClientRect();
    if (b.width <= 50 || b.height <= 30 || g.offsetParent === null) return false;
    if (b.right < 40 || b.bottom < 40 || b.left > innerWidth - 40 || b.top > innerHeight - 40) return false;
    for (var e = g; e && e !== document.documentElement; e = e.parentElement) {
      var c = getComputedStyle(e);
      if (c.display === 'none' || c.visibility === 'hidden' || +c.opacity < 0.1) return false;
    }
    return true;
  }
  function openGrid() { var r = null; document.querySelectorAll(GRIDS).forEach(function (g) { if (!r && shown(g)) r = g; }); return r; }
  function sizeBar() {
    var bar = document.getElementById('lnSz');
    if (!bar) {
      bar = document.createElement('div'); bar.id = 'lnSz';
      bar.style.cssText = 'position:fixed;left:50%;bottom:10px;transform:translateX(-50%);z-index:2147483003;display:none;align-items:center;gap:8px;direction:rtl;font:700 15px sans-serif;color:#fff;background:rgba(14,20,34,.92);border:1px solid rgba(255,255,255,.22);border-radius:26px;padding:6px 10px;box-shadow:0 6px 24px rgba(0,0,0,.45)';
      var bs = 'width:40px;height:40px;border-radius:20px;border:0;background:#2a3753;color:#fff;font:800 22px sans-serif;line-height:40px;padding:0';
      bar.innerHTML = '<span style="white-space:nowrap;padding:0 4px">حجم الأيقونات</span><button data-z="-1" style="' + bs + '">−</button><input type="range" min="0.6" max="2" step="0.1" style="width:180px;accent-color:#0a84ff"><button data-z="1" style="' + bs + '">+</button><b style="min-width:46px;text-align:center"></b><button data-ico style="height:40px;border-radius:20px;border:0;background:#2a3753;color:#fff;font:700 15px sans-serif;padding:0 14px;white-space:nowrap">أشكال الأيقونات</button>';
      document.body.appendChild(bar);
      var rg = bar.querySelector('input');
      var set = function (v) { v = Math.round(Math.min(2, Math.max(0.6, v)) * 10) / 10; lsSet('iconScale', v); rg.value = v; bar.querySelector('b').textContent = Math.round(v * 100) + '%'; applySize(); };
      rg.oninput = function () { set(+rg.value); };
      bar.querySelectorAll('[data-z]').forEach(function (b) { b.onclick = function (e) { e.stopPropagation(); set(isz() + 0.1 * +b.dataset.z); }; });
      bar.querySelector('[data-ico]').onclick = function (e) { e.stopPropagation(); if (window.LNICO) LNICO.open(); };
      ['click', 'pointerdown', 'pointerup', 'touchstart'].forEach(function (t) { bar.addEventListener(t, function (e) { e.stopPropagation(); }); });
      bar._set = set;
      var mini = document.createElement('button'); mini.id = 'lnSzMini';
      mini.style.cssText = 'position:fixed;left:14px;bottom:14px;z-index:2147483003;display:none;width:48px;height:48px;border-radius:24px;border:1px solid rgba(255,255,255,.25);background:rgba(14,20,34,.85);color:#fff;font:800 17px sans-serif;box-shadow:0 4px 16px rgba(0,0,0,.4)';
      mini.innerHTML = '<svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round"><path d="M15 3h6v6M9 21H3v-6M21 3l-7 7M3 21l7-7"/></svg>';
      document.body.appendChild(mini);
      ['click', 'pointerdown', 'pointerup', 'touchstart'].forEach(function (t) { mini.addEventListener(t, function (e) { e.stopPropagation(); }); });
      mini.onclick = function () { bar._open = true; bar._poke(); sizeBar(); };
      bar._poke = function () { clearTimeout(bar._t); bar._t = setTimeout(function () { bar._open = false; sizeBar(); }, 4000); };
      ['pointerdown', 'input', 'touchstart'].forEach(function (t) { bar.addEventListener(t, bar._poke, true); });
    }
    // والشاشة مخفية لا تفحص شي
    if (document.hidden) return;
    var g = openGrid(), run = document.getElementById('lnRun');
    var show = !!g && !(run && run.style.display !== 'none') && !(window.LNICO && LNICO.up());
    var mini = document.getElementById('lnSzMini');
    if (!show) { bar._was = false; bar._open = false; clearTimeout(bar._t); }
    else if (!bar._was) { bar._was = true; bar._open = true; bar._set(isz()); bar._poke(); }
    bar.style.display = show && bar._open ? 'flex' : 'none';
    mini.style.display = show && !bar._open ? 'block' : 'none';
    applySize();
  }
  setInterval(sizeBar, 1200);

  /* ═══ التطبيقات المفتوحة بالخلفية ═══ */
  function ago(t) { var m = Math.round((Date.now() - t) / 60000); if (m < 1) return 'الحين'; if (m < 60) return 'قبل ' + m + ' د'; var h = Math.round(m / 60); return 'قبل ' + h + ' س'; }
  function shut(p) {
    try { RUN.close(p); setTimeout(function () { try { RUN.close(p); } catch (e) {} }, 800); } catch (e) {}
    var h = ls('runHid', {}), now = Date.now(); h[p] = now;
    for (var k in h) if (now - h[k] > 864e5) delete h[k];
    lsSet('runHid', h);
  }
  function recents() {
    if (!A()) { msg('يشتغل في شاشة السيارة'); return; }
    var o = document.getElementById('lnRun');
    if (!o) {
      o = document.createElement('div'); o.id = 'lnRun';
      o.style.cssText = 'position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147483004;background:rgba(6,10,20,.98);color:#fff;font-family:sans-serif;display:flex;flex-direction:column;padding:16px 20px;direction:rtl';
      var hb = 'height:44px;border-radius:22px;border:0;color:#fff;font:700 16px sans-serif;padding:0 16px';
      o.innerHTML = '<div style="display:flex;align-items:center;gap:10px;margin-bottom:14px"><b style="font-size:22px;flex:1">التطبيقات المفتوحة</b><button data-all style="' + hb + ';background:#b3261e">قفل الكل</button><button data-x style="width:44px;height:44px;border-radius:22px;border:0;background:#26324a;color:#fff;font-size:20px">✕</button></div><div data-l style="flex:1;overflow-x:auto;overflow-y:hidden;display:flex;gap:16px;align-items:center;padding:6px 4px"></div>';
      document.body.appendChild(o);
      o.querySelector('[data-x]').onclick = function () { o.style.display = 'none'; };
      o.addEventListener('click', function (e) { if (e.target === o || e.target === o.querySelector('[data-l]')) o.style.display = 'none'; });
      o.querySelector('[data-all]').onclick = function () {
        var cs = o.querySelectorAll('[data-pkg]'); if (!cs.length) return;
        cs.forEach(function (c) { shut(c.dataset.pkg); });
        o.querySelector('[data-l]').innerHTML = '<p style="opacity:.75;font-size:18px;margin:auto">تم ✅ قفلت كل التطبيقات اللي بالخلفية</p>';
      };
      document.addEventListener('visibilitychange', function () { if (!document.hidden && o.style.display !== 'none') o._fill(); });
      o._fill = function () {
        var L = o.querySelector('[data-l]'), all = o.querySelector('[data-all]'); L.innerHTML = '';
        var bs = 'height:48px;border-radius:24px;border:0;color:#fff;font:700 17px sans-serif;padding:0 20px;margin:6px';
        if (typeof RUN === 'undefined') { all.style.display = 'none'; L.innerHTML = '<p style="opacity:.8;font-size:18px;margin:auto">حدّث لانشراتي لآخر إصدار عشان تشتغل هذي الميزة</p>'; return; }
        if (!RUN.hasAccess()) {
          all.style.display = 'none';
          L.innerHTML = '<div style="margin:auto;text-align:center;max-width:620px"><div style="font-size:20px;line-height:1.7;margin-bottom:10px">عشان أعرض لك التطبيقات المفتوحة، اسمح للانشراتي مرة وحدة بس:<br><span style="opacity:.75;font-size:16px">بتفتح لك صفحة، اختر «لانشراتي» وشغّل السماح، وارجع</span></div><button data-ok style="' + bs + ';background:#0a84ff">اسمح الحين</button><button data-sys style="' + bs + ';background:#26324a">قائمة النظام</button></div>';
          L.querySelector('[data-ok]').onclick = function () { if (!RUN.openAccess()) msg('شاشتك ما فيها صفحة السماح — جرّب «قائمة النظام»'); };
          L.querySelector('[data-sys]').onclick = function () { if (RUN.systemRecents()) o.style.display = 'none'; else msg('شاشتك ما تسمح تفتح قائمة النظام'); };
          return;
        }
        var list = [], hid = ls('runHid', {}); try { list = JSON.parse(RUN.list()); } catch (e) {}
        list = list.filter(function (a) { return !(hid[a.pkg] && a.t <= hid[a.pkg]); });
        all.style.display = list.length ? '' : 'none';
        if (!list.length) { L.innerHTML = '<p style="opacity:.75;font-size:18px;margin:auto">ما فيه تطبيقات مفتوحة 👍</p>'; return; }
        list.forEach(function (a) {
          var c = document.createElement('div'); c.dataset.pkg = a.pkg;
          c.style.cssText = 'position:relative;flex:0 0 170px;height:210px;border-radius:22px;background:linear-gradient(160deg,#1c2740,#111a2c);border:1px solid #33415f;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:10px;transition:transform .2s,opacity .2s';
          c.innerHTML = (a.img ? '<img src="' + a.img + '" style="width:80px;height:80px">' : SC[0].ic) + '<span style="font-size:17px;font-weight:700;max-width:150px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap"></span><small style="opacity:.65;font-size:13px">' + ago(a.t) + '</small><button style="position:absolute;top:8px;left:8px;width:36px;height:36px;border-radius:18px;border:0;background:rgba(255,255,255,.14);color:#fff;font-size:17px">✕</button>';
          c.querySelector('span').textContent = a.n;
          c.onclick = function () { o.style.display = 'none'; Android.openApp(a.pkg) || msg(a.n + ' مو موجود'); };
          c.querySelector('button').onclick = function (e) {
            e.stopPropagation(); shut(a.pkg);
            c.style.transform = 'translateY(-40px)'; c.style.opacity = '0';
            setTimeout(function () { c.remove(); if (!L.children.length) { all.style.display = 'none'; L.innerHTML = '<p style="opacity:.75;font-size:18px;margin:auto">ما فيه تطبيقات مفتوحة 👍</p>'; } }, 220);
          };
          L.appendChild(c);
        });
      };
    }
    o.style.display = 'flex'; o._fill();
  }
  window.lnRecents = recents;
  window.lnDrawer = function () { if (!A()) { msg('يشتغل في شاشة السيارة'); return; } drawer(); };

  /* ═══ أمان القيادة: والسيارة ماشية تختفي صورة الفيديو ويبقى الصوت، والباقي كله يشتغل عادي ═══ */
  var mvSince = 0, stSince = 0, lastFix = 0;
  function covers() {
    if (window.lnMoving && Date.now() - lastFix > 30000) window.lnMoving = false;
    var on = !!window.lnMoving;
    document.querySelectorAll('.ytHost,iframe[src*="youtube"],iframe[src*="youtu.be"],video').forEach(function (v) {
      var host = v.tagName === 'IFRAME' || v.tagName === 'VIDEO' ? v.parentNode : v;
      if (!host || host === document.body) return;
      var c = host.querySelector(':scope>[data-lnmv]');
      // المربع يعرض الخريطة الحية؟ الخريطة مو فيديو، فتبقى ظاهرة والسيارة ماشية
      var bm = host.querySelector(':scope>[data-boxmap]'), isMap = bm && bm.style.display !== 'none';
      if (!on || isMap) { if (c) c.remove(); return; }
      if (c || v.getBoundingClientRect().width < 80) return;
      if (getComputedStyle(host).position === 'static') host.style.position = 'relative';
      c = document.createElement('div'); c.setAttribute('data-lnmv', '1');
      c.style.cssText = 'position:absolute;top:0;right:0;bottom:0;left:0;z-index:50;background:#0b1220;color:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px;text-align:center;font:700 17px sans-serif;border-radius:inherit;padding:10px';
      c.innerHTML = '<span style="font-size:34px">🎵</span><span>السيارة ماشية — الصوت شغّال</span><small style="opacity:.7;font-size:13px">الصورة ترجع لما توقف</small>';
      host.appendChild(c);
    });
  }
  function onSpeed(kmh) {
    var now = Date.now(); lastFix = now;
    if (kmh > 8) { stSince = 0; if (!mvSince) mvSince = now; if (!window.lnMoving && now - mvSince > 3000) window.lnMoving = true; }
    else if (kmh < 3) { mvSince = 0; if (!stSince) stSince = now; if (window.lnMoving && now - stSince > 5000) window.lnMoving = false; }
    covers();
  }
  try { if (navigator.geolocation) navigator.geolocation.watchPosition(function (p) { var v = p.coords.speed; onSpeed(v == null || isNaN(v) ? 0 : v * 3.6); }, function () {}, { enableHighAccuracy: true, maximumAge: 1000, timeout: 20000 }); } catch (e) {}
  setInterval(function () { if (!window.BUSY || window.lnMoving) covers(); }, 1500);

  /* ═══ المكان التلقائي: الطقس والصلاة حسب المدينة اللي أنت فيها، وين ما رحت ═══ */
  function setPlace(lat, lng, city) {
    var old = ls('loc', null), oc = ls('city', '');
    var moved = !old || Math.abs(+old[0] - lat) + Math.abs(+old[1] - lng) > 0.05 || (city && city !== oc);
    lsSet('loc', [lat.toFixed(4), lng.toFixed(4)]); if (city) lsSet('city', city);
    if (!moved) return;
    var W0 = window;
    try { if (typeof W !== 'undefined' && typeof loadWx === 'function' && typeof showWx === 'function') { if (W) { W.city = city || W.city; } loadWx(); setTimeout(function () { try { if (W) { W.city = city || W.city; st.set('wx', W); showWx(); } } catch (e) {} }, 2500); } } catch (e) {}
    try { if (typeof LAT !== 'undefined' && typeof LNG !== 'undefined') { LAT = lat; LNG = lng; try { sto.set('loc', [lat, lng]); } catch (e) {} if (typeof prayers === 'function') prayers(); if (typeof loadWx === 'function') loadWx(); else if (typeof wx === 'function') wx(); } } catch (e) {}
    try { if (typeof wxGet === 'function') { var r = wxGet(lat, lng, city || 'مكانك'); if (r && r.then) r.then(function () { if (typeof prayTick === 'function') prayTick(); }).catch(function () {}); } } catch (e) {}
    try { if (typeof setLoc === 'function' && typeof fetchW === 'function' && (typeof S === 'undefined' || !S.city || S.city === 'auto')) { W0.wLoc = city || 'موقعك الحالي'; try { wLoc = city || 'موقعك الحالي'; } catch (e) {} setLoc(lat, lng, city || 'موقعك الحالي'); fetchW(lat, lng); } } catch (e) {}
  }
  function cityOf(lat, lng, cb) {
    fetch('https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=' + lat + '&longitude=' + lng + '&localityLanguage=ar').then(function (r) { return r.json(); }).then(function (j) { cb(j.city || j.locality || ''); }).catch(function () { cb(''); });
  }
  function byIp() {
    fetch('https://ipwho.is/?lang=ar').then(function (r) { return r.json(); }).then(function (j) {
      if (j && j.success !== false && j.latitude) setPlace(+j.latitude, +j.longitude, j.city || '');
      else throw 0;
    }).catch(function () {
      fetch('https://get.geojs.io/v1/ip/geo.json').then(function (r) { return r.json(); }).then(function (j) { if (j.latitude) cityOf(+j.latitude, +j.longitude, function (c) { setPlace(+j.latitude, +j.longitude, c || j.city || ''); }); }).catch(function () {});
    });
  }
  function locate() {
    var done = false, ok = function (lat, lng) { if (done) return; done = true; cityOf(lat, lng, function (c) { setPlace(lat, lng, c); }); };
    try { if (typeof RUN !== 'undefined') { var l = (RUN.lastLoc() || '').split(','); if (l.length >= 3 && Date.now() - +l[2] < 6 * 3600e3) ok(+l[0], +l[1]); } } catch (e) {}
    if (navigator.geolocation) try { navigator.geolocation.getCurrentPosition(function (p) { done = false; ok(p.coords.latitude, p.coords.longitude); }, function () {}, { timeout: 15000, maximumAge: 600000 }); } catch (e) {}
    setTimeout(function () { if (!done) byIp(); }, 16000);
  }
  setTimeout(locate, 2500); setInterval(locate, 15 * 60e3);

  /* ═══ أول ما يفتح: يعرض عليه يخلي لانشراتي الواجهة الأساسية ═══ */
  function askHome() {
    try { if (typeof RUN === 'undefined' || RUN.isDefaultHome() || ls('homeNo', 0) || sessionStorage.getItem('lnHomeAsk')) return; sessionStorage.setItem('lnHomeAsk', '1'); } catch (e) { return; }
    var o = document.createElement('div'); o.id = 'lnHome';
    o.style.cssText = 'position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147483005;background:rgba(0,0,0,.6);display:flex;align-items:center;justify-content:center;direction:rtl;font-family:sans-serif';
    var b = 'height:50px;border-radius:25px;border:0;font:700 17px sans-serif;padding:0 22px;margin:5px;color:#fff';
    /* علامة «ov show» تخلي يوتيوب الداخلي يختفي، لأنه فوق الصفحة وكان يغطي الرسالة: الشاشة توقف وما تدري ليش */
    o.innerHTML = '<i class="ov show" style="display:none!important"></i><div style="background:#141c2e;color:#fff;border:1px solid #33415f;border-radius:26px;padding:26px 30px;max-width:560px;text-align:center;box-shadow:0 12px 40px rgba(0,0,0,.5)">' + LOGO.replace('width="26" height="26"', 'width="64" height="64"') + '<div style="font-size:23px;font-weight:800;margin:10px 0 6px">تخلي لانشراتي الواجهة الأساسية؟</div><div style="opacity:.8;font-size:16px;line-height:1.7;margin-bottom:16px">كل ما تشغّل السيارة أو تضغط زر الرئيسية يطلع لك لانشراتي على طول.<br>بتطلع لك قائمة: اختر «لانشراتي» ثم «دائمًا».</div><button data-y style="' + b + ';background:#0a84ff">ثبّته أساسي</button><button data-l style="' + b + ';background:#26324a">بعدين</button><div><button data-n style="background:none;border:0;color:#8fa0bf;font-size:15px;margin-top:4px;padding:12px 22px;min-height:44px">لا تسألني مرة ثانية</button></div></div>';
    document.body.appendChild(o);
    o.querySelector('[data-y]').onclick = function () { o.remove(); if (!RUN.makeDefaultHome()) msg('افتح الإعدادات ← التطبيقات ← التطبيقات الافتراضية ← الواجهة الرئيسية، واختر لانشراتي'); };
    o.querySelector('[data-l]').onclick = function () { o.remove(); };
    o.querySelector('[data-n]').onclick = function () { lsSet('homeNo', 1); o.remove(); };
  }
  setTimeout(askHome, 3500);
  /* الشريط اللي تحت: 6 تطبيقات بالكثير في كل الواجهات (طلب أبو نواف).
     أزرار الواجهة نفسها ما تنحسب وتبقى دايم: لانشراتي، الإعدادات، صفحات الواجهة (القيادة، الرئيسية…)، كل التطبيقات، المفتوحة، أضف.
     التطبيقات: تطبيقات الواجهة بترتيبها أول، ثم اللي يضيفها لانشراتي (بلوتوث، الموسيقى، خرائط).
     الزايد يختفي من الشريط بس (ما ينحذف من إعداداتك)، ويرجع إذا شلت تطبيق */
  var DOCK_MAX = 6;
  var NOT_APP = /الإعدادات|الاعدادات|الضبط|شكل الواجهة|التطبيقات|المفتوحة|أضف|القيادة|رياضي|الأرض|الرئيسية|الصلاة|شاشة سودا|لانشراتي|settings|\bapps\b|recent|\bAdd\b|home|drive|sport/i;
  function isApp(x, ln) { var k = x.getAttribute('data-lnsc'); if (x === ln || k === 'apps' || k === 'recent') return false; if (k) return true; return !NOT_APP.test(x.textContent); }
  function cap() {
    var ln = document.querySelector('[data-lnbtn]'); if (!ln) return;
    var d = ln.parentNode, list = items(d).filter(function (x) { return x.getAttribute('data-lncap') || getComputedStyle(x).display !== 'none'; });
    var apps = list.filter(function (x) { return isApp(x, ln); });
    var order = apps.map(function (x, i) { return { x: x, r: x.getAttribute('data-lnsc') ? 1 : 0, i: i }; }).sort(function (a, b) { return a.r - b.r || a.i - b.i; });
    var keep = order.slice(0, DOCK_MAX).map(function (o) { return o.x; }), changed = false;
    list.forEach(function (x) {
      var show = !isApp(x, ln) || keep.indexOf(x) >= 0;
      if (show && x.getAttribute('data-lncap')) { x.style.display = ''; x.removeAttribute('data-lncap'); changed = true; }
      else if (!show && !x.getAttribute('data-lncap')) { x.style.display = 'none'; x.setAttribute('data-lncap', '1'); changed = true; }
    });
    if (changed) fitDock(d);
  }
  function make(c, ln) {
    var b = copy(ln); b.removeAttribute('data-lnbtn'); b.setAttribute('data-lnsc', c.k);
    var sv = b.querySelector('svg'); if (sv) { var s = document.createElement('span'); s.innerHTML = c.ic; var nv = s.firstChild; var cl = sv.getAttribute('class'); if (cl) nv.setAttribute('class', cl); nv.setAttribute('width', sv.getAttribute('width') || 26); nv.setAttribute('height', sv.getAttribute('height') || 26); sv.parentNode.replaceChild(nv, sv); }
    var w = document.createTreeWalker(b, NodeFilter.SHOW_TEXT), t, last = null; while ((t = w.nextNode())) if (t.nodeValue.trim()) last = t; if (last) last.nodeValue = c.n;
    var f = function (e) { e.preventDefault(); e.stopPropagation(); run(c.k); };
    b.addEventListener('click', f, true); b.addEventListener('pointerup', function (e) { e.stopPropagation(); }, true);
    return b;
  }
  /* لانشراتي ما ينوصل له إلا من صفحة التطبيقات: لو شال المستخدم زر «التطبيقات» من شريطه نرجّعه، عشان ما ينقفل عليه */
  function needApps() {
    var ln = document.querySelector('[data-lnbtn]'); if (!ln || window.ED) return;
    var d = ln.parentNode;
    if (d.querySelector('[data-lnsc=apps],[data-go=apps],[data-id=all],[data-pg=pApps],[data-tgt=apps],.tile.all')) return;
    try { if (typeof S !== 'undefined' && S && S.dock && d.querySelector('[data-dock]') && S.dock.some(function (a) { return a.k === 'apps'; })) return; } catch (e) {}
    if (items(d).some(function (x) { return x !== ln && SC[0].re.test(x.textContent); })) return;
    d.insertBefore(make(SC[0], ln), ln); fitDock(d);
  }
  function shortcuts() {
    if (window.__lnDockFixed) return;  /* واجهة محددة أزرار شريطها (مثل المنظر: خمسة بس) */
    if (!/\/o\//.test(location.pathname) && /\/index\.html$/.test(location.pathname)) return; /* الواجهات الأساسية لها شريطها الخاص */
    var ln = document.querySelector('[data-lnbtn]'); if (!ln) return;
    var d = ln.parentNode, txt = items(d).filter(function (x) { return x !== ln; }).map(function (x) { return x.textContent; }).join(' | ');
    var added = false;
    SC.forEach(function (c) {
      if (d.querySelector('[data-lnsc="' + c.k + '"]') || c.re.test(txt)) return;
      var b = make(c, ln);
      d.insertBefore(b, ln); added = true;
    });
    if (added) fitDock(d);
  }
  /* واجهة شريطها فاضي أو قليل وما فيها زر «التطبيقات»: زر صغير يفتح التطبيقات، عشان دايم فيه طريق للانشراتي */
  function appsShown() {
    return [].some.call(document.querySelectorAll('button,a,.tap,[onclick]'), function (e) { return /^(كل )?التطبيقات$|^(all )?apps$/i.test(e.textContent.trim()) && shown(e); });
  }
  function pill() {
    if (document.getElementById('lnPill') || document.querySelector('[data-lnbtn]') || appsShown()) return;
    var p = document.createElement('button'); p.id = 'lnPill';
    p.style.cssText = 'position:fixed;left:8px;bottom:8px;z-index:2147483001;display:flex;align-items:center;gap:6px;font:700 14px sans-serif;color:#fff;background:rgba(10,20,40,.75);border:1px solid rgba(255,255,255,.25);border-radius:16px;padding:6px 12px';
    p.innerHTML = SC[0].ic.replace('width="26" height="26"', 'width="20" height="20"') + 'التطبيقات'; p.onclick = function () { run('apps'); }; document.body.appendChild(p);
    /* يختار زاوية فاضية ما فيها زر، عشان ما يغطي أزرار الواجهة */
    setTimeout(function () {
      var pw = p.offsetWidth, ph = p.offsetHeight, W = innerWidth, H = innerHeight, best = null, bs = 1e9;
      var rs = [].map.call(document.querySelectorAll('button,a,.tap,[data-act],[data-dock],[onclick]'), function (e) { return e === p || p.contains(e) || e.id === 'lnMic' ? null : e.getBoundingClientRect(); }).filter(function (r) { return r && r.width > 1; });
      [[8, H - ph - 8], [W - pw - 8, H - ph - 8], [8, 8], [W - pw - 8, 8]].forEach(function (c, i) {
        var sc = i * 0.1; rs.forEach(function (b) { var ix = Math.min(c[0] + pw + 6, b.right) - Math.max(c[0] - 6, b.left), iy = Math.min(c[1] + ph + 6, b.bottom) - Math.max(c[1] - 6, b.top); if (ix > 0 && iy > 0) sc += ix * iy / Math.max(1, b.width * b.height) * 100 + 50; });
        if (sc < bs) { bs = sc; best = c; }
      });
      if (best) { p.style.left = best[0] + 'px'; p.style.top = best[1] + 'px'; p.style.bottom = 'auto'; }
    }, 300);
  }
  function start() { if (!add()) setTimeout(function () { if (!add()) pill(); }, 3000); setInterval(function () { if (!window.BUSY && !document.hidden) add(); }, 1500); }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', function () { setTimeout(start, 600); }); else setTimeout(start, 600);
})();

/* 🔔 لما ينزل تحديث: يطلع سؤال «الحين أو لاحقًا» فوق الواجهة الشغالة نفسها، أيًّا كانت • برمجة أبو نواف */
(function () {
  if (window.__lnUpd) return; window.__lnUpd = 1;
  var A = window.Android; if (!A || !A.version || !A.httpGet || !A.srcHash || !A.installApk) return;
  var REL = 'https://api.github.com/repos/05055love2-hue/tatbeeqati/releases/latest';
  var DL = 'https://github.com/05055love2-hue/tatbeeqati/releases/latest/download/';
  function g(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }
  function s(k, v) { try { localStorage.setItem('L_' + k, JSON.stringify(v)); } catch (e) {} }
  function num(v) { return String(v || '').replace(/^v/, '').split('.').map(Number); }
  function newer(a, b) { a = num(a); b = num(b); for (var i = 0; i < 3; i++) if ((a[i] || 0) !== (b[i] || 0)) return (a[i] || 0) > (b[i] || 0); return false; }
  function go() {
    if (!A.canInstall()) { A.toast('اسمح للانشراتي بتثبيت التحديثات، وارجع اضغط «حدّث الحين» مرة ثانية'); A.allowInstall(); return false; }
    if (window.RUN && RUN.updNow) RUN.updNow(); else if (A.installApk(DL + 'lanshrati.apk', 'lanshrati.apk')) A.toast('يتحمّل التحديث…');
    return true;
  }
  function ask(v) {
    if (document.getElementById('lnUpd')) return;
    var o = document.createElement('div'); o.id = 'lnUpd';
    o.style.cssText = 'position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147483007;background:rgba(0,0,0,.6);display:flex;align-items:center;justify-content:center;direction:rtl;font-family:sans-serif';
    var b = 'height:56px;border-radius:28px;border:0;font:800 19px sans-serif;padding:0 34px;margin:6px;color:#fff';
    /* علامة «ov show» تخلي يوتيوب الداخلي يختفي، لأنه فوق الصفحة وكان يغطي الرسالة: الشاشة توقف وما تدري ليش */
    o.innerHTML = '<i class="ov show" style="display:none!important"></i><div style="background:#141c2e;color:#fff;border:1px solid #33415f;border-radius:26px;padding:26px 34px;max-width:560px;text-align:center"><div style="font-size:24px;font-weight:800;margin-bottom:8px">⬆️ فيه تحديث جديد</div><div style="font-size:18px;opacity:.85;margin-bottom:18px">تبي تحدّث الحين أو لاحقًا؟</div><button data-y style="' + b + ';background:#0a84ff">حدّث الحين</button><button data-n style="' + b + ';background:#26324a">لاحقًا</button></div>';
    o.querySelector('[data-y]').onclick = function () { if (go()) o.remove(); };
    o.querySelector('[data-n]').onclick = function () { s('updLaterAt', Date.now()); o.remove(); };
    document.body.appendChild(o);
  }
  function check() {
    /* مو والسيارة ماشية، ولا إذا قال «لاحقًا» قبل أقل من ٣ ساعات */
    if (!g('autoUpd', true) || document.hidden || window.lnMoving || Date.now() - g('updLaterAt', 0) < 3 * 3600e3) return;
    fetch(REL + '?t=' + Date.now()).then(function (r) { return r.json(); }).then(function (j) {
      var v = String(j.tag_name || '').replace(/^v/, '');
      if (!v || !newer(v, A.version()) || g('updSame', '') === v + A.srcHash()) return;
      var me = null; try { me = JSON.parse(A.httpGet(DL + 'versions.json') || '{}').lanshrati; } catch (e) {}
      if (!me || !me.hash) return;
      if (me.hash === A.srcHash()) { s('updSame', v + A.srcHash()); return; }
      ask(v);
    }).catch(function () {});
  }
  setTimeout(check, 20000); setInterval(check, 30 * 60e3);
})();
/* زر الرجوع في الشاشة: يقفل الصفحة أو النافذة المفتوحة (صفحة التطبيقات وغيرها) ويرجعك للرئيسية،
   بدل ما يضغط المستخدم رجوع وما يصير شي. الواجهات اللي لها رجوع خاص فيها تشتغل أول • برمجة أبو نواف */
(function () {
  if (window.__lnBack) return; window.__lnBack = 1;
  function vis(e) {
    var r = e.getBoundingClientRect(); if (r.width < 4 || r.height < 4) return false;
    var x = r.left + r.width / 2, y = r.top + r.height / 2;
    if (x < 0 || y < 0 || x > innerWidth || y > innerHeight) return false;
    var t = document.elementFromPoint(x, y); return !!t && (t === e || e.contains(t));
  }
  function layer(e) {
    for (var a = e.parentElement; a && a !== document.body; a = a.parentElement) {
      var c = getComputedStyle(a);
      if ((c.position === 'fixed' || c.position === 'absolute') && (parseInt(c.zIndex, 10) || 0) >= 2) {
        var r = a.getBoundingClientRect(); if (r.width * r.height > innerWidth * innerHeight * 0.3) return true;
      }
    }
    return false;
  }
  function lnBack() {
    var q = document.querySelectorAll('button,[role=button],[onclick]'), best = null, bt = 1e9;
    for (var i = 0; i < q.length; i++) {
      var e = q[i]; if (e.id === 'lnMic' || e.closest('#lnMic,[id^=yt]')) continue;
      var tx = (e.textContent || '').trim(), al = (e.getAttribute('aria-label') || '').trim();
      var isB = e.id === 'aBack' || /^(✕|×|✖️?)$/.test(tx) || /^(رجوع|إغلاق|سكّر|close|back)$/i.test(al);
      if (!isB || !vis(e) || !(e.id === 'aBack' || layer(e))) continue;
      var top = e.getBoundingClientRect().top; if (top < bt) { bt = top; best = e; }
    }
    if (best) { best.click(); return true; }
    var h = document.querySelector('[data-pg="pHome"]');
    if (h && !h.classList.contains('on') && vis(h)) { h.click(); return true; }
    h = document.querySelector('[data-tgt="home"]');
    if (h && !h.classList.contains('act') && vis(h)) { h.click(); return true; }
    return false;
  }
  function hook() {
    var own = window.appBack;
    if (own && own.__ln) return;
    // خريطة لانشراتي ولوحة البلوتوث فوق كل شي، فزر الرجوع يقفلها أول (قبل كان أول ضغطة ما تسوي شي، والثانية ممكن تطلعك من التطبيق)
    var f = function () { try { if (window.LSED && LSED.isOn && LSED.isOn()) { LSED.stop(); return true; } var u = document.querySelector('#lnUpd [data-n]'); if (u) { u.click(); return true; } } catch (e) { } try { if (window.LNICO && LNICO.back()) return true; } catch (e) { } try { if (window.LNAV && LNAV.isOpen()) { LNAV.close(); return true; } if (window.LBT && LBT.isOpen()) { LBT.close(); return true; } } catch (e) { } try { if (window.LISL_close && LISL_close()) return true; } catch (e) { } try { if (own && own()) return true; } catch (e) { } try { return lnBack(); } catch (e) { return false; } };
    f.__ln = 1; window.appBack = f;
  }
  hook(); addEventListener('load', function () { setTimeout(hook, 0); });
})();
