/* لانشراتي: مركز التحكم — اسحب من فوق الشاشة لتحت، مثل الآيفون • برمجة أبو نواف
   يشتغل في كل الواجهات، ويستخدم بس الأوامر الموجودة في التطبيق (الواي فاي، البلوتوث، الصوت، الإضاءة، المشغّل) */
(function () {
  if (window.__lcc) return; window.__lcc = 1;
  var EN = window.LANG === 'en';
  function t(a, e) { return EN ? e : a; }
  function on() { try { var s = JSON.parse(localStorage.getItem('LS_set') || '{}') || {}; return s.cc !== false; } catch (e) { return true; } }
  function sget(k, d) { try { var s = JSON.parse(localStorage.getItem('LS_set') || '{}') || {}; return k in s ? s[k] : d; } catch (e) { return d; } }
  function sset(k, v) { if (window.LS_set) LS_set(k, v); else try { var s = JSON.parse(localStorage.getItem('LS_set') || '{}') || {}; s[k] = v; localStorage.setItem('LS_set', JSON.stringify(s)); } catch (e) { } if (window.LS_scrApply) LS_scrApply(); }
  var ROOT = location.pathname.indexOf('/o/') >= 0 ? '../../' : '';

  var css = document.createElement('style');
  css.textContent =
    '#lcc div,#lcc button,#lcc span,#lcc b,#lcc small,#lcc p,#lcc input,#lcc svg{position:static;float:none;top:auto;right:auto;bottom:auto;left:auto;transform:none;letter-spacing:normal;text-transform:none;opacity:1;visibility:visible;box-sizing:border-box}' +
    '#lcc{position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147483000;display:none;direction:rtl;font-family:inherit;-webkit-tap-highlight-color:transparent}' +
    '#lcc.show{display:block}' +
    '#lcc .lcc-bk{position:absolute;top:0;right:0;bottom:0;left:0;background:rgba(4,8,16,.6);opacity:0;transition:opacity .25s}' +
    '#lcc.in .lcc-bk{opacity:1}' +
    '#lcc .lcc-pn{position:absolute;top:0;left:50%;width:min(720px,94vw);max-height:92vh;overflow:auto;transform:translate(-50%,-105%);transition:transform .32s cubic-bezier(.2,.9,.25,1);' +
    'padding:18px;box-sizing:border-box;border-radius:0 0 30px 30px;background:rgba(24,30,44,.9);backdrop-filter:blur(12px);-webkit-backdrop-filter:blur(12px);' +
    'box-shadow:0 18px 50px rgba(0,0,0,.45),inset 0 -1px 0 rgba(255,255,255,.12);color:#fff}' +
    '#lcc.in .lcc-pn{transform:translate(-50%,0)}' +
    '#lcc .lcc-gr{display:grid;grid-template-columns:repeat(4,1fr);gap:12px}' +
    '#lcc .lcc-tl{border:0;margin:0;min-height:86px;border-radius:22px;background:rgba(255,255,255,.12);color:#fff;font:inherit;font-size:14px;font-weight:700;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:7px;padding:8px;cursor:pointer;transition:background .2s,transform .12s}' +
    '#lcc .lcc-tl:active{transform:scale(.95)}' +
    '#lcc .lcc-tl.on{background:#2f7cf6}' +
    '#lcc .lcc-tl svg{width:30px;height:30px;fill:none;stroke:#fff;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}' +
    '#lcc .lcc-md{grid-column:span 2;grid-row:span 2;min-height:184px;border-radius:22px;background:rgba(255,255,255,.12);padding:14px;box-sizing:border-box;display:flex;flex-direction:column;justify-content:space-between}' +
    '#lcc .lcc-md b{font-size:17px;display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}#lcc .lcc-md small{opacity:.7;font-size:13px;display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}' +
    '#lcc .lcc-mc{display:flex;justify-content:space-around;align-items:center;direction:ltr}' +
    '#lcc .lcc-mc button{border:0;background:none;color:#fff;width:60px;height:60px;border-radius:50%;display:flex;align-items:center;justify-content:center;cursor:pointer}' +
    '#lcc .lcc-mc button:active{background:rgba(255,255,255,.15)}#lcc .lcc-mc svg{width:30px;height:30px;fill:#fff}' +
    '#lcc .lcc-sl{grid-column:span 2;border-radius:22px;background:rgba(255,255,255,.12);padding:10px 14px;box-sizing:border-box;display:flex;align-items:center;gap:12px;min-height:86px}' +
    '#lcc .lcc-sl input{flex:1;height:44px;accent-color:#fff;direction:ltr}' +
    '#lcc .lcc-sl span{font-size:22px;width:30px;text-align:center}' +
    '#lcc .lcc-vb{border:0;background:rgba(255,255,255,.16);color:#fff;font:inherit;font-size:24px;font-weight:800;width:56px;height:56px;border-radius:16px;cursor:pointer}' +
    '#lcc .lcc-vb:active{background:rgba(255,255,255,.3)}' +
    '#lcc .lcc-hd{display:flex;align-items:center;justify-content:space-between;margin-bottom:12px}' +
    '#lcc .lcc-hd p{margin:0;font-size:15px;opacity:.75;font-weight:700}' +
    '#lcc .lcc-x{border:0;background:rgba(255,255,255,.16);color:#fff;width:44px;height:44px;border-radius:50%;font-size:20px;cursor:pointer}' +
    '#lcc .lcc-gp{width:60px;height:5px;border-radius:3px;background:rgba(255,255,255,.45);margin:14px auto 0}';
  document.head.appendChild(css);

  var IC = {
    wifi: '<svg viewBox="0 0 24 24"><path d="M2 8.5a15 15 0 0 1 20 0M5 12a10 10 0 0 1 14 0M8.5 15.5a5 5 0 0 1 7 0"/><circle cx="12" cy="19" r="1" fill="#fff"/></svg>',
    bt: '<svg viewBox="0 0 24 24"><path d="M7 7l10 10-5 4V3l5 4L7 17"/></svg>',
    moon: '<svg viewBox="0 0 24 24"><path d="M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"/></svg>',
    sun: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>',
    gear: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></svg>',
    stack: '<svg viewBox="0 0 24 24"><rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2"/></svg>',
    bulb: '<svg viewBox="0 0 24 24"><path d="M9 18h6M10 22h4M12 2a7 7 0 0 0-4 12.7V17h8v-2.3A7 7 0 0 0 12 2z"/></svg>',
    grid: '<svg viewBox="0 0 24 24"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg>'
  };
  var PREV = '<svg viewBox="0 0 24 24"><path d="M6 5h2v14H6zM20 5v14L9 12z"/></svg>',
    PLAY = '<svg viewBox="0 0 24 24"><path d="M7 4v16l13-8z"/></svg>',
    NEXT = '<svg viewBox="0 0 24 24"><path d="M16 5h2v14h-2zM4 5v14l11-7z"/></svg>';

  var el = document.createElement('div'); el.id = 'lcc';
  el.innerHTML = '<div class="lcc-bk"></div><div class="lcc-pn" role="dialog" aria-label="' + t('مركز التحكم', 'Control Center') + '">' +
    '<div class="lcc-hd"><p>' + t('مركز التحكم', 'Control Center') + '</p><button class="lcc-x" type="button" aria-label="' + t('إغلاق', 'Close') + '">✕</button></div>' +
    '<div class="lcc-gr">' +
    '<button class="lcc-tl" type="button" data-c="wifi">' + IC.wifi + '<span>' + t('واي فاي', 'Wi-Fi') + '</span></button>' +
    '<button class="lcc-tl" type="button" data-c="bt">' + IC.bt + '<span>' + t('بلوتوث', 'Bluetooth') + '</span></button>' +
    '<div class="lcc-md"><div><small>' + t('يُشغَّل الآن', 'Now playing') + '</small><b data-m="t">' + t('المشغّل', 'Player') + '</b><small data-m="a"></small></div>' +
    '<div class="lcc-mc"><button type="button" data-k="88" aria-label="' + t('السابق', 'Previous') + '">' + PREV + '</button><button type="button" data-k="85" aria-label="' + t('تشغيل', 'Play') + '">' + PLAY + '</button><button type="button" data-k="87" aria-label="' + t('التالي', 'Next') + '">' + NEXT + '</button></div></div>' +
    '<button class="lcc-tl" type="button" data-c="keep">' + IC.bulb + '<span>' + t('الشاشة منوّرة', 'Keep on') + '</span></button>' +
    '<button class="lcc-tl" type="button" data-c="sleep">' + IC.moon + '<span>' + t('سبات الشاشة', 'Sleep') + '</span></button>' +
    '<div class="lcc-sl"><span>🔆</span><input type="range" min="5" max="100" step="1" data-c="br" aria-label="' + t('الإضاءة', 'Brightness') + '"></div>' +
    '<div class="lcc-sl"><span>🔊</span><button class="lcc-vb" type="button" data-v="-1" aria-label="' + t('الصوت أقل', 'Volume down') + '">−</button><div style="flex:1;text-align:center;font-weight:700">' + t('الصوت', 'Volume') + '</div><button class="lcc-vb" type="button" data-v="1" aria-label="' + t('الصوت أعلى', 'Volume up') + '">+</button></div>' +
    '<button class="lcc-tl" type="button" data-c="apps">' + IC.grid + '<span>' + t('كل التطبيقات', 'All apps') + '</span></button>' +
    '<button class="lcc-tl" type="button" data-c="recent">' + IC.stack + '<span>' + t('المفتوحة', 'Open apps') + '</span></button>' +
    '<button class="lcc-tl" type="button" data-c="set">' + IC.gear + '<span>' + t('الإعدادات', 'Settings') + '</span></button>' +
    '<button class="lcc-tl" type="button" data-c="dev">' + IC.sun + '<span>' + t('إعدادات الشاشة', 'System') + '</span></button>' +
    '</div><div class="lcc-gp"></div></div>';
  /* نحطه على الصفحة نفسها (مو داخل الواجهة) عشان ما يكبر أو يصغر مع الواجهات اللي تكبّر نفسها */
  document.documentElement.appendChild(el);
  var pn = el.querySelector('.lcc-pn');

  function q(s) { return el.querySelector(s); }
  function wifiOn() { try { return !!Android.wifiOn(); } catch (e) { return false; } }
  function btOn() { try { return !!JSON.parse(BTD.state()).on; } catch (e) { return false; } }
  function keepOn() { var k = sget('keep', false); return k === true || k === 'on'; }
  function paint() {
    q('[data-c=wifi]').classList.toggle('on', wifiOn());
    q('[data-c=bt]').classList.toggle('on', btOn());
    q('[data-c=keep]').classList.toggle('on', keepOn());
    var b = +sget('bright', -1); q('[data-c=br]').value = b > 0 ? Math.round(b * 100) : 60;
    var i = {}; try { if (window.BTM && BTM.info) i = JSON.parse(BTM.info()) || {}; } catch (e) { }
    q('[data-m=t]').textContent = i.t || t('المشغّل', 'Player');
    q('[data-m=a]').textContent = i.t ? (i.a || '') : t('شغّل أغنية وتتحكم فيها من هنا', 'Play something to control it here');
    q('[data-k="85"]').innerHTML = i.t && i.p !== false ? '<svg viewBox="0 0 24 24"><path d="M6 5h4v14H6zM14 5h4v14h-4z"/></svg>' : PLAY;
  }
  var pt = 0;
  function open() {
    if (el.classList.contains('show')) return;
    paint(); el.classList.add('show'); void el.offsetWidth; el.classList.add('in');
    clearInterval(pt); pt = setInterval(paint, 1500);
  }
  function close() {
    if (!el.classList.contains('show')) return;
    clearInterval(pt); el.classList.remove('in');
    setTimeout(function () { el.classList.remove('show'); }, 300);
  }
  window.LCC_open = open; window.LCC_close = close;
  q('.lcc-bk').onclick = close; q('.lcc-x').onclick = close;

  /* منع تكرار الضغط: كل زر ينتظر شوي قبل ما ينضغط مرة ثانية */
  var lastTap = {};
  function once(k) { var n = Date.now(); if (lastTap[k] && n - lastTap[k] < 450) return false; lastTap[k] = n; return true; }
  function toast(m) { if (window.LS_hud) LS_hud(m); }
  function go(u) { close(); setTimeout(function () { location.href = ROOT + u; }, 250); }

  el.addEventListener('click', function (e) {
    var b = e.target.closest('[data-c],[data-k],[data-v]'); if (!b || b.tagName === 'INPUT') return;
    var c = b.getAttribute('data-c') || ('k' + b.getAttribute('data-k')) || ('v' + b.getAttribute('data-v'));
    if (!once(c + (b.getAttribute('data-v') || ''))) return;
    if (b.hasAttribute('data-k')) { try { Native.mediaKey(+b.getAttribute('data-k')); } catch (x) { try { BTM.ctl(({ 88: 'prev', 85: 'play', 87: 'next' })[b.getAttribute('data-k')]); } catch (y) { toast(t('يشتغل في شاشة السيارة', 'Works on the car screen')); } } setTimeout(paint, 700); return; }
    if (b.hasAttribute('data-v')) { try { Native.vol(+b.getAttribute('data-v')); } catch (x) { toast(t('يشتغل في شاشة السيارة', 'Works on the car screen')); } return; }
    if (c === 'wifi') {
      var w = !wifiOn(), ok = false; try { ok = Android.setWifi(w); } catch (x) { }
      if (!ok) { try { Android.openSettings('android.settings.WIFI_SETTINGS'); close(); } catch (x) { toast(t('يشتغل في شاشة السيارة', 'Works on the car screen')); } }
      setTimeout(paint, 900); return;
    }
    if (c === 'bt') {
      try { if (!btOn() && BTD.enable) BTD.enable(); else BTD.settings(); } catch (x) { try { Android.openSettings('android.settings.BLUETOOTH_SETTINGS'); } catch (y) { toast(t('يشتغل في شاشة السيارة', 'Works on the car screen')); } }
      setTimeout(paint, 1200); return;
    }
    if (c === 'keep') { sset('keep', !keepOn()); paint(); toast(keepOn() ? t('الشاشة تبقى منوّرة', 'Screen stays on') : t('الشاشة ترجع طبيعية', 'Screen back to normal')); return; }
    if (c === 'sleep') { close(); setTimeout(function () { if (window.LS_sleepNow) LS_sleepNow(); }, 320); return; }
    if (c === 'apps') { close(); setTimeout(function () { if (typeof window.openApps === 'function' && !ROOT && /index\.html$|\/$/.test(location.pathname)) openApps(); else { var a = document.querySelector('[data-go=apps],[data-pg=pApps],[data-id=all],[data-lnsc=apps],[data-tgt=apps],.tile.all'); if (a) a.click(); else if (window.lnDrawer) lnDrawer(); else go('index.html#apps'); } }, 320); return; }
    if (c === 'recent') { close(); setTimeout(function () { if (window.lnRecents) { lnRecents(); return; } try { if (window.RUN && RUN.systemRecents && RUN.systemRecents()) return; } catch (x) { } toast(t('يشتغل في شاشة السيارة', 'Works on the car screen')); }, 320); return; }
    if (c === 'set') { go('index.html#set'); return; }
    if (c === 'dev') { close(); try { Android.openSettings('android.settings.SETTINGS'); } catch (x) { toast(t('يشتغل في شاشة السيارة', 'Works on the car screen')); } return; }
  });
  q('[data-c=br]').addEventListener('input', function (e) { sset('bright', Math.round(+e.target.value) / 100); });

  /* السحب من فوق: يبدأ من أعلى الشاشة وينزل لتحت */
  var sy = null, sx = 0, mv = false;
  function blocked() { return !on() || window.ED || document.getElementById('lsSleep') || document.querySelector('.ov.show'); }
  function start(x, y) {
    sy = null; if (blocked() || el.classList.contains('show')) return;
    if (y > 34) return;
    var W = innerWidth, s = {}; try { s = JSON.parse(localStorage.getItem('LS_set') || '{}') || {}; } catch (e) { }
    if ((s.swVol && x > W - 50) || (s.swBr && x < 50)) return;
    sy = y; sx = x; mv = false;
  }
  function move(x, y, e) {
    if (sy === null) return;
    var dy = y - sy;
    if (Math.abs(x - sx) > 90 && dy < 40) { sy = null; return; }
    if (dy > 12) { mv = true; if (e && e.cancelable) e.preventDefault(); }
    if (dy > 55) { sy = null; open(); }
  }
  document.addEventListener('touchstart', function (e) { var p = e.touches[0]; if (p) start(p.clientX, p.clientY); }, { passive: true, capture: true });
  document.addEventListener('touchmove', function (e) { var p = e.touches[0]; if (p) move(p.clientX, p.clientY, e); }, { passive: false, capture: true });
  document.addEventListener('touchend', function () { sy = null; }, { passive: true, capture: true });
  /* اللوحة نفسها: اسحبها لفوق وتتقفل */
  var cy = null;
  pn.addEventListener('touchstart', function (e) { cy = e.touches[0].clientY; }, { passive: true });
  pn.addEventListener('touchmove', function (e) { if (cy !== null && cy - e.touches[0].clientY > 60 && pn.scrollTop <= 0) { cy = null; close(); } }, { passive: true });
})();
