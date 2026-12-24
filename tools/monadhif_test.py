#!/usr/bin/env python3
"""تجربة منظّف 2.0 على جوال وهمي: التحديث فوق النسخة المنشورة، وكل ميزة جديدة، والوظائف القديمة"""
import subprocess, sys, time, os, re, json, hashlib, traceback, urllib.request, websocket, numpy as np
from PIL import Image, ImageFilter
D, out = sys.argv[1], sys.argv[2]; os.makedirs(out, exist_ok=True); P = 'com.monadhif.app'; S = '/sdcard'; res = []
def run(*a, t=240): return subprocess.run(a, capture_output=True, text=True, timeout=t)
def sh(c, t=180): return run('adb', 'shell', c, t=t).stdout
def ok(n, c, info=''): res.append(('PASS ' if c else 'FAIL ') + n + (f'  [{info}]' if info != '' else '')); print(res[-1], flush=True); open(out + '/results.txt', 'w').write('\n'.join(res))
def shot(n): open(f'{out}/{n}.png', 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=60).stdout)
def ex(p): return sh(f'[ -e "{p}" ] && echo Y').strip() == 'Y'
def md(p): return sh(f'md5sum "{p}"').split(' ')[0].strip()
def mt(p): return int(sh(f'stat -c %Y "{p}"').strip() or 0)
api = int(sh('getprop ro.build.version.sdk')); run('adb', 'root'); time.sleep(4); run('adb', 'wait-for-device'); sh('wm dismiss-keyguard')

# ===== ملفات التجربة =====
F = 'fx'; os.makedirs(F, exist_ok=True); rng = np.random.default_rng(5); NOW = int(time.time()); DAY = 86400; put = []
def scene(seed, w=4000, h=3000, noise=9):
    r = np.random.default_rng(seed); im = Image.fromarray(r.integers(20, 235, (7, 9, 3), dtype=np.uint8)).resize((w, h), Image.BICUBIC)
    a = np.asarray(im).astype(np.int16); 
    for _ in range(60): x, y = r.integers(0, w - 300), r.integers(0, h - 300); a[y:y + r.integers(30, 260), x:x + r.integers(30, 260)] = r.integers(0, 255, 3)
    return Image.fromarray(np.clip(a + r.normal(0, noise, a.shape), 0, 255).astype(np.uint8))
def add(im, dst, age, q=95, **k): n = f'{F}/{len(put)}_{os.path.basename(dst)}'; im.save(n, quality=q, **k); put.append((n, dst, age))
def raw(data, dst, age): n = f'{F}/{len(put)}_{os.path.basename(dst)}'; open(n, 'wb').write(data); put.append((n, dst, age))
a = scene(1); C = 'DCIM/Camera'; WA = 'Android/media/com.whatsapp/WhatsApp/Media'; WB = 'Android/media/com.whatsapp.w4b/WhatsApp Business/Media'
add(a.filter(ImageFilter.GaussianBlur(6)), f'{C}/A2.jpg', 5 * DAY + 4); add(a, f'{C}/A1.jpg', 5 * DAY + 8); add(a.crop((40, 30, 3960, 2970)).resize((4000, 3000)).filter(ImageFilter.GaussianBlur(3)), f'{C}/A3.jpg', 5 * DAY)
b = scene(2); add(b, f'{C}/B.jpg', 100 * DAY); add(b.resize((1600, 1200)), f'{WA}/WhatsApp Images/IMG-B.jpg', 40 * DAY, q=75)
for i in (11, 12, 13): add(scene(i, 2000, 1500), f'{C}/U{i}.jpg', 5 * DAY + i)
[add(Image.fromarray(np.clip(rng.normal(v, 4, (1200, 1600, 3)), 0, 255).astype(np.uint8)), f'{C}/flat{v}.jpg', 5 * DAY + v) for v in (100, 104)]
e = Image.Exif(); e[274] = 6; e[271] = 'AbuNawaf'; e.get_ifd(0x8769)[36867] = '2024:03:02 10:11:12'; e.get_ifd(0x8825).update({1: 'N', 2: (24.0, 28.0, 0.0), 3: 'E', 4: (39.0, 36.0, 0.0)})
add(scene(21), f'{C}/BIG.jpg', 60 * DAY, exif=e)
raw(b'x' * 1000 + rng.bytes(300000), 'Music/song.mp3', 30 * DAY); raw(open(put[-1][0], 'rb').read(), 'Download/song (1).mp3', 3 * DAY)
raw(rng.bytes(900000), f'{WA}/WhatsApp Voice Notes/old.opus', 200 * DAY); raw(rng.bytes(400000), f'{WA}/WhatsApp Voice Notes/new.opus', 2 * DAY); raw(rng.bytes(700000), f'{WB}/WhatsApp Business Documents/work.pdf', 100 * DAY)
raw(rng.bytes(500000), 'Pictures/.cache/x.dat', 3 * DAY); raw(rng.bytes(200000), 'Download/up.tmp', 3 * DAY); raw(rng.bytes(5000), 'Documents/logs/app.log', 3 * DAY); raw(rng.bytes(800000), 'Download/game.apk', 3 * DAY)
raw(rng.bytes(60 << 20), 'Download/big.zip', 120 * DAY); add(scene(31, 1080, 2280), 'Pictures/Screenshots/Screenshot_1.png', 9 * DAY)
def vid(n, vf, dst, age, *x):
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'lavfi', '-i', 'testsrc2=s=1920x1080:r=30:d=12,noise=alls=18:allf=t', '-f', 'lavfi', '-i', 'sine=440:d=12', '-c:v', 'libx264', '-preset', 'ultrafast', '-pix_fmt', 'yuv420p', '-b:v', '18M', '-minrate', '18M', '-maxrate', '18M', '-bufsize', '18M', '-c:a', 'aac', f'{F}/_{n}'], check=True)
    if x: subprocess.run(['ffmpeg', '-v', 'error', '-y', *x, '-i', f'{F}/_{n}', '-c', 'copy', f'{F}/{n}'], check=True)
    else: os.rename(f'{F}/_{n}', f'{F}/{n}')
    put.append((f'{F}/{n}', dst, age))
