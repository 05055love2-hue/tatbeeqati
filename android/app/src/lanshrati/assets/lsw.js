/* لانشراتي: مفاتيح التشغيل والإيقاف بشكل الآيفون في الإعدادات • برمجة أبو نواف
   ما يغيّر أي وظيفة: الأزرار القديمة (شغّال / مطفي) تبقى في مكانها مخفية،
   والمفتاح يضغط الزر المناسب، ويقرأ حالته منها، عشان كل شي يشتغل مثل قبل. */
(function () {
  if (window.__lsw) return; window.__lsw = 1;
  var ov = document.getElementById('setOv'); if (!ov) return;
  var ON = ['شغّال', 'شغال', 'تشغيل', 'On', 'يطلع', 'Shown'];
  var OFF = ['مطفي', 'إيقاف', 'Off', 'مخفي', 'Hidden'];
  function tx(b) { return String(b.textContent || '').replace(/\s+/g, ' ').trim(); }

  var css = document.createElement('style');
  css.textContent = [
    '.lsw{direction:ltr;flex:none;position:relative;display:inline-block;width:56px;height:34px;border-radius:17px;background:#39393d;border:0;padding:0;margin:0;cursor:pointer;transition:background .25s;-webkit-tap-highlight-color:transparent;vertical-align:middle}',
    '.lsw i{position:absolute;top:2px;left:2px;width:30px;height:30px;border-radius:50%;background:#fff;box-shadow:0 3px 8px rgba(0,0,0,.28),0 0 1px rgba(0,0,0,.2);transition:transform .25s cubic-bezier(.3,1.4,.5,1)}',
    '.lsw.on{background:#34c759}.lsw.on i{transform:translateX(22px)}',
    '#setOv.sxW .lsw{background:#e3e4e8}#setOv.sxW .lsw.on{background:#34c759}',
    'html.lite .lsw,html.lite .lsw i{transition:none}',
    '#setOv p.l.lswL{display:flex;align-items:center;justify-content:space-between;gap:14px;margin-bottom:0;min-height:36px}','#setOv .row.lswH+*{margin-top:8px}','#setOv .row.lswH+.sNote{margin-top:4px}',
    '#setOv p.l.lswL>span.lswT{flex:1;min-width:0}',
    '#setOv .row.lswH>button{display:none!important}','#setOv .row.lswH:not(.lswR){display:none!important}',
    '#setOv .row.lswR{justify-content:flex-end}'
  ].join('');
  document.head.appendChild(css);

  /* يعرف إذا الصف مفتاح تشغيل وإيقاف، ويرجّع زر التشغيل وزر الإيقاف */
  function pair(r) {
    var bs = [], k = r.children;
    for (var i = 0; i < k.length; i++) if (k[i].nodeName === 'BUTTON') bs.push(k[i]);
    if (bs.length !== 2 || bs.length !== k.length) return null;
    var a = tx(bs[0]), b = tx(bs[1]);
    if (ON.indexOf(a) >= 0 && OFF.indexOf(b) >= 0) return { on: bs[0], off: bs[1] };
    if (ON.indexOf(b) >= 0 && OFF.indexOf(a) >= 0) return { on: bs[1], off: bs[0] };
    return null;
  }

  function host(r) {
    var p = r.previousElementSibling;
    return p && p.nodeName === 'P' && p.classList.contains('l') ? p : null;
  }

  function sw(r) {
    var p = host(r), s = (p || r).querySelector('.lsw');
    if (!s || s.__row !== r) {
      s = document.createElement('button'); s.type = 'button'; s.className = 'lsw';
      s.setAttribute('role', 'switch'); s.setAttribute('translate', 'no'); s.__row = r;
      s.innerHTML = '<i></i>';
      s.onclick = function (e) {
        e.stopPropagation();
        var q = pair(r); if (!q) return;
        (q.on.classList.contains('on') ? q.off : q.on).click();
        setTimeout(function () { sync(r); }, 0);
      };
      if (p) {
        var f = p.firstElementChild; if (!(f && f.nodeName === 'SPAN' && f.className === 'lswT')) { var sp = document.createElement('span'); sp.className = 'lswT'; while (p.firstChild) sp.appendChild(p.firstChild); p.appendChild(sp); }
        p.classList.add('lswL'); p.appendChild(s);
      } else { r.classList.add('lswR'); r.appendChild(s); }
    }
    return s;
  }

  function sync(r) {
    var q = pair(r), p = host(r);
    if (!q) {
      /* الصف ما صار مفتاح (مثلاً انرسم بخيارات ثانية): نرجّع الأزرار */
      if (r.classList.contains('lswH')) {
        r.classList.remove('lswH', 'lswR');
        var o = (p || r).querySelector('.lsw'); if (o && o.__row === r) o.remove();
        if (p) p.classList.remove('lswL');
      }
      return;
    }
    r.classList.add('lswH');
    var s = sw(r), on = q.on.classList.contains('on');
    s.classList.toggle('on', on);
    s.setAttribute('aria-checked', on ? 'true' : 'false');
  }

  function scan() {
    var rs = ov.querySelectorAll('.row');
    for (var i = 0; i < rs.length; i++) {
      var r = rs[i];
      if (r.classList.contains('lswH') || pair(r)) sync(r);
    }
  }
  window.LSW_scan = scan;

  var t = 0;
  function later() { if (t) return; t = setTimeout(function () { t = 0; scan(); }, 30); }
  new MutationObserver(function (ms) {
    for (var i = 0; i < ms.length; i++) {
      var n = ms[i].target;
      if (n && n.classList && n.classList.contains('lsw')) continue;
      later(); return;
    }
  }).observe(ov, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
  scan();
})();
