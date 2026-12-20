/* لانشراتي: دقة اللمس — الأزرار الصغيرة تاخذ مساحة ضغط أكبر (بدون ما يتغير شكلها)،
   والمساحة ما تدخل على زر جنبها أبد • برمجة أبو نواف */
(function () {
  if (window.__lnTap) return; window.__lnTap = 1;
  var MIN = 44, MAX = 12;
  var css = document.createElement('style');
  css.textContent = '.lnHit{position:relative}.lnHit::after{content:"";position:absolute;top:calc(-1*var(--ht,0px));bottom:calc(-1*var(--hb,0px));left:calc(-1*var(--hl,0px));right:calc(-1*var(--hr,0px));z-index:1}';
  document.head.appendChild(css);
  var SEL = 'button,a,.tap,[data-act],[data-dock],[onclick],[role=button]';
  function shown(e) { var b = e.getBoundingClientRect(); return b.width > 1 && b.height > 1; }
  function run() {
    var all = [].filter.call(document.querySelectorAll(SEL), function (e) { return e.id !== 'lnMic' && shown(e); });
    var rects = all.map(function (e) { return e.getBoundingClientRect(); });
    for (var i = 0; i < all.length; i++) {
      var e = all[i], r = rects[i];
      if (r.width >= MIN && r.height >= MIN) continue;
      if (e.classList.contains('lnHit') && e.__lnW === r.width && e.__lnH === r.height) continue;
      var cs = getComputedStyle(e);
      if (!e.classList.contains('lnHit')) {
        if (cs.position !== 'static' && cs.position !== 'relative') continue; /* المثبّتة والعائمة نخليها مثل ما هي */
        if (getComputedStyle(e, '::after').content !== 'none') continue;       /* لها رسمة خاصة */
        if (cs.position === 'static' && [].some.call(e.children, function (c) { return getComputedStyle(c).position === 'absolute'; })) continue;
      }
      /* كم نقدر نكبّر بكل جهة بدون ما نلمس زر ثاني */
      var need = { t: Math.max(0, (MIN - r.height) / 2), b: Math.max(0, (MIN - r.height) / 2), l: Math.max(0, (MIN - r.width) / 2), r: Math.max(0, (MIN - r.width) / 2) };
      for (var k in need) need[k] = Math.min(MAX, need[k]);
      for (var j = 0; j < all.length; j++) {
        if (j === i) continue; var o = rects[j], x = all[j];
        if (x.contains(e) || e.contains(x)) continue;
        var vO = o.bottom > r.top - need.t && o.top < r.bottom + need.b, hO = o.right > r.left - need.l && o.left < r.right + need.r;
        if (vO && o.right <= r.left + 1) need.l = Math.min(need.l, Math.max(0, (r.left - o.right) / 2 - 1));
        if (vO && o.left >= r.right - 1) need.r = Math.min(need.r, Math.max(0, (o.left - r.right) / 2 - 1));
        if (hO && o.bottom <= r.top + 1) need.t = Math.min(need.t, Math.max(0, (r.top - o.bottom) / 2 - 1));
        if (hO && o.top >= r.bottom - 1) need.b = Math.min(need.b, Math.max(0, (o.top - r.bottom) / 2 - 1));
      }
      if (need.t + need.b + need.l + need.r < 2) continue;
      e.classList.add('lnHit'); e.__lnW = r.width; e.__lnH = r.height;
      e.style.setProperty('--ht', need.t + 'px'); e.style.setProperty('--hb', need.b + 'px');
      e.style.setProperty('--hl', need.l + 'px'); e.style.setProperty('--hr', need.r + 'px');
    }
  }
  /* نعيد الحساب بس إذا تغيّرت الواجهة (فتح قائمة، تغيير شكل)، عشان ما ياخذ من سرعة الشاشة */
  var sig = '';
  function check(force) {
    if (document.hidden) return;
    var q = document.querySelectorAll(SEL), o = document.querySelector('.ov.show,.show[id$="Ov"]');
    var s = q.length + '|' + innerWidth + 'x' + innerHeight + '|' + (o ? o.id : '');
    if (!force && s === sig) return; sig = s; run();
  }
  setTimeout(function () { check(true); }, 1200); setInterval(check, 2500);
  addEventListener('resize', function () { setTimeout(function () { check(true); }, 300); });
})();
