/* إعدادات لانشراتي الجديدة: أقسام بمربعات، بحث، معاينة الواجهة، واختيار الواجهات داخل الإعدادات • برمجة أبو نواف */
(function () {
  if (window.__sx) return; window.__sx = 1;
  var $ = function (i) { return document.getElementById(i); };
  var ov = $('setOv'); if (!ov) return;
  var EN = window.LANG === 'en';

  /* ===== الشكل ===== */
  var css = document.createElement('style');
  css.textContent = [
    '#setOv{padding:0;background:#07101d;color:#eef3fb;font-family:inherit}',
    '#setOv .sx{display:flex;flex-direction:column;height:100%;background:radial-gradient(900px 420px at 85% -10%,rgba(47,140,255,.16),transparent 60%),radial-gradient(700px 380px at 0% 110%,rgba(142,68,255,.12),transparent 60%)}',
    '#setOv .sHd{position:relative;display:flex;align-items:center;min-height:62px;padding:8px 16px;border-bottom:1px solid #182740;background:rgba(9,17,31,.85)}',
    '#setOv .sHd h2{margin:0;font-size:22px;font-weight:800;flex:0 1 auto;max-width:38%;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;display:block}',
    '#setOv .sSrch{position:absolute;left:50%;top:50%;transform:translate(-50%,-50%);width:46%;max-width:400px;display:flex;align-items:center;background:#0f1b2f;border:1px solid #213552;border-radius:14px;padding:0 12px;height:42px}',
    '#setOv .sSrch svg{width:18px;height:18px;flex:none;fill:none;stroke:#8ea3c2;stroke-width:2;stroke-linecap:round}',
    '#setOv .sSrch input{flex:1;margin:0;border:0;background:none;color:#eef3fb;font-size:15px;padding:0 8px;height:40px;outline:none;width:100%}',
    '#setOv .sSrch input::placeholder{color:#7d91ae}',
    '#setOv .sBk{margin-right:auto;width:56px;height:44px;border-radius:13px;border:1px solid #223553;background:#122038;color:#eef3fb;font-size:22px;font-weight:700;display:flex;align-items:center;justify-content:center}',
    '#setOv .body{flex:1;overflow-y:auto;padding:12px 14px 22px;-webkit-overflow-scrolling:touch}',
    '#setOv .sp{display:none}#setOv .sp.on{display:block;animation:sxIn .22s ease}',
    'html.lite #setOv .sp.on,#setOv .sxNo .sp.on{animation:none}',
    '@keyframes sxIn{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}',
    /* الصفحة الرئيسية */
    '#setOv .sNow{display:flex;align-items:center;background:#0f1a2e;border:1px solid #1d2d49;border-radius:16px;padding:10px 12px;margin-bottom:10px}',
    '#setOv .sNow i{flex:none;width:128px;height:75px;border-radius:10px;background:#000 center/cover;box-shadow:0 0 0 1px #2a3e60;margin-left:14px}',
    '#setOv .sNow div{flex:1;min-width:0}#setOv .sNow small{display:block;color:#8ea3c2;font-size:13px}',
    '#setOv .sNow b{display:block;font-size:20px;margin:2px 0}#setOv .sNow span{font-size:13.5px;color:#9fdcb8}',
    '#setOv .sNow button,#setOv .sPvB button{border:0;border-radius:12px;padding:11px 16px;font-size:15px;font-weight:800;background:#1b2b47;color:#eef3fb}',
    '#setOv .sGrid{display:grid;grid-template-columns:1fr 1fr;grid-gap:10px}',
    '@media (max-width:620px){#setOv .sGrid{grid-template-columns:1fr}#setOv .sPv{flex-direction:column}#setOv .sPvF{width:100%!important;margin:0 0 10px!important}}',
    '#setOv .sCd{display:flex;align-items:center;min-height:104px;padding:12px 14px;border-radius:17px;background:linear-gradient(180deg,#111e34,#0d182b);border:1px solid #1e2f4c;color:#eef3fb;text-align:right;font:inherit;width:100%}',
    '#setOv .sCd:active{background:#16294a;border-color:#2f8cff}',
    '#setOv .sIc{flex:none;width:46px;height:46px;border-radius:13px;display:flex;align-items:center;justify-content:center;margin-left:13px;background:var(--c1);box-shadow:inset 0 0 0 1px rgba(255,255,255,.12)}',
    '#setOv .sIc svg{width:25px;height:25px;fill:none;stroke:#fff;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round}',
    '#setOv .sCd div{flex:1;min-width:0}#setOv .sCd b{display:block;font-size:21px;font-weight:800}',
    '#setOv .sCd small{display:block;font-size:14px;color:#93a7c4;margin-top:4px;line-height:1.35}',
    '#setOv .sCd em{flex:none;font-style:normal;font-size:26px;color:#6f85a6;margin-right:6px}',
    '#setOv .sRes{display:none}#setOv .sRes.on{display:block}',
    '#setOv .sRes button{display:flex;align-items:center;justify-content:space-between;width:100%;text-align:right;background:#0f1a2e;border:1px solid #1d2d49;color:#eef3fb;border-radius:13px;padding:13px 15px;margin-bottom:8px;font-size:16px;font-weight:700}',
    '#setOv .sRes button small{color:#8ea3c2;font-size:13px;font-weight:600;margin-right:10px}',
    '#setOv .sAbout{text-align:center;color:#7d91ae;font-size:13px;margin:16px 0 4px}',
    /* البطاقات */
    '#setOv .it{background:#0e192c;border:1px solid #1b2b46;border-radius:15px;padding:11px 14px 12px;margin-bottom:9px;transition:box-shadow .3s,border-color .3s}',
    '#setOv .it.hl{border-color:#2f8cff;box-shadow:0 0 0 3px rgba(47,140,255,.35)}',
    '#setOv p.l{margin:2px 0 9px;opacity:1;color:#e3ebf7;font-size:15.5px;font-weight:800}',
    '#setOv .it p.l~p.l{margin-top:12px;font-size:14.5px;color:#b6c5db}',
    '#setOv .sH{margin:14px 4px 8px;color:#6fb0ff;font-size:15px;font-weight:800;letter-spacing:.2px}',
    '#setOv .sH:first-child{margin-top:2px}',
    '#setOv .it input{background:#16233b;color:#eef3fb;border:1px solid #23375a;border-radius:11px;margin:0}#setOv .it input::placeholder{color:#7d91ae}',
    '#setOv .sNote{font-size:13px;color:#8ea3c2;margin:4px 0 0;line-height:1.5}',
    '#setOv .row{margin:0 0 2px;gap:8px}#setOv .row+.row{margin-top:8px}',
    '#setOv .row button{background:#16233b;color:#dfe8f6;border:1px solid #23375a;border-radius:11px;padding:9px 15px;font-size:15px;font-weight:700}',
    '#setOv .row button.on{background:#2f8cff;border-color:#2f8cff;color:#fff;box-shadow:0 4px 14px rgba(47,140,255,.35)}',
    '#setOv .big{margin-top:8px}#setOv .big.sSec,#setOv #fsBtn,#setOv #tripBtn,#setOv #btDbgBtn{background:#16233b!important;color:#eef3fb!important;border:1px solid #23375a}',
    '#setOv .wpg button{background:#121f36;color:#e3ebf7;box-shadow:0 0 0 1px #22355a}',
    '#setOv .wpg button.on{border-color:#2f8cff}',
    '#setOv #mzWheelList button{background:#16233b;color:#fff;border:0;border-radius:9px;padding:5px 10px}',
    /* المعاينة واختيار الواجهات */
    '#setOv .sPv{display:flex;align-items:stretch;background:#0e192c;border:1px solid #1b2b46;border-radius:17px;padding:12px;margin-bottom:10px}',
    '#setOv .sPvF{position:relative;flex:none;width:50%;margin-left:14px;border-radius:12px;overflow:hidden;background:#000;box-shadow:0 0 0 2px #22355a,0 10px 30px rgba(0,0,0,.45)}',
    '#setOv .sPvF i{display:block;width:100%;padding-top:58.6%;background:#000 center/cover no-repeat}',
    '#setOv .sPvF em{position:absolute;top:8px;right:8px;font-style:normal;font-size:12.5px;font-weight:800;background:rgba(0,0,0,.6);color:#fff;border-radius:8px;padding:3px 8px}',
    '#setOv .sPvI{flex:1;min-width:0;display:flex;flex-direction:column}',
    '#setOv .sPvI b{font-size:24px;font-weight:800}#setOv .sPvI p{margin:6px 0 10px;color:#9fb1cb;font-size:14.5px;line-height:1.5;flex:1}',
    '#setOv .sPvB{display:flex;flex-wrap:wrap;gap:8px}',
    '#setOv .sPvB .sUse{background:#2f8cff;color:#fff;box-shadow:0 6px 18px rgba(47,140,255,.35)}#setOv .sPvB .sUse.cur{background:#1f8f5a}',
    '#setOv .sTabs{display:flex;background:#0e192c;border:1px solid #1b2b46;border-radius:14px;padding:4px;margin-bottom:10px}',
    '#setOv .sTabs button{flex:1;border:0;background:none;color:#a9badb;font-size:16px;font-weight:800;padding:11px 6px;border-radius:11px}',
    '#setOv .sTabs button.on{background:#2f8cff;color:#fff}',
    '#setOv .sTab{display:none}#setOv .sTab.on{display:block}',
    '#setOv .sChips{margin-bottom:10px}',
    '#setOv .sThG{display:grid;grid-template-columns:repeat(auto-fill,minmax(176px,1fr));grid-gap:10px}',
    '#setOv .sTh{position:relative;padding:0;border:2px solid transparent;border-radius:14px;overflow:hidden;background:#0e192c;color:#eef3fb;text-align:right;font:inherit;box-shadow:0 0 0 1px #1d2d49}',
    '#setOv .sTh.f{border-color:#2f8cff}#setOv .sTh.cur{border-color:#1fbf74}',
    '#setOv .sTh i{display:block;padding-top:58.6%;background:#000 center/cover no-repeat}',
    '#setOv .sTh span{display:block;padding:7px 9px;font-size:14.5px;font-weight:800;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}',
    '#setOv .sTh u{position:absolute;top:6px;left:6px;text-decoration:none;font-size:11.5px;font-weight:800;border-radius:7px;padding:2px 7px;background:rgba(0,0,0,.62);color:#fff}',
    '#setOv .sTh u.c{background:#1fbf74}',
    /* الخلفية البيضا (تختارها من أول صفحة في الإعدادات) */
    '#setOv.sxW{background:#f3f6fb;color:#0f172a}',
    '#setOv.sxW .sx{background:radial-gradient(900px 420px at 85% -10%,rgba(47,140,255,.10),transparent 60%),radial-gradient(700px 380px at 0% 110%,rgba(142,68,255,.07),transparent 60%)}',
    '#setOv.sxW .sHd{background:rgba(255,255,255,.94);border-bottom-color:#e2e8f0}',
    '#setOv.sxW .sSrch{background:#fff;border-color:#d4dce8}#setOv.sxW .sSrch svg{stroke:#64748b}#setOv.sxW .sSrch input{color:#0f172a}#setOv.sxW .sSrch input::placeholder{color:#8a98ad}',
    '#setOv.sxW .sBk{background:#fff;border-color:#d4dce8;color:#0f172a}',
    '#setOv.sxW .sNow,#setOv.sxW .it,#setOv.sxW .sPv,#setOv.sxW .sTabs{background:#fff;border-color:#e2e8f0;box-shadow:0 1px 3px rgba(15,23,42,.05)}',
    '#setOv.sxW .sNow i,#setOv.sxW .sPvF{box-shadow:0 0 0 1px #cbd5e1}',
    '#setOv.sxW .sNow small,#setOv.sxW .sNote,#setOv.sxW .sAbout,#setOv.sxW .sRes button small{color:#5b6b82}',
    '#setOv.sxW .sNow span{color:#0b7a45}',
    '#setOv.sxW .sNow button,#setOv.sxW .sPvB button{background:#eef2f7;color:#0f172a}',
    '#setOv.sxW .sPvB .sUse{background:#2f8cff;color:#fff}#setOv.sxW .sPvB .sUse.cur{background:#1f8f5a;color:#fff}',
    '#setOv.sxW .sCd{background:linear-gradient(180deg,#fff,#f8fafc);border-color:#e2e8f0;color:#0f172a;box-shadow:0 1px 3px rgba(15,23,42,.05)}',
    '#setOv.sxW .sCd:active{background:#eaf2ff;border-color:#2f8cff}',
    '#setOv.sxW .sCd small{color:#5b6b82}#setOv.sxW .sCd em{color:#64748b}',
    '#setOv.sxW .sRes button{background:#fff;border-color:#e2e8f0;color:#0f172a}',
    '#setOv.sxW p.l{color:#0f172a}#setOv.sxW .it p.l~p.l{color:#334155}#setOv.sxW .sH{color:#1d6fd8}',
    '#setOv.sxW .it input{background:#f8fafc;color:#0f172a;border-color:#d4dce8}#setOv.sxW .it input::placeholder{color:#8a98ad}',
    '#setOv.sxW .row button{background:#eef2f7;color:#0f172a;border-color:#d4dce8}',
    '#setOv.sxW .row button.on{background:#2f8cff;border-color:#2f8cff;color:#fff}',
    '#setOv.sxW .big.sSec,#setOv.sxW #fsBtn,#setOv.sxW #tripBtn,#setOv.sxW #btDbgBtn{background:#eef2f7!important;color:#0f172a!important;border-color:#d4dce8}',
    '#setOv.sxW .wpg button{background:#fff;color:#0f172a;box-shadow:0 0 0 1px #d4dce8}#setOv.sxW .wpg button.on{border-color:#2f8cff}',
    '#setOv.sxW #mzWheelList button{background:#eef2f7;color:#0f172a}',
    '#setOv.sxW .sPvI p{color:#475569}',
    '#setOv.sxW .sTabs button{color:#475569}#setOv.sxW .sTabs button.on{background:#2f8cff;color:#fff}',
    '#setOv.sxW .sTh{background:#fff;color:#0f172a;box-shadow:0 0 0 1px #e2e8f0}#setOv.sxW .sTh.f{border-color:#2f8cff}#setOv.sxW .sTh.cur{border-color:#1fbf74}',
    '#setOv.sxW .list button{background:#f8fafc;color:#0f172a;box-shadow:0 0 0 1px #e2e8f0}#setOv.sxW .list button.on{background:#2f8cff;color:#fff}',
    /* الإنجليزي من اليسار */
    'html.i18n-en #setOv .sNow i,html.i18n-en #setOv .sIc{margin:0 13px 0 0}html.i18n-en #setOv .sPvF{margin:0 14px 0 0}html.i18n-en #setOv .sBk{margin:0 0 0 auto}html.i18n-en #setOv .sCd,html.i18n-en #setOv .sRes button,html.i18n-en #setOv .sTh{text-align:left}html.i18n-en #setOv .sCd em{transform:scaleX(-1)}'
  ].join('\n');
  document.head.appendChild(css);

  /* ===== الأيقونات (رسم بسيط خاص بلانشراتي) ===== */
  var IC = {
    look: '<path d="M4 6.5h16M4 6.5v11a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-11a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2z"/><path d="M8 11.5h3.5v4H8zM14 11.5h2M14 14.5h2"/>',
    screen: '<rect x="3" y="4.5" width="18" height="12" rx="2"/><path d="M9 20h6M12 16.5V20"/><path d="M7.5 12.5l3-3 2 2 3.5-3.5"/>',
    audio: '<path d="M4 10v4h3.5L12 18V6L7.5 10z"/><path d="M15.5 9.5a3.5 3.5 0 0 1 0 5M18 7a7 7 0 0 1 0 10"/>',
    clock: '<circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3 2"/>',
    car: '<path d="M5 15.5l1.6-5A2 2 0 0 1 8.5 9h7a2 2 0 0 1 1.9 1.5l1.6 5"/><rect x="3.5" y="15" width="17" height="4" rx="1.5"/><path d="M7 19v1.5M17 19v1.5"/><circle cx="7.5" cy="17" r=".6"/><circle cx="16.5" cy="17" r=".6"/>',
    sys: '<circle cx="12" cy="12" r="3"/><path d="M12 3v2.5M12 18.5V21M3 12h2.5M18.5 12H21M5.6 5.6l1.8 1.8M16.6 16.6l1.8 1.8M5.6 18.4l1.8-1.8M16.6 7.4l1.8-1.8"/>',
    sub: '<rect x="5" y="10.5" width="14" height="9.5" rx="2"/><path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5"/><path d="M12 14v2.5"/>',
    ask: '<path d="M4.5 6.5a2 2 0 0 1 2-2h11a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H11l-4.5 3.5V16.5h0a2 2 0 0 1-2-2z"/><path d="M9 10.5h6M9 13h4"/>'
  };
  var CARDS = [
    ['look', 'الواجهة والثيمات', 'اختيار الواجهة، الخلفية، والإضاءة، وحجم الأزرار', 'linear-gradient(135deg,#2f8cff,#7b4dff)'],
    ['screen', 'الشاشة', 'الحجم والموضع، السطوع، سبات الشاشة، والسحب للصوت', 'linear-gradient(135deg,#11b5c9,#2f8cff)'],
    ['audio', 'الصوت واليوتيوب', 'تطبيق اليوتيوب، مكانه وحجمه، والبلوتوث', 'linear-gradient(135deg,#ff6b5b,#d9387a)'],
    ['clock', 'الساعة والصلاة', 'شكل الساعة، مواقيت الصلاة، الأذان، ودعاء السفر', 'linear-gradient(135deg,#f3a93b,#e0672f)'],
    ['car', 'السيارة والقيادة', 'السرعة، ساهر، فحص سيارتي، الزيت، والدركسون', 'linear-gradient(135deg,#21b573,#139a8f)'],
    ['sys', 'النظام والتحديث', 'اللغة، الواي فاي، التحديث، والنسخة الاحتياطية', 'linear-gradient(135deg,#6b7a99,#46526b)'],
    ['sub', 'الاشتراك', 'حالة اشتراكك، الدفع، وكود التفعيل', 'linear-gradient(135deg,#f5b83d,#e08a12)'],
    ['ask', 'اسأل المساعد', 'اسأل عن أي شي يخص لانشراتي ويرد عليك', 'linear-gradient(135deg,#8e44ff,#5a37d6)']
  ];
  var TITLES = { home: 'الضبط' }; CARDS.forEach(function (c) { TITLES[c[0]] = c[1]; });
  function svg(k) { return '<svg viewBox="0 0 24 24">' + (IC[k] || '') + '</svg>'; }

  /* ===== التنقل بين الأقسام ===== */
  var cur = 'home', homeTop = 0;/* وين كنت واقف في الصفحة الرئيسية قبل ما تدخل القسم */
  function go(p, noTop) {
    if (p === 'sub') { try { openSub(false); } catch (e) {} return; }
    if (p === 'ask') { ov.classList.remove('show'); try { openAsk(); } catch (e) {} return; }
    if (cur === 'home' && p !== 'home') homeTop = $('sSearch').value ? 0 : $('sBody').scrollTop;
    cur = p; $('sBody').classList.toggle('sxNo', !!backing);
    [].forEach.call(ov.querySelectorAll('.sp'), function (s) { s.classList.toggle('on', s.dataset.p === p); });
    $('sTitle').textContent = TITLES[p] || TITLES.home;
    $('sSrchW').style.display = p === 'home' ? '' : 'none';
    $('sBack').textContent = p === 'home' ? '✕' : '←';
    if (p !== 'home') { $('sSearch').value = ''; search(''); }
    if (p === 'look') drawLook();
    if (p === 'home') drawNow();
    if (!noTop) $('sBody').scrollTop = 0;
  }
  window.SX_go = go;
  /* الرجوع من قسم: نفس المكان اللي كنت فيه، وبدون ومضة بيضا */
  var backing = false;
  function back() { backing = true; go('home', true); backing = false; $('sBody').scrollTop = homeTop; }
  $('sBack').onclick = function () { if (cur !== 'home') back(); else ov.classList.remove('show'); };
  var _back = window.appBack;
  window.appBack = function () {
    if (ov.classList.contains('show') && cur !== 'home' && !document.querySelector('#subOv.show,#appsOv.show')) { back(); return true; }
    return _back ? _back() : false;
  };

  /* المربعات */
  var G = $('sGrid'); G.innerHTML = '';
  CARDS.forEach(function (c) {
    var b = document.createElement('button'); b.className = 'sCd'; b.dataset.p = c[0];
    b.innerHTML = '<span class="sIc" style="--c1:' + c[3] + '">' + svg(c[0]) + '</span><div><b>' + c[1] + '</b><small>' + c[2] + '</small></div><em>‹</em>';
    b.onclick = function () { go(c[0]); };
    G.appendChild(b);
  });

  /* واجهتك الحين واشتراكك */
  function pvUrl(k) { try { return 'url(' + PVD + k + '.jpg),' + (THEMES[k].pv || '#000'); } catch (e) { return '#000'; } }
  function drawNow() {
    try {
      var k = THEMES[S.theme] ? S.theme : 'darbi', t = THEMES[k];
      $('sNowImg').style.backgroundImage = 'url(' + PVD + k + '.jpg)';
      $('sNowName').textContent = t.n;
      var l = lic(), tx = '';
      if (l.state === 'sub') tx = '✓ مشترك لين ' + l.exp;
      else if (l.state === 'trial') tx = '🎁 أنت في التجربة المجانية';
      else tx = '🔓 دربي ولانشري مجانية دايمًا، والباقي للمشتركين';
      $('sNowLic').textContent = tx;
    } catch (e) {}
  }
  $('sNowGo').onclick = function () { go('look'); };

  /* ===== صفحة الواجهات: معاينة + اختيار ===== */
  var FOC2 = null, TF = 'all';
  function list() {
    var all = FREE.concat(ORIG, NEW.filter(function (k) { return FREE.indexOf(k) < 0; }));
    all = all.filter(function (k) { return THEMES[k]; });
    if (TF === 'orig') return ORIG.filter(function (k) { return THEMES[k]; });
    if (TF === 'new') return NEW.filter(function (k) { return THEMES[k] && FREE.indexOf(k) < 0 && ORIG.indexOf(k) < 0; });
    if (TF === 'free') return FREE.slice();
    return all;
  }
  function focus(k) {
    var t = THEMES[k]; if (!t) return; FOC2 = k;
    $('sPvImg').style.backgroundImage = pvUrl(k);
    $('sPvTag').textContent = FREE.indexOf(k) >= 0 ? '🆓 مجانية دايمًا' : ORIG.indexOf(k) >= 0 ? '⭐ الأصلية' : '✨ الجديدة';
    $('sPvName').textContent = t.n;
    $('sPvDesc').textContent = (t.d || '') + ((t.f && t.f.length) ? (t.d ? ' · ' : '') + t.f.slice(0, 3).join(' · ') : '');
    var u = $('sUse'), isCur = k === S.theme;
    u.textContent = isCur ? '✓ هذي واجهتك الحين' : isLocked(k) ? '🔒 للمشتركين: اشترك وتنفتح لك' : 'استخدم هذي الواجهة';
    u.className = 'sUse' + (isCur ? ' cur' : '');
    [].forEach.call($('sThGrid').children, function (b) { b.classList.toggle('f', b.dataset.k === k); });
  }
  function drawLook() {
    var R = $('sThGrid'); R.innerHTML = '';
    list().forEach(function (k) {
      var t = THEMES[k], b = document.createElement('button');
      b.className = 'sTh' + (k === S.theme ? ' cur' : ''); b.dataset.k = k;
      b.innerHTML = '<i style="background-image:' + pvUrl(k) + '"></i>' + (k === S.theme ? '<u class="c">✓ واجهتك</u>' : isLocked(k) ? '<u>🔒</u>' : FREE.indexOf(k) >= 0 ? '<u>🆓</u>' : '') + '<span>' + esc(t.n) + '</span>';
      b.onclick = function () { focus(k); };
      R.appendChild(b);
    });
    focus(FOC2 && THEMES[FOC2] ? FOC2 : (THEMES[S.theme] ? S.theme : 'darbi'));
    [].forEach.call($('sThF').children, function (x) { x.classList.toggle('on', x.dataset.f === TF); });
  }
  [].forEach.call($('sThF').children, function (x) { x.onclick = function () { TF = x.dataset.f; drawLook(); }; });
  $('sUse').onclick = function () {
    var k = FOC2; if (!k) return;
    if (k === S.theme && !THEMES[k].page) { toast('هذي واجهتك الحين ✅'); return; }
    if (isLocked(k)) { openSub(true); return; }
    ov.classList.remove('show'); applyTheme(k);
  };
  $('sPvEd').onclick = function () { ov.classList.remove('show'); edStart(); };
  var tabs = $('sLookTabs');
  [].forEach.call(tabs.children, function (b) {
    b.onclick = function () { tab(b.dataset.t); };
  });
  function tab(t) {
    [].forEach.call(tabs.children, function (x) { x.classList.toggle('on', x.dataset.t === t); });
    [].forEach.call(ov.querySelectorAll('.sp[data-p="look"] .sTab'), function (x) { x.classList.toggle('on', x.dataset.t === t); });
  }

  /* ===== خلفية الإعدادات: سودا أو بيضا ===== */
  function bgGet() { try { return localStorage.getItem('L_sxBg') === 'light' ? 'light' : 'dark'; } catch (e) { return 'dark'; } }
  function bgApply() { ov.classList.toggle('sxW', bgGet() === 'light'); }
  function bgRow() {
    if (typeof rowOpts !== 'function' || !$('sxBgRow')) return;
    rowOpts('sxBgRow', [['dark', '⚫ سودا'], ['light', '⚪ بيضا']], bgGet(), function (v) {
      try { localStorage.setItem('L_sxBg', v); } catch (e) {}
      bgApply(); try { toast(v === 'light' ? 'صارت خلفية الإعدادات بيضا ✅' : 'صارت خلفية الإعدادات سودا ✅'); } catch (e) {}
    });
  }
  bgApply(); bgRow();

  /* ===== البحث ===== */
  function norm(s) { return String(s || '').toLowerCase().replace(/[ً-ٰٟـ]/g, '').replace(/[أإآ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه').replace(/[^؀-ۿa-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim(); }
  function itemName(it) {
    var l = it.querySelector('p.l'); if (l) return l.textContent;
    var b = it.querySelector('button'); return b ? b.textContent : '';
  }
  function search(q) {
    q = norm(q); var R = $('sRes'); R.innerHTML = '';
    G.style.display = q ? 'none' : ''; $('sNow').style.display = q ? 'none' : '';
    if ($('sxBgIt')) $('sxBgIt').style.display = q ? 'none' : '';
    if ($('langTopIt')) $('langTopIt').style.display = q ? 'none' : '';
    R.classList.toggle('on', !!q); if (!q) return;
    var n = 0;
    [].forEach.call(G.children, function (cd) {
      if (norm(cd.textContent + ' ' + (TITLES[cd.dataset.p] || '')).indexOf(q) < 0) return; n++;
      var b = document.createElement('button'); b.innerHTML = '<span>' + esc(cd.querySelector('b').textContent) + '</span><small>قسم</small>';
      b.onclick = function () { go(cd.dataset.p); }; R.appendChild(b);
    });
    [].forEach.call(ov.querySelectorAll('#icoIt,#sxBgIt,.sp:not([data-p="home"]) .it'), function (it) {
      var name = itemName(it); if (norm(it.textContent).indexOf(q) < 0) return; n++;
      var sp = it.closest('.sp'), tb = it.closest('.sTab');
      var b = document.createElement('button');
      b.innerHTML = '<span>' + esc(name.trim()) + '</span><small>' + (TITLES[sp.dataset.p] || '') + '</small>';
      b.onclick = function () {
        if (sp.dataset.p === 'home') { $('sSearch').value = ''; search(''); }
        go(sp.dataset.p, true); if (tb) tab(tb.dataset.t);
        setTimeout(function () { it.scrollIntoView({ block: 'center' }); it.classList.add('hl'); setTimeout(function () { it.classList.remove('hl'); }, 1800); }, 60);
      };
      R.appendChild(b);
    });
    if (!n) R.innerHTML = '<div class="sNote" style="text-align:center;padding:20px">ما لقيت شي بهالاسم</div>';
  }
  $('sSearch').addEventListener('input', function () { search(this.value); });

  /* ===== إعدادات الشاشة الجديدة ===== */
  var OO = [[true, 'شغّال'], [false, 'مطفي']];
  function L() { return window.LS_get ? LS_get() : {}; }
  function setL(k, v) { if (window.LS_set) LS_set(k, v); if (window.LS_scrApply) LS_scrApply(); }
  function S2() { return window.LS_scr ? LS_scr() : {}; }
  function stepper(id, key, a, b, unitL, unitR) {
    var R = $(id); R.innerHTML = '';
    var cur = function () { return window.LS_sb ? +LS_sb()[key] || 0 : 0; };
    var set = function (v) { if (window.LS_sbSet) LS_sbSet(key, v); };
    var mk = function (t, fn) { var x = document.createElement('button'); x.textContent = t; x.onclick = fn; R.appendChild(x); return x; };
    var val;
    var show = function () { var v = cur(); val.textContent = v === 0 ? 'بالنص' : (v > 0 ? unitR : unitL) + ' ' + Math.abs(v); val.className = v === 0 ? 'on' : ''; };
    mk(a, function () { set(Math.max(-60, cur() - 4)); show(); });
    val = mk('بالنص', function () { set(0); show(); }); val.style.minWidth = '96px';
    mk(b, function () { set(Math.min(60, cur() + 4)); show(); });
    show();
  }
  function hasRun(k) { return !!(window.RUN && RUN[k]); }
  function sbRows() {
    var o = window.LS_sb ? LS_sb() : {}, M = [[0, 'بدون'], [8, 'خفيف'], [16, 'وسط'], [28, 'كبير'], [40, 'كبير جدًا']];
    stepper('sbXRow', 'sbX', '◀ يسار', 'يمين ▶', 'يسار', 'يمين');
    stepper('sbYRow', 'sbY', '▲ فوق', 'تحت ▼', 'فوق', 'تحت');
    rowOpts('sbMXRow', M, +o.sbMX || 0, function (v) { LS_sbSet('sbMX', v); });
    rowOpts('sbMYRow', M, +o.sbMY || 0, function (v) { LS_sbSet('sbMY', v); });
    var n = ''; try { n = THEMES[S.theme].n; } catch (e) {}
    $('sbScopeNote').textContent = S2().sbScope === 'theme' ? 'التعديل الحين لواجهة «' + n + '» بس، وباقي الواجهات على الموضع العام.' : 'نفس الموضع لكل الواجهات.';
  }
  function drawScreen() {
    var s = S2();
    rowOpts('sbScopeRow', [['all', 'كل الواجهات'], ['theme', 'هذي الواجهة بس']], s.sbScope || 'all', function (v) { if (window.LS_sbScope) LS_sbScope(v); sbRows(); });
    sbRows();
    $('sbReset').onclick = function () { if (window.LS_sbReset) LS_sbReset(); sbRows(); toast('رجعت الواجهة لمكانها ✅'); };
    rowOpts('dockGapRow', [[0, 'عادي'], [4, 'متباعد شوي'], [9, 'متباعد'], [15, 'متباعد كثير']], +s.dockGap || 0, function (v) { setL('dockGap', v); });
    rowOpts('wpZoomRow', [[100, 'بدون'], [108, 'خفيف'], [116, 'وسط'], [125, 'قوي'], [135, 'قوي جدًا']], +s.wpZoom || 100, function (v) { setL('wpZoom', v); try { applyWp(); } catch (e) {} });
    rowOpts('brRow', [[-1, 'سطوع الجهاز'], [0.3, '30%'], [0.5, '50%'], [0.75, '75%'], [1, '100%']], [-1, 0.3, 0.5, 0.75, 1].indexOf(+s.bright) >= 0 ? +s.bright : null, function (v) {
      if (!hasRun('bright')) { toast('يشتغل في السيارة بعد التحديث'); return; } setL('bright', v); });
    var kp = s.keep === true || s.keep === 'on' ? 'on' : s.keep === 'drive' ? 'drive' : 'off';
    rowOpts('keepRow', [['off', 'مثل إعدادات الجهاز'], ['drive', 'وقت القيادة'], ['on', 'دايم']], kp, function (v) {
      if (!hasRun('keepOn')) { toast('يشتغل في السيارة بعد التحديث'); return; }
      setL('keep', v === 'off' ? false : v); toast(v === 'on' ? 'الشاشة بتبقى منوّرة ✅' : v === 'drive' ? 'الشاشة تبقى منوّرة وأنت تسوق، وبعد 5 دقايق من الوقوف ترجع طبيعية ✅' : 'رجعت الشاشة مثل إعدادات الجهاز'); });
    rowOpts('hcRow', [[false, 'عادي'], [true, 'عالي']], !!s.hc, function (v) { setL('hc', v); });
    // الوضع الليلي: صار فيه «حسب الساعة»
    var l = L();
    var NO = [['auto', 'تلقائي بعد المغرب'], ['time', 'حسب الساعة'], ['on', 'دايم'], ['off', 'مطفي']];
    var nt = function (v) { $('nightTm').style.display = v === 'time' ? '' : 'none'; };
    var pickN = function (v) { LS_set('night', v); nt(v); rowOpts('nightRow', NO, v, pickN); rowOpts('nightRow2', NO, v, pickN2); };
    var pickN2 = function (v) { pickN(v); if (v === 'time') toast('حدد الساعة من «الخلفية والإضاءة»'); };
    rowOpts('nightRow', NO, l.night, pickN); rowOpts('nightRow2', NO, l.night, pickN2);
    nt(l.night);
    var hrs = function (a) { return a.map(function (h) { return [h, (h > 12 ? h - 12 : h) + (h >= 12 ? ' م' : ' ص')]; }); };
    rowOpts('nightOnRow', hrs([17, 18, 19, 20, 21, 22]), l.nightOn === undefined ? 19 : +l.nightOn, function (v) { LS_set('nightOn', v); });
    rowOpts('nightOffRow', hrs([4, 5, 6, 7, 8]), l.nightOff === undefined ? 6 : +l.nightOff, function (v) { LS_set('nightOff', v); });
    // سبات الشاشة
    var md = s.slpMode || (+s.slp ? 'idle' : 'off');
    var showSlp = function (m) { $('slpMore').style.display = m === 'off' ? 'none' : ''; $('slpWhen').style.display = m === 'idle' || m === 'stop' ? '' : 'none'; };
    rowOpts('slpModeRow', [['off', 'مطفي'], ['idle', 'إذا ما لمست الشاشة'], ['stop', 'بس إذا السيارة واقفة'], ['manual', 'يدوي']], md, function (v) {
      setL('slpMode', v); if ((v === 'idle' || v === 'stop') && !+S2().slp) setL('slp', 60); if (v === 'off') setL('slp', 0);
      showSlp(v); drawScreen();
      if (v === 'idle') toast('تمام، إذا ما لمست الشاشة تطلع الساعة 😴'); else if (v === 'stop') toast('تطلع الساعة بس إذا وقفت السيارة وما لمست الشاشة 😴'); else if (v === 'manual') toast('شغّلها من «السبات الحين» أو بضغطتين على مكان فاضي'); });
    rowOpts('slpRow', [[30, 'بعد 30 ثانية'], [60, 'بعد دقيقة'], [180, 'بعد 3 دقايق'], [300, 'بعد 5 دقايق']], +s.slp || 60, function (v) { setL('slp', v); });
    showSlp(md);
    rowOpts('slpFaceRow', [['digital', 'رقمية'], ['grad', 'رقمية متدرّجة'], ['wide', 'عريضة'], ['ring', 'دائرية'], ['analog', 'عقارب'], ['thin', 'عقارب بإطار رفيع']], s.slpFace || 'digital', function (v) { setL('slpFace', v); });
    rowOpts('slpSizeRow', [['s', 'صغيرة'], ['m', 'وسط'], ['l', 'كبيرة']], s.slpSize || 'm', function (v) { setL('slpSize', v); });
    rowOpts('slpPosRow', [['r', 'يمين'], ['c', 'بالنص'], ['l', 'يسار']], s.slpPos || 'c', function (v) { setL('slpPos', v); });
    rowOpts('slpClrRow', [['#ffffff', 'أبيض'], ['#f5c86a', 'ذهبي'], ['#cfd8e3', 'فضي'], ['#7ef0c8', 'نعناعي'], ['#6fb8ff', 'أزرق']], s.slpClr || '#ffffff', function (v) { setL('slpClr', v); });
    rowOpts('slpLogoRow', OO, !!s.slpLogo, function (v) { setL('slpLogo', v); if (v && !localStorage.getItem('L_mzCarLogo') && !localStorage.getItem('JB_logo')) toast('اختر شعار سيارتك من «السيارة والقيادة» ← سيارتي'); });
    rowOpts('slpDateRow', OO, s.slpDate !== false, function (v) { setL('slpDate', v); });
    rowOpts('slpBgRow', [['black', 'أسود'], ['theme', 'صورة الواجهة'], ['custom', '🖼️ صورتي']], s.slpBg || 'black', function (v) {
      if (v === 'custom' && !localStorage.getItem('LS_slpImg')) { $('slpFile').click(); return; } setL('slpBg', v); });
    rowOpts('slpImgDimRow', [[0.35, 'خفيف'], [0.58, 'وسط'], [0.78, 'قوي']], +s.slpImgDim || 0.58, function (v) { setL('slpImgDim', v); });
    rowOpts('slpDimRow', [[0.3, 'خافت'], [0.55, 'وسط'], [0.9, 'واضح']], +s.slpDim || 0.55, function (v) { setL('slpDim', v); });
    var sideW = function (v) { $('slpNoteW').style.display = v === 'note' ? '' : 'none'; $('slpRotW').style.display = v === 'none' || v === 'note' || v === 'pray' ? 'none' : ''; };
    rowOpts('slpSideRow', [['none', 'بدون'], ['pray', 'مواقيت الصلاة'], ['dua', 'أدعية'], ['hikma', 'حِكم'], ['mathal', 'أمثال'], ['tip', 'نصائح القيادة'], ['mix', 'منوّع'], ['note', 'ملاحظتي']], s.slpSide || 'none', function (v) { setL('slpSide', v); sideW(v); if (v !== 'none' && (S2().slpPos || 'c') === 'c') toast('يطلع تحت الساعة، وإذا حطيت الساعة يمين أو يسار يطلع جنبها'); });
    sideW(s.slpSide || 'none');
    var ni = $('slpNote'); ni.value = s.slpNote || ''; ni.oninput = function () { setL('slpNote', ni.value.slice(0, 120)); };
    rowOpts('slpRotRow', [[30, '30 ثانية'], [60, 'دقيقة'], [120, 'دقيقتين']], +s.slpRot || 60, function (v) { setL('slpRot', v); });
    rowOpts('slpTapInRow', OO, !!s.slpTapIn, function (v) { setL('slpTapIn', v); if (v) toast('اضغط ضغطتين سريعة على مكان فاضي في الواجهة 😴'); });
    rowOpts('slpTapOutRow', [['one', 'ضغطة وحدة'], ['two', 'ضغطتين']], s.slpTapOut || 'one', function (v) { setL('slpTapOut', v); });
    $('slpNow').onclick = function () { ov.classList.remove('show'); setTimeout(function () { window.LS_sleepNow && LS_sleepNow(); }, 200); };
    rowOpts('islRow', OO, s.isl === true, function (v) { setL('isl', v); });
    rowOpts('ccRow', OO, s.cc !== false, function (v) { setL('cc', v); if (v) toast('اسحب من فوق الشاشة لتحت 🎛️'); });
    rowOpts('swVolRow', OO, !!s.swVol, function (v) { setL('swVol', v); if (v) toast('اسحب فوق وتحت على طرف الشاشة اليمين 🔊'); });
    rowOpts('swBrRow', OO, !!s.swBr, function (v) { if (v && !hasRun('bright')) { toast('يشتغل في السيارة بعد التحديث'); return; } setL('swBr', v); if (v) toast('اسحب فوق وتحت على طرف الشاشة اليسار 🔆'); });
    $('edBtn2').onclick = function () { ov.classList.remove('show'); edStart(); };
  }
  /* صورة السبات: نصغّرها عشان ما تثقّل التطبيق */
  $('slpFile').onchange = function () {
    var f = this.files && this.files[0]; if (!f) return;
    var rd = new FileReader();
    rd.onload = function () {
      var im = new Image();
      im.onload = function () {
        var m = 1280, w = im.width, h = im.height, r = Math.min(1, m / Math.max(w, h));
        var c = document.createElement('canvas'); c.width = Math.round(w * r); c.height = Math.round(h * r);
        c.getContext('2d').drawImage(im, 0, 0, c.width, c.height);
        try { localStorage.setItem('LS_slpImg', c.toDataURL('image/jpeg', 0.82)); setL('slpBg', 'custom'); drawScreen(); toast('تم حفظ صورة السبات ✅'); }
        catch (e) { toast('الصورة كبيرة، جرّب صورة ثانية'); }
      };
      im.src = rd.result;
    };
    rd.readAsDataURL(f); this.value = '';
  };

  /* ===== نربطها بفتح الإعدادات القديم ===== */
  var _open = window.openSet;
  window.openSet = function (p) {
    /* لو صار خطأ في أي جزء من الإعدادات، تبقى الإعدادات تفتح (قبل كان يرجعك للواجهة على طول) */
    try { if (_open) _open(); } catch (e) { try { console.error('openSet', e); } catch (x) {} }
    try { drawScreen(); } catch (e) {}
    try { bgApply(); bgRow(); } catch (e) {}
    try { $('about').innerHTML = 'لانشراتي · برمجة أبو نواف · الإصدار ' + VER + '<br>جميع الحقوق محفوظة © المبرمج أبو نواف'; } catch (e) {}
    try { go(typeof p === 'string' && TITLES[p] ? p : 'home'); } catch (e) {}
    ov.classList.add('show');
    // زر المساعد اللي تحت صار له مربع، فنخفي الزر المكرر
    try { var a = $('about'), pr = a && a.previousElementSibling; if (pr && pr.id !== 'mzInvBtn' && /المساعد/.test(pr.textContent)) pr.style.display = 'none'; } catch (e) {}
  };
})();
