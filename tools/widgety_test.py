#!/usr/bin/env python3
"""تجربة ويدجتي على جوال وهمي: كل الأشكال الجديدة والقديمة، والمعرض، وزر الإضافة"""
import subprocess, sys, time, os, re
apk, out = sys.argv[1], sys.argv[2]; os.makedirs(out, exist_ok=True); P = 'sa.abunawaf.widgety.test'; res = []
def sh(c, t=120): return subprocess.run(['adb', 'shell', c], capture_output=True, text=True, timeout=t).stdout
def ok(n, c): res.append(('PASS' if c else 'FAIL') + ' ' + n); print(res[-1], flush=True); open(out + '/results.txt', 'w').write('\n'.join(res))
def shot(n): open(f'{out}/{n}.png', 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=60).stdout)
api = int(sh('getprop ro.build.version.sdk'))
print(subprocess.run(['adb', 'install', '-r', '-g', apk], capture_output=True, text=True).stdout)
sh('setprop persist.sys.timezone Asia/Riyadh; settings put global auto_time_zone 0; service call alarm 3 s16 Asia/Riyadh'); sh('cmd alarm set-timezone Asia/Riyadh')
sh(f'appwidget grantbind --package {P} --user 0'); sh('logcat -c'); sh('wm dismiss-keyguard')
def host(name, n, th='glass'):
    sh('logcat -c'); sh(f'am force-stop {P}'); sh(f'am start -W -n {P}/sa.abunawaf.shell.TestHost --es n {n} --es th {th} --es run R{name}')
    for _ in range(45):
        time.sleep(1); l = sh('logcat -d -s WTEST Widgety AndroidRuntime')
        if f'DONE R{name}' in l: break
    shot(name); open(f'{out}/{name}.log', 'w').write(l + sh('logcat -d *:W | grep -i -E "widget|RemoteViews|inflate" | tail -60'))
    k = len(n.split('-')); g = l.count(f'R{name} OK '); ok(f'{name}: {g}/{k}', g == k and f'R{name} BAD' not in l and 'BINDFAIL' not in l and 'FATAL' not in l and ' E Widgety' not in l)
for a in [('a1','1-2-3-4-5-6'),('a2','7-8-9-10-11'),('a3','12-13-14-15'),('a4','16-17-20-21-18'),('a5','19-22-23-26-27'),('a6','24-25-29'),('a7','28-39'),('g1','30-31-32-33-37-38'),('g2','34-35-36-39'),('g3','40'),
          ('l1','30-31-32-33-37-38','light'),('l2','34-35-36-39','light'),('d1','30-31-32-33-37-38','dark'),('d2','34-35-36-39','dark'),('old1','o0-o1-o2-o3'),('old2','o4-o5-o6-o7'),('old3','o8-o9')]:
    try: host(*a)
    except Exception as e: ok(a[0] + ' ' + repr(e), False)

# الموسيقى: أغنية وهمية، ونضغط الأزرار الثلاثة فعليًا
sh(f'cmd notification allow_listener {P}/sa.abunawaf.shell.MediaListener'); time.sleep(2)
sh('logcat -c'); sh(f'am force-stop {P}'); time.sleep(1); sh(f'am start -W -n {P}/sa.abunawaf.shell.TestHost --es n 39-34 --es th glass --ez music true'); time.sleep(14); shot('music')
D = int(re.search(r'(\d+)\s*$', sh('wm density').strip()).group(1)) / 160; W = int(re.search(r'(\d+)x', sh('wm size')).group(1)) / D
s = min((W - 20) / 824, 172 / 400); ox = 10 + ((W - 20) - 824 * s) / 2; oy = 28 + (172 - 400 * s) / 2
for n, x in (('prev', 128), ('pause', 258), ('next', 384)): sh(f'input tap {int((ox + x * s) * D)} {int((oy + 311 * s) * D)}'); time.sleep(3)
shot('music2'); l = sh('logcat -d -s WTEST'); [ok('زر الموسيقى ' + n, 'CMD ' + n in l) for n in ('prev', 'pause', 'next')]

# الموقع: بدون إذن، ثم مع الإذن ومكان وهمي (المدينة)، ثم نقفل الموقع ونتأكد ما يرجع للرياض
import json, urllib.request, websocket
def cdp():
    pid = sh(f'pidof {P}').split()[0]; subprocess.run(['adb', 'forward', 'tcp:9333', f'localabstract:webview_devtools_remote_{pid}'])
    pg = [q for q in json.load(urllib.request.urlopen('http://127.0.0.1:9333/json')) if q.get('type') == 'page'][0]
    return websocket.create_connection(pg['webSocketDebuggerUrl'], suppress_origin=True, timeout=30)
ws = None; N = [0]
def js(e):
    N[0] += 1; ws.send(json.dumps({'id': N[0], 'method': 'Runtime.evaluate', 'params': {'expression': e, 'returnByValue': True, 'userGesture': True}}))
    while True:
        r = json.loads(ws.recv())
        if r.get('id') == N[0]: return r['result'].get('result', {}).get('value')
def openapp(w=8):
    global ws; sh(f'am force-stop {P}'); sh(f'monkey -p {P} -c android.intent.category.LAUNCHER 1'); time.sleep(w); ws = cdp()
def upto(e, t=45):
    for _ in range(t):
        if js(e): return True
        time.sleep(1)
    return False
def loc(v):
    if api < 30: sh('settings put secure location_providers_allowed ' + ('+gps' if v else '-gps')); sh('settings put secure location_providers_allowed -network')
    else: sh('settings put secure location_mode ' + ('3' if v else '0')); sh('cmd location set-location-enabled ' + ('true' if v else 'false'))