vid('v1.mp4', '', f'{C}/V1.mp4', 20 * DAY); vid('v2.mov', '', f'{C}/V2.mov', 21 * DAY, '-display_rotation', '90')
def push(only=None):
    for n, d, age in put:
        if only and os.path.basename(d) not in only: continue
        sh(f'mkdir -p "{S}/{os.path.dirname(d)}"'); os.utime(n, (NOW - age, NOW - age)); r = run('adb', 'push', n, f'{S}/{d}'); 
        if r.returncode: print(r.stderr)
        if abs(mt(f'{S}/{d}') - (NOW - age)) > 2: sh('touch -m -t ' + time.strftime('%Y%m%d%H%M.%S', time.gmtime(NOW - age + TZ)) + f' "{S}/{d}"')
TZ = int(sh('date +%z').strip()[:3] or 0) * 3600
push(); sh(f'mkdir -p {S}/Documents/OldEmpty')

# ===== التحديث فوق النسخة المنشورة =====
PREF = f'/data/data/{P}/shared_prefs/nz.xml'
sh('pm disable-user --user 0 com.google.android.gms'); time.sleep(5)  # تحديث خدمات قوقل على الجهاز الوهمي يقفل كل التطبيقات وسط التجربة
print(run('adb', 'install', '-r', '-g', f'{D}/old.apk').stdout); old = sh(f'dumpsys package {P} | grep versionCode'); sh(f'am start -W -n {P}/.MainActivity'); time.sleep(5); shot('00old'); sh(f'am force-stop {P}')
def prefs(edit):
    x = sh(f'cat {PREF}'); x = x if '<map' in x else "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n</map>"; x = x.replace('<map />', '<map>\n</map>')
    for k, l in edit.items(): x = re.sub(r'\s*<(\w+) name="%s"(?:[^>]*/>|[^<]*</\1>)' % k, '', x).replace('</map>', '    ' + l + '\n</map>')
    open('p.xml', 'w').write(x); run('adb', 'push', 'p.xml', '/data/local/tmp/p.xml'); o = sh(f'stat -c %u /data/data/{P}').strip(); sh(f'mkdir -p /data/data/{P}/shared_prefs; cp /data/local/tmp/p.xml {PREF}; chown -R {o}:{o} /data/data/{P}/shared_prefs; restorecon -R /data/data/{P}/shared_prefs')
