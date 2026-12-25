/* ===== تطبيقاتي: شرح التثبيت التفاعلي + وش الجديد + يشتغل على =====
   برمجة أبو نواف. يشتغل لحاله: يضيف زر «شرح التثبيت» تحت كل تطبيق،
   وقائمة «وش الجديد» من changelog.json، وسطر «يشتغل على». */
(function () {
  'use strict';
  var SITE = 'tatbeeqati-app.pages.dev';
  var DL = 'https://github.com/05055love2-hue/tatbeeqati/releases/latest/download/';
  var $ = function (s, r) { return (r || document).querySelector(s); };
  var $$ = function (s, r) { return Array.prototype.slice.call((r || document).querySelectorAll(s)); };
  var esc = function (x) { return String(x).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); };

  /* ---------- بيانات كل تطبيق ---------- */
  var A = {
    tv:        { dev: 'tv',    apk: 'tv-launcher.apk', short: '/tv',  works: ['📺 تلفزيونات أندرويد وأجهزة Android TV (البوكس)', 'أندرويد 5 وأعلى', 'التلفزيون اللي ما هو أندرويد ما يدعمه'] },
    lanshrati: { dev: 'car',   apk: 'lanshrati.apk',   short: '/car', works: ['🚗 شاشات السيارة الأندرويد المركّبة (اللي فيها متصفح وتثبيت تطبيقات)', 'أندرويد 5 وأعلى، والواجهة تملأ أي مقاس شاشة', 'مجرّب على شاشة أندرويد 9 مقاس 1024×600', 'شاشة الوكالة اللي ما هي أندرويد ما تدعمه'] },
    glass:     { dev: 'phone', apk: 'glass-launcher.apk', extra: 'glass', works: ['📱 جوالات أندرويد 9 وأعلى', 'ما يشتغل على الآيفون'] },
    samaati:   { dev: 'phone', apk: 'samaati.apk',   extra: 'buds',   works: ['📱 جوالات أندرويد 8 وأعلى', '🎧 أفضل شي مع سماعات آبل', 'ما يشتغل على الآيفون'] },
    taqweemi:  { dev: 'phone', apk: 'taqweemi.apk',  extra: 'notif',  works: ['📱 جوالات أندرويد 5 وأعلى', 'ما يشتغل على الآيفون'] },
    mawaqe:    { dev: 'phone', apk: 'barri.apk',     extra: 'loc',    works: ['📱 جوالات أندرويد 5 وأعلى', 'ما يشتغل على الآيفون'] },
    salati:    { dev: 'phone', apk: 'salati.apk',                     works: ['📱 جوالات أندرويد', 'ما يشتغل على الآيفون'] },
    widgety:   { dev: 'phone', apk: 'widgety.apk',                    works: ['📱 جوالات أندرويد 5 وأعلى', 'ما يشتغل على الآيفون'] },
    sawti:     { dev: 'phone', apk: 'sawti.apk',     extra: 'sawti',  works: ['📱 جوالات أندرويد 5 وأعلى', 'ما يشتغل على الآيفون'] },
    fahs:      { dev: 'phone', apk: 'fahs.apk',      extra: 'obd',    works: ['📱 جوالات أندرويد 5 وأعلى', '🔌 مع قطعة فحص OBD2 تتصل بالبلوتوث', 'ما يشتغل على الآيفون'] },
    hammil:    { dev: 'phone', apk: 'hammil.apk',    extra: 'share',  works: ['📱 جوالات أندرويد 5 وأعلى', 'ما يشتغل على الآيفون'] },
    store:     { dev: 'phone', apk: 'tatbeeqati.apk', extra: 'store', works: ['📱 جوالات أندرويد 5 وأعلى', 'ما يشتغل على الآيفون'] },
    cleaner:   { dev: 'phone', apk: 'monadhif.apk',  extra: 'files',  works: ['📱 جوالات أندرويد', 'ما يشتغل على الآيفون'] }
  };

  /* ---------- الستايل ---------- */
  var css = [
    '.gbtn{display:flex;align-items:center;justify-content:center;gap:10px;width:100%;min-height:54px;margin-top:12px;border:0;border-radius:var(--r-md,20px);cursor:pointer;font-weight:800;font-size:16.5px;color:#fff;background:linear-gradient(135deg,#1C2541,#3A506B 60%,#2a8583);box-shadow:0 10px 24px rgba(28,37,65,.22);padding:12px 18px}',
    '.gbtn .pl{width:34px;height:34px;border-radius:50%;background:rgba(255,255,255,.18);display:grid;place-items:center;font-size:14px;flex:none}',
    '.gbtn small{display:block;font-weight:600;font-size:12.5px;opacity:.85}',
    '.gbtn:active{transform:scale(.98)}',
    '.works{display:flex;flex-wrap:wrap;align-items:center;gap:6px 8px;margin:-6px 0 14px;background:var(--surface,#fff);border:1px solid var(--line);border-radius:var(--r-md,20px);padding:10px 14px;font-size:13.5px}',
    '.works b{font-size:13.5px;color:var(--acc)}',
    '.works span{background:var(--card);border-radius:999px;padding:3px 10px;font-weight:700;color:#334155}',
    '.works span.no{background:#fff1f0;color:#b42318}',
    '.news{margin-top:12px;border:1px solid var(--line);border-radius:var(--r-md,20px);padding:14px 18px;background:var(--surface,#fff)}',
    '.news h3{margin:0 0 4px;font-size:17px;display:flex;align-items:center;gap:8px;flex-wrap:wrap}',
    '.news h3 small{margin-inline-start:auto;color:var(--soft);font-size:12.5px;font-weight:600;font-family:var(--body)}',
    '.news .g{border-top:1px solid var(--line);padding-top:10px;margin-top:10px}',
    '.news .g:first-of-type{border-top:0;margin-top:4px;padding-top:0}',
    '.news .d{display:inline-block;font-size:12.5px;font-weight:800;color:var(--acc);background:var(--acc-bg);border-radius:999px;padding:2px 10px}',
    '.news .d em{font-style:normal;color:#b45309}',
    '.news ul{margin:6px 0 0;padding-inline-start:20px}',
    '.news li{margin:4px 0;font-size:14.5px;line-height:1.7}',
    '.news .more{display:block;margin:10px auto 0;background:none;border:1px solid var(--line2);color:var(--soft);border-radius:999px;font-size:13.5px;padding:8px 16px;cursor:pointer}',
    /* نافذة الشرح */
    '#gd{position:fixed;top:0;right:0;bottom:0;left:0;z-index:10000;display:none;flex-direction:column;background:#0b1020;color:#fff;font-family:var(--body)}',
    '#gd.show{display:flex}',
    '#gd .top{display:flex;align-items:center;gap:10px;padding:8px 12px;min-height:54px;border-bottom:1px solid rgba(255,255,255,.08)}',
    '#gd .top b{font-family:var(--head);font-size:16px;flex:1;min-width:0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}',
    '#gd .top button{background:rgba(255,255,255,.1);color:#fff;border:0;border-radius:12px;font-weight:800;font-size:15px;min-height:42px;padding:8px 14px;cursor:pointer}',
    '#gd .tabs{display:flex;gap:8px;padding:10px 12px 0;overflow-x:auto;scrollbar-width:none}',
    '#gd .tabs button{flex:none;min-height:40px;border-radius:999px;border:1px solid rgba(255,255,255,.18);background:none;color:#cbd5e1;font-weight:800;font-size:14px;padding:6px 14px;cursor:pointer}',
    '#gd .tabs button.on{background:#5BC0BE;border-color:#5BC0BE;color:#0b1020}',
    '#gd .body{flex:1;min-height:0;display:flex;flex-direction:column;gap:12px;padding:12px;overflow-y:auto}',
    '#gd .stage{flex:none;display:flex;justify-content:center;align-items:center;position:relative}',
    '#gd .cap{background:rgba(255,255,255,.06);border:1px solid rgba(255,255,255,.08);border-radius:20px;padding:14px 16px}',
    '#gd .cap .n{font-size:12.5px;font-weight:800;color:#5BC0BE}',
    '#gd .cap h4{margin:4px 0 4px;font-family:var(--head);font-size:20px;font-size:clamp(18px,4.4vw,22px);line-height:1.4}',
    '#gd .cap p{margin:0;color:#cbd5e1;font-size:15px;line-height:1.75}',
    '#gd .cap .tip{margin-top:8px;font-size:13.5px;color:#fde68a;background:rgba(253,230,138,.08);border-radius:12px;padding:7px 10px}',
    '#gd .cap .lnk2{direction:ltr;display:inline-block;font-weight:800;color:#fff;background:rgba(91,192,190,.18);border-radius:8px;padding:1px 8px}',
    '#gd .bar{display:flex;gap:4px;margin:10px 0 0}',
    '#gd .bar i{flex:1;height:5px;border-radius:3px;background:rgba(255,255,255,.14);cursor:pointer}',
    '#gd .bar i.on{background:#5BC0BE}',
    '#gd .ctl{display:flex;gap:8px;margin-top:12px}',
    '#gd .ctl button{flex:1;min-height:48px;border-radius:14px;border:0;font-weight:800;font-size:15px;cursor:pointer;background:rgba(255,255,255,.1);color:#fff}',
    '#gd .ctl button.p{background:#5BC0BE;color:#0b1020}',
    '#gd .ctl button:disabled{opacity:.35}',
    '#gd .hint{font-size:12.5px;color:#94a3b8;text-align:center;margin-top:8px}',
    '@media(min-width:760px){#gd .body{flex-direction:row;align-items:center;padding:16px 20px}#gd .stage{flex:1.35}#gd .side{flex:1;max-width:420px}}',
    /* الأجهزة */
    '.gdev{position:relative;margin:0 auto}',
    '.gdev.car{width:100%;max-width:620px;background:linear-gradient(#262b36,#14171e);border-radius:22px;padding:14px 14px 14px 46px;box-shadow:0 20px 40px rgba(0,0,0,.5),inset 0 1px 0 rgba(255,255,255,.08)}',
    '.gdev.car .keys{position:absolute;left:10px;top:50%;transform:translateY(-50%);display:flex;flex-direction:column;gap:10px}',
    '.gdev.car .keys i{width:24px;height:24px;border-radius:50%;background:#0e1015;border:1px solid #3b4150;display:grid;place-items:center;font-style:normal;font-size:11px;color:#8a93a3}',
    '.gdev.car .scr{aspect-ratio:1024/600}',
    '.gdev.tv{width:calc(100% - 40px);max-width:600px;margin-left:40px;padding:10px;background:#111;border-radius:12px;box-shadow:0 20px 40px rgba(0,0,0,.5)}',
    '.gdev.tv .scr{aspect-ratio:16/9;border-radius:4px}',
    '.gdev.tv::after{content:"";display:block;width:30%;height:10px;margin:8px auto -16px;border-radius:0 0 10px 10px;background:linear-gradient(#2a2a2a,#111)}',
    '.gdev .remote{position:absolute;bottom:-10px;left:-44px;width:46px;height:110px;border-radius:24px;background:linear-gradient(#2d3240,#191c24);border:1px solid #444b5c;box-shadow:0 8px 18px rgba(0,0,0,.5);display:flex;flex-direction:column;align-items:center;padding-top:12px;gap:8px}',
    '.gdev .remote .ok{width:30px;height:30px;border-radius:50%;border:3px solid #5b6476;background:#0f1117;font-size:9px;font-weight:800;display:grid;place-items:center;color:#cbd5e1}',
    '.gdev .remote .ok.press{animation:okp .5s}',
    '@keyframes okp{50%{background:#5BC0BE;color:#0b1020;transform:scale(.88)}}',
    '.gdev .remote i{width:18px;height:6px;border-radius:3px;background:#3b4150}',
    '.gdev.phone{width:220px;width:min(64vw,260px,26vh);background:#111;border-radius:34px;padding:10px;box-shadow:0 20px 40px rgba(0,0,0,.5),inset 0 0 0 2px #2a2f3a}',
    '.gdev.phone .scr{aspect-ratio:9/18.5;border-radius:26px}',
    '@media(min-width:760px) and (max-height:700px){.gdev.phone{width:200px;width:min(30vh,230px)}.gdev.car{max-width:560px}}',
    '.scr{position:relative;overflow:hidden;background:#f2f4f7;color:#111;font-size:14px;direction:rtl;text-align:right;line-height:1.45}',
    /* الإصبع */
    '.gfin{position:absolute;width:2.6em;height:2.6em;margin:-1.3em 0 0 -1.3em;border-radius:50%;background:rgba(255,255,255,.18);border:.18em solid #fff;box-shadow:0 0 0 .25em rgba(91,192,190,.55),0 .3em .8em rgba(0,0,0,.35);opacity:0;transition:left .7s ease,top .7s ease,opacity .3s;pointer-events:none;z-index:5;top:80%;left:50%}',
    '.gfin.on{opacity:1}',
    '.gfin.tap{animation:tap .55s}',
    '@keyframes tap{40%{transform:scale(.7)}100%{transform:scale(1)}}',
    '.gfin.tv{border-radius:.6em;background:none;border-color:#5BC0BE;box-shadow:0 0 1em #5BC0BE}',
    '.tgt{cursor:pointer;position:relative}',
    '.scr.focus .tgt{outline:.22em solid #5BC0BE;outline-offset:.1em;border-radius:.4em}',
    /* عناصر الشاشات */
    '.g-sb{height:1.6em;display:flex;align-items:center;justify-content:space-between;padding:0 .8em;font-size:.72em;font-weight:700;color:#333;background:rgba(0,0,0,.04)}',
    '.g-url{display:flex;align-items:center;gap:.4em;margin:.5em;padding:.35em .6em;background:#fff;border-radius:2em;box-shadow:0 .1em .3em rgba(0,0,0,.12)}',
    '.g-url .t{flex:1;min-width:0;direction:ltr;text-align:left;font-size:.9em;white-space:nowrap;overflow:hidden}',
    '.g-url .t::after{content:"|";animation:blink 1s infinite;color:#2a8583}',
    '@keyframes blink{50%{opacity:0}}',
    '.g-go{background:#1a73e8;color:#fff;border-radius:1em;padding:.15em .8em;font-size:.85em;font-weight:700}',
    '.g-page{padding:.8em;color:#64748b;font-size:.85em}',
    '.g-ph{height:.6em;border-radius:.3em;background:#e2e8f0;margin:.5em 0}',
    '.g-dl{position:absolute;left:.6em;right:.6em;bottom:.6em;background:#202124;color:#fff;border-radius:.7em;padding:.6em .8em;display:flex;align-items:center;gap:.6em;transform:translateY(160%);transition:transform .45s ease}',
    '.scr.in .g-dl{transform:none}',
    '.g-dl .f{flex:1;min-width:0}.g-dl .f b{display:block;font-size:.9em;direction:ltr;text-align:right}.g-dl .f small{opacity:.7;font-size:.75em}',
    '.g-dl .o{color:#8ab4f8;font-weight:800;padding:.2em .5em}',
    '.g-dim{position:absolute;top:0;right:0;bottom:0;left:0;background:rgba(0,0,0,.42);display:flex;align-items:center;justify-content:center;padding:1em}',
    '.g-dia{color:#111;background:#fff;border-radius:1em;padding:1em 1.1em .7em;width:100%;max-width:22em;box-shadow:0 .5em 1.5em rgba(0,0,0,.3)}',
    '.g-dia b{display:block;font-size:1em;margin-bottom:.3em}',
    '.g-dia p{margin:0;font-size:.82em;color:#475569}',
    '.g-dia .btns{display:flex;justify-content:flex-start;flex-direction:row-reverse;gap:.4em;margin-top:.7em;flex-wrap:wrap}',
    '.g-dia .btns span{color:#1a73e8;font-weight:800;font-size:.85em;padding:.35em .6em;border-radius:.5em}',
    '.g-dia .ic{display:flex;align-items:center;gap:.6em;margin-bottom:.5em}',
    '.g-dia .ic img{width:2.6em;height:2.6em;border-radius:.6em}',
    '.g-prog{height:.35em;border-radius:.2em;background:#e2e8f0;overflow:hidden;margin-top:.6em;opacity:0}',
    '.g-prog i{display:block;height:100%;width:0;background:#1a73e8;transition:width 1.2s ease}',
    '.scr.go .g-prog{opacity:1}.scr.go .g-prog i{width:100%}',
    '.g-set{padding:.3em .9em}',
    '.g-set h5{margin:.5em 0 .6em;font-size:1.05em}',
    '.g-row{display:flex;align-items:center;gap:.7em;background:#fff;border-radius:.8em;padding:.7em .8em;margin-bottom:.5em;font-size:.9em}',
    '.g-row img{width:2em;height:2em;border-radius:.5em}',
    '.g-row .x{flex:1;min-width:0}.g-row .x small{display:block;color:#64748b;font-size:.8em}',
    '.g-tg{width:2.6em;height:1.5em;border-radius:1em;background:#cbd5e1;position:relative;flex:none;transition:background .3s}',
    '.g-tg::after{content:"";position:absolute;top:.15em;right:.15em;width:1.2em;height:1.2em;border-radius:50%;background:#fff;box-shadow:0 .1em .2em rgba(0,0,0,.3);transition:right .3s}',
    '.scr.go .g-tg{background:#1a73e8}.scr.go .g-tg::after{right:1.25em}',
    '.g-rad{width:1.2em;height:1.2em;border-radius:50%;border:.15em solid #94a3b8;flex:none;position:relative}',
    '.g-rad.on,.scr.go .tgt .g-rad{border-color:#1a73e8}',
    '.g-rad.on::after,.scr.go .tgt .g-rad::after{content:"";position:absolute;top:.18em;right:.18em;bottom:.18em;left:.18em;border-radius:50%;background:#1a73e8}',
    '.scr.go .g-rad.on{border-color:#94a3b8}.scr.go .g-rad.on::after{display:none}',
    '.g-ok{position:absolute;top:0;right:0;bottom:0;left:0;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:.4em;text-align:center;background:linear-gradient(160deg,#e3f5f4,#fff);padding:1em}',
    '.g-ok .c{width:3.4em;height:3.4em;border-radius:50%;background:#16a34a;color:#fff;display:grid;place-items:center;font-size:1.6em;animation:pop .5s}',
    '@keyframes pop{0%{transform:scale(.3)}70%{transform:scale(1.15)}}',
    '.g-ok b{font-size:1.15em}.g-ok small{color:#475569;font-size:.85em}',
    /* شاشة السيارة: لانشراتي */
    '.g-dark{background:#0d1422;color:#fff}',
    '.g-th{display:grid;grid-template-columns:repeat(3,1fr);gap:.6em;padding:.8em}',
    '.g-th div{aspect-ratio:16/10;border-radius:.7em;display:flex;align-items:flex-end;padding:.4em .5em;font-weight:800;font-size:.85em;color:#fff;text-shadow:0 .1em .3em rgba(0,0,0,.6)}',
    '.scr.go .g-th .tgt{outline:.22em solid #fff;outline-offset:.1em}',
    '.g-tht{padding:.7em .9em 0;font-weight:800;font-size:.95em}',
    '.g-th small{font-size:.7em;background:#16a34a;border-radius:1em;padding:0 .4em;margin-inline-start:.3em}',
    '.g-side{position:absolute;top:0;bottom:0;left:0;width:34%;background:#fff;color:#111;padding:.8em;box-shadow:.3em 0 1em rgba(0,0,0,.3)}',
    '.g-side .big{display:block;margin-top:.6em;text-align:center;background:#1C2541;color:#fff;border-radius:.8em;padding:.6em .4em;font-weight:800;font-size:.85em}',
    '.g-side .r{font-size:.8em;padding:.45em 0;border-bottom:1px solid #eef1f5}',
    /* التلفزيون */
    '.g-tvbg{position:absolute;top:0;right:0;bottom:0;left:0;background:linear-gradient(180deg,#1e3a5f 0%,#3b5b7a 45%,#c47f4a 75%,#5a3826 100%)}',
    '.g-tvbg::after{content:"";position:absolute;left:0;right:0;bottom:0;height:38%;background:linear-gradient(170deg,transparent 30%,#2b1d18 31%)}',
    '.g-tvt{position:absolute;top:.8em;right:1em;color:#fff;font-weight:800;font-size:1.6em;text-shadow:0 .1em .3em rgba(0,0,0,.4)}',
    '.g-tvt small{display:block;font-size:.45em;opacity:.85}',
    '.g-tiles{position:absolute;left:1em;right:1em;bottom:1em;display:flex;gap:.6em;z-index:2}',
    '.g-tiles div{flex:1;height:3.4em;border-radius:.6em;background:rgba(255,255,255,.16);backdrop-filter:blur(4px);color:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;font-size:.8em;font-weight:700}',
    '.g-tiles div i{font-style:normal;font-size:1.3em}',
    '.g-kb{display:grid;grid-template-columns:repeat(10,1fr);gap:.25em;padding:0 1em;opacity:.55}',
    '.g-kb i{height:1.4em;border-radius:.25em;background:#2a2f3a}',
    '.g-store{display:flex;align-items:center;gap:.8em;margin:.6em 1em;background:#1f2633;border-radius:.8em;padding:.8em}',
    '.g-store .di{width:3em;height:3em;border-radius:.7em;background:#f58025;display:grid;place-items:center;font-size:1.3em;color:#fff;font-weight:900}',
    '.g-btn{display:inline-block;background:#1a73e8;color:#fff;border-radius:.5em;padding:.3em 1em;font-weight:800;font-size:.85em}',
    /* الجوال */
    '.g-site{padding:.8em;text-align:center}',
    '.g-site img{width:4em;height:4em;margin-top:.6em}',
    '.g-site b{display:block;font-size:1.2em;margin:.3em 0}',
    '.g-site .dl{display:block;margin:.6em auto;background:#1C2541;color:#fff;border-radius:2em;padding:.6em;font-weight:800;font-size:.9em}',
    '.g-share{position:absolute;left:0;right:0;bottom:0;background:#fff;border-radius:1.2em 1.2em 0 0;padding:.9em;box-shadow:0 -.3em 1em rgba(0,0,0,.2)}',
    '.g-share .apps{display:grid;grid-template-columns:repeat(4,1fr);gap:.6em;margin-top:.6em;text-align:center;font-size:.72em}',
    '.g-share .apps div i{display:block;width:3em;height:3em;margin:0 auto .2em;border-radius:.8em;background:#e2e8f0;font-style:normal;display:grid;place-items:center;font-size:1.4em}',
    '.g-share .apps div img{display:block;width:3em;height:3em;margin:0 auto .2em;border-radius:.8em}'
  ].join('\n');
  var st = document.createElement('style'); st.textContent = css; document.head.appendChild(st);

  /* ---------- قطع الشاشات ---------- */
  function sb() { return '<div class="g-sb"><span>9:41</span><span>📶 🔋</span></div>'; }
  function browser(url, page) {
    return sb() + '<div class="g-url"><span>🔒</span><span class="t" data-type="' + esc(url) + '"></span><span class="g-go tgt">انتقال</span></div>' +
      '<div class="g-page">' + (page || '<div class="g-ph" style="width:60%"></div><div class="g-ph"></div><div class="g-ph" style="width:80%"></div>') + '</div>';
  }
  function dlbar(file, under) {
    return (under || browser2()) + '<div class="g-dl"><span>📦</span><div class="f"><b>' + esc(file) + '</b><small>اكتمل التنزيل</small></div><span class="o tgt">فتح</span></div>';
  }
  function browser2() {
    return sb() + '<div class="g-url"><span>🔒</span><span style="flex:1;direction:ltr;text-align:left;font-size:.9em">' + SITE + '</span></div><div class="g-page"><div class="g-ph" style="width:50%"></div><div class="g-ph"></div><div class="g-ph" style="width:70%"></div><div class="g-ph" style="width:40%"></div></div>';
  }
  function dialog(title, text, btns, under, icon, prog) {
    return (under || '') + '<div class="g-dim"><div class="g-dia">' + (icon ? '<div class="ic">' + icon + '</div>' : '') + '<b>' + title + '</b><p>' + text + '</p>' + (prog ? '<div class="g-prog"><i></i></div>' : '') + '<div class="btns">' +
      btns.map(function (b, i) { return '<span' + (b.t ? ' class="tgt"' : '') + '>' + b.x + '</span>'; }).join('') + '</div></div></div>';
  }
  function perm(under) {
    return dialog('ما يقدر يثبّت', 'لأمان جهازك، المتصفح ما يقدر يثبّت تطبيقات غير معروفة. تقدر تغيّرها من الإعدادات.', [{ x: 'الإعدادات', t: 1 }, { x: 'إلغاء' }], under || browser2());
  }
  function toggle(name, icon, label, title) {
    return sb() + '<div class="g-set"><h5>→ ' + (title || 'تثبيت التطبيقات غير المعروفة') + '</h5><div class="g-row">' + icon + '<div class="x">' + esc(name) + '</div></div>' +
      '<div class="g-row"><div class="x">' + (label || 'السماح من هذا المصدر') + '</div><span class="g-tg tgt"></span></div><p style="font-size:.72em;color:#64748b;margin:.2em .3em">بعدها اضغط رجوع ←</p></div>';
  }
  function installer(c, done) {
    var ic = '<img src="' + c.ic + '" alt=""><b style="margin:0">' + esc(c.n) + '</b>';
    if (done) return dialog('تم تثبيت التطبيق ✅', '', [{ x: 'فتح', t: 1 }, { x: 'تم' }], browser2(), ic);
    return dialog('تبي تثبّت هذا التطبيق؟', '', [{ x: 'تثبيت', t: 1 }, { x: 'إلغاء' }], browser2(), ic, 1);
  }
  function homePick(c, dark) {
    return sb() + '<div class="g-set"><h5>→ التطبيق الرئيسي</h5>' +
      '<div class="g-row"><span class="g-rad on"></span><div class="x">المشغّل الأصلي<small>الشاشة الرئيسية الحالية</small></div></div>' +
      '<div class="g-row tgt"><span class="g-rad"></span><img src="' + c.ic + '" alt=""><div class="x">' + esc(c.n) + '</div></div></div>';
  }
  function okScr(title, sub) { return '<div class="g-ok"><div class="c">✓</div><b>' + title + '</b><small>' + sub + '</small></div>'; }
  function appIcon(c) { return '<img src="' + c.ic + '" alt="">'; }

  /* ---------- الخطوات ---------- */
  var TIP_PP = 'لو طلع تحذير Play Protect: اضغط «مزيد من التفاصيل» ثم «التثبيت على أي حال». التطبيق آمن 👍';
  function carSteps(c) {
    var link = SITE + c.short;
    return [
      { t: 'افتح متصفح شاشة السيارة', p: 'اكتب في خانة الرابط: <span class="lnk2">' + link + '</span> واضغط انتقال.', tip: 'الرابط القصير هذا ينزّل ' + esc(c.n) + ' على طول، ما تحتاج تدوّر.', s: browser(link) },
      { t: 'افتح الملف اللي نزل', p: 'بينزل الملف <b>' + esc(c.apk) + '</b>. اضغط <b>فتح</b>.', s: dlbar(c.apk) },
      { t: 'لو طلب إذن، اضغط «الإعدادات»', p: 'هذا طبيعي لأن التطبيق من الموقع مو من المتجر.', s: perm() },
      { t: 'فعّل «السماح من هذا المصدر»', p: 'شغّل الزر، وبعدها اضغط زر الرجوع في الشاشة.', s: toggle('المتصفح', '<span style="font-size:1.6em">🌐</span>') },
      { t: 'اضغط «تثبيت»', p: 'انتظر ثواني لين يخلص التثبيت.', tip: TIP_PP, s: installer(c) },
      { t: 'اضغط «فتح»', p: 'خلاص انثبّت ' + esc(c.n) + ' في شاشتك.', s: installer(c, 1) },
      { t: 'اختر الواجهة اللي تعجبك', p: 'دربي ولانشري مجانية دايمًا، وكل الواجهات تقدر تجربها 3 أيام ببلاش.', dark: 1, s: '<div class="g-tht">اختر شكل شاشة سيارتك</div><div class="g-th">' +
        [['دربي', '#0f766e,#14b8a6', 1], ['لانشري', '#1e3a8a,#3b82f6', 1], ['فخامة', '#3b0764,#a855f7'], ['مرسيدس', '#111827,#6b7280'], ['لانشر BYD', '#0c4a6e,#38bdf8'], ['الجو', '#7c2d12,#fb923c']].map(function (x, i) {
          return '<div' + (i === 0 ? ' class="tgt"' : '') + ' style="background:linear-gradient(135deg,' + x[1] + ')">' + x[0] + (x[2] ? '<small>مجانية</small>' : '') + '</div>';
        }).join('') + '</div>' },
      { t: 'من ⚙️ الإعدادات خلّه الشاشة الرئيسية', p: 'اضغط <b>🏠 خلّه الشاشة الرئيسية للسيارة</b> عشان يطلع أول ما تشتغل السيارة.', dark: 1, s: '<div class="g-th" style="opacity:.35">' + '<div style="background:#14b8a6"></div><div style="background:#3b82f6"></div><div style="background:#a855f7"></div>' + '</div>' +
        '<div class="g-side"><b>⚙️ الإعدادات</b><div class="r">🌙 الوضع الليلي</div><div class="r">🔤 حجم الخط والأيقونات</div><div class="r">🔄 تحقق من التحديث</div><span class="big tgt">🏠 خلّه الشاشة الرئيسية للسيارة</span></div>' },
      { t: 'اختر ' + esc(c.n), p: 'من قائمة «التطبيق الرئيسي» اختر <b>' + esc(c.n) + '</b>.', s: homePick(c) },
      { t: 'جاهز! 🎉', p: 'من الحين كل ما تشغّل السيارة أو تضغط زر البيت يطلع لك ' + esc(c.n) + '.', s: okScr('انثبّت ' + esc(c.n), 'وصار الشاشة الرئيسية للسيارة'), end: 1 }
    ];
  }
  function tvSteps(c) {
    var link = SITE + c.short;
    return [
      { t: 'نزّل تطبيق Downloader', p: 'افتح متجر Google Play في التلفزيون، دوّر على <b>Downloader</b> واضغط تثبيت.', tip: 'في التلفزيون تتحرك بأسهم الريموت وتضغط OK.', dark: 1,
        s: '<div style="padding:.8em 1em;color:#94a3b8;font-size:.85em">🔍 Downloader</div><div class="g-store"><span class="di">⬇</span><div style="flex:1"><b>Downloader</b><div style="font-size:.75em;color:#94a3b8">تطبيق تنزيل ملفات</div><div class="g-prog"><i></i></div></div><span class="g-btn tgt">تثبيت</span></div>' },
      { t: 'اكتب الرابط واضغط Go', p: 'افتح Downloader واكتب بالريموت: <span class="lnk2">' + link + '</span> واضغط <b>Go</b>.', tip: 'الرابط القصير يوفّر عليك الكتابة بالريموت.', dark: 1,
        s: '<div style="display:flex;align-items:center;gap:.6em;margin:1em;background:#1f2633;border-radius:.6em;padding:.6em .8em"><span class="t" data-type="' + link + '" style="flex:1;direction:ltr;text-align:left;font-size:.9em;color:#fff"></span><span class="g-btn tgt" style="background:#f58025">Go</span></div><div class="g-kb">' + new Array(31).join('<i></i>') + '</div>' },
      { t: 'لو طلب إذن، اضغط «الإعدادات»', p: 'هذا طبيعي لأن التطبيق من الموقع مو من المتجر.', dark: 1, s: perm('<div class="g-tvbg"></div>') },
      { t: 'فعّل Downloader', p: 'شغّل <b>السماح من هذا المصدر</b> لتطبيق Downloader، واضغط رجوع في الريموت.', s: toggle('Downloader', '<span class="g-store" style="margin:0;padding:0;background:none"><span class="di" style="width:2em;height:2em;font-size:1em">⬇</span></span>') },
      { t: 'اضغط «تثبيت»', p: 'انتظر ثواني لين يخلص.', tip: TIP_PP, s: installer(c) },
      { t: 'اضغط «فتح»', p: 'انثبّت ' + esc(c.n) + ' في تلفزيونك.', s: installer(c, 1) },
      { t: 'افتح ⚙️ الإعدادات', p: 'داخل ' + esc(c.n) + ' روح لبلاطة <b>⚙️ الإعدادات</b> واضغط OK.',
        s: '<div class="g-tvbg"></div><div class="g-tvt">9:41<small>الخميس</small></div><div class="g-tiles"><div><i>▶️</i>تطبيقاتك</div><div><i>📖</i>القرآن</div><div><i>🌤️</i>فصول السنة</div><div class="tgt"><i>⚙️</i>الإعدادات</div></div>' },
      { t: 'اضغط «🏠 خلّه الشاشة الرئيسية»', p: 'عشان يطلع ' + esc(c.n) + ' أول ما تشغّل التلفزيون.',
        s: '<div class="g-tvbg"></div><div class="g-dim"><div class="g-dia"><b>الإعدادات</b><p>الشاشة الرئيسية</p><div class="btns" style="flex-direction:row;justify-content:flex-start"><span class="tgt">🏠 خلّه الشاشة الرئيسية</span><span>📷 صورتي خلفية</span></div></div></div>' },
      { t: 'اختر ' + esc(c.n), p: 'من قائمة «التطبيق الرئيسي» اختر <b>' + esc(c.n) + '</b>.', s: homePick(c) },
      { t: 'جاهز! 🎉', p: 'كل ما تشغّل التلفزيون أو تضغط زر البيت يطلع لك ' + esc(c.n) + '.', s: okScr('انثبّت ' + esc(c.n), 'وصار الشاشة الرئيسية للتلفزيون'), end: 1 }
    ];
  }
  function phoneSteps(c) {
    var s = [
      { t: 'اضغط «حمّل للجوال»', p: 'افتح صفحة ' + esc(c.n) + ' في الموقع من جوالك الأندرويد، واضغط زر التحميل.', tip: 'لو فاتح الموقع من الكمبيوتر، صوّر الرمز اللي تحت التطبيق بجوالك.',
        s: sb() + '<div class="g-site"><img src="' + c.ic + '" alt=""><b>' + esc(c.n) + '</b><span class="dl tgt">⬇ حمّل للجوال</span><div class="g-ph"></div><div class="g-ph" style="width:70%;margin:0 auto"></div></div>' },
      { t: 'افتح الملف اللي نزل', p: 'بينزل الملف <b>' + esc(c.apk) + '</b>. اضغط <b>فتح</b>.', s: dlbar(c.apk) },
      { t: 'لو طلب إذن، اضغط «الإعدادات»', p: 'هذا طبيعي لأن التطبيق من الموقع مو من المتجر.', s: perm() },
      { t: 'فعّل «السماح من هذا المصدر»', p: 'شغّل الزر، وارجع بزر الرجوع.', s: toggle('المتصفح', '<span style="font-size:1.6em">🌐</span>') },
      { t: 'اضغط «تثبيت»', p: 'انتظر ثواني لين يخلص.', tip: TIP_PP, s: installer(c) },
      { t: 'اضغط «فتح»', p: 'انثبّت ' + esc(c.n) + ' في جوالك.', s: installer(c, 1) }
    ];
    var x = c.extra, ap = '<div class="g-site" style="opacity:.4"><img src="' + c.ic + '" alt=""><b>' + esc(c.n) + '</b></div>';
    if (x === 'notif') s.push({ t: 'اسمح له بالإشعارات', p: 'عشان ينبهك بالمواعيد.', s: dialog('تسمح لـ«' + esc(c.n) + '» يرسل إشعارات؟', '', [{ x: 'السماح', t: 1 }, { x: 'عدم السماح' }], sb() + ap) });
    if (x === 'loc') s.push({ t: 'وافق على الموقع', p: 'عشان يعرف المطر والربيع عندك. اختر <b>أثناء استخدام التطبيق</b>.', s: dialog('تسمح لـ«' + esc(c.n) + '» يوصل لموقع جهازك؟', '', [{ x: 'أثناء استخدام التطبيق', t: 1 }, { x: 'هذه المرة فقط' }, { x: 'عدم السماح' }], sb() + ap) });
    if (x === 'glass') s.push({ t: 'خلّه الشاشة الرئيسية', p: 'افتحه واضغط الزر الأبيض <b>خلّه الشاشة الرئيسية لجوالك</b>، واختر <b>' + esc(c.n) + '</b>. وترجع للقديم متى ما تبي من إعدادات الجوال.', s: homePick(c) });
    if (x === 'sawti') s.push({ t: 'اضغط «شغّل»', p: 'عند <b>لوحة الصوت</b> و<b>أشكال الإشعارات</b>، واسمح لصوتي.', s: sb() + '<div class="g-set"><h5>' + esc(c.n) + '</h5><div class="g-row"><div class="x">🎚️ لوحة الصوت</div><span class="g-btn tgt">شغّل</span></div><div class="g-row"><div class="x">🔔 أشكال الإشعارات</div><span class="g-btn">شغّل</span></div></div>' });
    if (x === 'obd') s.push({ t: 'وصّل قطعة الفحص', p: 'ركّب قطعة OBD2 تحت الطبلون، شغّل السيارة، واضغط <b>وصّل القطعة</b>.', s: sb() + '<div class="g-site"><div style="font-size:3em;margin-top:.4em">🚗</div><b>' + esc(c.n) + '</b><small style="color:#64748b;font-size:.8em">القطعة تحت الطبلون جهة السواق</small><span class="dl tgt">🔌 وصّل القطعة</span></div>' });
    if (x === 'share') s.push({ t: 'شارك المقطع لـ«حمّل»', p: 'في أي تطبيق اضغط <b>مشاركة</b> على المقطع ← <b>المزيد</b> ← اختر <b>حمّل</b>.', s: sb() + '<div style="margin:.8em;height:45%;border-radius:.8em;background:linear-gradient(135deg,#334155,#0f172a);display:grid;place-items:center;color:#fff;font-size:2em">▶</div><div class="g-share"><b style="font-size:.9em">مشاركة</b><div class="apps"><div><i>🔗</i>نسخ الرابط</div><div><i>💬</i>رسائل</div><div class="tgt"><img src="' + c.ic + '" alt="">حمّل</div><div><i>⋯</i>المزيد</div></div></div>' });
    if (x === 'store') s.push({ t: 'أول مرة تثبّت من داخله', p: 'فعّل <b>السماح من هذا المصدر</b> لتطبيقاتي، وبعدها كل التطبيقات تنزل بضغطة.', s: toggle(c.n, appIcon(c)) });
    if (x === 'files') s.push({ t: 'اسمح له يفحص الملفات', p: 'أول مرة بيطلب <b>السماح بإدارة كل الملفات</b>. فعّلها وارجع، واضغط فحص ذكي.', s: toggle(c.n, appIcon(c), 'السماح بإدارة كل الملفات', 'الوصول لكل الملفات') });
    if (x === 'buds') s.push({ t: 'فعّل الخطوات', p: 'افتحه واضغط <b>فعّل</b> قدام كل خطوة. وعند <b>الظهور فوق التطبيقات</b> شغّل الزر وارجع.', s: toggle(c.n, appIcon(c), 'السماح بالظهور فوق التطبيقات', 'الظهور فوق التطبيقات') }, { t: 'افتح علبة السماعة', p: 'خلّها جنب الجوال وتطلع لك نافذة الشحن.', s: '<img src="/shots/samaati-1.jpg" alt="" style="width:100%;height:100%;object-fit:cover;object-position:bottom">' });
    s.push({ t: 'جاهز! 🎉', p: 'انثبّت ' + esc(c.n) + ' وتقدر تستخدمه الحين.', s: okScr('انثبّت ' + esc(c.n), 'ويوصلك كل تحديث جديد'), end: 1 });
    return s;
  }

  /* ---------- النافذة ---------- */
  var G = { c: null, steps: [], i: 0, auto: false, tm: [] };
  var root = document.createElement('div'); root.id = 'gd'; root.setAttribute('role', 'dialog'); root.setAttribute('aria-modal', 'true');
  root.innerHTML = '<div class="top"><b id="gdT">شرح التثبيت</b><button id="gdX">✕ إغلاق</button></div><div class="tabs" id="gdTabs"></div>' +
    '<div class="body"><div class="stage" id="gdS"></div><div class="side"><div class="cap" id="gdC"></div><div class="bar" id="gdB"></div>' +
    '<div class="ctl"><button id="gdP">→ السابق</button><button id="gdA">▶ شغّل الشرح</button><button class="p" id="gdN">التالي ←</button></div>' +
    '<div class="hint">اضغط على المكان اللي يأشّر عليه الشرح عشان تكمل</div></div></div>';
  document.body.appendChild(root);

  function clearT() { G.tm.forEach(clearTimeout); G.tm = []; }
  function later(f, ms) { G.tm.push(setTimeout(f, ms)); }
  var RAT = { car: 600 / 1024, tv: 9 / 16, phone: 18.5 / 9 };
  function fit() { var s = $('#gdS .scr'); if (!s) return; var w = s.clientWidth; s.style.height = Math.round(w * RAT[G.c.dev]) + 'px'; s.style.fontSize = Math.max(8, w / (G.c.dev === 'phone' ? 19 : 38)) + 'px'; }
  window.addEventListener('resize', function () { if (root.classList.contains('show')) { fit(); place(true); } });

  function frame(dev, inner, dark) {
    var scr = '<div class="scr' + (dark ? ' g-dark' : '') + (dev === 'tv' ? ' focus' : '') + '">' + inner + '<span class="gfin' + (dev === 'tv' ? ' tv' : '') + '"></span></div>';
    if (dev === 'car') return '<div class="gdev car"><div class="keys"><i>⏻</i><i>⌂</i><i>↩</i><i>＋</i><i>－</i></div>' + scr + '</div>';
    if (dev === 'tv') return '<div class="gdev tv">' + scr + '<div class="remote"><i></i><div class="ok">OK</div><i></i><i></i></div></div>';
    return '<div class="gdev phone">' + scr + '</div>';
  }
  function place(now) {
    var scr = $('#gdS .scr'), f = scr && $('.gfin', scr), t = scr && $('.tgt', scr);
    if (!f || !t) return;
    var a = scr.getBoundingClientRect(), b = t.getBoundingClientRect();
    if (G.c.dev === 'tv') { f.style.width = b.width + 8 + 'px'; f.style.height = b.height + 8 + 'px'; f.style.margin = '0'; f.style.left = (b.left - a.left - 4) + 'px'; f.style.top = (b.top - a.top - 4) + 'px'; }
    else { f.style.left = (b.left - a.left + b.width / 2) + 'px'; f.style.top = (b.top - a.top + b.height / 2) + 'px'; }
    if (now) f.style.transition = 'none', f.offsetWidth, f.style.transition = '';
  }
  function show(i) {
    clearT();
    G.i = Math.max(0, Math.min(i, G.steps.length - 1));
    var s = G.steps[G.i], n = G.steps.length;
    $('#gdS').innerHTML = frame(G.c.dev, s.s, s.dark);
    fit();
    $('#gdC').innerHTML = '<div class="n">الخطوة ' + (G.i + 1) + ' من ' + n + '</div><h4>' + s.t + '</h4><p>' + s.p + '</p>' + (s.tip ? '<div class="tip">💡 ' + s.tip + '</div>' : '') +
      (s.end ? '<a class="pill" style="margin-top:12px;width:100%" href="' + DL + G.c.apk + '">⬇ حمّل ' + esc(G.c.n) + '</a>' : '');
    $('#gdB').innerHTML = G.steps.map(function (_, k) { return '<i data-k="' + k + '" class="' + (k <= G.i ? 'on' : '') + '"></i>'; }).join('');
    $('#gdP').disabled = G.i === 0;
    $('#gdN').textContent = G.i === n - 1 ? '↺ من البداية' : 'التالي ←';
    var scr = $('#gdS .scr'), typ = $('[data-type]', scr), fin = $('.gfin', scr), done = false;
    later(function () { scr.classList.add('in'); }, 60);
    var t0 = 500;
    if (typ) { var full = typ.getAttribute('data-type'), k = 0; var step = Math.max(30, Math.min(70, 1300 / full.length));
      for (var j = 1; j <= full.length; j++) (function (j) { later(function () { typ.textContent = full.slice(0, j); }, t0 + j * step); })(j);
      t0 += full.length * step + 200; }
    function act() { if (done) return; done = true; if (fin) { fin.classList.add('tap'); } var ok = $('.remote .ok', root); if (ok) { ok.classList.remove('press'); ok.offsetWidth; ok.classList.add('press'); } scr.classList.add('go'); }
    if (fin && $('.tgt', scr)) { later(function () { place(true); fin.style.top = '110%'; fin.offsetWidth; place(); fin.classList.add('on'); }, t0); later(act, t0 + 900); }
    $$('.tgt', scr).forEach(function (el) { el.onclick = function () { if (typ) typ.textContent = typ.getAttribute('data-type'); act(); clearT(); later(function () { if (G.i < n - 1) show(G.i + 1); }, 750); }; });
    if (G.auto) later(function () { if (G.i < n - 1) show(G.i + 1); else setAuto(false); }, t0 + 4300);
  }
  function setAuto(on) { G.auto = on; $('#gdA').textContent = on ? '⏸ وقّف' : '▶ شغّل الشرح'; if (on) show(G.i >= G.steps.length - 1 ? 0 : G.i); }
  $('#gdN').onclick = function () { if (G.i >= G.steps.length - 1) show(0); else show(G.i + 1); };
  $('#gdP').onclick = function () { show(G.i - 1); };
  $('#gdA').onclick = function () { setAuto(!G.auto); };
  $('#gdB').onclick = function (e) { var k = e.target.getAttribute('data-k'); if (k != null) show(+k); };
  root.addEventListener('keydown', function (e) { if (e.key === 'ArrowLeft') $('#gdN').click(); else if (e.key === 'ArrowRight') $('#gdP').click(); else if (e.key === 'Escape') close(); });

  function ctxOf(id) {
    var a = A[id], sec = document.getElementById(id); if (!a || !sec) return null;
    var img = $('.apphead .ic img', sec), h = $('h2', sec);
    return { id: id, dev: a.dev, apk: a.apk, short: a.short, extra: a.extra, n: h ? h.textContent.trim() : id, ic: img ? img.getAttribute('src') : '' };
  }
  function load(id) {
    var c = ctxOf(id); if (!c) return false;
    G.c = c; G.steps = c.dev === 'car' ? carSteps(c) : c.dev === 'tv' ? tvSteps(c) : phoneSteps(c);
    $('#gdT').textContent = 'شرح تثبيت ' + c.n + (c.dev === 'car' ? ' على شاشة السيارة' : c.dev === 'tv' ? ' على التلفزيون' : ' على الجوال');
    $$('#gdTabs button').forEach(function (b) { b.classList.toggle('on', b.getAttribute('data-id') === id); });
    return true;
  }
  var opened = false;
  function open(id, tabs) {
    if (!load(id)) return;
    $('#gdTabs').style.display = tabs ? '' : 'none';
    root.classList.add('show'); document.body.classList.add('locked');
    if (!opened) { opened = true; try { history.pushState({ gd: 1 }, '', location.href); } catch (e) {} }
    G.auto = false; setAuto(true);
    $('#gdX').focus();
  }
  function close(fromPop) {
    if (!root.classList.contains('show')) return;
    clearT(); G.auto = false; root.classList.remove('show');
    if (!document.querySelector('section.app.sheet')) document.body.classList.remove('locked');
    if (opened && !fromPop) { opened = false; try { history.back(); } catch (e) {} }
    opened = false;
  }
  window.addEventListener('popstate', function () { if (root.classList.contains('show')) close(true); });
  $('#gdX').onclick = function () { close(); };
  $('#gdTabs').innerHTML = [['lanshrati', '🚗 شاشة السيارة'], ['tv', '📺 التلفزيون'], ['store', '📱 الجوال']].map(function (x) { return '<button data-id="' + x[0] + '">' + x[1] + '</button>'; }).join('');
  $('#gdTabs').onclick = function (e) { var id = e.target.getAttribute('data-id'); if (id && load(id)) { G.auto = false; setAuto(true); } };
  window.tqGuide = open;

  /* ---------- الأزرار وسطر «يشتغل على» ---------- */
  var DEVN = { car: 'السيارة', tv: 'التلفزيون', phone: 'الجوال' };
  Object.keys(A).forEach(function (id) {
    var sec = document.getElementById(id); if (!sec) return;
    var a = A[id], head = $('.apphead', sec);
    if (head && !$('.works', sec)) {
      var w = document.createElement('div'); w.className = 'works';
      w.innerHTML = '<b>يشتغل على:</b>' + a.works.map(function (x) { return '<span' + (/ما (يشتغل|يدعم|هو)|ما هي/.test(x) ? ' class="no"' : '') + '>' + esc(x) + '</span>'; }).join('');
      head.after(w);
    }
    var det = $('details', sec);
    if (!$('.gbtn', sec)) {
      var b = document.createElement('button'); b.type = 'button'; b.className = 'gbtn';
      b.innerHTML = '<span class="pl">▶</span><span>شرح التثبيت على ' + DEVN[a.dev] + ' خطوة بخطوة<small>شرح تفاعلي متحرك، تقدر توقفه وتمشي معه</small></span>';
      b.onclick = function () { open(id, false); };
      if (det) det.before(b); else sec.appendChild(b);
    }
  });
  $$('[data-guide]').forEach(function (el) { el.addEventListener('click', function (e) { e.preventDefault(); open(el.getAttribute('data-guide') || 'lanshrati', true); }); });
  try { var q = new URLSearchParams(location.search).get('guide'); if (q) { var M = { car: 'lanshrati', tv: 'tv', phone: 'store' }; open(M[q] || q, !!M[q]); } } catch (e) {}

  /* ---------- وش الجديد ---------- */
  var MON = ['يناير', 'فبراير', 'مارس', 'أبريل', 'مايو', 'يونيو', 'يوليو', 'أغسطس', 'سبتمبر', 'أكتوبر', 'نوفمبر', 'ديسمبر'];
  function dstr(d) { var p = d.split('-'); return (+p[2]) + ' ' + MON[+p[1] - 1] + ' ' + p[0]; }
  fetch('/changelog.json', { cache: 'no-cache' }).then(function (r) { return r.json(); }).then(function (j) {
    var apps = (j && j.apps) || {};
    Object.keys(apps).forEach(function (id) {
      var sec = document.getElementById(id), L = apps[id]; if (!sec || !L || !L.length || $('.news', sec)) return;
      var box = document.createElement('div'); box.className = 'news'; var shown = 2;
      function render() {
        box.innerHTML = '<h3>🆕 وش الجديد <small>آخر تحديث: ' + dstr(L[0].d) + '</small></h3>' +
          L.slice(0, shown).map(function (g, k) { return '<div class="g' + (k === 0 ? ' new' : '') + '"><span class="d">' + dstr(g.d) + (k === 0 ? ' <em>• الأحدث</em>' : '') + '</span><ul>' + g.i.map(function (x) { return '<li>' + esc(x) + '</li>'; }).join('') + '</ul></div>'; }).join('') +
          (L.length > shown ? '<button class="more" type="button">عرض كل التحديثات (' + (L.length - shown) + ')</button>' : '');
        var m = $('.more', box); if (m) m.onclick = function () { shown = L.length; render(); };
      }
      render();
      var anchor = $('.subbox', sec) || $('.feats', sec) || $('.apphead', sec);
      anchor.after(box);
    });
  }).catch(function () {});
})();
