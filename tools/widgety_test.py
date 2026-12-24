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
    sh('logcat -c'); sh(f'am force-stop {P}'); sh(f'am start -W -n {P}/sa.abunawaf.shell.TestHost --es n {n} --es th {th}')
    for _ in range(30):
        time.sleep(1); l = sh('logcat -d -s WTEST Widgety AndroidRuntime')
        if 'DONE' in l: break
    shot(name); open(f'{out}/{name}.log', 'w').write(l + sh('logcat -d *:W | grep -i -E "widget|RemoteViews|inflate" | tail -60'))
    k = len(n.split('-')); ok(f'{name}: {l.count("OK .")+l.count("OK sa.")}/{k}', 'BAD' not in l and 'BINDFAIL' not in l and 'FATAL' not in l and ' E Widgety' not in l and l.count('OK ') == k)
for a in [('a1','1-2-3-4-5-6'),('a2','7-8-9-10-11'),('a3','12-13-14-15'),('a4','16-17-20-21-18'),('a5','19-22-23-26-27'),('a6','24-25-29'),('a7','28-39'),('g1','30-31-32-33-37-38'),('g2','34-35-36-39'),('g3','40'),
          ('l1','30-31-32-33-37-38','light'),('l2','34-35-36-39','light'),('d1','30-31-32-33-37-38','dark'),('d2','34-35-36-39','dark'),('old1','o0-o1-o2-o3'),('old2','o4-o5-o6-o7'),('old3','o8-o9')]:
    try: host(*a)
    except Exception as e: ok(a[0] + ' ' + repr(e), False)
sh('logcat -c'); sh(f'am force-stop {P}'); sh(f'monkey -p {P} -c android.intent.category.LAUNCHER 1'); time.sleep(14); shot('app1')
def tap(txt):
    sh('uiautomator dump /sdcard/u.xml'); x = sh('cat /sdcard/u.xml')
    for m in re.finditer(r'<node [^>]*?(?:text|content-desc)="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x):
        if any(q in m.group(0) for q in txt):
            a, b, c, d = map(int, m.groups()[1:]); sh(f'input tap {(a+c)//2} {(b+d)//2}'); return True
    return False
x = sh('uiautomator dump /sdcard/u.xml; cat /sdcard/u.xml'); open(out + '/ui.xml', 'w').write(x)
ok('المعرض الجديد ظاهر', 'أشكال جديدة' in x and 'ستايل الآيفون' in x)
t = tap(['أضف الساعة', 'أضف']); time.sleep(4); shot('pin1'); ok('زر «أضف» يشتغل', t)
sh('uiautomator dump /sdcard/u.xml'); y = sh('cat /sdcard/u.xml'); ok('طلعت رسالة الإضافة', re.search(r'(?i)add (automatically|to home)|إضافة', y) is not None and P not in re.findall(r'package="([^"]+)"', y)[:1])
tap(['Add automatically', 'Add to home', 'ADD AUTOMATICALLY', 'إضافة تلقائ']); time.sleep(3); sh('input keyevent 3'); time.sleep(5); shot('home')
ok('الويدجت على الشاشة الرئيسية', 'Nk$N30' in sh('dumpsys appwidget'))
sh(f'monkey -p {P} -c android.intent.category.LAUNCHER 1'); time.sleep(6)
sh('input swipe 500 1700 500 700 300'); time.sleep(2); shot('app2')
l = sh('logcat -d *:E'); open(out + '/err.log', 'w').write(l[-60000:]); ok('بدون انهيار', f'Process: {P}' not in l)
subprocess.run(['adb', 'pull', '/sdcard/u.xml', out], capture_output=True)