prefs({'freed': '<long name="freed" value="123456789" />', 'auto': '<boolean name="auto" value="true" />', 'freq': '<string name="freq">w</string>'})
r = run('adb', 'install', '-r', '-g', f'{D}/app.apk'); ok('التحديث يركب فوق النسخة المنشورة', 'Success' in r.stdout, old.strip()[:40] + ' ' + r.stderr[-150:])
sh(f'appops set {P} GET_USAGE_STATS allow'); 
if api >= 30: sh(f'appops set --uid {P} MANAGE_EXTERNAL_STORAGE allow')
sh('logcat -c'); subprocess.Popen(['adb', 'logcat', '-v', 'time', '*:I'], stdout=open(out + '/full.log', 'w'), stderr=subprocess.DEVNULL)
ws = None; PIDS = []; N = [0]
def js(e, t=60):
    N[0] += 1; ws.settimeout(t); ws.send(json.dumps({'id': N[0], 'method': 'Runtime.evaluate', 'params': {'expression': e, 'returnByValue': True, 'userGesture': True}}))
    while True:
        r = json.loads(ws.recv())
        if r.get('id') == N[0]:
            if 'exceptionDetails' in r['result']: print('JS', e[:80], r['result']['exceptionDetails'].get('exception', {}).get('description', '')[:300])
            return r['result'].get('result', {}).get('value')
def openapp():
    global ws; err = 'صفحة التطبيق ما كملت'; sh(f'am start -W -n {P}/.MainActivity')
    for i in range(30):
        time.sleep(1.5)
        try:
            pid = sh(f'pidof {P}').split()[0]; run('adb', 'forward', 'tcp:9333', f'localabstract:webview_devtools_remote_{pid}')
            pg = [q for q in json.load(urllib.request.urlopen('http://127.0.0.1:9333/json', timeout=5)) if q.get('type') == 'page'][0]
            PIDS.append(pid); ws = websocket.create_connection(pg['webSocketDebuggerUrl'], suppress_origin=True, timeout=30)
            if js("typeof feet==='function'&&!!window.Nx"): js("window._e=[];window.onerror=(m)=>_e.push(m)"); return
        except Exception as e: err = e
    shot('open_fail'); open(out + '/log.txt', 'w').write(sh('logcat -d')[-150000:]); ok('فتح التطبيق', False, err); os._exit(0)
def upto(e, t=60):
    for _ in range(t * 2):
        if js(e): return True
        time.sleep(.5)
    print('timeout', e[:90]); return False
IDLE = "!document.querySelector('#scanOv.on')"
def scan(): js("closeOv();tab('home');window._d=0;(o=>window.onScan=s=>{o(s);window.onScan=o;window._d=1})(window.onScan);startScan()"); r = upto('window._d===1', 90); time.sleep(1); return r
def done(): upto("!!document.querySelector('#doneOv.on')", 240); t = js("$('doneH').textContent+' | '+$('doneP').textContent"); return t
def pick(arr, sel, names, paint): js(f"{arr}.forEach(f=>{sel}[f.p]={json.dumps(names)}.includes(base(f.p)));{paint}()")
def part(f):
    try: f()
    except Exception as e: ok(f.__name__ + ' ' + repr(e)[:160], False, f'pid {PIDS[-1:]} now {sh("pidof " + P).strip()!r} adb {run("adb", "get-state").stdout.strip()!r}'); traceback.print_exc()
    try: js('closeOv()')
    except Exception: openapp()

def t_home():
    openapp(); time.sleep(2); shot('01home'); st = js('Nz.stats()'); ok('التوفير القديم والإعدادات باقية بعد التحديث', '123456789' in st and '"on":true' in js('Nz.getAuto()') and '"freq":"w"' in js('Nz.getAuto()'), st)
    ok('رقم النسخة 2.0 ظاهر', 'نسخة 2.0' in js('document.body.innerText') and js('AppUpd.version()') == '2.0'); ok('الفحص يخلص', scan()); shot('02scan')
    s = js('JSON.stringify(SUM)'); open(out + '/sum.json', 'w').write(s); s = json.loads(s)
    ok('الزايدة: كاش ومؤقت وسجل وتثبيت ومجلد فاضي', all(s['groups'][k]['n'] >= 1 for k in ('cache', 'temp', 'logs', 'apk', 'emptydir')))
    ok('واتساب وواتساب أعمال', s['wa'].get('voice', {}).get('n') == 2 and s['wa'].get('docs', {}).get('n') == 1 and s['wa'].get('images', {}).get('n') == 1, s['wa']); ok('كبيرة وقديمة ولقطات', s['large']['n'] >= 1 and s['old']['n'] >= 1 and s['shots']['n'] >= 1)
