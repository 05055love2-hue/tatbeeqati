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
# لانشراتي صار تطبيق داخل التطبيقات: ما له زر ظاهر، وينفتح من القائمة في واجهة أساسية وواجهة لها صفحة
SELF = "Android.openApp(JSON.parse(Android.listApps()).find(a=>a.pkg.split('/')[0]==='%s').pkg)" % P
VIS = "[...document.querySelectorAll('[data-lnbtn],#lnPill')].filter(e=>e.getBoundingClientRect().width>2).length"
ok('لانشراتي مرة وحدة بين التطبيقات', pg.js("JSON.parse(Android.listApps()).filter(a=>a.pkg.split('/')[0]==='%s').length" % P) == 1)
ok('ما فيه زر لانشراتي على الواجهة', pg.js(VIS) == 0, pg.js(VIS)); pg.js(SELF); time.sleep(3); shot('self-1'); ok('لانشراتي يفتح من التطبيقات', pg.js("!!document.querySelector('#setOv.show')")); sh('input keyevent 4'); time.sleep(2)
pg.js("localStorage.setItem('L_theme','\"fakhama\"');location.replace('https://appassets.androidplatform.net/assets/o/fakhama/index.html')"); time.sleep(9); shot('self-2'); ok('فخامة بدون زر لانشراتي', pg.js(VIS) == 0, pg.js(VIS)); pg.js("Native.open(JSON.parse(Native.getApps()).find(a=>a.pkg.split('/')[0]==='%s').pkg)" % P); time.sleep(7); shot('self-3'); ok('لانشراتي يفتح من تطبيقات فخامة', pg.js("!!document.querySelector('#setOv.show')"))
pg.js("localStorage.setItem('L_theme','\"darbi\"');location.replace('https://appassets.androidplatform.net/assets/index.html')"); time.sleep(7)
pg.js('openSet()'); time.sleep(1.5); shot('settings'); sh('input keyevent 4'); time.sleep(1); ok('الرجوع يقفل الإعدادات', not pg.js("!!document.querySelector('.ov.show')"))
ok('لانشراتي أول التطبيقات', pg.js("JSON.parse(Android.listApps())[0].pkg.split('/')[0]") == P)
pg.js("ICO.setPack('in:soft')"); time.sleep(14)
# مثل اللي عنده أشكال أيقونات ومحدّث من نسخة قديمة: القائمة المحفوظة ما فيها لانشراتي
F = '/data/data/%s/files/appicons.json' % P; sh('am force-stop ' + P); adb('pull', F, 'ai.json'); d = json.load(open('ai.json')); json.dump([x for x in d if x['pkg'].split('/')[0] != P], open('ai.json', 'w')); adb('push', 'ai.json', '/data/local/tmp/ai.json'); sh('cat /data/local/tmp/ai.json > ' + F)
sh('am start -W -n ' + ACT); time.sleep(3); pg = Page(); v = pg.js("JSON.parse(Android.listApps())[0].pkg.split('/')[0]"); ok('بعد التحديث من نسخة قديمة يطلع لانشراتي على طول', v == P and len(d) > 3, v)
pg.js("localStorage.setItem('f_fav',JSON.stringify(JSON.parse(Android.listApps()).slice(1,9).map(a=>a.pkg)));localStorage.setItem('L_theme','\"fakhama\"');location.replace('https://appassets.androidplatform.net/assets/o/fakhama/index.html')"); time.sleep(9); pg.js("document.querySelector('#dk [data-go=apps]').click()"); time.sleep(2); v = pg.js("document.querySelector('.cd.cur').dataset.k"); ok('بطاقة التطبيقات تتفعّل', v == 'apps', v); shot('self-card'); v = pg.js("[...document.querySelectorAll('#agrid .ag')].map(e=>e.textContent).join('|')"); ok('بطاقة فخامة ما فيها لانشراتي', 'لانشراتي' not in v, v); pg.js("document.querySelector('#agrid .all').click()"); time.sleep(2); shot('self-all'); v = pg.js("(()=>{const o=document.getElementById('allOv'),c=getComputedStyle(o),e=document.elementFromPoint(500,300);return [o.className,c.display,c.opacity,c.visibility,JSON.stringify(o.getBoundingClientRect()),e&&(e.id||e.className),document.documentElement.className].join(' ~ ')})()"); say('حالة صفحة الكل:', v); time.sleep(6); shot('self-all-late'); ok('صفحة «الكل» ظاهرة فوق', pg.js("!!document.elementFromPoint(500,300).closest('#allOv')")); sh('input tap 512 290'); time.sleep(3); shot('self-all-tap'); v = pg.js("(document.querySelector('#allOv.show .ag')||{}).textContent"); ok('لانشراتي أول تطبيقات الجهاز', v == 'لانشراتي', v)
pg.js("document.querySelector('#lcc')&&0"); HM = sh('cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER'); ok('لانشراتي مسجّل في تطبيقات الجهاز نفسه', P in HM)
# أزرار الواجهات الخاصة (القيادة، الرئيسية...) تاخذ أيقونة من نفس الشكل المختار
for st in ('glass', 'soft'):
    pg.js("ICO.setPack('in:%s')" % st); time.sleep(14); kk = json.loads(pg.js("JSON.stringify(Object.keys(JSON.parse(ICO.kinds())))") or '[]'); ok('رسمات الأزرار الخاصة ' + st, all(x in kk for x in ('car', 'home', 'salati', 'wx', 'sport', 'earth', 'taq', 'look', 'add', '_tile')), kk)
    for k, u in (('fakhama', 'o/fakhama/index.html'), ('byd', 'byd.html'), ('hadi', 'hadi.html')):
        pg.js("localStorage.setItem('L_theme',%s);location.replace('https://appassets.androidplatform.net/assets/%s')" % (json.dumps(json.dumps(k)), u)); time.sleep(9); shot('st-%s-%s' % (st, k))
        lf = pg.js("[...document.querySelectorAll('[data-icok]')].filter(b=>b.getBoundingClientRect().width>5&&(b.dataset.icok==='_t'||!b.dataset.icok)&&!b.querySelector('img:not([data-icod])')).map(b=>b.textContent.trim()).filter(x=>!/°/.test(x)).join('|')"); ok('ما بقى زر بدون أيقونة %s %s' % (st, k), lf == '' and pg.js("document.querySelectorAll('[data-icod]').length") > 4, lf)
