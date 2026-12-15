/* ميزات السواقة في لانشراتي: عداد السرعة، تنبيه ساهر، فحص سيارتي، وين وقفت، تذكير الزيت، أزرار الدركسون،
   إشعار الثيمات الجديدة، وادعُ صاحبك — تشتغل على كل الواجهات • برمجة أبو نواف */
(function () {
  if (window.__mz) return; window.__mz = 1;
  var EN = window.LANG === 'en';
  function t(a, e) { return EN ? e : a; }
  function g(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }
  function s(k, v) { try { localStorage.setItem('L_' + k, JSON.stringify(v)); } catch (e) {} }
  var A = window.Android || null;
  var ROOT = location.pathname.indexOf('/o/') >= 0 ? '../../' : '';
  var SITE = 'https://tatbeeqati-app.pages.dev';
  // الشغّالة من أول التحديث: السرعة وصوت تعدّي السرعة والثيمات الجديدة. الباقي طافي لين يشغله
  var DEF = { spd: 1, beep: 1, newTh: 1, saher: 0, obd: 0, park: 0, oil: 0, wheel: 0, oilEvery: 5000 };
  function cfg() { return Object.assign({}, DEF, g('mz', {})); }
  function setCfg(k, v) { var c = g('mz', {}); c[k] = v; s('mz', c); refresh(); }
  window.MZ_cfg = cfg; window.MZ_set = setCfg;
  function $(id) { return document.getElementById(id); }
  function el(tag, id, css, html) { var e = document.createElement(tag); if (id) e.id = id; if (css) e.style.cssText = css; if (html != null) e.innerHTML = html; return e; }
  function devId() { try { return A && A.deviceId ? A.deviceId() : 'TESTSCREEN'; } catch (e) { return 'TESTSCREEN'; } }
  var fmtDev = function (d) { return d.replace(/(.{4})(.{4})(.*)/, '$1-$2-$3'); };
  function toast(m) { try { if (window.toast) return window.toast(m); if (A && A.toast) return A.toast(m); } catch (e) {} alertPill(m, '#1d6fd8', 3500); }

  /* ===== الشكل ===== */
  var Z = 2147482000;
  var css = el('style', 'mzCss');
  css.textContent =
    '#mzSpd{position:fixed;left:14px;bottom:92px;width:74px;height:74px;border-radius:50%;background:rgba(8,12,16,.82);border:3px solid #3ddc84;color:#fff;display:none;flex-direction:column;align-items:center;justify-content:center;z-index:' + Z + ';font-family:inherit;direction:ltr}' +
    '#mzSpd.in{position:static}' +
    '#mzSpd b{font-size:28px;font-weight:700;line-height:1}#mzSpd small{font-size:11px;opacity:.75}' +
    '#mzSpd.over{border-color:#ff3b3b;background:rgba(120,10,10,.85)}' +
    '#mzAl{position:fixed;top:14px;left:50%;transform:translateX(-50%) translateY(calc(-100% - 40px));transition:transform .35s,visibility 0s .35s;visibility:hidden;z-index:' + (Z + 5) + ';color:#fff;border-radius:14px;padding:10px 18px;font-size:19px;font-weight:700;display:flex;align-items:center;gap:10px;max-width:80vw;box-shadow:0 6px 20px rgba(0,0,0,.4)}' +
    '#mzAl.show{transform:translateX(-50%) translateY(0);visibility:visible;transition:transform .35s}#mzAl button{background:rgba(255,255,255,.2);border:0;color:#fff;border-radius:10px;padding:6px 12px;font-size:15px;font-family:inherit}' +
    '#mzObd{position:fixed;left:98px;bottom:92px;height:74px;min-width:170px;border-radius:14px;background:rgba(8,12,16,.82);border:2px solid #2a8bf2;color:#fff;display:none;align-items:center;gap:12px;padding:0 14px;z-index:' + Z + ';font-family:inherit;direction:rtl}' +
    '#mzObd.bad{border-color:#ff3b3b}#mzObd .k{font-size:11px;opacity:.7}#mzObd .v{font-size:20px;font-weight:700;direction:ltr}' +
    '#mzPark{position:fixed;left:14px;bottom:176px;width:52px;height:52px;border-radius:50%;background:#1d6fd8;color:#fff;border:0;font-size:24px;font-weight:800;display:none;align-items:center;justify-content:center;z-index:' + Z + ';font-family:inherit}' +
    '.mzOv{position:fixed;top:0;right:0;bottom:0;left:0;background:rgba(0,0,0,.6);z-index:' + (Z + 10) + ';display:flex;align-items:center;justify-content:center;font-family:inherit}' +
    '.mzOv .c{background:#121820;color:#eef2f6;border-radius:18px;padding:20px 24px;max-width:560px;width:90vw;text-align:center;display:flex;flex-direction:column;gap:12px;align-items:center;max-height:92vh;overflow:auto}' +
    '.mzOv h3{margin:0;font-size:22px}.mzOv p{margin:0;font-size:15px;color:#a9b6c6;line-height:1.6}' +
    '.mzOv .b{display:flex;gap:10px;flex-wrap:wrap;justify-content:center}.mzOv .b button{border:0;border-radius:12px;padding:10px 16px;font-size:16px;font-family:inherit;background:#26303a;color:#fff}' +
    '.mzOv .b button.p{background:#25d366;color:#04342c}.mzOv .code{border:2px dashed #f5b83d;border-radius:12px;padding:8px 22px;font-size:26px;letter-spacing:2px;direction:ltr;font-weight:700}' +
    'html.lsNight #mzSpd,html.lsNight #mzObd{opacity:.85}';
  (document.head || document.documentElement).appendChild(css);

  var spdEl, obdEl, parkEl, alEl, alT;
  function build() {
    if (!document.body || spdEl) return;
    spdEl = el('div', 'mzSpd', '', '<b>0</b><small>' + t('كم/س', 'km/h') + '</small>');
    obdEl = el('div', 'mzObd', '', '');
    parkEl = el('button', 'mzPark', '', 'P'); parkEl.setAttribute('aria-label', t('وين وقفت', 'Where I parked'));
    alEl = el('div', 'mzAl', '', '');
    [spdEl, obdEl, parkEl, alEl].forEach(function (x) { document.body.appendChild(x); });
    obdEl.onclick = openCar; parkEl.onclick = openPark;
  }
  function alertPill(html, bg, ms, onTap) {
    build(); if (!alEl) return;
    alEl.style.background = bg; alEl.innerHTML = html;
    alEl.onclick = onTap || null;
    alEl.classList.add('show'); clearTimeout(alT);
    if (ms) alT = setTimeout(function () { alEl.classList.remove('show'); }, ms);
  }
  function hideAlert() { if (alEl) alEl.classList.remove('show'); }

  /* صوت تنبيه قصير بدون ملفات */
  var AC = null;
  function beep(n, hz) {
    try {
      AC = AC || new (window.AudioContext || window.webkitAudioContext)();
      if (AC.state === 'suspended') AC.resume();
      for (var i = 0; i < (n || 1); i++) {
        var o = AC.createOscillator(), gn = AC.createGain(), t0 = AC.currentTime + i * 0.28;
        o.frequency.value = hz || 1100; o.type = 'sine';
        gn.gain.setValueAtTime(0.0001, t0); gn.gain.exponentialRampToValueAtTime(0.5, t0 + 0.02); gn.gain.exponentialRampToValueAtTime(0.0001, t0 + 0.22);
        o.connect(gn); gn.connect(AC.destination); o.start(t0); o.stop(t0 + 0.25);
      }
    } catch (e) {}
  }

  /* ===== الموقع والسرعة ===== */
  var speed = 0, pos = null, last = null, movedFast = false, stillSince = 0;
  function dist(a, b) {
    var R = 6371000, r = Math.PI / 180, dLa = (b[0] - a[0]) * r, dLo = (b[1] - a[1]) * r;
    var h = Math.sin(dLa / 2) * Math.sin(dLa / 2) + Math.cos(a[0] * r) * Math.cos(b[0] * r) * Math.sin(dLo / 2) * Math.sin(dLo / 2);
    return 2 * R * Math.asin(Math.sqrt(h));
  }
  function onPos(p) {
    var c = p.coords, now = Date.now(), pt = [c.latitude, c.longitude];
    var v = c.speed != null && !isNaN(c.speed) ? c.speed * 3.6 : null;
    if (v == null && last) { var dt = (now - last.t) / 1000; if (dt > 0 && dt < 30) v = dist(last.p, pt) / dt * 3.6; }
    speed = Math.max(0, Math.round(v || 0));
    // إذا انقطعت إشارة الموقع (نفق، موقف) لا نخلي آخر سرعة معلّقة
    clearTimeout(onPos._still); onPos._still = setTimeout(function () { speed = 0; tick(); }, 8000);
    // عدّاد الكيلوات (لتذكير الزيت): نحسب بس لما الإشارة زينة والسيارة ماشية
    if (last && (c.accuracy || 99) < 60 && speed > 3) {
      var d = dist(last.p, pt);
      if (d < 3000) s('mzOdo', (g('mzOdo', 0) || 0) + d / 1000);
    }
    last = { p: pt, t: now }; pos = pt;
    try { s('loc', [pt[0].toFixed(4), pt[1].toFixed(4)]); } catch (e) {}
    tick();
  }
  if (navigator.geolocation) {
    try { navigator.geolocation.watchPosition(onPos, function () {}, { enableHighAccuracy: true, maximumAge: 1000, timeout: 20000 }); } catch (e) {}
  }

  /* هل الواجهة نفسها فيها سرعة ظاهرة؟ عشان ما نكررها */
  function pageShowsSpeed() {
    var a = document.querySelectorAll('[data-speed],#spd,#hSpd,#gTx,#spdW,#dSpd,#dSpd2,#spV');
    for (var i = 0; i < a.length; i++) { var r = a[i].getBoundingClientRect(); if (r.width > 0 && r.height > 0 && r.bottom > 0 && r.top < innerHeight) return true; }
    return false;
  }
  function overlayOpen() { return !!document.querySelector('.ov.show,.mzOv,#lsedUI,#mzCar'); }

  var overOn = false;
  function tick() {
    build(); if (!spdEl) return;
    var c = cfg(), lim = +g('lim', 120) || 120, ov = overlayOpen();
    // عداد السرعة
    var showSpd = c.spd && !ov && !pageShowsSpeed();
    // لو الواجهة حاجزة مكان للسرعة (data-mzspd) نحطها فيه، عشان ما تغطي شي
    var anc = document.querySelector('[data-mzspd]');
    if (anc && spdEl.parentNode !== anc) { anc.appendChild(spdEl); spdEl.classList.add('in'); }
    spdEl.style.display = showSpd ? 'flex' : 'none';
    spdEl.firstChild.textContent = speed;
    spdEl.classList.toggle('over', speed > lim);
    // تعدّيت السرعة
    if (c.spd && speed > lim && !overOn) {
      overOn = true;
      if (c.beep) beep(2, 1250);
      alertPill('⚠️ ' + t('تعدّيت حد السرعة', 'Over the speed limit') + ' (' + lim + ')', '#c62828', 4000);
    } else if (speed <= lim - 5) overOn = false;
    // وين وقفت: إذا مشيت وبعدين وقفت دقيقتين نحفظ المكان
    if (c.park && pos) {
      if (speed > 20) { movedFast = true; stillSince = 0; }
      else if (speed < 2 && movedFast) {
        if (!stillSince) stillSince = Date.now();
        else if (Date.now() - stillSince > 120000) { s('mzPark', { la: pos[0], lo: pos[1], t: Date.now() }); movedFast = false; }
      }
    }
    if (parkEl) parkEl.style.display = c.park && g('mzPark', null) && !ov ? 'flex' : 'none';
    if (c.saher) saherCheck();
    drawObd();
  }

  /* ===== تنبيه ساهر: الكاميرات من خريطة OpenStreetMap ===== */
  var cams = g('mzCams', null), camBusy = false, warned = {};
  function httpGet(u) {
    return new Promise(function (ok, no) {
      if (A && A.httpGet) {
        setTimeout(function () { try { var r = A.httpGet(u); r ? ok(r) : no(); } catch (e) { no(e); } }, 0);
      } else fetch(u).then(function (r) { return r.text(); }).then(ok, no);
    });
  }
  function loadCams() {
    if (camBusy || !pos) return; camBusy = true;
    var q = '[out:json][timeout:25];(node(around:20000,' + pos[0].toFixed(4) + ',' + pos[1].toFixed(4) + ')[highway=speed_camera];node(around:20000,' + pos[0].toFixed(4) + ',' + pos[1].toFixed(4) + ')[enforcement=maxspeed];);out;';
    httpGet('https://overpass-api.de/api/interpreter?data=' + encodeURIComponent(q)).then(function (txt) {
      var j = JSON.parse(txt), list = (j.elements || []).filter(function (e) { return e.lat; }).map(function (e) {
        return [e.lat, e.lon, (e.tags && e.tags.maxspeed) || ''];
      });
      cams = { at: [pos[0], pos[1]], t: Date.now(), l: list }; s('mzCams', cams);
    }).catch(function () {}).then(function () { camBusy = false; });
  }
  var prevD = {};
  function saherCheck() {
    if (!pos) return;
    if (!cams || dist(cams.at, pos) > 10000 || Date.now() - cams.t > 6 * 3600e3) loadCams();
    if (!cams || !cams.l) return;
    for (var i = 0; i < cams.l.length; i++) {
      var k = cams.l[i], d = dist(pos, [k[0], k[1]]), id = k[0] + ',' + k[1];
      var approaching = prevD[id] != null && d < prevD[id] - 3;
      prevD[id] = d;
      if (d < 450 && approaching && speed > 15 && (!warned[id] || Date.now() - warned[id] > 600000)) {
        warned[id] = Date.now();
        beep(3, 900);
        alertPill('📷 ' + t('ساهر بعد', 'Speed camera in') + ' ' + Math.round(d / 10) * 10 + t(' م', ' m') + (k[2] ? ' · ' + t('السرعة', 'limit') + ' ' + k[2] : ''), '#e65100', 7000);
        break;
      }
    }
  }

  /* ===== فحص سيارتي: القراءات توصل من تطبيق فحص سيارتي ===== */
  var obd = { t: 0, state: 'off', codes: 0, list: [] };
  window.MZ_obd = { t: 0, codes: [] };
  window.onObd = function (e) {
    if (!e) return;
    if (e.type === 'live') {
      ['rpm', 'temp', 'volt', 'speed'].forEach(function (k) { if (e[k] != null) obd[k] = e[k]; }); obd.t = Date.now();
      for (var k in e) if (k !== 'type') window.MZ_obd[k] = e[k];
      window.MZ_obd.t = obd.t;
    }
    else if (e.type === 'codes') { obd.list = e.codes || []; obd.codes = obd.list.length; window.MZ_obd.codes = obd.list.slice(); }
    else if (e.type === 'state') { obd.state = e.state; window.MZ_obd.state = e.state; }
    drawObd();
  };
  function drawObd() {
    if (!obdEl) return;
    var c = cfg(), on = c.obd && !overlayOpen();
    obdEl.style.display = on ? 'flex' : 'none';
    if (!on) return;
    obdEl.style.left = spdEl && spdEl.style.display !== 'none' && !spdEl.classList.contains('in') ? '98px' : '14px';
    var live = Date.now() - obd.t < 15000;
    if (!live) {
      obdEl.classList.remove('bad');
      obdEl.innerHTML = '<span style="font-size:22px">🔧</span><div><div style="font-size:15px;font-weight:700">' + t('فحص سيارتي', 'Car check') + '</div><div class="k" style="font-size:12px">' + t('اضغط وشوف صفحة سيارتك', 'Tap to open your car page') + '</div></div>';
      return;
    }
    var hot = (obd.temp || 0) >= 105, bad = hot || obd.codes > 0;
    obdEl.classList.toggle('bad', bad);
    obdEl.innerHTML =
      '<div><div class="k">' + t('الحرارة', 'Temp') + '</div><div class="v" style="color:' + (hot ? '#ff6b6b' : '#fff') + '">' + Math.round(obd.temp || 0) + '°</div></div>' +
      '<div><div class="k">' + t('الدورات', 'RPM') + '</div><div class="v">' + Math.round(obd.rpm || 0) + '</div></div>' +
      '<div><div class="k">' + t('البطارية', 'Battery') + '</div><div class="v">' + (obd.volt ? (+obd.volt).toFixed(1) : '—') + '</div></div>' +
      (obd.codes ? '<div style="color:#ff6b6b;font-weight:700;font-size:14px">⚠️ ' + obd.codes + ' ' + t('أعطال', 'faults') + '</div>' : '');
  }
  // صفحة «سيارتي» الكاملة (mzcar.js)
  function openCar() {
    if (window.MZ_carPage) return window.MZ_carPage();
    var sc = document.createElement('script'); sc.src = ROOT + 'mzcar.js';
    sc.onload = function () { window.MZ_carPage && window.MZ_carPage(); }; sc.onerror = openFahs;
    document.head.appendChild(sc);
  }
  window.MZ_openCar = openCar;
  function openFahs() {
    try { if (A && A.isInstalled && A.isInstalled('sa.abunawaf.fahs')) { A.openApp('sa.abunawaf.fahs'); return; } } catch (e) {}
    toast(t('نزّل تطبيق «فحص سيارتي» من موقع أبو نواف واربط فيه القطعة', 'Install the Car check app and connect the adapter'));
    try { A && A.openIntent && A.openIntent(SITE); } catch (e) {}
  }

  /* ===== وين وقفت ===== */
  function overlay(html) {
    var o = el('div', '', '', '<div class="c">' + html + '</div>'); o.className = 'mzOv';
    o.onclick = function (e) { if (e.target === o) o.remove(); };
    document.body.appendChild(o); tick(); return o;
  }
  function openPark() {
    var p = g('mzPark', null);
    if (!p) { toast(t('ما انحفظ مكان للحين، يتسجل لحاله إذا وقفت', 'No parking spot saved yet')); return; }
    var url = 'https://maps.google.com/?q=' + (+p.la).toFixed(6) + ',' + (+p.lo).toFixed(6);
    var when = new Date(p.t).toLocaleString('ar-SA', { weekday: 'long', hour: 'numeric', minute: '2-digit' });
    var o = overlay('<h3>🅿️ ' + t('وين وقفت سيارتي', 'Where I parked') + '</h3><p>' + t('آخر وقفة: ', 'Last stop: ') + when + '</p>' +
      '<img alt="" width="200" height="200" style="background:#fff;border-radius:12px;padding:8px" src="https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=' + encodeURIComponent(url) + '">' +
      '<p>' + t('صوّر الرمز بكاميرا جوالك ويفتح لك المكان في الخرايط', 'Scan with your phone camera to open the spot in maps') + '</p>' +
      '<div class="b"><button class="p" data-a="map">🗺️ ' + t('افتح في الخرائط', 'Open in maps') + '</button><button data-a="x">' + t('إغلاق', 'Close') + '</button></div>');
    o.querySelector('[data-a=map]').onclick = function () { try { A && A.openIntent ? A.openIntent(url) : open(url); } catch (e) {} };
    o.querySelector('[data-a=x]').onclick = function () { o.remove(); tick(); };
  }

  /* ===== تذكير غيار الزيت ===== */
  function oilLeft() { var c = cfg(), base = g('mzOilAt', null); if (base == null) { base = g('mzOdo', 0) || 0; s('mzOilAt', base); } return Math.round(c.oilEvery - ((g('mzOdo', 0) || 0) - base)); }
  window.MZ_oilDone = function () { s('mzOilAt', g('mzOdo', 0) || 0); s('mzOilNag', 0); };
  function oilCheck() {
    if (!cfg().oil) return;
    var left = oilLeft(), day = new Date().toISOString().slice(0, 10);
    if (left <= 200 && g('mzOilNag', '') !== day) {
      s('mzOilNag', day);
      alertPill('🛢️ ' + (left <= 0 ? t('حان وقت غيار الزيت', 'Time for an oil change') : t('باقي ' + left + ' كم على غيار الزيت', left + ' km to your oil change')) +
        ' <button id="mzOilOk">' + t('غيّرته', 'Done') + '</button>', '#6d4c41', 12000);
      var b = $('mzOilOk'); if (b) b.onclick = function (e) { e.stopPropagation(); window.MZ_oilDone(); hideAlert(); toast(t('تمام، بدأ العد من جديد ✅', 'Counter reset ✅')); };
    }
  }

  /* ===== أزرار الدركسون ===== */
  var ACTS = [
    ['next', t('الأغنية الجاية', 'Next track')], ['prev', t('الأغنية اللي قبل', 'Previous track')], ['toggle', t('تشغيل / إيقاف', 'Play / pause')],
    ['maps', t('افتح الخرائط', 'Open maps')], ['yt', t('افتح يوتيوب', 'Open YouTube')], ['home', t('الشاشة الرئيسية', 'Home screen')],
    ['apps', t('كل التطبيقات', 'All apps')], ['none', t('خلّه مثل ما هو', 'Leave it as is')]
  ];
  var learning = null;
  function wheelMap() { return g('mzWheel', {}); }
  function wheelSync() {
    try {
      if (!A || !A.setWheel) return;
      if (learning) { A.setWheel('*'); return; }
      var m = wheelMap(), ks = cfg().wheel ? Object.keys(m).filter(function (k) { return m[k] && m[k] !== 'none'; }) : [];
      A.setWheel(ks.join(','));
    } catch (e) {}
  }
  function doAct(a) {
    try {
      if (a === 'next' || a === 'prev' || a === 'toggle') { if (window.BTM && BTM.ctl) BTM.ctl(a); return; }
      if (a === 'maps') { if (!(A && A.openApp && A.openApp('com.google.android.apps.maps'))) A && A.openIntent && A.openIntent('geo:0,0?q='); return; }
      if (a === 'yt') { var p = g('ytApp', '') || 'com.google.android.youtube'; if (A && A.openApp) A.openApp(String(p).split('/')[0]); return; }
      if (a === 'home') { location.href = ROOT + 'index.html'; return; }
      if (a === 'apps') { location.href = ROOT + 'index.html#apps'; return; }
    } catch (e) {}
  }
  window.onWheel = function (code) {
    if (learning) { var f = learning; learning = null; wheelSync(); f(code); return; }
    var m = wheelMap()[code]; if (m && cfg().wheel) doAct(m);
  };
  window.MZ_learn = function (done) {
    if (!A || !A.setWheel) { toast(t('حدّث لانشراتي عشان تشتغل أزرار الدركسون', 'Update Lanshrati to use wheel buttons')); return; }
    var o = overlay('<h3>🎛️ ' + t('اضغط الزر في الدركسون الحين', 'Press the wheel button now') + '</h3><p>' + t('عندك 15 ثانية. إذا ما صار شي، معناها شاشة سيارتك ما ترسل هذا الزر للتطبيقات', 'You have 15 seconds. If nothing happens, your head unit does not pass this button to apps') + '</p><div class="b"><button data-a="x">' + t('إلغاء', 'Cancel') + '</button></div>');
    var to = setTimeout(function () { if (learning) { learning = null; wheelSync(); o.remove(); toast(t('ما وصلني أي زر', 'No button received')); } }, 15000);
    o.querySelector('[data-a=x]').onclick = function () { learning = null; wheelSync(); clearTimeout(to); o.remove(); };
    learning = function (code) {
      clearTimeout(to);
      o.querySelector('.c').innerHTML = '<h3>✅ ' + t('وصل الزر رقم ', 'Got button #') + code + '</h3><p>' + t('وش تبيه يسوي؟', 'What should it do?') + '</p><div class="b">' +
        ACTS.map(function (x) { return '<button data-k="' + x[0] + '">' + x[1] + '</button>'; }).join('') + '</div>';
      o.querySelectorAll('[data-k]').forEach(function (b) {
        b.onclick = function () { var m = wheelMap(); m[code] = b.dataset.k; s('mzWheel', m); o.remove(); wheelSync(); if (done) done(); toast(t('انحفظ ✅', 'Saved ✅')); };
      });
    };
    wheelSync();
  };
  window.MZ_wheelList = function () {
    var m = wheelMap();
    return Object.keys(m).map(function (k) { var a = ACTS.filter(function (x) { return x[0] === m[k]; })[0]; return [k, a ? a[1] : m[k]]; });
  };
  window.MZ_wheelDel = function (k) { var m = wheelMap(); delete m[k]; s('mzWheel', m); wheelSync(); };

  /* ===== إشعار الثيمات الجديدة ===== */
  function newThCheck() {
    var c = cfg(), list = g('newTh', []);
    if (!c.newTh || !list || !list.length || overlayOpen()) return;
    var names = list.map(function (x) { return x[1]; }).slice(0, 2).join('، ');
    alertPill('✨ ' + t('نزل ثيم جديد: ', 'New theme: ') + names + ' <button id="mzThGo">' + t('جرّبه', 'Try it') + '</button><button id="mzThX">✕</button>', '#1d6fd8', 15000);
    var go = $('mzThGo'), x = $('mzThX');
    if (go) go.onclick = function (e) { e.stopPropagation(); s('newTh', []); hideAlert(); location.href = ROOT + 'index.html#pick'; };
    if (x) x.onclick = function (e) { e.stopPropagation(); s('newTh', []); hideAlert(); };
  }

  /* ===== ادعُ صاحبك وخذ شهر مجاني ===== */
  window.MZ_invite = function () {
    var dev = devId(), code = fmtDev(dev);
    var msg = t('جرّب لانشراتي لشاشة سيارتك 🚗 واجهات فخمة كثيرة.\nحمّله من: ' + SITE + '\nوإذا اشتركت اكتب رمزي: ' + code,
      'Try Lanshrati for your car screen 🚗\nDownload: ' + SITE + '\nWhen you subscribe, enter my code: ' + code);
    var o = overlay('<div style="font-size:40px">🎁</div><h3>' + t('ادعُ صاحبك وخذ شهر مجاني', 'Invite a friend, get a free month') + '</h3>' +
      '<p>' + t('أرسل رمزك لصاحبك. إذا اشترك وكتب رمزك، ينضاف لك شهر مجاني لحاله', 'Send your code. When your friend subscribes with it, you get a free month') + '</p>' +
      '<div class="code">' + code + '</div>' +
      '<div class="b"><button class="p" data-a="sh">📤 ' + t('أرسله', 'Share') + '</button><button data-a="cp">📋 ' + t('انسخ', 'Copy') + '</button><button data-a="x">' + t('إغلاق', 'Close') + '</button></div>' +
      '<p id="mzRefSt">' + t('لحظة أشوف كم واحد دعيت…', 'Checking your invites…') + '</p>');
    o.querySelector('[data-a=sh]').onclick = function () { try { if (A && A.share) A.share(msg); else if (navigator.share) navigator.share({ text: msg }); } catch (e) {} };
    o.querySelector('[data-a=cp]').onclick = function () { (navigator.clipboard ? navigator.clipboard.writeText(msg) : Promise.reject()).then(function () { toast(t('انسخ ✅', 'Copied ✅')); }, function () { toast(code); }); };
    o.querySelector('[data-a=x]').onclick = function () { o.remove(); tick(); };
    refCheck(function (j) {
      var st = $('mzRefSt'); if (!st) return;
      if (!j || !j.ok) { st.textContent = t('ما قدرت أتأكد الحين، تأكد إن النت شغّال', 'Could not check now'); return; }
      st.textContent = j.invited ? t('دعيت ' + j.invited + ' · كسبت ' + j.invited + (j.invited === 1 ? ' شهر' : ' أشهر'), 'Invited ' + j.invited + ' · earned ' + j.invited + ' month(s)') : t('للحين ما اشترك أحد برمزك', 'No one has subscribed with your code yet');
    });
  };
  /* يسأل الموقع: فيه أحد اشترك برمزي؟ لو فيه، يجيه كود جديد فيه الأشهر الزيادة ويتفعّل لحاله */
  function refCheck(cb) {
    var dev = devId(); if (dev === 'TESTSCREEN') { cb && cb(null); return; }
    var L = g('lic', null);
    fetch(SITE + '/api/ref', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ dev: dev, code: L && L.dev === dev ? L.code : '' }) })
      .then(function (r) { return r.json(); }).then(function (j) {
        if (j && j.ok && j.code && j.exp) {
          s('lic', { code: j.code, exp: j.exp, dev: dev });
          try { window.licSync && licSync(); window.licBadge && licBadge(); } catch (e) {}
          alertPill('🎁 ' + t('صاحبك اشترك برمزك! انضاف لك ', 'Your friend subscribed! You got ') + j.months + t(j.months === 1 ? ' شهر' : ' أشهر', ' month(s)') + ' · ' + t('مشترك لين ', 'until ') + j.exp, '#2e7d32', 9000);
          beep(2, 1500);
        }
        cb && cb(j);
      }).catch(function () { cb && cb(null); });
  }

  /* ===== صفحة الإعدادات (تنرسم من index.html) ===== */
  window.MZ_drawSet = function (rowOpts) {
    var c = cfg(), OO = [[1, t('شغّال', 'On')], [0, t('مطفي', 'Off')]];
    function row(id, key) { if ($(id)) rowOpts(id, OO, c[key] ? 1 : 0, function (v) { setCfg(key, v); if (key === 'wheel') wheelSync(); if (key === 'oil') oilMsg(); }); }
    row('mzSpdRow', 'spd'); row('mzBeepRow', 'beep'); row('mzSaherRow', 'saher'); row('mzObdRow', 'obd');
    row('mzParkRow', 'park'); row('mzOilRow', 'oil'); row('mzWheelRow', 'wheel'); row('mzNewRow', 'newTh');
    if ($('mzOilEvRow')) rowOpts('mzOilEvRow', [[3000, '3000'], [5000, '5000'], [7500, '7500'], [10000, '10000']].map(function (x) { return [x[0], x[1] + t(' كم', ' km')]; }), c.oilEvery, function (v) { setCfg('oilEvery', v); oilMsg(); });
    function oilMsg() { var m = $('mzOilMsg'); if (m) m.textContent = cfg().oil ? t('باقي ' + oilLeft() + ' كم على الغيار الجاي', oilLeft() + ' km to the next change') : ''; }
    oilMsg();
    if ($('mzOilDone')) $('mzOilDone').onclick = function () { window.MZ_oilDone(); oilMsg(); toast(t('تمام، بدأ العد من جديد ✅', 'Counter reset ✅')); };
    function wl() {
      var box = $('mzWheelList'); if (!box) return; box.innerHTML = '';
      window.MZ_wheelList().forEach(function (x) {
        var r = el('div', '', 'display:flex;justify-content:space-between;align-items:center;padding:6px 0;font-size:15px', '<span>' + t('زر ', 'Button ') + x[0] + ' ← ' + x[1] + '</span>');
        var d = el('button', '', '', '🗑'); d.onclick = function () { window.MZ_wheelDel(x[0]); wl(); }; r.appendChild(d); box.appendChild(r);
      });
    }
    wl();
    if ($('mzWheelLearn')) $('mzWheelLearn').onclick = function () { if (!cfg().wheel) setCfg('wheel', 1); window.MZ_drawSet(rowOpts); window.MZ_learn(wl); };
    if ($('mzParkShow')) $('mzParkShow').onclick = openPark;
    if ($('mzCarShow')) $('mzCarShow').onclick = openCar;
    if ($('mzInvBtn')) $('mzInvBtn').onclick = window.MZ_invite;
  };

  window.MZ_tick = function () { tick(); drawObd(); };
  window.MZ_speed = function () { return speed; };
  function refresh() { wheelSync(); tick(); }
  function start() {
    build(); refresh();
    setInterval(function () { if (!window.BUSY && !document.hidden) tick(); }, 2000);
    setTimeout(newThCheck, 5000);
    setTimeout(oilCheck, 12000); setInterval(oilCheck, 1800e3);
    // نسأل عن الدعوات مرة كل 6 ساعات
    if (Date.now() - (g('mzRefAt', 0) || 0) > 6 * 3600e3) setTimeout(function () { s('mzRefAt', Date.now()); refCheck(); }, 15000);
    document.addEventListener('visibilitychange', function () { if (!document.hidden) refresh(); });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();