def t_wa():
    js("needScan('wa')"); time.sleep(1); shot('03wa'); js("$('waAll').click()"); n = js('LFILES.length'); big = js('LFILES.every((f,i)=>!i||LFILES[i-1].s>=f.s)'); js("$('fAge').querySelector('[data-v=\"90\"]').click()")
    l = js('LFILES.map(f=>base(f.p)).sort().join()'); ok('واتساب: الكل من الأكبر وفلتر العمر', n == 4 and big and l == 'old.opus,work.pdf', f'{n} {l}'); js("$('fAll').click()"); time.sleep(1); shot('04wa_age')
    p = f'{S}/{WA}/WhatsApp Voice Notes/old.opus'; h, m = md(p), mt(p); js('askDelete()'); time.sleep(.6); shot('05ask'); js("$('delGo').click()"); t = done(); time.sleep(.5); shot('06trashed')
    ok('الحذف ينقل للسلة', not ex(p) and js('TR.length') == 2 and '♻️' in t, t); ok('ما نحسبها توفير لين تنحذف', '123456789' in js('Nz.stats()'))
    js("closeOv();show('trashS')"); time.sleep(1); shot('07trash'); js("TR.forEach(f=>TSEL[f.id]=base(f.p)==='old.opus');paintTrash();tRestore()"); upto('TR.length===1'); ok('الاسترجاع لنفس المكان بنفس المحتوى والتاريخ', md(p) == h and abs(mt(p) - m) <= 2)
    b0 = json.loads(js('Nz.stats()'))['freed']; js("tPurge();$('askGo').click()"); t = done(); ok('تفضية السلة وتسجيل التوفير', js('TR.length') == 0 and json.loads(js('Nz.stats()'))['freed'] - b0 == 700000 and not sh(f'ls {S}/.MonadhifTrash | grep pdf').strip(), t)
def t_sim():
    scan(); js("needScan('sim')"); ok('بحث المتشابهة يخلص', upto("cur==='simS'&&" + IDLE, 240)); time.sleep(2); shot('08sim')
    g = json.loads(js('JSON.stringify(MGR.map(g=>g.map(f=>base(f.p))))')); print(g); ga = [x for x in g if 'A1.jpg' in x]; gb = [x for x in g if 'B.jpg' in x]
    ok('جمع الثلاث المتشابهة واقترح الأوضح', len(ga) == 1 and sorted(ga[0]) == ['A1.jpg', 'A2.jpg', 'A3.jpg'] and ga[0][0] == 'A1.jpg', g); ok('لقى نسخة الواتساب المصغرة والأصل هو الأوضح', gb == [['B.jpg', 'IMG-B.jpg']]); ok('ما خلط صور مختلفة', len(g) == 2, len(g))
    ok('الصور المصغرة تطلع', js("new Promise(r=>{const i=new Image();i.onload=()=>{window._w=i.naturalWidth};i.onerror=()=>{window._w=-1};i.src=turl(MGR[0][0].p);r(1)})") is not None and upto('window._w>0', 10), js('window._w'))
    js("askDelete();$('delGo').click()"); t = done(); ok('الأوضح باقي والباقي في السلة', ex(f'{S}/{C}/A1.jpg') and ex(f'{S}/{C}/B.jpg') and not ex(f'{S}/{C}/A2.jpg') and js('TR.length') == 3, t); js("closeOv();show('trashS');TR.forEach(f=>TSEL[f.id]=true);tRestore()"); upto('TR.length===0'); ok('رجعت كلها', ex(f'{S}/{C}/A2.jpg') and ex(f'{S}/{C}/A3.jpg'))
def t_cimg():
    scan(); js("needScan('cmp')"); upto('CL.length>0'); time.sleep(1.5); shot('09cmp'); p = f'{S}/{C}/BIG.jpg'; h, m, s0 = md(p), mt(p), int(sh(f'stat -c %s {p}')); pick('CL', 'CSEL', ['BIG.jpg'], 'paintCmp'); js("cmpGo();$('askGo').click()"); t = done(); shot('10cmp_done'); run('adb', 'pull', p, 'big.jpg'); im = Image.open('big.jpg'); x = im.getexif(); s1 = os.path.getsize('big.jpg'); im.load()
    ok('ضغط الصورة: أصغر وسليمة', max(im.size) == 2560 and s1 < s0 * .8, f'{s0}->{s1} {im.size} {t}'); ok('تاريخ التصوير والموقع والاتجاه باقية', x.get(274) == 6 and x.get(271) == 'AbuNawaf' and x.get_ifd(0x8769).get(36867) == '2024:03:02 10:11:12' and abs(float(x.get_ifd(0x8825)[2][0]) - 24) < .01 and abs(mt(p) - m) <= 2)
    js("closeOv();loadTrash()"); ok('الأصل في السلة', js("TR.filter(f=>f.k==='compress').length") == 1); js("show('trashS');TR.forEach(f=>TSEL[f.id]=true);tRestore()"); upto('TR.length===0'); ok('ترجيع الأصل يحل مكان المضغوط', md(p) == h and not ex(f'{S}/{C}/BIG (1).jpg'))
