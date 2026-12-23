# تشغيل لانشراتي فعليًا على أندرويد (محاكي) وفحص كل واجهة والصلاحيات والرجوع والذاكرة • برمجة أبو نواف
import subprocess as sp, sys, os, json, time, urllib.request, re, websocket
APK, OUT = sys.argv[1], sys.argv[2]; os.makedirs(OUT, exist_ok=True)
P = 'sa.abunawaf.lanshrati'; ACT = P + '/sa.abunawaf.shell.MainActivity'; LOG = open(OUT + '/report.txt', 'w'); RES = []
def say(*a): print(*a, flush=True); print(*a, file=LOG, flush=True)
def adb(*a, t=60):
    try: return sp.run(['adb', *a], capture_output=True, text=True, timeout=t, errors='replace').stdout
    except sp.TimeoutExpired: return ''
def sh(c, t=60): return adb('shell', c, t=t)
def ok(n, v, i=''): RES.append(bool(v)); say('✅' if v else '❌', n, i)
def shot(n): open(f'{OUT}/{n}.png', 'wb').write(sp.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=60).stdout)
class Page:
    def __init__(s):
        for _ in range(40):
            pid = sh('pidof ' + P).strip().split(' ')[0]
            if pid:
                adb('forward', 'tcp:9333', 'localabstract:webview_devtools_remote_' + pid)
                try:
                    L = [x for x in json.load(urllib.request.urlopen('http://127.0.0.1:9333/json', timeout=5)) if 'appassets' in x.get('url', '')]
                    if L: s.ws = websocket.create_connection(L[0]['webSocketDebuggerUrl'].replace('localhost', '127.0.0.1'), timeout=40, suppress_origin=True); break
                except Exception: pass
            time.sleep(1)
        else: raise RuntimeError('ما لقيت الصفحة')
        s.n = 0; s.errs = []; s.cmd('Runtime.enable'); s.cmd('Page.enable')
    def cmd(s, m, **k):
        s.n += 1; me = s.n; s.ws.send(json.dumps({'id': me, 'method': m, 'params': k}))
        while True:
            r = json.loads(s.ws.recv())
            if r.get('method') == 'Runtime.exceptionThrown':
                d = r['params']['exceptionDetails']; s.errs.append((d.get('url', '')[-30:] + ':' + str(d.get('lineNumber')) + ' ' + (d.get('exception', {}).get('description') or d.get('text', '')))[:260])
            if r.get('id') == me: return r.get('result', {})
    def js(s, e):
        r = s.cmd('Runtime.evaluate', expression=e, returnByValue=True); return r.get('result', {}).get('value')
