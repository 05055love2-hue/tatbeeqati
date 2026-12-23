/* صفحة «سيارتي»: كل قراءات قطعة OBD (من تطبيق فحص سيارتي) مع صورة سيارتك وشعارها • برمجة أبو نواف
   فكرة الصفحة من متابع على تيك توك (1fhd) 🤍 */
(function () {
  if (window.__mzcar) return; window.__mzcar = 1;
  var EN = window.LANG === 'en';
  function t(a, e) { return EN ? e : a; }
  function g(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }
  function s(k, v) { try { localStorage.setItem('L_' + k, JSON.stringify(v)); return true; } catch (e) { return false; } }
  var A = window.Android || null;
  var ROOT = location.pathname.indexOf('/o/') >= 0 ? '../../' : '';
  var SITE = 'https://tatbeeqati-app.pages.dev';
  function $(id) { return document.getElementById(id); }
  function toast(m) { try { if (window.toast) return window.toast(m); if (A && A.toast) return A.toast(m); } catch (e) {} }
  var Z = 2147483300;

  var css = document.createElement('style');
  css.textContent =
    '#mzCar{position:fixed;top:0;right:0;bottom:0;left:0;z-index:' + Z + ';background:radial-gradient(ellipse at 30% 0%,#1b2a3d 0%,#0a0e14 60%);color:#eef2f6;font-family:inherit;direction:rtl;display:flex;flex-direction:column;padding:1.6vh 2vw;gap:1.6vh;overflow:hidden}' +
    '#mzCar .top{display:flex;align-items:center;gap:1.2vw}#mzCar .top img{height:6vh;max-width:12vw;object-fit:contain}' +
    '#mzCar .nm{font-size:3.4vh;font-weight:800;flex:1;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}' +
    '#mzCar .pill{padding:.6vh 1.4vw;border-radius:99px;font-size:2.2vh;font-weight:700;background:#26303a}#mzCar .pill.on{background:#1f6b3a;color:#bff5d2}' +
    '#mzCar button{font-family:inherit;border:0;border-radius:1.6vh;background:#26303a;color:#fff;font-size:2.3vh;padding:1vh 1.4vw;cursor:pointer}' +
    '#mzCar .x{font-size:3vh;width:6.5vh;height:6.5vh;padding:0;border-radius:50%}' +
    '#mzCar .mid{display:flex;gap:1.6vw;flex:1;min-height:0}' +
    '#mzCar .hero{width:34%;border-radius:2.4vh;background:#121a24 center/cover no-repeat;position:relative;overflow:hidden;display:flex;flex-direction:column;justify-content:flex-end;border:1px solid #223244}' +
    '#mzCar .hero .sh{position:absolute;top:0;right:0;bottom:0;left:0;background:linear-gradient(0deg,rgba(0,0,0,.75),transparent 55%)}' +
    '#mzCar .hero .ph{position:absolute;top:0;right:0;bottom:0;left:0;display:flex;align-items:center;justify-content:center}#mzCar .hero .ph img{width:55%;max-height:55%;object-fit:contain;opacity:.9}' +
    '#mzCar .hero .hb{position:relative;display:flex;gap:.8vw;padding:1.4vh;flex-wrap:wrap}#mzCar .hero .hb button{background:rgba(255,255,255,.16);backdrop-filter:blur(6px);font-size:2vh}' +
    '#mzCar .gs{flex:1;display:flex;flex-direction:column;gap:1.4vh;min-width:0}' +
    '#mzCar .gg{display:flex;gap:1.4vw;justify-content:center;flex:1;min-height:0}#mzCar .gg svg{height:100%;width:auto;max-width:48%}' +
    '#mzCar .tl{display:grid;grid-template-columns:repeat(5,1fr);gap:1vh .8vw}' +
    '#mzCar .t{background:#141c26;border:1px solid #223244;border-radius:1.6vh;padding:1vh .8vw;text-align:center}' +
    '#mzCar .t .k{font-size:1.8vh;color:#8fa1b5;white-space:nowrap}#mzCar .t .v{font-size:3.2vh;font-weight:800;direction:ltr;margin-top:.3vh}#mzCar .t .v small{font-size:1.8vh;font-weight:600;opacity:.7;margin-inline-start:.3vw}' +
    '#mzCar .t.hot{border-color:#ff5252}#mzCar .t.hot .v{color:#ff6b6b}' +
    '#mzCar .fl{display:flex;align-items:center;gap:1vw;background:#141c26;border-radius:1.6vh;padding:1.2vh 1.4vw;border:1px solid #223244;min-height:6vh}' +
    '#mzCar .fl.bad{border-color:#ff5252;background:#2a1416}#mzCar .fl .cd{display:flex;gap:.6vw;flex-wrap:wrap;flex:1}' +
    '#mzCar .fl .cd span{background:#ff5252;color:#fff;border-radius:1vh;padding:.4vh .8vw;font-weight:800;direction:ltr;font-size:2.2vh}' +
    '#mzCar .off{position:absolute;top:0;right:0;bottom:0;left:0;background:rgba(10,14,20,.82);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2vh;text-align:center;z-index:2;border-radius:2.4vh}' +
    '#mzCar .off b{font-size:3.4vh}#mzCar .off p{margin:0;font-size:2.3vh;color:#a9b6c6;max-width:70%;line-height:1.6}#mzCar .off button.p{background:#2a8bf2;font-size:2.6vh;padding:1.4vh 2.4vw}' +
    '#mzLogoPk{position:fixed;top:0;right:0;bottom:0;left:0;z-index:' + (Z + 5) + ';background:rgba(0,0,0,.7);display:flex;align-items:center;justify-content:center;font-family:inherit;direction:rtl}' +
    '#mzLogoPk .c{background:#121820;color:#fff;border-radius:2.4vh;width:86vw;height:86vh;display:flex;flex-direction:column;padding:2vh;gap:1.4vh}' +
    '#mzLogoPk input{flex:1;font-family:inherit;font-size:2.4vh;padding:1.2vh 1.4vw;border-radius:1.4vh;border:1px solid #33414f;background:#0b1016;color:#fff}' +
    '#mzLogoPk .gr{flex:1;overflow:auto;display:grid;grid-template-columns:repeat(auto-fill,minmax(13vh,1fr));gap:1vh}' +
    '#mzLogoPk .gr button{background:#1b2430;border:0;border-radius:1.4vh;color:#fff;font-family:inherit;font-size:1.7vh;padding:1vh;display:flex;flex-direction:column;align-items:center;gap:.6vh}' +
    '#mzLogoPk .gr img{width:7vh;height:7vh;object-fit:contain}#mzLogoPk .gr button.on{outline:3px solid #2a8bf2}' +
    '#mzLogoPk button.x{font-family:inherit;border:0;background:#26303a;color:#fff;border-radius:50%;width:6vh;height:6vh;font-size:2.6vh}';
  (document.head || document.documentElement).appendChild(css);

  /* القراءات: تخزّنها mz.js في window.MZ_obd */
  function O() { return window.MZ_obd || { t: 0, codes: [] }; }
  function live() { return Date.now() - (O().t || 0) < 15000; }

  /* الشعار: اللي اختاره هنا، وإذا ما اختار ناخذه من واجهة الجبل */
  function logo() {
    var l = g('mzCarLogo', '');
    if (!l) { try { l = JSON.parse(localStorage.getItem('JB_logo') || '""') || ''; } catch (e) {} }
    return l;
  }
  function logoName(id) {
    var L = (window.HV_LOGOS || []).find(function (x) { return x[0] === id; });
    return L ? (EN ? L[1] : (L[2] || L[1])).replace(/ ✦| فضي| silver/i, '') : '';
  }
  function needLogos(cb) {
    if (window.HV_LOGOS) return cb();
    var sc = document.createElement('script'); sc.src = ROOT + 'logos.js'; sc.onload = cb; sc.onerror = cb; document.head.appendChild(sc);
  }

  /* عدّاد دائري */
  function gauge(v, max, unit, label, col, warn) {
    var R = 80, C = 100, a0 = 150, sweep = 240, p = Math.max(0, Math.min(1, (v || 0) / max));
    function pt(a) { var r = (a * Math.PI) / 180; return [C + R * Math.cos(r), C + R * Math.sin(r)]; }
    function arc(f) { var e = a0 + sweep * f, s0 = pt(a0), e0 = pt(e); return 'M' + s0[0] + ' ' + s0[1] + ' A' + R + ' ' + R + ' 0 ' + (sweep * f > 180 ? 1 : 0) + ' 1 ' + e0[0] + ' ' + e0[1]; }
    var c = warn && v >= warn ? '#ff4d4d' : col, ticks = '';
    for (var i = 0; i <= 8; i++) {
      var ang = ((a0 + (sweep * i) / 8) * Math.PI) / 180;
      ticks += '<line x1="' + (C + 66 * Math.cos(ang)) + '" y1="' + (C + 66 * Math.sin(ang)) + '" x2="' + (C + 72 * Math.cos(ang)) + '" y2="' + (C + 72 * Math.sin(ang)) + '" stroke="#5b6b7d" stroke-width="2"/>';
    }
    return '<svg viewBox="0 0 200 190" aria-label="' + label + '">' +
      '<path d="' + arc(1) + '" fill="none" stroke="#1f2a36" stroke-width="13" stroke-linecap="round"/>' +
      (p > 0.003 ? '<path d="' + arc(p) + '" fill="none" stroke="' + c + '" stroke-width="13" stroke-linecap="round" style="filter:drop-shadow(0 0 6px ' + c + ')"/>' : '') + ticks +
      '<text x="100" y="108" text-anchor="middle" fill="#fff" font-size="44" font-weight="800">' + Math.round(v || 0) + '</text>' +
      '<text x="100" y="134" text-anchor="middle" fill="#8fa1b5" font-size="15">' + unit + '</text>' +
      '<text x="100" y="180" text-anchor="middle" fill="#cfd8e3" font-size="17" font-weight="700">' + label + '</text></svg>';
  }
  function n(v, d) { return v == null || isNaN(v) ? '—' : (+v).toFixed(d || 0); }
  function tile(k, v, u, hot) { return '<div class="t' + (hot ? ' hot' : '') + '"><div class="k">' + k + '</div><div class="v">' + v + (v !== '—' && u ? '<small>' + u + '</small>' : '') + '</div></div>'; }
  function hm(sec) { if (sec == null) return '—'; var m = Math.floor(sec / 60); return Math.floor(m / 60) + ':' + ('0' + (m % 60)).slice(-2); }

  var pg, timer;
  function draw() {
    if (!pg) return;
    var o = O(), on = live(), codes = o.codes || [];
    var sp = o.speed != null ? o.speed : (window.MZ_speed ? window.MZ_speed() : 0);
    $('mzcG').innerHTML = gauge(sp, 240, t('كم/س', 'km/h'), t('السرعة', 'Speed'), '#3ddc84', +g('lim', 120) || 120) +
      gauge(o.rpm, 8000, t('دورة/د', 'rpm'), t('الدورات', 'RPM'), '#2a8bf2', 6000);
    var temp = o.temp, volt = o.volt;
    $('mzcT').innerHTML =
      tile(t('حرارة المحرك', 'Engine temp'), n(temp), '°C', temp >= 105) +
      tile(t('البطارية', 'Battery'), n(volt, 1), 'V', volt != null && (volt < 11.8 || volt > 15)) +
      tile(t('الوقود', 'Fuel'), n(o.fuel), '%', o.fuel != null && o.fuel < 12) +
      tile(t('حمل المحرك', 'Engine load'), n(o.load), '%') +
      tile(t('دعسة البنزين', 'Throttle'), n(o.throttle), '%') +
      tile(t('حرارة الهواء', 'Intake air'), n(o.iat), '°C') +
      tile(t('تدفق الهواء', 'Air flow'), n(o.maf, 1), 'g/s') +
      tile(t('حساس الأكسجين', 'O2 sensor'), n(o.o2, 2), 'V') +
      tile(t('مدة التشغيل', 'Run time'), hm(o.runSec), '') +
      tile(t('من آخر مسح أعطال', 'Since codes cleared'), n(o.distClear), t('كم', 'km'));
    var fl = $('mzcF');
    fl.className = 'fl' + (codes.length ? ' bad' : '');
    fl.innerHTML = codes.length
      ? '<b style="font-size:2.4vh">⚠️ ' + codes.length + ' ' + t('أعطال', 'faults') + '</b><div class="cd">' + codes.map(function (c) { return '<span>' + c + '</span>'; }).join('') + '</div><button id="mzcFD">' + t('التفاصيل والمسح', 'Details & clear') + '</button>'
      : '<b style="font-size:2.4vh;flex:1">' + (on ? '✅ ' + t('ما فيه أعطال مسجّلة', 'No fault codes') : '🔧 ' + t('الأعطال تطلع هنا بعد ما تربط القطعة', 'Fault codes show here once connected')) + '</b><button id="mzcFD">' + t('افحص الأعطال', 'Scan faults') + '</button>';
    $('mzcFD').onclick = openFahs;
    var st = $('mzcSt'); st.className = 'pill' + (on ? ' on' : ''); st.textContent = on ? '● ' + t('متصل', 'Connected') : '○ ' + t('غير متصل', 'Not connected');
    $('mzcOff').style.display = on ? 'none' : 'flex';
  }
  function drawHero() {
    if (!pg) return;
    var img = g('mzCarImg', ''), lg = logo(), h = $('mzcH');
    h.style.backgroundImage = img ? 'url("' + img + '")' : 'none';
    $('mzcPh').innerHTML = !img && lg ? '<img alt="" src="' + ROOT + 'logos/' + lg + '.webp">' : (!img ? '<span style="font-size:12vh;opacity:.35">🚗</span>' : '');
    var tl = $('mzcL'); tl.style.display = lg ? '' : 'none'; if (lg) tl.src = ROOT + 'logos/' + lg + '.webp';
    $('mzcN').textContent = g('mzCarName', '') || logoName(lg) || t('سيارتي', 'My car');
  }

  function openFahs() {
    try { if (A && A.isInstalled && A.isInstalled('sa.abunawaf.fahs')) { A.openApp('sa.abunawaf.fahs'); return; } } catch (e) {}
    toast(t('نزّل تطبيق «فحص سيارتي» من موقع أبو نواف واربط فيه القطعة', 'Install the Car check app and connect the adapter'));
    try { A && A.openIntent && A.openIntent(SITE); } catch (e) {}
  }

  function pickPhoto() {
    var f = document.createElement('input'); f.type = 'file'; f.accept = 'image/*';
    f.onchange = function () {
      var file = f.files && f.files[0]; if (!file) return;
      var r = new FileReader();
      r.onload = function () {
        var im = new Image();
        im.onload = function () {
          var k = Math.min(1, 1000 / Math.max(im.width, im.height)), cv = document.createElement('canvas');
          cv.width = Math.round(im.width * k); cv.height = Math.round(im.height * k);
          cv.getContext('2d').drawImage(im, 0, 0, cv.width, cv.height);
          if (s('mzCarImg', cv.toDataURL('image/jpeg', 0.82))) { drawHero(); toast(t('انحفظت صورة سيارتك ✅', 'Car photo saved ✅')); }
          else toast(t('الصورة كبيرة، جرّب صورة ثانية', 'Photo too large, try another'));
        };
        im.src = r.result;
      };
      r.readAsDataURL(file);
    };
    f.click();
  }

  function pickLogo() {
    needLogos(function () {
      var L = window.HV_LOGOS || [], cur = logo();
      var o = document.createElement('div'); o.id = 'mzLogoPk';
      o.innerHTML = '<div class="c"><div style="display:flex;gap:1vw;align-items:center"><b style="font-size:3vh">' + t('اختر شعار سيارتك', 'Pick your car logo') + '</b><input id="mzlq" placeholder="' + t('ابحث: تويوتا، هافال، Lexus…', 'Search: Toyota, Lexus…') + '"><button class="x">✕</button></div><div class="gr" id="mzlg"></div></div>';
      document.body.appendChild(o);
      function list() {
        var q = ($('mzlq').value || '').trim().toLowerCase();
        $('mzlg').innerHTML = L.filter(function (x) { return x[0].indexOf('n-') !== 0 && (!q || (x[1] + ' ' + x[2]).toLowerCase().indexOf(q) >= 0); }).slice(0, 240)
          .map(function (x) { return '<button data-s="' + x[0] + '"' + (x[0] === cur ? ' class="on"' : '') + '><img loading="lazy" alt="" src="' + ROOT + 'logos/' + x[0] + '.webp"><span>' + (EN ? x[1] : x[2] || x[1]) + '</span></button>'; }).join('');
      }
      list(); $('mzlq').oninput = list;
      o.querySelector('.x').onclick = function () { o.remove(); };
      $('mzlg').onclick = function (e) { var b = e.target.closest('button'); if (!b) return; s('mzCarLogo', b.dataset.s); o.remove(); drawHero(); };
    });
  }
  function rename() {
    var cur = g('mzCarName', '') || logoName(logo());
    var v = prompt(t('اكتب اسم سيارتك (مثل: مازدا 6 - 2020)', 'Your car name (e.g. Mazda 6 2020)'), cur);
    if (v != null) { s('mzCarName', v.trim().slice(0, 40)); drawHero(); }
  }

  window.MZ_carPage = function () {
    if (pg) return;
    pg = document.createElement('div'); pg.id = 'mzCar'; pg.className = 'mzCarPg';
    pg.innerHTML =
      '<div class="top"><img id="mzcL" alt=""><div class="nm" id="mzcN"></div><span class="pill" id="mzcSt"></span><button id="mzcR">✏️ ' + t('الاسم', 'Name') + '</button><button class="x" id="mzcX" aria-label="' + t('إغلاق', 'Close') + '">✕</button></div>' +
      '<div class="mid"><div class="hero" id="mzcH"><div class="ph" id="mzcPh"></div><div class="sh"></div><div class="hb"><button id="mzcP">📷 ' + t('صورة سيارتك', 'Car photo') + '</button><button id="mzcLg">🏷️ ' + t('الشعار', 'Logo') + '</button></div></div>' +
      '<div class="gs" style="position:relative"><div class="gg" id="mzcG"></div><div class="tl" id="mzcT"></div>' +
      '<div class="off" id="mzcOff"><b>🔌 ' + t('القطعة مو مربوطة', 'Adapter not connected') + '</b><p>' + t('ركّب قطعة OBD في السيارة، وافتح تطبيق «فحص سيارتي» واربطها، وارجع هنا وتطلع لك كل القراءات على طول.', 'Plug in the OBD adapter, open the Car check app and connect it, then come back here to see all readings.') + '</p><button class="p" id="mzcC">🔧 ' + t('افتح فحص سيارتي واربط', 'Open Car check & connect') + '</button></div></div></div>' +
      '<div class="fl" id="mzcF"></div>';
    document.body.appendChild(pg);
    $('mzcX').onclick = close; $('mzcP').onclick = pickPhoto; $('mzcLg').onclick = pickLogo; $('mzcR').onclick = rename; $('mzcC').onclick = openFahs;
    needLogos(drawHero); drawHero(); draw();
    timer = setInterval(draw, 500);
    try { window.MZ_tick && window.MZ_tick(); } catch (e) {}
  };
  function close() { clearInterval(timer); if (pg) pg.remove(); pg = null; try { window.MZ_tick && window.MZ_tick(); } catch (e) {} }
  window.MZ_carPageClose = close;
  // زر الرجوع يقفل الصفحة
  window.addEventListener('popstate', function () { if (pg) close(); });
})();