def t_cvid():
    scan(); js("needScan('cmp');$('cmpSeg').querySelector('[data-v=v]').click()"); upto('CL.length>1', 30); time.sleep(1); shot('11cmpv'); js('CL.forEach(f=>CSEL[f.p]=cOk(f));paintCmp()'); s0 = int(sh(f'stat -c %s {S}/{C}/V1.mp4')); js("cmpGo();$('askGo').click()"); time.sleep(5); shot('12cmpv_run'); t = done(); shot('13cmpv_done')
    def pr(p): run('adb', 'pull', p, 'v.mp4'); return json.loads(run('ffprobe', '-v', 'error', '-show_streams', '-show_format', '-of', 'json', 'v.mp4').stdout), run('ffmpeg', '-v', 'error', '-i', 'v.mp4', '-f', 'null', '-').stderr
    for n in ('V1.mp4', 'V2.mp4'):
        j, bad = pr(f'{S}/{C}/{n}'); v = [x for x in j.get('streams', []) if x['codec_type'] == 'video']; au = [x for x in j.get('streams', []) if x['codec_type'] == 'audio']; rot = abs(int((v[0].get('side_data_list') or [{}])[0].get('rotation', 0))) if v else 0; wh = (v[0]['width'], v[0]['height']) if v else (0, 0); wh = wh[::-1] if rot in (90, 270) else wh
        ok(f'ضغط المقطع {n}: 720p بصوت وكامل', wh == ((1280, 720) if n[1] == '1' else (720, 1280)) and len(au) == 1 and abs(float(j['format']['duration']) - 12) < .5 and int(j['format']['size']) < s0 * .85 and not bad, f'{s0}->{j.get("format", {}).get("size")} {wh} {bad[:80]} {t}')
    ok('الأصل .mov راح للسلة', not ex(f'{S}/{C}/V2.mov')); js("closeOv();show('trashS');TR.forEach(f=>TSEL[f.id]=true);tRestore()"); upto('TR.length===0'); ok('ترجيع المقاطع الأصلية', ex(f'{S}/{C}/V2.mov') and not ex(f'{S}/{C}/V2.mp4') and int(sh(f'stat -c %s {S}/{C}/V1.mp4')) == s0)
    js("tab('home');needScan('cmp')"); upto('CL.length>1', 30); js("CKEEP=true;CL.forEach(f=>CSEL[f.p]=cOk(f));paintCmp();cmpGo();$('askGo').click()"); time.sleep(3); js('Nx.cancel()'); t = done(); ok('زر الإيقاف يوقف والأصل سليم', 'وقّفنا' in t and ex(f'{S}/{C}/V1.mp4'), t); ok('ما بقى ملفات ناقصة', not sh(f'ls {S}/.MonadhifTrash/tmp').strip()); js("closeOv();loadTrash();show('trashS');TR.forEach(f=>TSEL[f.id]=true);TR.length&&tRestore()"); time.sleep(3)
