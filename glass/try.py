#!/usr/bin/env python3
"""يجرّب اللانشر على محاكي: فتح، سحب، بحث، ضبط، ضغطة طويلة، وتشغيل تطبيق."""
import subprocess, sys, time, re, os
api = int(sys.argv[1]); P = 'com.abunawaf.ioslauncher'; D = f'shots/{api}'; os.makedirs(D, exist_ok=True)
bad = []; log = open(f'{D}/log.txt', 'w')
def sh(c, b=False):
    r = subprocess.run(['adb', 'shell', c], capture_output=True, timeout=90).stdout
    return r if b else r.decode('utf8', 'ignore')
def shot(n):
    open(f'{D}/{n}.png', 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=60).stdout)
def ok(n, c):
    print(('OK   ' if c else 'FAIL ') + n, flush=True); log.write(('OK   ' if c else 'FAIL ') + n + '\n'); log.flush()
    if not c: bad.append(n)
def ui():
    for _ in range(4):
        sh('uiautomator dump /sdcard/u.xml'); x = sh('cat /sdcard/u.xml')
        if '<node' in x: return x
        time.sleep(1)
    return ''
def find(t, x=None):
    x = x or ui()
    for m in re.finditer(r'<node [^>]*>', x):
        n = m[0]
        if f'text="{t}"' in n or f'content-desc="{t}"' in n:
            a = list(map(int, re.findall(r'\d+', re.search(r'bounds="([^"]+)"', n)[1]))); return (a[0]+a[2])//2, (a[1]+a[3])//2
def tap(t):
    p = find(t)
    if not p: ok('زر ' + t, False); return False
    sh(f'input tap {p[0]} {p[1]}'); time.sleep(1.3); return True
def swipe(x, y, X, Y, ms=250): sh(f'input swipe {x} {y} {X} {Y} {ms}'); time.sleep(1.5)
def top(): return sh('dumpsys activity activities | grep -m3 -E "ResumedActivity|mResumedActivity"')
def home(): sh('input keyevent KEYCODE_HOME'); time.sleep(1.5)
subprocess.run(['adb', 'root'], capture_output=True); time.sleep(3); subprocess.run(['adb', 'wait-for-device'])
r = subprocess.run(['adb', 'install', '-r', '-g', 'out/glass-launcher.apk'], capture_output=True, text=True); ok('التركيب', 'Success' in r.stdout + r.stderr)
if api >= 33: sh(f'cmd locale set-app-locales {P} --user 0 --locales ar')
else: sh('setprop persist.sys.locale ar-SA; stop; start'); time.sleep(45); subprocess.run(['adb', 'wait-for-device']); time.sleep(10)
if api >= 30: sh('cmd overlay enable-exclusive --category com.android.internal.display.cutout.emulation.hole')
sh('settings put system time_12_24 12; input keyevent 82; wm dismiss-keyguard'); time.sleep(2)
sh('settings put global hide_error_dialogs 1; input keyevent KEYCODE_BACK'); time.sleep(2)
sh('logcat -c'); sh(f'am start -n {P}/.MainActivity'); time.sleep(9)
u = ui()
if 'Pixel Launcher' in u: # رسالة لانشر المحاكي نفسه، مو تطبيقنا
    log.write('أقفلنا رسالة Pixel Launcher\n'); sh('am force-stop com.google.android.apps.nexuslauncher'); time.sleep(2)
    if 'Pixel Launcher' in ui(): tap('Close app')
    sh(f'am start -n {P}/.MainActivity'); time.sleep(4)