pg.js("ICO.setPack('')"); time.sleep(10); pg.js("localStorage.setItem('L_theme','\"darbi\"');location.replace('https://appassets.androidplatform.net/assets/index.html')"); time.sleep(7)
# ---------- أشكال الأيقونات: حزمة وهمية وصورة لتطبيق ----------
if os.path.exists('dbg/testpack.apk'):
    IM = """(p,x,y)=>new Promise(r=>{const a=JSON.parse(Android.listApps()).find(a=>a.pkg.split('/')[0]===p);if(!a)return r('مو موجود');const i=new Image();i.onload=()=>{const c=document.createElement('canvas');c.width=c.height=96;const g=c.getContext('2d');g.drawImage(i,0,0,96,96);r([...g.getImageData(48,48,1,1).data].join())};i.src=a.img})"""
    def ajs(e): r = pg.cmd('Runtime.evaluate', expression=e, returnByValue=True, awaitPromise=True); return r.get('result', {}).get('value')
    col = lambda p: ajs('(%s)(%s)' % (IM, json.dumps(p)))
    near = lambda v, c: bool(v) and re.match(r'^[\d,]+$', v) and all(abs(int(a) - b) < 12 for a, b in zip(v.split(','), c))
    PINK, LIME, CYAN = (255, 0, 229), (180, 255, 0), (0, 255, 225); ST = 'com.android.settings'
    def home(k='darbi', u='index.html'): pg.js("localStorage.setItem('L_theme',%s);location.replace('https://appassets.androidplatform.net/assets/%s')" % (json.dumps(json.dumps(k)), u)); time.sleep(8)
    def idle():
        for _ in range(60):
            time.sleep(1)
            if pg.js("getComputedStyle(document.querySelector('#lnIco .w')).display") == 'none': return
    home(); pg.errs.clear(); own = col(ST); ok('بدون اختيار: ما تغيّر شي', pg.js('ICO.sig()') == '' and pg.js("!document.getElementById('lnIco')"), own)
    pg.js("localStorage.setItem('L_tst',JSON.stringify({d:[{n:'x',pkg:'com.android.settings',img:JSON.parse(Android.listApps()).find(a=>a.pkg.split('/')[0]==='com.android.settings').img}]}))"); old = pg.js("localStorage.getItem('L_tst')")
    pg.js('openSet()'); time.sleep(1.5); shot('ico-0-settings'); ok('زر الأيقونات ظاهر أول ما يفتح الضبط', pg.js("(r=>r.height>20&&r.bottom<=innerHeight)(document.getElementById('icoBtn').getBoundingClientRect())"))
    pg.js("(i=>{i.value='أيقونات';i.dispatchEvent(new Event('input'))})(document.getElementById('sSearch'))"); time.sleep(1); shot('ico-0-search'); ok('البحث يلقاه', pg.js("[...document.querySelectorAll('#sRes button')].some(b=>b.textContent.includes('أشكال أيقونات'))")); pg.js("(i=>{i.value='';i.dispatchEvent(new Event('input'))})(document.getElementById('sSearch'))"); time.sleep(.5); pg.js("document.getElementById('icoBtn').click()"); time.sleep(3); shot('ico-1-none'); ok('صفحة الأيقونات تفتح من الضبط', pg.js('LNICO.up()'))
    seen = {}
    for st in ('soft', 'color', 'glass', 'night', 'gold', 'neon', 'round', 'gray'):
        pg.js("document.querySelector('#lnIco .sl [data-s=%s]').click()" % st); idle(); time.sleep(.5); seen[st] = pg.js('Android.listApps()'); ok('الشكل الجاهز ' + st, pg.js('ICO.pack()') == 'in:' + st and seen[st].count('data:image') > 3)
        pg.js("document.querySelector('#lnIco .g').scrollIntoView()"); time.sleep(.7); shot('ico-s-' + st)
    ok('كل شكل يختلف عن الثاني', len(set(seen.values())) == 8); pg.js("document.querySelector('#lnIco .bd').scrollTop=0"); time.sleep(.7); shot('ico-s0-list'); ok('صور الأشكال تطلع', pg.js("document.querySelectorAll('#lnIco .sl img').length") == 8)
    pg.js("document.querySelector('#lnIco .sl [data-s=\"\"]').click()"); idle(); ok('الأصلية ترجّع مثل ما كانت', col(ST) == own and pg.js('ICO.sig()') == '')
    # مجموعة من عند السايق: ملف مضغوط داخله ملف مضغوط، وصورة بصيغة الآيفون الخاصة
    import zlib, struct, zipfile, io
    def png(c, n=120, apple=False):
        px = bytes((c[2], c[1], c[0], 255) if apple else (*c, 255)); raw = b''.join(b'\0' + px * n for _ in range(n)); z = zlib.compress(raw)
        ck = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
        return b'\x89PNG\r\n\x1a\n' + (ck(b'CgBI', b'\x50\0\x20\x02') if apple else b'') + ck(b'IHDR', struct.pack('>IIBBBBB', n, n, 8, 6, 0, 0, 0)) + ck(b'IDAT', z[2:-4] if apple else z) + ck(b'IEND', b'')
    I = {'Preferences.app/AppIcon60x60@2x.png': png((250, 120, 10), apple=True), 'com.apple.mobilephone-large.png': png((20, 200, 90)), 'YouTube.png': png((90, 30, 200)), 'Zed/random_thing.png': png((9, 99, 200)), '__MACOSX/._YouTube.png': b'x' * 90, 'readme.txt': b'hi'}
    inner = io.BytesIO(); Z = zipfile.ZipFile(inner, 'w', zipfile.ZIP_DEFLATED); [Z.writestr('Icons/' + k, v) for k, v in I.items()]; Z.close()
    Z = zipfile.ZipFile('abnico.zip', 'w', zipfile.ZIP_DEFLATED); Z.writestr('iOS-18-icon-pack-main/README.md', 'x'); Z.writestr('iOS-18-icon-pack-main/icons.zip', inner.getvalue()); Z.close()
    adb('push', 'abnico.zip', '/sdcard/Download/abnico.zip'); sh('mkdir -p /sdcard/Download/abnset')
    for k, v in I.items():
        if '/' not in k and k.endswith('png'): open('t.png', 'wb').write(v); adb('push', 't.png', '/sdcard/Download/abnset/' + k)
    sh('am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/abnico.zip'); time.sleep(3)
    def ui(): sh('uiautomator dump /sdcard/u.xml'); return sh('cat /sdcard/u.xml')
    def tapt(*ts):
        x = ui()
        for t in ts:
            for m in re.finditer(r'<node [^>]*>', x):
                if re.search(r'(text|content-desc)="%s"' % t, m[0], re.I):
                    a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]+)"', m[0])[1]))); sh('input tap %d %d' % ((a[0] + a[2]) // 2, (a[1] + a[3]) // 2)); time.sleep(2.5); return True
        return False
    ORG, GRN, VIO = (250, 120, 10), (20, 200, 90), (90, 30, 200)
    pg.js("document.querySelector('#lnIco .zp').click()"); time.sleep(4)
    if not tapt('abnico.zip'): tapt('Show roots'); tapt('Downloads', 'Download'); shot('ico-z-files'); tapt('abnico.zip')
    time.sleep(3); idle(); time.sleep(1); shot('ico-z-done'); say('المجموعات', pg.js('ICO.pack()'), pg.js("JSON.stringify(JSON.parse(ICO.sets()).map(s=>[s.n,s.c]))"))
    ok('إضافة ملف مضغوط', (pg.js('ICO.pack()') or '').startswith('my:')); ok('أيقونة بصيغة الآيفون تنقرا وتروح للإعدادات', near(col(ST), ORG), col(ST)); ok('والهاتف حسب الاسم', near(col('com.google.android.dialer'), GRN), col('com.google.android.dialer')); ok('ويوتيوب', near(col('com.google.android.youtube'), VIO))
    pg.js("[...document.querySelectorAll('#lnIco .g button')].find(b=>/Calc|Clock/.test(b.textContent)).click()"); time.sleep(1); pg.js("document.querySelector('#lnIco .fs').click()"); time.sleep(2); shot('ico-z-gallery'); tn = pg.js("document.querySelector('#lnIco .gl b').textContent"); pg.js("[...document.querySelectorAll('#lnIco .g2 button')].find(b=>b.textContent.includes('random')).click()"); time.sleep(1); idle(); tp = pg.js("JSON.parse(Android.listApps()).find(a=>a.n===%s).pkg.split('/')[0]" % json.dumps(tn)); ok('اختيار صورة من المجموعة لتطبيق', near(col(tp), (9, 99, 200)), (tn, col(tp)))
    pg.js("ICO.clearIcon(JSON.parse(Android.listApps()).find(a=>a.n===%s).pkg)" % json.dumps(tn)); time.sleep(8)
    pg.js("window.confirm=()=>true;document.querySelector('#lnIco .del').click()"); time.sleep(1); idle(); ok('حذف المجموعة يرجّع الأصلية', col(ST) == own and pg.js('ICO.sets()') == '[]', col(ST))
    pg.js("document.querySelector('#lnIco .dr').click()"); time.sleep(4); shot('ico-d-1')
    if not tapt('abnset'):
        tapt('Show roots'); shot('ico-d-2'); tapt('Downloads', 'Android SDK built for x86.*', 'sdk_gphone.*'); shot('ico-d-3')
        if not tapt('abnset'): tapt('Download'); tapt('abnset')
    shot('ico-d-4'); tapt('SELECT', 'USE THIS FOLDER', 'ALLOW ACCESS.*'); tapt('ALLOW', 'OK'); time.sleep(4); idle(); shot('ico-d-5'); ok('إضافة مجلد', near(col('com.google.android.youtube'), VIO), (pg.js('ICO.pack()'), pg.js("JSON.stringify(JSON.parse(ICO.sets()).map(s=>[s.n,s.c]))")))
    if P not in sh('dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity"') or 'IcoPick' in sh('dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity"'):
        for _ in range(4): sh('input keyevent 4'); time.sleep(1)
        sh('am start -n ' + ACT); time.sleep(3)
    pg.js("JSON.parse(ICO.sets()).forEach(s=>ICO.dropSet(s.id))"); time.sleep(8); pg.js('LNICO.open()'); time.sleep(2)
    # أزرار الواجهات نفسها تاخذ الشكل، في كل الواجهات
    KD = "document.querySelectorAll('img[data-icod]').length"
    home(); ok('بدون اختيار: أزرار الواجهة مثل ما هي', pg.js(KD) == 0, pg.js('ICO.kinds()')); pg.js("ICO.setPack('in:gold')"); time.sleep(8); pg.errs.clear()
    for k, u in T:
        home(k, u or 'index.html'); n = pg.js(KD); shot('btn-' + k); ok('أزرار الواجهة تبدّلت ' + k, (n or 0) >= 2 and not pg.errs, (n, pg.errs[:2])); pg.errs.clear()
    pg.js("ICO.setPack('')"); time.sleep(8); home(); ok('الأصلية ترجّع الأزرار', pg.js(KD) == 0)
    pg.js("(async()=>{const c=document.createElement('canvas');c.width=c.height=288;const g=c.getContext('2d');g.fillStyle='#00ffe1';g.fillRect(0,0,288,288);ICO.setIcon(JSON.parse(Android.listApps()).find(a=>a.pkg.startsWith('com.google.android.apps.maps')).pkg,c.toDataURL())})()"); time.sleep(8); home(); shot('btn-one'); ok('صورة لتطبيق الخرائط تطلع على زره في الواجهة', pg.js(KD) == 1, pg.js(KD))
    pg.js("ICO.clearIcon(JSON.parse(Android.listApps()).find(a=>a.pkg.startsWith('com.google.android.apps.maps')).pkg)"); time.sleep(8); home(); pg.js('LNICO.open()'); time.sleep(3)
    say(adb('install', '-r', 'dbg/testpack.apk').strip()); time.sleep(3); pg.js('LNICO.open()'); time.sleep(3); shot('ico-2-pack')
    pg.js("[...document.querySelectorAll('#lnIco .pk button')].find(b=>b.textContent.includes('حزمة تجربة')).click()"); t1 = time.time(); idle(); say('وقت التبديل', round(time.time() - t1, 1), 'ثانية'); shot('ico-3-on')
    ok('الحزمة تطبّقت', near(col(ST), PINK), col(ST)); d = [p for p in ('com.google.android.dialer', 'com.android.dialer') if pg.js("Android.listApps().includes('%s')" % p)]; ok('تطبيق بنفس الوظيفة ياخذ أيقونته', not d or near(col(d[0]), LIME), d)
    ok('الأيقونة المحفوظة في الشريط تتبدّل', pg.js("localStorage.getItem('L_tst')") != old)
    pg.js("[...document.querySelectorAll('#lnIco .g button')].find(b=>JSON.parse(Android.listApps()).find(a=>a.pkg.split('/')[0]!=='com.android.settings'&&a.n===b.textContent)).click()"); time.sleep(1); shot('ico-4-app'); nm = pg.js("document.querySelector('#lnIco .as strong').textContent"); ap = pg.js("JSON.parse(Android.listApps()).find(a=>a.n===%s).pkg" % json.dumps(nm))
    xy = json.loads(pg.js("JSON.stringify((r=>[(r.left+r.width/2)*devicePixelRatio,(r.top+r.height/2)*devicePixelRatio])(document.querySelector('#lnIco .go').getBoundingClientRect()))")); sh('input tap %d %d' % (xy[0], xy[1])); time.sleep(5); ok('اختيار الصورة يفتح', P not in sh('dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity"')); shot('ico-5-files')
    for _ in range(4):
        sh('input keyevent 4'); time.sleep(2)
        if P in sh('dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity"'): break
    pg.js("(async()=>{const c=document.createElement('canvas');c.width=400;c.height=300;const g=c.getContext('2d');g.fillStyle='#00ffe1';g.fillRect(0,0,400,300);const b=await new Promise(r=>c.toBlob(r));const d=new DataTransfer();d.items.add(new File([b],'a.png',{type:'image/png'}));const i=document.querySelector('#lnIco input');i.files=d.files;i.dispatchEvent(new Event('change'))})()"); time.sleep(1); idle(); time.sleep(1)
    ok('صورة لتطبيق واحد', near(col(ap.split('/')[0]), CYAN), (ap, col(ap.split('/')[0]))); ok('والباقي على الحزمة', near(col(ST), PINK)); shot('ico-6-custom')
    sh('input keyevent 4'); time.sleep(9); ok('زر الرجوع يقفل الصفحة', not pg.js('LNICO.up()'))
    pg.js('localStorage.removeItem("L_tst")')
    for k, u in [x for x in T if x[0] in ('fakhama', 'zujaj', 'manzar', 'sayarati', 'mushaghli', 'hadi')]:
        home(k, u or 'index.html'); pg.js("window.lnDrawer&&lnDrawer()"); time.sleep(3); shot('ico-t-' + k); ok('الأيقونات في واجهة ' + k, pg.js("document.querySelectorAll('#lnApps img').length") > 3); pg.js("document.getElementById('lnApps').style.display='none'"); time.sleep(6); pg.js('LNICO.open()'); time.sleep(3); shot('ico-y-' + k); pg.js('LNICO.back()')
    sh('am force-stop ' + P); time.sleep(2); sh('am start -n ' + ACT); time.sleep(12); pg = Page(); ok('تثبت بعد إعادة التشغيل', near(col(ST), PINK) and near(col(ap.split('/')[0]), CYAN))
    home(); pg.js('LNICO.open()'); time.sleep(3); pg.js("ICO.clearIcon(%s)" % json.dumps(ap)); time.sleep(12); ok('ترجع الأصلية لتطبيق', not near(col(ap.split('/')[0]), CYAN))
    adb('uninstall', 'com.abunawaf.testpack'); time.sleep(12); ok('حذف الحزمة يرجّع كل الأيقونات', col(ST) == own and pg.js('ICO.sig()') == '', (own, col(ST))); ok('بدون أخطاء في الصفحة', not pg.errs, pg.errs[:3]); home()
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