adb('root'); time.sleep(4); adb('wait-for-device'); sh('settings put system screen_off_timeout 1800000; svc power stayon true')
say(sh('getprop ro.build.version.release').strip(), 'WebView', re.findall(r'com\.google\.android\.webview, ([\d.]+)|com\.android\.webview, ([\d.]+)', sh('dumpsys webviewupdate'))[:1])
say(adb('install', '-r', '-g', APK, t=180).strip()); adb('logcat', '-c'); sh('appops set %s REQUEST_INSTALL_PACKAGES deny' % P)
adb('emu', 'geo', 'fix', '39.61', '24.47')
t0 = time.time(); m = re.search(r'TotalTime: (\d+)', sh('am start -W -n ' + ACT)); ok('التطبيق يفتح', m, (m.group(1) if m else '') + ' ملّي ثانية'); time.sleep(12); shot('00-first')
pg = Page(); keys = pg.js("JSON.stringify(Object.keys(THEMES).map(k=>[k,THEMES[k].page||'']))"); T = json.loads(keys); ok('الواجهات', len(T) >= 31, len(T)); say(pg.js("innerWidth+'x'+innerHeight+' '+navigator.userAgent.match(/Chrome.[\\d.]+/)[0]+' قديم='+document.documentElement.classList.contains('oldwv')"))
ok('ما طلعت شاشة تحديث من الطريقة القديمة', 'AlertDialog' not in sh('dumpsys activity top') and 'تحديث' not in sh('uiautomator dump /sdcard/u.xml >/dev/null; cat /sdcard/u.xml')[:200000].replace('آخر تحديث', ''))
pk = lambda: json.loads(pg.js("JSON.stringify([...document.querySelectorAll('#gGrid .card')].slice(0,6).map(e=>{const r=e.getBoundingClientRect();return [Math.round(r.width),Math.round(r.height),+getComputedStyle(e).opacity,Math.round(e.querySelector('i').getBoundingClientRect().height)]}))"))
time.sleep(5); q = pk(); shot('01-picker'); ok('قائمة الواجهات تطلع أول تشغيل', q and all(x[0] > 100 and x[1] > 80 and x[2] > .9 and x[3] > 60 for x in q), q[:3])
hj = pg.js("new Date().toLocaleDateString('ar-SA-u-ca-islamic-umalqura-nu-latn',{day:'numeric',month:'long'})"); ok('الشهر الهجري صح', 'رجب' in hj or 'شعبان' in hj, hj)
T.sort(key=lambda x: x[0] == 'orbit')
if 'short' in sys.argv: T = [x for x in T if x[0] in ('darbi', 'noir', 'zujaj', 'jabal', 'haqiqi', 'mushaghli')]  # محاكي أندرويد 13 يطيح هو نفسه إذا طوّلنا
for k, u in T:
    pg.errs.clear(); pg.js("localStorage.setItem('L_theme',%s);localStorage.setItem('L_homeNo','1');localStorage.setItem('L_cmpTip','\"1\"');location.replace('https://appassets.androidplatform.net/assets/%s')" % (json.dumps(json.dumps(k)), u or 'index.html'))
    time.sleep(7)
    try:
        v = pg.js("JSON.stringify([location.pathname.split('/').slice(-2).join('/'),document.body.innerText.trim().length,document.querySelectorAll('button,.tap,[data-act]').length,!!document.querySelector('[data-lnbtn]')])"); v = json.loads(v); shot('t-' + k)
        ok('واجهة ' + k, v[2] > 3 and not pg.errs, f'{v} {pg.errs[:3]}')
    except Exception as e: ok('واجهة ' + k, False, str(e)[:200]); pg = Page()