def pin(s): [js(f"$('vPad').querySelector('[data-k=\"{k}\"]').click()") for k in s]; js("$('vPad').querySelector('.ok').click()"); upto("VSTEP!=='busy'||VOPEN", 60); time.sleep(.5)
def t_vault():
    scan(); js("show('vaultS')"); time.sleep(1); shot('14pin'); pin('24680'); pin('24680'); ok('إنشاء الخزنة', upto('VOPEN', 20)); p, v = f'{S}/{C}/U11.jpg', f'{S}/{C}/V1.mp4'; h, m, hv = md(p), mt(p), md(v)
    js('vPick()'); time.sleep(3); js("PL.forEach(f=>PSEL[f.p]=['U11.jpg','V1.mp4'].includes(base(f.p)));pFoot();vAddGo()"); ok('التخبية', upto("cur==='vaultS'&&VL.length===2", 90)); z = sh(f'cd {S}/.MonadhifVault; ls -la; for f in *.mzv; do head -c 4 $f; echo; grep -c -a -E "ftypisom|U11.jpg|V1.mp4" $f; done'); print(z)
    ok('الأصل اختفى والملفات مشفرة', not ex(p) and not ex(v) and z.count('MZV1') == 2 and re.findall(r'MZV1\s+(\d+)', z) == ['0', '0']); time.sleep(1); sh('screencap -p /data/local/tmp/s.png'); shot('15vault_secure')
    for n, q in (('U11.jpg', "!!document.querySelector('#vwM img')&&document.querySelector('#vwM img').naturalWidth===2000"), ('V1.mp4', "!!document.querySelector('#vwM video')&&document.querySelector('#vwM video').readyState>=1&&document.querySelector('#vwM video').videoWidth===1920")): js(f"$('vPics').querySelectorAll('.pic')[VL.findIndex(f=>f.n==='{n}')].click()"); ok('عرض من داخل الخزنة ' + n, upto(q, 30)); 
    sh('input keyevent 3'); time.sleep(4); ok('تنقفل لحالها لما تطلع وتنمسح النسخة المفتوحة', not sh(f'ls /data/data/{P}/cache/v').strip()); openapp(); ok('مقفلة بعد الرجوع', not js('VOPEN') and '"open":false' in js('Nx.vaultState()'))
    js("tab('home');show('vaultS')"); pin('1111'); ok('الرقم الغلط ما يفتح', not js('VOPEN') and 'غلط' in js("$('vP').textContent")); time.sleep(.5); shot('16wrong'); pin('24680'); ok('الرقم الصح يفتح', upto('VOPEN&&VL.length===2', 20))
    js('vChange()'); pin('24680'); pin('135790'); pin('135790'); time.sleep(2); js("tab('home');show('vaultS')"); time.sleep(1); pin('24680'); a1 = js('VOPEN'); pin('135790'); ok('تغيير الرقم السري', not a1 and upto('VOPEN&&VL.length===2', 20))
    js("tab('home');show('vaultS')"); time.sleep(1); [pin('0000') for _ in range(5)]; ok('قفل بعد ٥ محاولات غلط', 'انتظر' in js("$('vP').textContent"), js("$('vP').textContent"))
    sh(f'pm clear {P}'); sh(f'appops set {P} GET_USAGE_STATS allow'); [sh(f'pm grant {P} android.permission.{q}_EXTERNAL_STORAGE') for q in ('READ', 'WRITE')]; sh(f'pm grant {P} android.permission.POST_NOTIFICATIONS')
    if api >= 30: sh(f'appops set --uid {P} MANAGE_EXTERNAL_STORAGE allow')
    openapp(); js("show('vaultS')"); time.sleep(1); pin('135790'); ok('الخزنة ترجع بعد إعادة التثبيت بنفس الرقم', upto('VOPEN&&VL.length===2', 20)); js('Nx.vaultOut(JSON.stringify(VL.map(f=>f.id)),false)'); upto('VL.length===0', 60); ok('الترجيع مطابق للأصل بالضبط', md(p) == h and md(v) == hv and abs(mt(p) - m) <= 2)
def t_info():
    js("tab('home');show('permS')"); upto('PR&&PR.length>0', 40); time.sleep(1); shot('17perm'); pr = json.loads(js('JSON.stringify(PR.map(a=>[a.pkg,a.cam,a.mic,a.loc]))')); c = [x[0] for x in pr if x[1]]; ok('كشف الصلاحيات يطابق النظام', len(pr) > 0 and all('android.permission.CAMERA: granted=true' in sh(f'dumpsys package {q}') for q in c[:4]), pr[:5])
    js("show('batS')"); time.sleep(.6); shot('18bat'); b = json.loads(js('Nx.battery()')); d = sh('dumpsys battery'); ok('البطارية تطابق النظام', b['lv'] == int(re.search(r'level: (\d+)', d).group(1)) and abs(b['temp'] - int(re.search(r'temperature: (\d+)', d).group(1)) / 10) < .2, b)
    js("show('repS')"); time.sleep(.6); shot('19rep'); scan(); t0 = time.time(); js("tab('storage')"); dt = time.time() - t0; vis = "getComputedStyle($('storage')).display+cur+$('storage').getBoundingClientRect().height+' '+document.visibilityState+' '+getComputedStyle($('home')).display"; v0 = js(vis); time.sleep(1); shot('20storage'); time.sleep(4); shot('20storage_b'); ok('شاشة الملفات ظاهرة', js(vis).startswith('blockstorage') and js(vis).endswith('none'), f'{dt:.2f}s {v0} | {js(vis)}'); ok('رسمة المساحة', js("document.querySelectorAll('#donut circle').length") >= 5 and js('Nx.appsBytes()') > 0, js("$('donut').innerText.replace(/\\n/g,' ')")); js("tab('apps')"); upto('APPS.length>0||$("appList").innerText.includes("ما فيه")', 40); js("document.querySelector('#appSort [data-k=unused]').click()"); time.sleep(.6); shot('21apps'); ok('التطبيقات غير المستخدمة بدون أخطاء', js('USAGE') is True)
