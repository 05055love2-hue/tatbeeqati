# تشغيل «حمّل» فعليًا على محاكي أندرويد وتجربة التحميل • برمجة أبو نواف
import subprocess as sp, sys, os, json, time, urllib.request, websocket
APK, OUT = sys.argv[1], sys.argv[2]; os.makedirs(OUT, exist_ok=True)
P = 'sa.abunawaf.hammil.test'; LOG = open(OUT + '/report.txt', 'w'); BAD = []
def say(*a): print(*a, flush=True); print(*a, file=LOG, flush=True)
def adb(*a, t=90):
    try: return sp.run(['adb', *a], capture_output=True, text=True, timeout=t, errors='replace').stdout
    except sp.TimeoutExpired: return ''
def sh(c, t=90): return adb('shell', c, t=t)
def ok(n, v, i='', must=True):
    if must and not v: BAD.append(n)
    say('✅' if v else ('❌' if must else '⚠️'), n, i)
def shot(n): open(f'{OUT}/{n}.png', 'wb').write(sp.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=60).stdout)
class Page:
    def __init__(s):
        s.n = 0; s.errs = []
        for _ in range(40):
            pid = sh('pidof ' + P).strip().split(' ')[0]
            if pid:
                adb('forward', 'tcp:9333', 'localabstract:webview_devtools_remote_' + pid)
                try:
                    L = [x for x in json.load(urllib.request.urlopen('http://127.0.0.1:9333/json', timeout=5)) if 'appassets' in x.get('url', '')]
                    if L: s.ws = websocket.create_connection(L[0]['webSocketDebuggerUrl'].replace('localhost', '127.0.0.1'), timeout=90, suppress_origin=True); break
                except Exception: pass
            time.sleep(1)
        else: raise RuntimeError('no page')
        s.cmd('Runtime.enable')
    def cmd(s, m, **k):
        s.n += 1; me = s.n; s.ws.send(json.dumps({'id': me, 'method': m, 'params': k}))
        while True:
            r = json.loads(s.ws.recv())
            if r.get('method') == 'Runtime.exceptionThrown': s.errs.append(json.dumps(r['params'])[:400])
            if r.get('id') == me: return r.get('result', {})
    def js(s, e):
        try: return s.cmd('Runtime.evaluate', expression=e, returnByValue=True).get('result', {}).get('value')
        except Exception as x:
            say('⚠️ انقطعت الصفحة:', repr(x)[:120], 'pid', sh('pidof ' + P).strip()); shot('lost-%d' % s.n)
            say(adb('logcat', '-b', 'crash', '-d', '-t', '60')[-4000:]); say(sh("dumpsys activity exit-info " + P)[:2500])
            say(sh("logcat -d -t 4000 | grep -iE 'lowmemorykiller|hammil|chromium.*(crash|fatal)|WebViewZygote|Process .*died|am_kill|Killing' | tail -40")); open(OUT + '/logcat-lost.txt', 'w').write(adb('logcat', '-d', '-t', '4000'))
            sh(f'am start -W -n {P}/sa.abunawaf.shell.MainActivity'); time.sleep(6); s.__init__(); return s.cmd('Runtime.evaluate', expression=e, returnByValue=True).get('result', {}).get('value')
def jobs(): return json.loads(pg.js('Dl.jobs()') or '[]')
def wait(before, t=300):
    e = time.time() + t; mx = 0
    while time.time() < e:
        J = [j for j in jobs() if j['id'] not in before]
        if J:
            mx = max(mx, J[0]['progress'])
            if J[0]['state'] not in ('queued', 'running'): J[0]['mx'] = mx; return J[0]
        time.sleep(1)
    return {'state': 'timeout', 'title': '', 'err': '', 'raw': '', 'size': 0, 'mime': ''}
def info(j): return {k: j.get(k) for k in ('state', 'title', 'mime', 'size', 'err')}, (j.get('raw') or '')[-300:]
say(adb('install', '-r', '-g', APK, t=240).strip()); adb('logcat', '-c')
api = int(sh('getprop ro.build.version.sdk') or 0); say('SDK', api)
sh(f'am start -W -n {P}/sa.abunawaf.shell.MainActivity'); time.sleep(10); pg = Page(); shot('1-home')
ok('المحرك موصول', pg.js('ENG') is True)
def share(u): sh(f"am start -n {P}/sa.abunawaf.shell.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '{u}'")
# محرك التحميل كامل: فيديو وصوت من موقع عام
AR = 'https://archive.org/details/BigBuckBunny_124'
b = {j['id'] for j in jobs()}; pg.js(f"Dl.start('{AR}','video','480','')"); time.sleep(1); pg.js('drawJobs()'); time.sleep(25); shot('2-running')
j = wait(b, 600); ok('المحرك ينزّل فيديو', j['state'] == 'done' and j['mime'] == 'video/mp4' and j['size'] > 100000, info(j))
b = {j['id'] for j in jobs()}; pg.js("Dl.start('https://www.tiktok.com/@scout2015/video/6718335390845095173','audio','720','')")
j = wait(b); ok('تيك توك صوت عن طريق المحرك', j['state'] == 'done', info(j), False)
# ملف مباشر + إلغاء
MP4 = 'https://archive.org/download/BigBuckBunny_124/Content/big_buck_bunny_720p_surround.mp4'
b = {j['id'] for j in jobs()}; pg.js(f"Dl.start('{MP4}','file','','تجربة إلغاء')"); st = ''
for _ in range(100):
    N = [j for j in jobs() if j['id'] not in b]
    if N and N[0]['state'] == 'running': st = N[0]; pg.js(f"Dl.cancel('{N[0]['id']}')"); break
    time.sleep(.05)
