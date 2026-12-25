/* لانشراتي: «يوتيوب بدون إعلانات» داخل الشاشة، لكل الواجهات • برمجة أبو نواف
   - LNYT.on()   يشغّل تخطّي الإعلانات ويخلي المربع يرجع لموقع يوتيوب
   - LNYT.open() يفتح يوتيوب بملء الشاشة داخل لانشراتي */
(function () {
  if (window.LNYT) return;
  var el, box, note, last = '', timer = 0, open = false;
  function adsOff() { try { if (window.X && X.setPref) X.setPref('adskip', '1') } catch (e) {} }
  function build() {
    el = document.createElement('div'); el.className = 'ov-lnyt';
    el.style.cssText = 'position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147483006;background:#000;color:#fff;display:none;flex-direction:column;direction:rtl;font-family:sans-serif';
    var b = 'height:46px;border-radius:23px;border:0;background:#26324a;color:#fff;font:700 16px sans-serif;padding:0 18px';
    el.innerHTML = '<div style="display:flex;gap:10px;align-items:center;padding:6px 10px"><b style="flex:1;font-size:18px">▶️ يوتيوب بدون إعلانات</b><button data-b style="' + b + '">رجوع</button><button data-h style="' + b + '">الرئيسية</button><button data-x style="' + b + ';background:#b3261e">✕ إغلاق</button></div><div data-box style="flex:1;position:relative;display:flex;align-items:center;justify-content:center;text-align:center;font-size:19px"><span></span></div>';
    document.documentElement.appendChild(el);
    box = el.querySelector('[data-box]'); note = box.firstChild;
    el.querySelector('[data-b]').onclick = function () { if (window.YTN) YTN.back() };
    el.querySelector('[data-h]').onclick = function () { if (window.YTN) YTN.home() };
    el.querySelector('[data-x]').onclick = close;
  }
  /* نفس أمان القيادة: والسيارة ماشية تختفي الصورة ويبقى الصوت */
  function sync() {
    if (!open || !window.YTN) return;
    var key = 'off';
    if (!window.lnMoving && !document.hidden && !document.querySelector('[id^=lnUpd],#lnHome') && !(window.LNAV && LNAV.isOpen()) && !(window.LBT && LBT.isOpen())) {
      var r = box.getBoundingClientRect(); if (window.__vr) r = window.__vr(r);
      var v = window.visualViewport, d = (window.devicePixelRatio || 1) * ((v && v.scale) || 1);
      key = [r.left, r.top, r.width, r.height].map(function (n) { return Math.round(n * d) }).join(',');
    }
    note.textContent = window.lnMoving ? '🎵 السيارة ماشية — الصوت شغّال، والصورة ترجع لما توقف' : '';
    if (key === last) return; last = key;
    if (key === 'off') YTN.hide(); else { var a = key.split(',').map(Number); YTN.show(a[0], a[1], a[2], a[3]) }
  }
  function show() {
    adsOff();
    if (!window.YTN || !YTN.show) { try { if (window.Android && Android.openUrl) Android.openUrl('https://m.youtube.com'); else window.open('https://m.youtube.com') } catch (e) {} return }
    if (!el) build();
    el.style.display = 'flex'; open = true; last = '';
    if (!show.loaded) { show.loaded = 1; YTN.setMode('https://m.youtube.com/', '') }
    setTimeout(sync, 50); clearInterval(timer); timer = setInterval(sync, 600);
  }
  function close() { open = false; clearInterval(timer); if (el) el.style.display = 'none'; if (window.YTN) YTN.hide() }
  document.addEventListener('visibilitychange', sync);
  window.LNYT = { on: adsOff, open: show, close: close };
})();