shot('00-first')
ok('زر الشاشة الرئيسية ظاهر', bool(find('خلّه الشاشة الرئيسية لجوالك')))
sh(f'cmd role add-role-holder android.app.role.HOME {P}'); sh(f'cmd package set-home-activity {P}/.MainActivity'); home(); time.sleep(2)
ok('صار الشاشة الرئيسية', P in top())
W, H = map(int, re.findall(r'(\d+)x(\d+)', sh('wm size'))[-1])
shot('01-home')
x = ui(); ok('البطارية', bool(find('البطارية', x))); ok('المنبّه', bool(find('المنبّه الجاي', x)))
swipe(W//2, H*6//10, W//2, H*2//10); shot('02-drawer'); ok('كل التطبيقات', bool(find('ابحث في التطبيقات')))
if tap('ابحث في التطبيقات'):
    sh('input text e'); time.sleep(1.5); shot('03-search')
sh('input keyevent KEYCODE_BACK'); time.sleep(1); home(); ok('زر الهوم يرجّع', not find('ابحث في التطبيقات'))
tap('ضبط الزجاج'); shot('04-tune')
tap('مفصول'); tap('زجاجية'); shot('05-tune2')
p = find('نعومة الضباب')
tap('تم'); shot('06-glass-split')
tap('ضبط الزجاج'); tap('كامل'); tap('ملوّنة'); tap('تم'); shot('07-full')
tap('ضبط الزجاج'); tap('عائم'); tap('تم')
tap('ضبط الزجاج'); tap('حقيقية'); time.sleep(2); tap('تم'); shot('07-own'); swipe(W//2, H*6//10, W//2, H*2//10); shot('07-own-drawer'); home()
tap('ضبط الزجاج'); tap('ملوّنة'); time.sleep(2); tap('تم'); shot('07-color'); swipe(W//2, H*6//10, W//2, H*2//10); shot('07-color-drawer'); home()
swipe(W*85//100, H*30//100, W*85//100, H*60//100)
time.sleep(1); shot('08-notif'); s = sh('dumpsys statusbar | grep -i -m5 expand; dumpsys window | grep -m3 mCurrentFocus'); ok('سحب الإشعارات', 'NotificationShade' in s or 'StatusBar' in s)
sh('cmd statusbar collapse'); time.sleep(4)
swipe(W*12//100, H*30//100, W*12//100, H*60//100); time.sleep(2); shot('09-quick'); s = sh('dumpsys window | grep -m3 mCurrentFocus'); ok('سحب الإعدادات السريعة', 'NotificationShade' in s or 'StatusBar' in s)
sh('cmd statusbar collapse'); time.sleep(1); home()
# ضغطة طويلة على أول أيقونة ثم تشغيل تطبيق
x = ui(); names = [m for m in re.findall(r'content-desc="([^"]+)"', x)]; log.write('عناصر: ' + ' | '.join(names) + '\n')
skip = {'ضبط الزجاج', 'بحث', 'الصفحات', 'البطارية', 'المنبّه الجاي', 'افتح الإشعارات', 'افتح الإعدادات السريعة'}
apps = [n for n in names if n not in skip]; ok('فيه تطبيقات بالرئيسية', len(apps) > 4)
if apps:
    a, b = find(apps[0], x); sh(f'input swipe {a} {b} {a} {b} 900'); time.sleep(1.5); shot('10-menu'); ok('قائمة الضغطة الطويلة', bool(find('معلومات التطبيق')))
    home(); sh(f'input tap {a} {b}'); time.sleep(4); shot('11-open'); ok('فتح تطبيق', P not in top()); home(); ok('الرجوع للانشر', P in top())
home(); tap('ضبط الزجاج'); tap('تحقق من التحديث'); time.sleep(6); shot('12-update'); ok('فحص التحديث', bool(find('عندك آخر نسخة'))); tap('تم')
# نملي الرئيسية بأيقونات كثيرة عشان نجرّب الصفحات
F = f'/data/data/{P}/shared_prefs/glass.xml'
subprocess.run(['adb', 'root'], capture_output=True); time.sleep(3); subprocess.run(['adb', 'wait-for-device'])
time.sleep(2); raw = sh(f'cat {F}'); m = re.search(r'(<string name="home">)(.*?)(</string>)', raw, re.S)
if m:
    i = [z for z in re.split(r'&#10;|\n', m[2]) if z]; many = (i * 6)[:44]
    open('g.xml', 'w').write(raw.replace(m[0], m[1] + '&#10;'.join(many) + m[3])); subprocess.run(['adb', 'push', 'g.xml', '/data/local/tmp/g.xml'], capture_output=True)
    sh(f'cat /data/local/tmp/g.xml > {F}; am force-stop {P}'); time.sleep(3); home(); time.sleep(3)
    n0 = len(re.findall('content-desc', ui()))
    swipe(W*20//100, H*55//100, W*85//100, H*55//100); shot('12-page2'); ok('الصفحة الثانية', not find('المنبّه الجاي'))
    swipe(W*20//100, H*55//100, W*85//100, H*55//100); shot('12-page3'); home(); ok('الهوم يرجّع للصفحة الأولى', bool(find('المنبّه الجاي')))
else: ok('ملف الترتيب', False)
sh('cmd battery set level 12; cmd battery unplug' if api >= 30 else 'dumpsys battery set level 12; dumpsys battery unplug'); time.sleep(1.5); shot('13-low'); sh('dumpsys battery reset')
sh(f'am force-stop {P}'); home(); time.sleep(3); ok('يشتغل بعد الإغلاق', P in top()); shot('14-again')
F = f'/data/data/{P}/shared_prefs/glass.xml'
def style(): m = re.search(r'name="iconStyle">(\w+)<', sh(f'cat {F}')); return m and m[1]
sh(f"sed -i '/name=\"ownIcons\"/d; s/name=\"iconStyle\">[a-z]*</name=\"iconStyle\">color</' {F}; am force-stop {P}"); time.sleep(3); home(); time.sleep(4)
ok('الترقية تنقل للأيقونات الحقيقية', style() == 'own'); shot('15-upgraded')
tap('ضبط الزجاج'); tap('ملوّنة'); time.sleep(1); tap('تم'); time.sleep(2); sh(f'am force-stop {P}'); time.sleep(3); home(); time.sleep(3)
ok('اختيار المستخدم يثبت', style() == 'color')
# ---------- حزمة الأيقونات وتغيير الأيقونة ----------
from PIL import Image
PINK, LIME, CYAN = (255, 0, 229), (180, 255, 0), (0, 255, 225)
def has(name, col):
    im = Image.open(f'{D}/{name}.png').convert('RGB'); im.thumbnail((400, 1000), Image.NEAREST)
    return sum(1 for q in im.getdata() if all(abs(i - j) < 14 for i, j in zip(q, col)))
def spot(name, col): # وسط المربّع الملوّن في اللقطة
    im = Image.open(f'{D}/{name}.png').convert('RGB'); w = im.width
    p = [i for i, q in enumerate(im.getdata()) if all(abs(a - b) < 14 for a, b in zip(q, col))]
    return (sorted(i % w for i in p)[len(p)//2], sorted(i // w for i in p)[len(p)//2]) if len(p) > 900 else None
home(); tap('ضبط الزجاج'); shot('20-tune'); tap('حزمة أيقونات'); time.sleep(2); shot('21-packs-none')
ok('بدون حزم: يوضّح للمستخدم', 'ما عندك حزم أيقونات' in ui()); ok('زر المتجر', bool(find('دوّر حزم في المتجر')))
r = subprocess.run(['adb', 'install', '-r', 'out/testpack.apk'], capture_output=True, text=True); ok('تركيب حزمة التجربة', 'Success' in r.stdout + r.stderr); time.sleep(6)
shot('22-packs'); tap('حزمة تجربة'); time.sleep(5); home(); shot('23-pack-home')
ok('اختيار الحزمة ينحفظ', style() == 'pack'); ok('أيقونة الإعدادات من الحزمة', has('23-pack-home', PINK) > 150)
if has('23-pack-home', LIME) <= 150: swipe(W//2, H*6//10, W//2, H*2//10); shot('23-pack-drawer'); home(); ok('الاتصال ياخذ أيقونة نفس الوظيفة', has('23-pack-drawer', LIME) > 150)
else: ok('الاتصال ياخذ أيقونة نفس الوظيفة', True)
sh(f'am force-stop {P}'); time.sleep(3); home(); time.sleep(5); shot('24-pack-again'); ok('الحزمة تثبت بعد الإغلاق', has('24-pack-again', PINK) > 150)
Image.new('RGB', (300, 300), CYAN).save('abunawaf-test.png'); sh('mkdir -p /sdcard/Pictures')
subprocess.run(['adb', 'push', 'abunawaf-test.png', '/sdcard/Pictures/abunawaf-test.png'], capture_output=True)
sh('am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/abunawaf-test.png'); sh('content call --method scan_volume --uri content://media --arg external_primary'); time.sleep(3)
x = ui(); a0 = next((n for n in re.findall(r'content-desc="([^"]+)"', x) if n not in skip), None); a, b = find(a0, x)
sh(f'input swipe {a} {b} {a} {b} 900'); time.sleep(1.5); shot('25-menu')
if tap('غيّر الأيقونة'):
    time.sleep(4); shot('26-picker'); x = ui(); q = spot('26-picker', CYAN)
    if not q: # نفتح مجلد الصور من القائمة الجانبية
        for t in ('Show roots', 'إظهار الجذور', 'عرض الجذور'):
            if find(t, x): tap(t); break
        time.sleep(1); shot('26-roots')
        for t in ('Images', 'الصور'):
            if find(t): tap(t); break
        time.sleep(2)
        if find('Pictures'): tap('Pictures'); time.sleep(2)
        shot('26-picker2'); q = spot('26-picker2', CYAN)
    ok('الصورة ظاهرة في مستعرض الملفات', bool(q))
    if q:
        sh(f'input tap {q[0]} {q[1]}'); time.sleep(4); shot('27-custom-menu')
        ok('الأيقونة الجديدة ظاهرة', has('27-custom-menu', CYAN) > 150); home(); shot('28-custom-home'); ok('الأيقونة تغيّرت في الرئيسية', has('28-custom-home', CYAN) > 150)
        sh(f'am force-stop {P}'); time.sleep(3); home(); time.sleep(5); shot('29-custom-again'); ok('الأيقونة تثبت بعد الإغلاق', has('29-custom-again', CYAN) > 150)
        sh(f'input swipe {a} {b} {a} {b} 900'); time.sleep(1.5); tap('رجّع أيقونته الأصلية'); time.sleep(3); home(); shot('30-reset'); ok('ترجع الأصلية', has('30-reset', CYAN) < 20)
home(); subprocess.run(['adb', 'uninstall', 'com.abunawaf.testpack'], capture_output=True); time.sleep(7); shot('31-pack-gone')
ok('حذف الحزمة يرجّع الأيقونات الحقيقية', style() == 'own' and has('31-pack-gone', PINK) < 20)
c = sh('logcat -d -b crash'); e = sh(f'logcat -d | grep -E "AndroidRuntime|{P}" | tail -60')
ok('بدون أعطال', P not in c); ok('بدون تعليق', f'ANR in {P}' not in sh('logcat -d')); open(f'{D}/crash.txt', 'w').write(c + '\n----\n' + e)
g = sh(f'dumpsys gfxinfo {P} | head -40'); open(f'{D}/gfx.txt', 'w').write(g)
print('النتيجة:', 'كله تمام' if not bad else 'فشل: ' + '، '.join(bad)); sys.exit(1 if bad else 0)