def geo(): [subprocess.run(['adb', 'emu', 'geo', 'fix', '39.61', '24.47'], capture_output=True) for _ in range(3)]
prefs = lambda: subprocess.run(['adb', 'shell', f'run-as {P} cat shared_prefs/wg.xml'], capture_output=True, text=True).stdout
sh(f'pm clear {P}'); sh(f'appwidget grantbind --package {P} --user 0'); [sh(f'pm revoke {P} android.permission.ACCESS_{q}_LOCATION') for q in ('FINE', 'COARSE')]
loc(True); geo()
openapp(9); shot('loc_ask'); x = sh('uiautomator dump /sdcard/u.xml; cat /sdcard/u.xml')
hit = re.search(r'<node [^>]*(?:permission_allow_foreground_only_button|permission_allow_button)[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x); ok('يطلع طلب إذن الموقع أول مرة', hit is not None)
if hit: a, b, c, d = map(int, hit.groups()); sh(f'input tap {(a+c)//2} {(b+d)//2}')
for _ in range(25): geo(); time.sleep(1); 
r = upto("document.getElementById('locB').dataset.k==='ok'"); print('أول مكان', js("localStorage.getItem('me')"))
js("document.getElementById('locB').click()"); [(geo(), time.sleep(1)) for _ in range(12)]; r = r and upto("document.getElementById('locB').dataset.k==='ok'"); shot('loc_ok'); nm = js("document.getElementById('locT').textContent"); print('المكان', nm); open(out + '/loc.txt', 'w').write(str(nm) + '\n' + str(js("localStorage.getItem('me')")))
ok(f'بعد الموافقة وزر «حدّث موقعي» المكان صح ({nm})', r and nm not in (None, 'الرياض') and '"lat":"24.47"' in (js("localStorage.getItem('me')") or ''))
la = json.loads(js("localStorage.getItem('me')") or '{}').get('lat', 'x')
time.sleep(3); ok('الويدجتات أخذت نفس المكان', la in prefs() and 'الرياض' not in prefs())
loc(False); openapp(12); r = upto("document.getElementById('locB').dataset.k==='off'", 20); shot('loc_off')
ok('الموقع مقفل: يبقى على مكانك وما يرجع للرياض', r and js("document.getElementById('locT').textContent") == nm and la in prefs() and 'الرياض' not in prefs())
loc(True)
[sh(f'pm revoke {P} android.permission.ACCESS_{q}_LOCATION') for q in ('FINE', 'COARSE')]; openapp(10); r = upto("document.getElementById('locB').dataset.k==='perm'", 20); shot('loc_perm'); open(out + '/perm.txt', 'w').write(str(js("WG.locState()+document.querySelector('.loc').innerText+document.getElementById('locB').dataset.k")) + sh(f'dumpsys package {P} | grep LOCATION')); ok('الإذن مسحوب: يبقى على مكانك ويوضح السبب', r and js("document.getElementById('locT').textContent") == nm)
[sh(f'pm grant {P} android.permission.ACCESS_{q}_LOCATION') for q in ('FINE', 'COARSE')]

# التطبيق نفسه: المعرض وزر «أضف» وتغيير اللون
sh('logcat -c'); geo(); openapp(15); shot('app1')
tot = 0
for k in ('an', 'di', 'wx', 'ca', 'al', 'ip'): tot += js(f"document.querySelector('.tabs [data-k={k}]').click();document.querySelectorAll('.ni').length") or 0
time.sleep(1); ok(f'المعرض فيه 40 شكل ({tot})', tot == 40)
ok('الصور كلها ظاهرة', js("[...document.querySelectorAll('.ni img')].every(i=>i.naturalWidth>0)"))
ok('الويدجتات القديمة وأزرارها باقية', js("document.querySelectorAll('[data-pin]').length") >= 7 and js("!!document.getElementById('glassBtn')&&!!document.querySelector('.cus')"))
js("[...document.querySelectorAll('.ipc .chip')][2].click()"); ok('تغيير اللون ينحفظ', js('WG.getIp()') == 'dark'); js("[...document.querySelectorAll('.ipc .chip')][0].click()")
def pinned(): return re.findall(r'provider=ProviderId\{user:0,[^}]*widgety[^}]*Nk\$N(\d+)', sh('dumpsys appwidget').split('Hosts:')[0].split('Widgets:')[-1])
def tap(txt):
    sh('uiautomator dump /sdcard/u.xml'); x = sh('cat /sdcard/u.xml')
    for m in re.finditer(r'<node [^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x):
        if any(f'"{q}"'.lower() in m.group(0).lower() for q in txt):
            a, b, c, d = map(int, m.groups()); sh(f'input tap {(a+c)//2} {(b+d)//2}'); return True
    open(out + '/ui.xml', 'w').write(x); return False
for n in (30, 34):
    js(f"document.querySelector('[data-n=\"{n}\"]').click()"); time.sleep(5); shot(f'pin{n}'); ok(f'رسالة الإضافة للشكل {n}', tap(['Add automatically']) or tap(['Add to home screen'])); time.sleep(4)
sh('input keyevent 3'); time.sleep(7); shot('home'); x = sh('uiautomator dump /sdcard/u.xml; cat /sdcard/u.xml'); open(out + '/homeui.xml', 'w').write(x)
sh('input swipe 900 1000 100 1000 200'); time.sleep(3); shot('home2'); x += sh('uiautomator dump /sdcard/u.xml; cat /sdcard/u.xml'); open(out + '/homeui.xml', 'w').write(x); ok('الويدجتان على الشاشة الرئيسية', x.count('widgety.test:id/art"') >= 2)
l = sh('logcat -d *:E'); open(out + '/err.log', 'w').write(l[-60000:]); ok('بدون انهيار', f'Process: {P}' not in l and ' E Widgety' not in sh('logcat -d -s Widgety'))