def t_old():
    scan(); js("needScan('dups')"); upto("cur==='dupsS'&&" + IDLE, 60); g = js("DGR.some(g=>g.some(f=>base(f.p)==='song.mp3')&&DSEL[g[1].p]&&!DSEL[g[0].p])"); time.sleep(.6); shot('22dups'); ok('المكررة تشتغل مثل أول', g is True); js("tab('home');needScan('large')"); ok('الكبيرة', js("LFILES.some(f=>base(f.p)==='big.zip')")); js("LFILES.forEach(f=>LSEL[f.p]=base(f.p)==='big.zip');paintList();askDelete();$('delHard').click();$('askGo').click()"); t = done(); ok('الحذف النهائي بدون سلة', not ex(f'{S}/Download/big.zip') and js('TR.length') == 0 and '60.0' in t, t)
    js("closeOv();tab('home');needScan('junk')"); time.sleep(1); shot('23junk'); js("askDelete();$('delGo').click()"); t = done(); ok('تنظيف الزايدة', not ex(f'{S}/Pictures/.cache/x.dat') and not ex(f'{S}/Download/up.tmp') and not ex(f'{S}/Documents/OldEmpty') and ex(f'{S}/{C}/B.jpg'), t); r = json.loads(js('Nx.report()')); ok('التقرير يجمع صح', r['months'][-1]['b'] == r['total'] > 60e6 and r['months'][-1]['k'].get('files', 0) == 60 << 20, r['months'][-1]); js("closeOv();show('repS')"); time.sleep(1); shot('24rep')
    js("tab('home');show('settings')"); time.sleep(.5); shot('25set'); js("$('fullSw').click()"); a1 = js("Nx.opt('full')"); js("$('fullSw').click()"); ok('مفاتيح التنبيه', a1 is False and js("Nx.opt('full')") is True); ok('زر الرجوع', js("goBack()") is True and js('cur') == 'home'); ok('بدون أخطاء في الصفحة', js('JSON.stringify(_e)') == '[]', js('JSON.stringify(_e)'))
def t_kill():
    sh(f"mkdir -p {S}/Download/k; cd {S}/Download/k; i=0; while [ $i -lt 400 ]; do echo data$i > f$i.txt; i=$((i+1)); done"); L = json.dumps([f'/storage/emulated/0/Download/k/f{i}.txt' for i in range(400)]); mid = 0
    for w in (.05, .2, .5):
        js(f"Nx.trashPut(JSON.stringify({L}.filter(p=>1)),'files')"); time.sleep(w); sh(f'kill -9 $(pidof {P})'); time.sleep(1); left = int(sh(f'ls {S}/Download/k | wc -l')); mid += 0 < left < 400; openapp(); n = json.loads(js("loadTrash(),JSON.stringify([TR.length,TR.every(f=>f.p.includes('/Download/k/f'))])")); ok(f'قتل التطبيق وسط النقل: ولا ملف ضاع ({w})', left + n[0] == 400 and n[1], f'باقي {left} في السلة {n}'); js("TSEL={};TR.forEach(f=>TSEL[f.id]=true);TR.length&&tRestore()"); upto('(loadTrash(),TR.length===0)', 60); ok('ورجعت كلها سليمة', sh(f'cat {S}/Download/k/f*.txt | sort -u | wc -l').strip() == '400')
    sh(f'rm -r {S}/Download/k'); print('mid', mid); scan(); js("needScan('cmp')"); upto('CL.length>0'); h = {n: md(f'{S}/{C}/{n}') for n in ('A1.jpg', 'B.jpg', 'BIG.jpg')}
    for w in (1.2, 2.0, 2.9):
        js("CKEEP=true;Nx.compress(JSON.stringify(CL.filter(f=>['A1.jpg','B.jpg','BIG.jpg'].includes(base(f.p))).map(f=>f.p)),'i',1,true)"); time.sleep(w); sh(f'kill -9 $(pidof {P})'); time.sleep(1); openapp(); time.sleep(2); js("loadTrash();TSEL={};TR.forEach(f=>TSEL[f.id]=true);TR.length&&tRestore()"); upto('(loadTrash(),TR.length===0)', 60); ok(f'قتل التطبيق وسط الضغط: الأصول سليمة ({w})', all(md(f'{S}/{C}/{n}') == q for n, q in h.items()), sh(f'ls {S}/{C} | tr "\\n" " "')[:150]); scan(); js("needScan('cmp')"); upto('CL.length>0')