pss = re.search(r'TOTAL(?: PSS:)?\s+(\d+)', sh('dumpsys meminfo ' + P)); say('الذاكرة بعد كل الواجهات:', int(pss.group(1)) // 1024 if pss else '?', 'م.ب')
# الموقع والبوصلة من الجهاز نفسه
pg.js("localStorage.setItem('L_theme','\"darbi\"');location.replace('https://appassets.androidplatform.net/assets/index.html')"); time.sleep(6)
pg.js("window._g=[];navigator.geolocation.watchPosition(p=>_g.push([+p.coords.latitude.toFixed(2),+p.coords.longitude.toFixed(2)]))")
for i in range(6): adb('emu', 'geo', 'fix', str(39.61 + i * .0004), '24.47'); time.sleep(1)
g = pg.js('JSON.stringify(_g.slice(-1))'); ok('الموقع يوصل من GPS الجهاز', g and '24.47' in g, g)
pg.js("setInterval(()=>[...document.querySelectorAll('button')].filter(b=>/^لاحق/.test(b.innerText.trim())&&b.offsetWidth).forEach(b=>b.click()),500)"); pg.js('LNAV.open()'); time.sleep(4); pg.js("window._c=[];addEventListener('lcmp',e=>e.detail.deg!=null&&_c.push(Math.round(e.detail.deg)))"); adb('emu', 'sensor', 'set', 'magnetic-field', '30:0:-20'); time.sleep(9)
c1 = pg.js('_c.slice(-1)[0]'); adb('emu', 'sensor', 'set', 'magnetic-field', '-30:0:-20'); time.sleep(9); adb('emu', 'sensor', 'set', 'gyroscope', '0.5:0.5:0.5'); time.sleep(3); adb('emu', 'sensor', 'set', 'gyroscope', '0:0:0'); c2 = pg.js('_c.slice(-1)[0]'); say('حساسات:', pg.js('CMP.has()')); ok('البوصلة تتغير مع حساس الجهاز', c1 is not None and c1 != c2, f'{c1}° → {c2}°'); shot('nav')
M = "(document.querySelector('.lnv .leaflet-map-pane')||{style:{}}).style.transform"; a = pg.js(M); sh('input swipe 600 300 420 220 500'); time.sleep(1.5); b = pg.js(M); ok('الخريطة تنسحب بالإصبع على الجهاز', a != b, f'{a} → {b}')
sh('input keyevent 4'); time.sleep(1.5); ok('زر الرجوع يقفل الخريطة وما يقفل التطبيق', not pg.js('LNAV.isOpen()') and sh('pidof ' + P).strip())
ok('حالة البلوتوث تنقرا', (pg.js('BTD.state()') or '').startswith('{'), pg.js('BTD.state()')); ok('قائمة التطبيقات', len(json.loads(pg.js('Android.listApps()') or '[]')) > 3)
pg.js('openSet()'); time.sleep(1.5); shot('settings'); sh('input keyevent 4'); time.sleep(1); ok('الرجوع يقفل الإعدادات', not pg.js("!!document.querySelector('.ov.show')"))
# إعادة بناء الواجهة: ما تتكرر المستقبِلات ولا تبقى صفحات قديمة
def cnt(): x = sh('dumpsys activity broadcasts'); return len(re.findall(r'ReceiverList\{[^}]*' + re.escape(P), x))
def wv(): m = re.search(r'WebViews:\s+(\d+)', sh('dumpsys meminfo ' + P)); return int(m.group(1)) if m else -1
r0, w0 = cnt(), wv()
for i in range(4): sh('settings put system font_scale %s' % (1.1 if i % 2 == 0 else 1.0)); time.sleep(5)
sh('am send-trim-memory %s RUNNING_CRITICAL' % P); time.sleep(2)
for _ in range(4): sh('kill -10 $(pidof %s)' % P); time.sleep(3)
r1, w1 = cnt(), wv(); ok('إعادة فتح الواجهة 4 مرات ما تكرر المستقبِلات', r1 <= r0, f'{r0} → {r1}'); ok('وما تترك صفحات قديمة بالذاكرة', w1 <= w0 + 1, f'{w0} → {w1}')
# الخروج والرجوع
sh('am start -a android.settings.SETTINGS'); time.sleep(3); sh('am start -n ' + ACT); time.sleep(4); ok('الرجوع من تطبيق ثاني', P in sh('dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity"')); shot('back')
# ضغط عشوائي سريع
for th in ('darbi', 'zujaj', 'jabal', 'mushaghli'):
    try: Page().js("localStorage.setItem('L_theme',%s);location.replace('https://appassets.androidplatform.net/assets/index.html')" % json.dumps(json.dumps(th)))
    except Exception as e: say(str(e))
    time.sleep(6); sh('monkey -p %s --pct-touch 85 --pct-motion 15 --throttle 60 --ignore-security-exceptions -s 7 600' % P, t=180); sh('am start -n ' + ACT); time.sleep(3)
shot('99-monkey'); lc = adb('logcat', '-d', t=120); open(OUT + '/logcat.txt', 'w').write(lc[-1500000:])
f = re.findall(r'FATAL EXCEPTION.*|ANR in ' + re.escape(P) + '.*|Render process.*crash.*', lc); mine = [x for x in f if 'ANR' in x or P in lc[lc.index(x):lc.index(x) + 400]]
ok('ما طاح ولا علّق بعد 2400 ضغطة عشوائية', not mine, mine[:3])
for x in re.finditer(r'FATAL EXCEPTION', lc): say(lc[x.start() - 120:x.start() + 2600])
say(re.findall(r'.*(?:has died|Killing \d+:%s|signal \d+ \(SIG).*' % re.escape(P), lc)[-6:]); say(sum(RES), '/', len(RES)); sys.exit(0)
