/* لانشراتي: لوحة البلوتوث الحقيقية • برمجة أبو نواف
   تعرض بلوتوث الشاشة (اسم الأغنية والتحكم من BTM) وأجهزة بلوتوث أندرويد (المقترنة والمتصلة من BTD).
   ما تعرض شي ما يرجّعه الجهاز. */
(function () {
  if (window.LBT) return;
  var box = null, tick = 0, back = null, pass = false;
  function ls(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v); } catch (e) { return d; } }
  function lsSet(k, v) { try { localStorage.setItem('L_' + k, JSON.stringify(v)); } catch (e) {} }
  function esc(t) { return String(t == null ? '' : t).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function has(o, f) { try { return typeof window[o] !== 'undefined' && window[o] && typeof window[o][f] === 'function'; } catch (e) { return false; } }
  function $(n) { return box && box.querySelector('[data-b="' + n + '"]'); }
  function mode() { return ls('btMode', 'in'); }
  function msg(t) { var e = $('msg'); if (!e) return; e.textContent = t; e.style.display = t ? '' : 'none'; clearTimeout(msg.t); if (t) msg.t = setTimeout(function () { e.style.display = 'none'; }, 5000); }

  var CSS = '.lbt{position:fixed;top:0;right:0;bottom:0;left:0;z-index:2147482990;background:rgba(6,10,16,.72);backdrop-filter:blur(6px);-webkit-backdrop-filter:blur(6px);display:none;align-items:center;justify-content:center;direction:rtl;font-family:CairoF,ReadexF,Tajawal,system-ui,sans-serif;color:#f3f6fa}' +
    '.lbt.lb-on{display:flex}' +
    '.lbt .lb-w{width:min(760px,94vw);max-height:92vh;overflow:auto;background:#121a26;border:1px solid rgba(255,255,255,.12);border-radius:22px;box-shadow:0 20px 60px rgba(0,0,0,.5);padding:16px 18px;box-sizing:border-box}' +
    '.lbt button{all:unset;box-sizing:border-box;cursor:pointer;font:inherit;color:#fff;text-align:center}' +
    '.lbt .lb-h{display:flex;align-items:center;gap:10px;margin-bottom:12px}.lbt .lb-h b{flex:1;font-size:22px}' +
    '.lbt .lb-btn{background:rgba(255,255,255,.08);border:1px solid rgba(255,255,255,.14);border-radius:14px;padding:10px 16px;font-size:16px;min-height:46px;display:inline-flex;align-items:center;justify-content:center;gap:6px}' +
    '.lbt .lb-p{background:#2f7bff;border-color:#2f7bff}.lbt .lb-sel{background:#2f7bff}' +
    '.lbt .lb-c{background:rgba(255,255,255,.04);border:1px solid rgba(255,255,255,.08);border-radius:18px;padding:14px;margin-bottom:12px}' +
    '.lbt .lb-t{font-size:14px;color:#9fb0c4;margin-bottom:8px}' +
    '.lbt .lb-st{display:flex;align-items:center;gap:10px;font-size:18px}.lbt .lb-dot{width:12px;height:12px;border-radius:50%;background:#6b7787;flex:none}.lbt .lb-dot.lb-g{background:#22c55e;box-shadow:0 0 10px #22c55e}' +
    '.lbt .lb-song{margin-top:10px;font-size:20px;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.lbt .lb-art{font-size:15px;color:#9fb0c4;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}' +
    '.lbt .lb-k{display:flex;gap:10px;margin-top:12px;flex-wrap:wrap}.lbt .lb-k .lb-btn{min-width:64px;font-size:18px}' +
    '.lbt .lb-d{display:flex;align-items:center;gap:12px;padding:10px 0;border-top:1px solid rgba(255,255,255,.07)}.lbt .lb-d:first-child{border-top:0}' +
    '.lbt .lb-d .lb-i{font-size:24px;width:30px;text-align:center}.lbt .lb-d .lb-n{flex:1;min-width:0}.lbt .lb-d .lb-n div{white-space:nowrap;overflow:hidden;text-overflow:ellipsis;font-size:17px}.lbt .lb-d .lb-n small{color:#9fb0c4;font-size:13px}' +
    '.lbt .lb-note{font-size:14px;color:#b8c6d8;line-height:1.5;margin-top:8px}' +
    '.lbt .lb-msg{position:fixed;left:50%;bottom:24px;transform:translateX(-50%);background:rgba(10,14,20,.95);border:1px solid rgba(255,255,255,.18);padding:10px 16px;border-radius:14px;font-size:16px;max-width:86vw;text-align:center}' +
    '.lbt .lb-set{display:none;margin-bottom:12px}.lbt .lb-set .lb-r{display:flex;gap:8px;margin-top:8px}.lbt .lb-set .lb-r button{flex:1}';

  function build() {
    if (box) return;
    var s = document.createElement('style'); s.textContent = CSS; document.head.appendChild(s);
    box = document.createElement('div'); box.className = 'lbt';
    box.innerHTML =
      '<i class="ov show" data-lbt-mark style="display:none!important"></i>' +
      '<div class="lb-w">' +
      ' <div class="lb-h"><b>البلوتوث</b><button class="lb-btn" data-b="cfg" aria-label="إعدادات">⚙</button><button class="lb-btn" data-b="x">✕ رجوع</button></div>' +
      ' <div class="lb-c lb-set" data-b="set"><div>زر البلوتوث في الواجهة يفتح:</div><div class="lb-r"><button class="lb-btn" data-mode="in">لوحة لانشراتي</button><button class="lb-btn" data-mode="ext">برنامج البلوتوث</button></div></div>' +
      ' <div class="lb-c" data-b="car"></div>' +
      ' <div class="lb-c" data-b="and"></div>' +
      ' <div class="lb-k" style="margin-top:0"><button class="lb-btn" data-b="app">افتح برنامج البلوتوث</button><button class="lb-btn" data-b="sys">إعدادات البلوتوث</button></div>' +
      '</div><div class="lb-msg" data-b="msg" style="display:none"></div>';
    document.body.appendChild(box);
    box.addEventListener('click', function (e) { if (e.target === box) close(); e.stopPropagation(); });
    ['pointerdown', 'touchstart', 'mousedown', 'keydown'].forEach(function (t) { box.addEventListener(t, function (e) { e.stopPropagation(); }); });
    $('x').onclick = close;
    $('cfg').onclick = function () { var e = $('set'); e.style.display = e.style.display === 'block' ? 'none' : 'block'; paintMode(); };
    box.querySelectorAll('[data-mode]').forEach(function (b) { b.onclick = function () { lsSet('btMode', b.getAttribute('data-mode')); paintMode(); msg(b.getAttribute('data-mode') === 'in' ? 'زر البلوتوث يفتح هاللوحة' : 'زر البلوتوث يرجع يفتح برنامج البلوتوث مثل قبل'); }; });
    $('app').onclick = openApp;
    $('sys').onclick = sysSettings;
    box.addEventListener('click', function (e) {
      var t = e.target.closest('[data-act]'); if (!t) return;
      var a = t.getAttribute('data-act'), ad = t.getAttribute('data-ad');
      if (a === 'prev' || a === 'pp' || a === 'next') { try { BTM.ctl(a); } catch (er) {} setTimeout(paint, 600); return; }
      if (a === 'perm') { try { BTM.perm(); } catch (er) {} msg('فعّل «لانشراتي» في القائمة اللي بتطلع، وارجع'); return; }
      if (a === 'on') { try { BTD.enable(); } catch (er) { sysSettings(); } return; }
      if (a === 'ask') {
        var was = false; try { was = BTD.asked(); } catch (er) {}
        if (was) { msg('اسمح بـ«الأجهزة القريبة» من صفحة التطبيق، وارجع'); try { BTD.appInfo(); } catch (er) { sysSettings(); } }
        else { try { BTD.ask(); } catch (er) {} }
        setTimeout(paint, 1500); return;
      }
      if (a === 'link' || a === 'unlink') {
        var ok = false; try { ok = BTD.link(ad, a === 'link'); } catch (er) {}
        if (ok) msg(a === 'link' ? 'جاري التوصيل…' : 'جاري الفصل…');
        else { msg('أندرويد ما يسمح لي أسويها بنفسي، فتحت لك إعدادات البلوتوث'); setTimeout(sysSettings, 900); }
        setTimeout(paint, 2500); return;
      }
    });
  }

  function paintMode() { var m = mode(); box.querySelectorAll('[data-mode]').forEach(function (b) { b.classList.toggle('lb-sel', b.getAttribute('data-mode') === m); }); }

  function sysSettings() {
    if (has('BTD', 'settings')) { try { BTD.settings(); return; } catch (e) {} }
    try { Android.openSettings('android.settings.BLUETOOTH_SETTINGS'); } catch (e) { msg('يشتغل في شاشة السيارة'); }
  }
  function openApp() {
    if (back) { var f = back; pass = true; close(); try { f(); } catch (e) {} pass = false; return; }
    var p = ls('btPkg', '');
    try { if (p && Android.openApp(p)) return; if (Android.openApp('com.hzbhd.bluetooth')) return; } catch (e) {}
    sysSettings();
  }

  // بلوتوث الشاشة: اللي يشغّل الصوت فعلياً (في بعض الشاشات منفصل عن بلوتوث أندرويد)
  function carInfo() {
    if (!has('BTM', 'info')) return null;
    try { if (BTM.setBtPkg) BTM.setBtPkg(ls('btPkg', '')); return JSON.parse(BTM.info()); } catch (e) { return null; }
  }
  function paintCar(i) {
    var e = $('car');
    if (!i) { e.innerHTML = '<div class="lb-t">صوت الجوال في السيارة</div><div class="lb-st"><span class="lb-dot"></span>يشتغل في شاشة السيارة</div>'; return; }
    var con = !!i.con, h = '<div class="lb-t">صوت الجوال في السيارة</div>';
    h += '<div class="lb-st"><span class="lb-dot' + (con ? ' lb-g' : '') + '"></span>' + (con ? 'جوالك متصل بالصوت' : (i.music ? 'فيه صوت شغّال' : 'ما فيه جوال متصل بالصوت الحين')) + '</div>';
    if (i.t) h += '<div class="lb-song">' + esc(i.t) + '</div><div class="lb-art">' + esc(i.a || '') + (i.p === false ? ' · موقّف' : '') + '</div>';
    else if (con) h += '<div class="lb-note">شغّل أغنية من جوالك ويطلع اسمها هنا.</div>';
    if (con || i.t || i.music) h += '<div class="lb-k"><button class="lb-btn" data-act="prev" aria-label="السابق">⏮</button><button class="lb-btn lb-p" data-act="pp" aria-label="تشغيل أو إيقاف">' + (i.p ? '⏸' : '▶') + '</button><button class="lb-btn" data-act="next" aria-label="التالي">⏭</button></div>';
    if (i.perm === false) h += '<div class="lb-k"><button class="lb-btn" data-act="perm">فعّل أسماء الأغاني ⚙️</button></div>';
    e.innerHTML = h;
  }

  var ICO = { p: '📱', a: '🎧', c: '💻', o: '🔵' };
  function paintAnd(car) {
    var e = $('and'), h = '<div class="lb-t">أجهزة بلوتوث أندرويد</div>';
    if (!has('BTD', 'state')) { e.style.display = 'none'; return; }
    e.style.display = '';
    var s = {}; try { s = JSON.parse(BTD.state()); } catch (er) {}
    var carNote = car && car.con ? '<div class="lb-note">جوالك متصل عن طريق بلوتوث الشاشة نفسها، وهذا طبيعي في شاشات كثيرة. اسم الجوال ما ترسله الشاشة للتطبيقات.</div>' : '';
    if (!s.sup) { e.innerHTML = h + '<div class="lb-st"><span class="lb-dot"></span>الجهاز ما فيه بلوتوث أندرويد</div>' + carNote; return; }
    if (!s.on) { e.innerHTML = h + '<div class="lb-st"><span class="lb-dot"></span>بلوتوث أندرويد مطفي</div>' + carNote + (car && car.con ? '' : '<div class="lb-k"><button class="lb-btn" data-act="on">شغّل بلوتوث أندرويد</button></div>'); return; }
    if (!s.perm) { e.innerHTML = h + '<div class="lb-st"><span class="lb-dot"></span>أحتاج إذن «الأجهزة القريبة» عشان أشوف أجهزتك</div><div class="lb-k"><button class="lb-btn lb-p" data-act="ask">اسمح</button></div>'; return; }
    var L = (s.dev || []).slice().sort(function (a, b) { return (b.c ? 1 : 0) - (a.c ? 1 : 0); });
    h += '<div class="lb-st"><span class="lb-dot lb-g"></span>شغّال' + (s.name ? ' · اسم الشاشة: ' + esc(s.name) : '') + '</div>';
    if (!L.length) h += '<div class="lb-note">ما فيه أجهزة مقترنة. اقترن بجوالك من إعدادات البلوتوث.</div>';
    else {
      h += '<div style="margin-top:8px">';
      L.forEach(function (d) {
        var pr = (d.pr || []).map(function (x) { return x === 'call' ? 'مكالمات' : 'صوت'; }).filter(function (x, i, a) { return a.indexOf(x) === i; }).join(' و');
        h += '<div class="lb-d"><span class="lb-i">' + (ICO[d.k] || ICO.o) + '</span><div class="lb-n"><div>' + esc(d.n) + '</div><small>' + (d.c ? '🟢 متصل' + (pr ? ' · ' + pr : '') : 'مقترن، مو متصل') + '</small></div>' +
          '<button class="lb-btn" data-act="' + (d.c ? 'unlink' : 'link') + '" data-ad="' + esc(d.a) + '">' + (d.c ? 'افصل' : 'وصّل') + '</button></div>';
      });
      h += '</div>';
    }
    e.innerHTML = h;
  }

  function paint() {
    if (!box || !box.classList.contains('lb-on')) return;
    var car = carInfo();
    paintCar(car); paintAnd(car);
  }
  window.__btd = function () { paint(); };

  function open() {
    build(); box.classList.add('lb-on'); box.querySelector('[data-lbt-mark]').className = 'ov show';
    $('set').style.display = 'none'; paint();
    clearInterval(tick); tick = setInterval(function () { if (document.hidden) return; paint(); }, 2000);
  }
  function close() {
    if (!box) return;
    box.classList.remove('lb-on'); box.querySelector('[data-lbt-mark]').className = ''; clearInterval(tick); back = null;
  }
  document.addEventListener('keydown', function (e) { if (box && box.classList.contains('lb-on') && (e.key === 'Escape' || e.key === 'Backspace' || e.keyCode === 4)) { e.preventDefault(); close(); } }, true);
  document.addEventListener('visibilitychange', function () { if (!document.hidden) paint(); });

  /* زر البلوتوث في الواجهات: يفتح اللوحة، أو يكمّل الطريقة القديمة (fb) إذا اختار المستخدم كذا */
  function take(fb) {
    if (pass) return false;
    if (mode() !== 'in') return false;
    open(); back = typeof fb === 'function' ? fb : null; return true;
  }
  window.LBT = { open: function () { open(); back = null; }, close: close, isOpen: function () { return !!(box && box.classList.contains('lb-on')); }, take: take, mode: mode };
})();
