/* لانشراتي: زر المايك والأوامر الصوتية • برمجة أبو نواف */
(function () {
  if (window.__lnVoice) return; window.__lnVoice = 1;
  var EN = window.LANG === 'en';
  var ROOT = location.pathname.indexOf('/o/') >= 0 ? '../../' : '';
  var t = function (ar, en) { return EN ? en : ar; };
  function g(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }
  function s(k, v) { try { localStorage.setItem('L_' + k, JSON.stringify(v)); } catch (e) { } }
  var on = function () { return g('f_voice', true) !== false; };

  var css = document.createElement('style');
  css.textContent = '#lnMic{position:fixed;left:12px;bottom:112px;width:58px;height:58px;border-radius:50%;border:2px solid rgba(255,255,255,.85);background:#2f7cf6;display:none;align-items:center;justify-content:center;z-index:9000;box-shadow:0 6px 18px rgba(0,0,0,.4);padding:0}' +
    '#lnMic svg{width:28px;height:28px;fill:none;stroke:#fff;stroke-width:2;stroke-linecap:round}' +
    '#lnSaid{position:fixed;left:50%;bottom:120px;transform:translateX(-50%);max-width:80%;background:rgba(8,12,20,.94);color:#fff;border-radius:18px;padding:14px 22px;font-size:19px;font-weight:700;text-align:center;z-index:9001;display:none;line-height:1.6}';
  document.head.appendChild(css);
  var btn = document.createElement('button'); btn.id = 'lnMic'; btn.type = 'button';
  btn.setAttribute('aria-label', t('أمر صوتي', 'Voice command'));
  btn.innerHTML = '<svg viewBox="0 0 24 24"><rect x="9" y="3" width="6" height="11" rx="3" fill="#fff"/><path d="M5.5 11.5a6.5 6.5 0 0 0 13 0M12 18v3"/></svg>';
  var box = document.createElement('div'); box.id = 'lnSaid';
  document.body.appendChild(btn); document.body.appendChild(box);

  var bt;
  function show(m, speak) {
    box.textContent = m; box.style.display = 'block';
    clearTimeout(bt); bt = setTimeout(function () { box.style.display = 'none'; }, 4500);
    if (speak) try { VOICE.say(speak, EN ? 'en-US' : 'ar-SA'); } catch (e) { }
  }
  /* مكان المايك: يدوّر على مكان فاضي ما فيه زر ثاني، عشان ما تنضغط أيقونة جنبه بالغلط */
  var SZ = 58, GAP = 8, spot = '';
  function busy() {
    var r = [], q = document.querySelectorAll('button,a,input,select,.tap,[data-act],[data-dock],[onclick],[role=button]');
    for (var i = 0; i < q.length; i++) {
      var e = q[i]; if (e === btn || btn.contains(e)) continue;
      var b = e.getBoundingClientRect(); if (b.width < 2 || b.height < 2) continue;
      var cs = getComputedStyle(e); if (cs.visibility === 'hidden' || cs.pointerEvents === 'none') continue;
      /* الأزرار المخفية (صفحة ثانية شفافة تحت) ما نحسبها: نشوف وش اللي فعلًا ظاهر فوق */
      var cx = b.left + b.width / 2, cy = b.top + b.height / 2;
      if (cx >= 0 && cy >= 0 && cx <= innerWidth && cy <= innerHeight) {
        var tp = document.elementFromPoint(cx, cy);
        if (tp && tp !== btn && !btn.contains(tp) && tp !== e && !e.contains(tp) && !tp.contains(e)) continue;
      }
      r.push(b);
    }
    /* الكلام الظاهر (عناوين وأرقام) نحسبه بوزن أخف، عشان المايك ما يغطيه إذا فيه مكان فاضي */
    var tq = document.querySelectorAll('span,b,strong,em,small,label,h1,h2,h3,h4,p,i,div');
    for (var j = 0; j < tq.length && j < 2500; j++) {
      var el = tq[j]; if (el === btn || btn.contains(el) || el === box) continue;
      var hasT = false; for (var c = el.firstChild; c; c = c.nextSibling) if (c.nodeType === 3 && c.textContent.trim()) { hasT = true; break; }
      if (!hasT) continue;
      var tb = el.getBoundingClientRect(); if (tb.width < 4 || tb.height < 4 || tb.width * tb.height > 60000) continue;
      var tx = tb.left + tb.width / 2, ty = tb.top + tb.height / 2;
      if (tx < 0 || ty < 0 || tx > innerWidth || ty > innerHeight) continue;
      var tt = document.elementFromPoint(tx, ty);
      if (!tt || !(tt === el || el.contains(tt) || tt === btn || btn.contains(tt))) continue;
      r.push({ left: tb.left, right: tb.right, top: tb.top, bottom: tb.bottom, width: tb.width, height: tb.height, txt: 1 });
    }
    return r;
  }
  function place() {
    var W = innerWidth, H = innerHeight, rs = busy(), best = null, bs = 1e9;
    /* بعض الواجهات تكبّر الصفحة كلها عشان تملأ الشاشة: نحسب التكبير عشان المايك ما يطلع برا الشاشة */
    var kz = 1, ox = 0, oy = 0;
    try {
      for (var a = btn.parentElement; a && a !== document.documentElement; a = a.parentElement) {
        var ca = getComputedStyle(a);
        if (ca.transform !== 'none' || ca.filter !== 'none' || ca.perspective !== 'none') {
          var RA = a.getBoundingClientRect();
          if (a.offsetWidth > 0) kz = RA.width / a.offsetWidth;
          if (!(kz > 0.2 && kz < 5)) { kz = 1; break; }
          ox = RA.left + a.clientLeft * kz; oy = RA.top + a.clientTop * kz;
          break;
        }
      }
    } catch (e) { kz = 1; ox = 0; oy = 0; }
    var SZ = 58 * kz;
    var xs = [12, W - SZ - 12], ys = [H - SZ - 112, H / 2 - SZ / 2, H - SZ - 190, 90, H - SZ - 12, 12];
    for (var yi = 0; yi < ys.length; yi++) for (var xi = 0; xi < xs.length; xi++) {
      var x = xs[xi], y = Math.max(8, Math.min(H - SZ - 8, ys[yi])), sc = 0;
      for (var k = 0; k < rs.length; k++) {
        var b = rs[k], ix = Math.min(x + SZ + GAP, b.right) - Math.max(x - GAP, b.left), iy = Math.min(y + SZ + GAP, b.bottom) - Math.max(y - GAP, b.top);
        if (ix > 0 && iy > 0) sc += b.txt ? 20 : (ix * iy) / Math.max(1, b.width * b.height) * 100 + (b.width * b.height < 40000 ? 50 : 0);
      }
      sc += yi * 0.5 + xi * 0.2; /* إذا تساوت: المكان الأصلي أولى */
      if (sc < bs) { bs = sc; best = [x, y]; }
      if (sc < 1) break;
    }
    if (best) { var k2 = best[0] + ',' + best[1]; if (k2 !== spot) { spot = k2; btn.style.left = Math.round((best[0] - ox) / kz) + 'px'; btn.style.top = Math.round((best[1] - oy) / kz) + 'px'; btn.style.bottom = 'auto'; } }
  }
  var tick = 0;
  function paint() {
    var cover = document.querySelector('.ov.show');
    var show2 = on() && !cover;
    btn.style.display = show2 ? 'flex' : 'none';
    if (show2 && (tick++ % 4 === 0)) place();
  }
  addEventListener('resize', function () { spot = ''; tick = 0; });
  setInterval(paint, 700); paint(); setTimeout(function () { tick = 0; paint(); }, 900);
  btn.onclick = function (e) {
    e.stopPropagation();
    if (!window.VOICE) { show(t('الأوامر الصوتية تشتغل في شاشة السيارة', 'Voice works on the car screen')); return; }
    VOICE.listen(EN ? 'en-US' : 'ar-SA');
  };
  window.onVoiceErr = function (c) {
    show(c === 'nosvc' ? t('شاشتك ما فيها خدمة التعرف على الصوت. ثبّت تطبيق «Google» وجرّب', 'No speech service. Install the Google app and try again')
      : t('ما سمعتك، اضغط المايك وجرّب مرة ثانية', "Didn't catch that, tap the mic again"));
  };

  function norm(x) {
    return String(x).toLowerCase().replace(/[ً-ٟـ]/g, '').replace(/[أإآ]/g, 'ا').replace(/ة/g, 'ه').replace(/ى/g, 'ي').replace(/\s+/g, ' ').trim();
  }
  function open(u) { try { return Android.openIntent(u); } catch (e) { return false; } }
  function media(c, m) { try { VOICE.media(c); } catch (e) { } show(m); }
  function near(q) { show(t('أدوّر لك على ' + q, 'Searching for ' + q)); if (!open('geo:0,0?q=' + encodeURIComponent(q))) show(t('ما لقيت تطبيق خرائط', 'No maps app')); }
  function drive(q) { show(t('نودّيك: ' + q, 'Navigating: ' + q)); if (!open('google.navigation:q=' + encodeURIComponent(q))) open('geo:0,0?q=' + encodeURIComponent(q)); }
  function youtube(q) {
    if (q) { show(t('أدوّر في يوتيوب: ' + q, 'YouTube search: ' + q)); open('https://www.youtube.com/results?search_query=' + encodeURIComponent(q)); return; }
    show(t('أفتح يوتيوب', 'Opening YouTube'));
    var p = [g('ytApp', ''), 'com.google.android.youtube'];
    for (var i = 0; i < p.length; i++) if (p[i] && Android.openApp(p[i])) return;
    open('https://www.youtube.com/');
  }
  function openByName(n) {
    var l = []; try { l = JSON.parse(Android.listApps()); } catch (e) { }
    var hit = l.filter(function (a) { return norm(a.n) === n; })[0] || (n.length > 2 && l.filter(function (a) { return norm(a.n).indexOf(n) >= 0; })[0]);
    if (hit && Android.openApp(hit.pkg)) { show(t('أفتح ' + hit.n, 'Opening ' + hit.n)); return true; }
    return false;
  }

  /* مواقيت الصلاة (أم القرى)، نفس حساب الواجهة الرئيسية */
  function prTimes(d, lat, lng) {
    var R = Math.PI / 180, sin = function (x) { return Math.sin(x * R); }, cos = function (x) { return Math.cos(x * R); }, tan = function (x) { return Math.tan(x * R); },
      asin = function (x) { return Math.asin(x) / R; }, acos = function (x) { return Math.acos(x) / R; }, fa = function (a) { return ((a % 360) + 360) % 360; }, fh = function (h) { return ((h % 24) + 24) % 24; };
    var y = d.getFullYear(), m = d.getMonth() + 1, dd = d.getDate(); if (m <= 2) { y--; m += 12; }
    var A = Math.floor(y / 100), B = 2 - A + Math.floor(A / 4);
    var jd = Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + dd + B - 1524.5 - lng / 360;
    function sp(x) { var D = jd + x - 2451545, gg = fa(357.529 + .98560028 * D), q = fa(280.459 + .98564736 * D), L = fa(q + 1.915 * sin(gg) + .02 * sin(2 * gg)), e = 23.439 - .00000036 * D; return { dec: asin(sin(e) * sin(L)), eqt: q / 15 - fh(Math.atan2(cos(e) * sin(L), cos(L)) / R / 15) }; }
    function mid(x) { return fh(12 - sp(x).eqt); }
    function ang(a, x, ccw) { var dc = sp(x).dec, T = acos((-sin(a) - sin(dc) * sin(lat)) / (cos(dc) * cos(lat))) / 15; return mid(x) + (ccw ? -T : T); }
    function asr(x) { var dc = sp(x).dec, a = -Math.atan(1 / (1 + tan(Math.abs(lat - dc)))) / R; return ang(a, x); }
    var tz = -d.getTimezoneOffset() / 60, adj = function (h) { return h + tz - lng / 15; };
    var ram = false; try { ram = new Intl.DateTimeFormat('en-u-ca-islamic-umalqura', { month: 'numeric' }).format(d) === '9'; } catch (e) { }
    var mg = adj(ang(.833, .75));
    return [adj(ang(18.5, 5 / 24, 1)), adj(mid(.5)) + 1 / 60, adj(asr(13 / 24)), mg, mg + (ram ? 2 : 1.5)];
  }
  window.LN_prTimes = prTimes;
  function prayer() {
    var l = g('loc', null), lat = l ? +l[0] : 24.71, lng = l ? +l[1] : 46.68, now = new Date();
    var N = EN ? ['Fajr', 'Dhuhr', 'Asr', 'Maghrib', 'Isha'] : ['الفجر', 'الظهر', 'العصر', 'المغرب', 'العشاء'];
    for (var o = 0; o < 2; o++) {
      var d = new Date(now.getFullYear(), now.getMonth(), now.getDate() + o), x = prTimes(d, lat, lng);
      for (var i = 0; i < 5; i++) {
        var at = new Date(d.getTime() + x[i] * 3600e3);
        if (at > now) {
          var mins = Math.ceil((at - now) / 60000), h = Math.floor(mins / 60), mm = mins % 60;
          var left = EN ? (h ? h + ' h ' : '') + mm + ' min' : (h ? h + ' ساعه و' : '') + mm + ' دقيقه';
          var m = t('باقي على صلاه ' + N[i] + ' ' + left, N[i] + ' is in ' + left).replace(/ه(?=\s|$)/g, 'ة');
          show('🕌 ' + m, m); return;
        }
      }
    }
  }

  function run(said) {
    var x = norm(said), m;
    var has = function (re) { return re.test(x); };
    if (has(/(^| )(احفظ|سجل)( موقع)? (البيت|بيتي)|هنا بيتي|save home/)) {
      var p = ''; try { p = RUN.lastLoc(); } catch (e) { }
      if (!p) return show(t('ما عرفت موقعك الحين، جرّب بعد شوي', 'Location not ready yet'));
      var c = p.split(','); s('homeLoc', [+c[0], +c[1]]); return show(t('حفظت موقع البيت ✅', 'Home saved ✅'));
    }
    if (has(/وين (وقفت|سيارتي|موقف)|where.*(park|car)/)) {
      var k = g('mzPark', null);
      if (!k) return show(t('ما انحفظ مكان وقوف. فعّل «وين وقفت» من الإعدادات', 'No parking spot saved'));
      return drive(k.la + ',' + k.lo);
    }
    if (has(/صلاه|الاذان|اذان|prayer|adhan/)) return prayer();
    if (has(/كم الساعه|الساعه كم|what time/)) {
      var now = new Date(), tm = (now.getHours() % 12 || 12) + ':' + ('0' + now.getMinutes()).slice(-2);
      return show(t('الساعة ' + tm, "It's " + tm), t('الساعة ' + tm, "It's " + tm));
    }
    if (has(/(علي|ارفع|زود|زيد|عل) (شوي )?(الصوت)|volume up|louder/)) return media('up', t('رفعت الصوت 🔊', 'Volume up 🔊'));
    if (has(/(قصر|نزل|وطي|خفض|اخفض|قلل)( شوي)? (على )?(الصوت)|volume down|quieter/)) return media('down', t('قصّرت الصوت 🔉', 'Volume down 🔉'));
    if (has(/التالي|اللي بعده|الي بعده|غير المقطع|next/)) return media('next', t('التالي ⏭', 'Next ⏭'));
    if (has(/السابق|اللي قبله|الي قبله|رجع المقطع|previous/)) return media('prev', t('السابق ⏮', 'Previous ⏮'));
    if (has(/^(وقف|اسكت|سكت|ايقاف|pause|stop)( |$)/)) return media('pause', t('وقّفت ⏸', 'Paused ⏸'));
    if (has(/^(كمل|استمر|play|resume)$|^كمل /)) return media('play', t('كمّلت ▶', 'Playing ▶'));
    if (has(/(غير|بدل) (الثيم|الواجهه)|الواجهات|change theme/)) { location.href = ROOT + 'index.html#pick'; if (!ROOT && typeof openThemes === 'function') openThemes(); return; }
    if (has(/^(افتح )?(الاعدادات|الضبط|settings)$/)) { if (typeof openSet === 'function') return openSet(); location.href = ROOT + 'index.html#set'; return; }
    if (has(/(كل )?التطبيقات$/) && typeof openApps === 'function') return openApps();
    if ((m = x.match(/(?:اقرب|nearest) (.+)/))) return near(m[1]);
    if (has(/(ودني|ودينا|روح|خذني)( بي)? ?(الي )?(البيت|للبيت|بيتي|لبيتي)|(go|drive|take me) home/)) {
      var h = g('homeLoc', null);
      if (!h) return show(t('قل «احفظ البيت» وأنت عند البيت أول مرة', 'Say "save home" while you are home'));
      return drive(h[0] + ',' + h[1]);
    }
    if ((m = x.match(/^(?:ودني|ودينا|روح|خذني|دلني)(?: علي| الي| ل)? (.+)|^(?:navigate to|take me to) (.+)/))) return drive(m[1] || m[2]);
    if ((m = x.match(/(?:يوتيوب|youtube)(?: (?:علي|عن))? ?(.*)/))) return youtube(m[1].trim());
    if ((m = x.match(/^(?:دور|ابحث)(?: لي)?(?: علي| عن) (.+)/))) return youtube(m[1]);
    if (has(/(^| )(الخريطه|خرايط|خرائط|maps)/)) { show(t('أفتح الخريطة', 'Opening maps')); return open('geo:0,0'); }
    if (has(/راديو|radio/)) {
      if (typeof playStation === 'function') { show(t('أشغّل الراديو 📻', 'Radio 📻')); return playStation(typeof rIdx === 'number' ? rIdx : 0); }
      return show(t('الراديو ما هو موجود في هذي الواجهة', 'No radio on this theme'));
    }
    if ((m = x.match(/^(?:افتح|شغل|open) (.+)/)) && openByName(m[1])) return;
    show(t('سمعت: «' + said + '» بس ما عرفت المطلوب', 'Heard "' + said + '" but I don\'t know that command'));
  }
  window.onVoice = function (said) { show('🎤 ' + said); try { run(said); } catch (e) { show(t('ما قدرت أنفذ الأمر', "Couldn't do that")); } };

  /* مفتاح التشغيل والإيقاف في الإعدادات */
  var row = document.getElementById('voiceRow');
  if (row) {
    var draw = function () {
      row.innerHTML = '';
      [[true, t('شغّال', 'On')], [false, t('مطفي', 'Off')]].forEach(function (o) {
        var b = document.createElement('button'); b.type = 'button'; b.textContent = o[1];
        if (on() === o[0]) b.className = 'on';
        b.onclick = function () { s('f_voice', o[0]); draw(); paint(); };
        row.appendChild(b);
      });
    };
    draw();
  }
})();