time.sleep(5); N = [j for j in jobs() if j['id'] not in b]
ok('الإلغاء يشتغل', N and N[0]['state'] == 'canceled' and not N[0]['uri'], (st and st['progress'], N and (N[0]['state'], N[0]['progress'], N[0]['size'])))
# يوتيوب عن طريق زر المشاركة، مثل ما يسوي المستخدم
b = {j['id'] for j in jobs()}; share('https://youtu.be/aqz-KE-bpKQ'); time.sleep(9); shot('3-youtube')
ok('بطاقة يوتيوب تطلع من المشاركة', pg.js("document.querySelector('#res.show')&&document.querySelectorAll('#qual button').length===4&&$('opts').innerText"), pg.js("$('au').textContent+' | '+$('msg').textContent"))
pg.js("document.querySelector('#opts .main').click()"); j = wait(b, 400); shot('4-youtube-end'); ok('يوتيوب ينزل', j['state'] == 'done', info(j), False)
b = {j['id'] for j in jobs()}; pg.js("Dl.start('https://www.youtube.com/watch?v=jNQXAC9IVRw','audio','','')"); j = wait(b); ok('يوتيوب صوت', j['state'] == 'done', info(j), False)
# سناب
for u in [x for x in os.environ.get('SNAPS', '').split() if x]:
    b = {j['id'] for j in jobs()}; share(u); time.sleep(12); shot('5-snap-' + str(len(b)))
    t = pg.js("$('msg').textContent+' | '+$('au').textContent+' | '+$('opts').innerText.replace(/\\n/g,' ')"); say('سناب', u, t)
    pg.js("var _b=document.querySelector('#res.show #opts .opt:nth-child(2)')||document.querySelector('#res.show #opts .main');_b&&_b.click()")
    j = wait(b, 120); ok('سناب ينزل', j['state'] == 'done' and j['mime'] == 'video/mp4', (u, info(j)))
ok('فك الرابط المختصر', 'youtube.com/watch' in (pg.js("Dl.resolve('https://youtu.be/jNQXAC9IVRw')") or ''))
for u, must in (('https://snapchat.com/t/pZyerWaY', False), ('https://www.snapchat.com/@djkhaled305', False)):
    b = {j['id'] for j in jobs()}; share(u); time.sleep(5); shot('8-browse-%d' % len(b))
    for _ in range(40):
        m = pg.js("$('msg').textContent") or ''
        if '...' not in m: break
        time.sleep(1)
    time.sleep(2); shot('9-story-%d' % len(b)); say('قصة', u, m, '|', pg.js("$('au').textContent+' | '+$('opts').innerText.replace(/\\n/g,' ').slice(0,300)"))
    ok('قصة سناب: تنزل أو يوضح إن سناب رفض', 'لقيته' in m or 'ما عادت موجودة' in m or 'ما يسمح' in m, m)
    if 'ما يسمح' in m: continue
    pg.js("var _v=[...document.querySelectorAll('#res.show #opts .opt')];(_v.find(x=>/🎬/.test(x.innerText))||_v[0]||{click(){}}).click()"); j = wait(b, 90); ok('سنابة من قصة عامة', j['state'] == 'done', (u, info(j)), must)
# التيك توك القديم ما تأثر
share('https://www.tiktok.com/@scout2015/video/6718335390845095173'); time.sleep(12); shot('6-tiktok'); ok('التيك توك مثل قبل', pg.js("!!document.querySelector('#res.show')&&$('nowm').style.display===''&&!$('qual').classList.contains('show')"), pg.js("$('msg').textContent"), False)
pg.js("$('res').classList.remove('show');scrollTo(0,600)"); time.sleep(1); shot('7-list')
say('الملفات:', sh('ls -la /sdcard/DCIM/حمّل /sdcard/Music/حمّل')); ok('ما فيه أخطاء في الصفحة', not pg.errs, pg.errs[:3])
ok('التطبيق ما طاح', 'FATAL EXCEPTION' not in adb('logcat', '-d')); open(OUT + '/logcat.txt', 'w').write(adb('logcat', '-d', '-t', '3000'))
say('النتيجة:', 'كل الأساسيات نجحت' if not BAD else 'فشل: ' + ' ، '.join(BAD)); sys.exit(1 if BAD else 0)
