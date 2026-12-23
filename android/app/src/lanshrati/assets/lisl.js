/* لانشراتي: الجزيرة (مثل دايناميك آيلاند في الآيفون) • برمجة أبو نواف
   شريط أسود صغير فوق الشاشة يطلع لحاله: لما تشتغل أغنية، أو يقرب وقت الأذان.
   ضغطة عليه تكبّره وتطلع أزرار التحكم. إذا ما فيه شي، يختفي. */
(function () {
  if (window.__lisl) return; window.__lisl = 1;
  var EN = window.LANG === 'en';
  function t(a, e) { return EN ? e : a; }
  function on() { try { var s = JSON.parse(localStorage.getItem('LS_set') || '{}') || {}; return s.isl === true; } catch (e) { return false; } } /* مطفية إلا إذا شغّلها صاحب الشاشة من الإعدادات */
  function lg(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }

  var css = document.createElement('style');
  css.textContent =
    '#lisl div,#lisl button,#lisl span,#lisl b,#lisl small,#lisl svg,#lisl i{position:static;float:none;top:auto;right:auto;bottom:auto;left:auto;transform:none;letter-spacing:normal;text-transform:none;opacity:1;visibility:visible;box-sizing:border-box;margin:0}' +
    '#lisl{position:fixed;top:6px;left:50%;transform:translateX(-50%);z-index:2147482990;direction:rtl;font-family:inherit;color:#fff;background:#000;border-radius:22px;' +
    'box-shadow:0 6px 22px rgba(0,0,0,.45),0 0 0 1px rgba(255,255,255,.08);overflow:hidden;cursor:pointer;-webkit-tap-highlight-color:transparent;' +
    'height:40px;max-width:min(360px,70vw);min-width:120px;transition:height .32s cubic-bezier(.2,.9,.25,1),max-width .32s cubic-bezier(.2,.9,.25,1),border-radius .32s,opacity .25s;opacity:0;pointer-events:none}' +
    '#lisl.vis{opacity:1;pointer-events:auto}' +
    '#lisl.big{height:150px;max-width:min(520px,92vw);width:min(520px,92vw);border-radius:34px;cursor:default}' +
    '#lisl .is-row{display:flex;align-items:center;gap:10px;height:40px;padding:0 16px;white-space:nowrap}' +
    '#lisl .is-row b{font-size:15px;font-weight:700;overflow:hidden;text-overflow:ellipsis;max-width:240px}' +
    '#lisl .is-row small{font-size:13px;opacity:.7}' +
    '#lisl .is-eq{display:flex;gap:3px;align-items:flex-end;height:18px;direction:ltr}' +
    '#lisl .is-eq i{display:block;width:3px;height:6px;border-radius:2px;background:#30d158;animation:islEq 1s ease-in-out infinite}' +
    '#lisl .is-eq i:nth-child(2){animation-delay:.2s}#lisl .is-eq i:nth-child(3){animation-delay:.4s}#lisl .is-eq i:nth-child(4){animation-delay:.6s}' +
    '#lisl.pause .is-eq i{animation:none;height:4px;background:#8e8e93}' +
    '@keyframes islEq{0%,100%{height:5px}50%{height:18px}}' +
    '#lisl .is-big{display:none;padding:6px 18px 12px}' +
    '#lisl.big .is-big{display:block}#lisl.big .is-row{padding-top:6px}' +
    '#lisl .is-ctl{display:flex;justify-content:center;align-items:center;gap:26px;direction:ltr;margin-top:6px}' +
    '#lisl .is-ctl button{border:0;background:rgba(255,255,255,.12);color:#fff;width:58px;height:58px;border-radius:50%;display:flex;align-items:center;justify-content:center;cursor:pointer}' +
    '#lisl .is-ctl button:active{background:rgba(255,255,255,.28)}#lisl .is-ctl svg{width:28px;height:28px;fill:#fff}' +
    '#lisl .is-x{border:0;background:rgba(255,255,255,.14);color:#fff;width:36px;height:36px;border-radius:50%;font-size:16px;margin-inline-start:auto;display:none;cursor:pointer}' +
    '#lisl.big .is-x{display:block}' +
    '#lisl .is-pr{display:flex;justify-content:space-between;gap:6px;margin-top:10px;direction:rtl}' +
    '#lisl .is-pr div{flex:1;text-align:center;background:rgba(255,255,255,.08);border-radius:14px;padding:8px 2px;font-size:13px}' +
    '#lisl .is-pr div.nx{background:#2f7cf6}#lisl .is-pr b{display:block;font-size:15px;margin-top:2px}';
  document.head.appendChild(css);

  var PREV = '<svg viewBox="0 0 24 24"><path d="M6 5h2v14H6zM20 5v14L9 12z"/></svg>',
    PLAY = '<svg viewBox="0 0 24 24"><path d="M7 4v16l13-8z"/></svg>',
    PAUSE = '<svg viewBox="0 0 24 24"><path d="M6 5h4v14H6zM14 5h4v14h-4z"/></svg>',
    NEXT = '<svg viewBox="0 0 24 24"><path d="M16 5h2v14h-2zM4 5v14l11-7z"/></svg>';

  var el = document.createElement('div'); el.id = 'lisl'; el.setAttribute('role', 'status');
  el.innerHTML = '<div class="is-row"><span class="is-ic"></span><b class="is-t"></b><small class="is-s"></small>' +
    '<button class="is-x" type="button" aria-label="' + t('إغلاق', 'Close') + '">✕</button></div>' +
    '<div class="is-big"></div>';
  document.documentElement.appendChild(el);
  var $ = function (s) { return el.querySelector(s); };

  /* مواقيت الصلاة: نفس حساب لانشراتي (أم القرى) */
  var PN = EN ? ['Fajr', 'Dhuhr', 'Asr', 'Maghrib', 'Isha'] : ['الفجر', 'الظهر', 'العصر', 'المغرب', 'العشاء'];
  function fmt(h) { var H = Math.floor(h), M = Math.round((h - H) * 60); if (M === 60) { H++; M = 0; } var f12 = String(lg('fmt', '12')) !== '24'; var hh = f12 ? (H % 12 || 12) : H; return hh + ':' + (M < 10 ? '0' : '') + M; }
  function prayers() {
    if (typeof window.LN_prTimes !== 'function') return null;
    var l = lg('loc', null), lat = l ? +l[0] : 24.71, lng = l ? +l[1] : 46.68, now = new Date();
    try {
      var x = LN_prTimes(new Date(now.getFullYear(), now.getMonth(), now.getDate()), lat, lng);
      var nowH = now.getHours() + now.getMinutes() / 60 + now.getSeconds() / 3600, nx = -1;
      for (var i = 0; i < 5; i++) if (x[i] > nowH - 5 / 60) { nx = i; break; }
      return { list: x, next: nx, mins: nx < 0 ? 1e9 : Math.round((x[nx] - nowH) * 60) };
    } catch (e) { return null; }
  }

  function media() { var i = {}; try { if (window.BTM && BTM.info) i = JSON.parse(BTM.info()) || {}; } catch (e) { } return i; }

  var big = false, mode = '', lastKey = '';
  function state() {
    var p = prayers();
    if (p && p.next >= 0 && p.mins <= 10) return { k: 'pray', p: p };
    var m = media();
    if (m.t) return { k: 'music', m: m };
    return null;
  }
  function blocked() { return !on() || window.ED || document.getElementById('lsSleep') || document.querySelector('.ov.show') || (document.getElementById('lcc') && document.getElementById('lcc').classList.contains('show')); }

  function paint() {
    if (document.hidden) return;
    var s = blocked() ? null : state();
    if (!s) { el.classList.remove('vis', 'big'); big = false; mode = ''; return; }
    if (!el.classList.contains('vis') && mode !== s.k) spotAt = 0;
    place();
    if (noRoom && s.k === 'music' && !big) { el.classList.remove('vis'); mode = s.k; return; }
    el.classList.add('vis'); mode = s.k;
    if (s.k === 'music') {
      var playing = s.m.p !== false;
      el.classList.toggle('pause', !playing);
      var key = 'm' + s.m.t + '|' + (s.m.a || '') + '|' + playing + '|' + big;
      if (key === lastKey) return; lastKey = key;
      $('.is-ic').innerHTML = '<span class="is-eq"><i></i><i></i><i></i><i></i></span>';
      $('.is-t').textContent = s.m.t; $('.is-s').textContent = big ? (s.m.a || '') : '';
      $('.is-big').innerHTML = '<div class="is-ctl"><button type="button" data-m="prev" aria-label="' + t('السابق', 'Previous') + '">' + PREV + '</button>' +
        '<button type="button" data-m="play" aria-label="' + t('تشغيل', 'Play') + '">' + (playing ? PAUSE : PLAY) + '</button>' +
        '<button type="button" data-m="next" aria-label="' + t('التالي', 'Next') + '">' + NEXT + '</button></div>';
    } else {
      el.classList.remove('pause');
      var p = s.p, nm = PN[p.next], key2 = 'p' + p.next + '|' + p.mins + '|' + big;
      if (key2 === lastKey) return; lastKey = key2;
      $('.is-ic').textContent = '🕌';
      $('.is-t').textContent = p.mins <= 0 ? t('حان وقت ' + nm, 'Time for ' + nm) : nm;
      $('.is-s').textContent = p.mins <= 0 ? '' : t('بعد ' + p.mins + ' د', 'in ' + p.mins + ' min');
      var h = '<div class="is-pr">';
      for (var i = 0; i < 5; i++) h += '<div class="' + (i === p.next ? 'nx' : '') + '">' + PN[i] + '<b>' + fmt(p.list[i]) + '</b></div>';
      $('.is-big').innerHTML = h + '</div>';
    }
  }
  /* مكان الجزيرة: بالنص فوق، وإذا فيه كلام أو زر تحتها (مثل عداد السرعة) تنتقل لمكان فاضي فوق */
  var spotAt = 0;
  function busyAt(x0, w) {
    var n = 0, pe = el.style.pointerEvents; el.style.pointerEvents = 'none'; el.style.visibility = 'hidden';
    for (var i = 0; i < 7; i++) for (var j = 0; j < 2; j++) {
      var x = x0 + w * (i + .5) / 7, y = 14 + j * 22, e = document.elementFromPoint(x, y);
      if (!e || e === document.documentElement || e === document.body) continue;
      var tx = false; for (var c = e.firstChild; c; c = c.nextSibling) if (c.nodeType === 3 && c.textContent.trim()) { tx = true; break; }
      if (e.closest('button,a,[onclick],[role=button],input,select')) n += 10; else if (tx || e.closest('svg,img,canvas')) n++;
    }
    el.style.pointerEvents = pe; el.style.visibility = '';
    return n;
  }
  function place() {
    var n0 = Date.now(); if (n0 - spotAt < 8000 || big) return; spotAt = n0;
    var W = innerWidth, w = Math.min(380, W * .7), xs = [W / 2, W * .72, W * .28], best = xs[0], bn = 1e9;
    for (var k = 0; k < xs.length; k++) { var n = busyAt(xs[k] - w / 2, w) + k * .5; if (n < bn) { bn = n; best = xs[k]; } if (n < 1) break; }
    el.style.left = Math.round(best) + 'px';
    /* إذا كل الأماكن فوق فيها أزرار، ما نطلع الجزيرة للأغنية عشان ما تغطي زر (الأغنية موجودة في مركز التحكم) */
    noRoom = bn >= 10;
  }
  var noRoom = false;
  addEventListener('resize', function () { spotAt = 0; });
  var smallLeft = '';
  function setBig(b) { if (b) { smallLeft = el.style.left; el.style.left = '50%'; } else if (smallLeft) { el.style.left = smallLeft; } big = b; el.classList.toggle('big', b); lastKey = ''; paint(); }
  window.LISL_close = function () { if (big) { setBig(false); return true; } return false; };

  /* منع تكرار الضغط */
  var lastTap = 0;
  el.addEventListener('click', function (e) {
    e.stopPropagation();
    var n = Date.now(); if (n - lastTap < 350) return; lastTap = n;
    if (e.target.closest('.is-x')) { setBig(false); return; }
    var b = e.target.closest('[data-m]');
    if (b) {
      var c = b.getAttribute('data-m'), done = false;
      try { if (window.BTM && BTM.ctl) { BTM.ctl(c); done = true; } } catch (x) { }
      if (!done) try { Native.mediaKey(({ prev: 88, play: 85, next: 87 })[c]); } catch (x) { }
      setTimeout(function () { lastKey = ''; paint(); }, 700);
      return;
    }
    if (!big) setBig(true);
  });
  /* ضغطة برا الجزيرة وهي كبيرة: ترجع صغيرة */
  document.addEventListener('pointerdown', function (e) { if (big && !el.contains(e.target)) setBig(false); }, true);

  setInterval(paint, 2000); setTimeout(paint, 1200);
  document.addEventListener('visibilitychange', function () { if (!document.hidden) { lastKey = ''; paint(); } });
})();