def t_bg():
    push(['x.dat']); js(f"Nx.trashPut(JSON.stringify(['/storage/emulated/0/{C}/U12.jpg','/storage/emulated/0/{C}/U13.jpg']),'files')"); done(); js('closeOv();Nz.cleanNow()'); time.sleep(12); ok('التنظيف بالخلفية يشتغل وما يلمس السلة', not ex(f'{S}/Pictures/.cache/x.dat') and js('loadTrash(),TR.length') == 2)
    sh(f'am force-stop {P}'); x = json.loads(sh(f'cat {S}/.MonadhifTrash/index.json')); x[0]['t'] -= 31 * DAY * 1000; json.dump(x, open('i.json', 'w'), ensure_ascii=False); sh(f'cat > {S}/.MonadhifTrash/index.json < /dev/null'); run('adb', 'push', 'i.json', '/data/local/tmp/i.json'); sh(f'cat /data/local/tmp/i.json > {S}/.MonadhifTrash/index.json')
    prefs({'fullAt': '<int name="fullAt" value="1" />', 'repMonth': '<string name="repMonth">2020-01</string>', 'hist': '<string name="hist">{&quot;2020-01&quot;:{&quot;b&quot;:3221225472,&quot;n&quot;:12}}</string>'}); openapp(); time.sleep(3); r = sh(f'cmd jobscheduler run -f {P} 703'); time.sleep(8); n = sh('dumpsys notification --noredact'); open(out + '/notif.txt', 'w').write(r + n[-60000:])
    left = sh(f'ls {S}/.MonadhifTrash'); ok('بعد ٣٠ يوم تنحذف لحالها والباقي يبقى', x[0]['id'] not in left and x[1]['id'] in left); ok('تنبيه امتلاء الذاكرة', 'قربت تمتلي' in n); ok('تقرير الشهر', 'وفّرت 3.0 ج.ب' in n)
    sh(f'rm {S}/.MonadhifTrash/index.json'); js('loadTrash()'); ok('لو ضاع سجل السلة الملفات ما تضيع', js('TR.length') == 1); sh('cmd statusbar expand-notifications'); time.sleep(2); shot('26notif'); sh('cmd statusbar collapse')
for f in (t_home, t_wa, t_sim, t_cimg, t_cvid, t_vault, t_info, t_kill, t_old, t_bg): part(f)
sh(f'am force-stop {P}'); r = run('adb', 'install', '-r', f'{D}/release.apk'); sh(f'am start -W -n {P}/.MainActivity'); time.sleep(6); shot('27release'); ok('نسخة النشر تركب وتفتح', 'Success' in r.stdout and sh(f'pidof {P}').strip() != '', r.stderr[-200:])
open(out + '/exit.txt', 'w').write(sh(f'dumpsys activity exit-info {P}')); l = open(out + '/full.log', errors='replace').read(); i = [x for x in l.splitlines() if 'FATAL EXCEPTION' in x or P in x and ('ANR' in x or 'has died' in x)]; open(out + '/log.txt', 'w').write('\n'.join(x for x in l.splitlines() if re.search(r'Monadhif|AndroidRuntime|FATAL|chromium|Transformer|ExportException', x))[-150000:]); ok('بدون انهيار', not any(f'Process: {P}' in x or f'>>> {P} <<<' in x for x in l.splitlines()), i[:3]); s_ = open(out + '/full.log', errors='replace').read()[-400000:]; open(out + '/full.log', 'w').write(s_); print('\n'.join(res)); print(sum(x.startswith('FAIL') for x in res), 'FAIL of', len(res))
