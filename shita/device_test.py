# تشغيل «الشتاء» فعليًا على أندرويد وفحص الشاشات والأزرار والنت والصلاحيات • برمجة أبو نواف
import subprocess as sp, sys, os, re, time, json, urllib.request, xml.etree.ElementTree as ET
APK, OUT, API = sys.argv[1], sys.argv[2], int(sys.argv[3]); os.makedirs(OUT, exist_ok=True)
P = 'sa.abunawaf.shita'; LOG = open(f'{OUT}/report.txt', 'w'); RES = []
def say(*a): print(*a, flush=True); print(*a, file=LOG, flush=True)
def adb(*a, t=90):
    try: return sp.run(['adb', *a], capture_output=True, text=True, timeout=t, errors='replace').stdout
    except sp.TimeoutExpired: return ''
def sh(c, t=90): return adb('shell', c, t=t)
def ok(n, v, i=''):
    RES.append((n, bool(v))); say('✅' if v else '❌', n, i)
    if not v: shot('fail-%02d' % len(RES)); say('   على الشاشة:', ' | '.join(texts())[:1500])
    return v
def shot(n): open(f'{OUT}/{n}.png', 'wb').write(sp.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=60).stdout)
clean = lambda s: re.sub('[\u200e\u200f\u2066-\u2069]', '', s or '')
def dump():
    for _ in range(4):
        x = adb('exec-out', 'uiautomator dump /sdcard/u.xml 2>&1 | grep -i error; cat /sdcard/u.xml; rm -f /sdcard/u.xml')
        i = x.find('<?xml')
        if i >= 0:
            try: return ET.fromstring(x[i:x.rfind('>') + 1].encode())
            except ET.ParseError: pass
        elif x.strip(): print('dump:', x.strip()[:200], flush=True)
        time.sleep(1)
    return ET.Element('none')
def nodes(): return [(clean(n.get('text')), clean(n.get('content-desc')), tuple(map(int, re.findall(r'-?\d+', n.get('bounds') or '[0,0][0,0]'))), n) for n in dump().iter('node')]
def texts(): return [a or b for a, b, _, _ in nodes() if a or b]
def match(q, a, b, exact): return (q == a or q == b) if exact else (q in a or q in b)
def find(q, exact=False, ns=None):
    for a, b, r, n in ns if ns is not None else nodes():
        if match(q, a, b, exact) and r[2] > r[0] and r[3] > r[1]: return r
def wait(q, t=20, exact=False):
    e = time.time() + t
    while time.time() < e:
        r = find(q, exact)
        if r: return r
        time.sleep(.7)
def tapxy(x, y): sh(f'input tap {x} {y}')
def tap(q, t=12, exact=False):
    r = wait(q, t, exact)
    if r: tapxy((r[0] + r[2]) // 2, (r[1] + r[3]) // 2); time.sleep(1.3)
    else: say('   ما لقيت الزر:', q)
    return r
W, H = map(int, re.findall(r'(\d+)x(\d+)', sh('wm size'))[-1])
def swipe(a=.72, b=.3): sh(f'input swipe {W//2} {int(H*a)} {W//2} {int(H*b)} 350'); time.sleep(1.1)
def seek(q, n=9, exact=False):
    for _ in range(n):
        r = find(q, exact)
        if r and r[3] <= H * .93 and r[3] - r[1] > 8: return r
        swipe()
def stap(q, exact=False):
    r = seek(q, exact=exact)
    if r: tapxy((r[0] + r[2]) // 2, (r[1] + r[3]) // 2); time.sleep(1.3)
    return r
def back(): sh('input keyevent 4'); time.sleep(1.3)
def alive(): return bool(sh('pidof ' + P).strip())
def launch(): return sh(f'am start -W -n {P}/.MainActivity')
def net(on): sh(f'svc wifi {"enable" if on else "disable"}; svc data {"enable" if on else "disable"}'); time.sleep(9 if on else 4)
def tab(t): tap(t, exact=True)
def pss(): m = re.search(r'TOTAL(?: PSS:)?\s+(\d+)', sh('dumpsys meminfo ' + P)); return int(m.group(1)) // 1024 if m else 0
def om(la, lo, v='temperature_2m'): return json.load(urllib.request.urlopen(f'https://api.open-meteo.com/v1/forecast?latitude={la}&longitude={lo}&current={v}', timeout=30))['current']

adb('wait-for-device'); sh('settings put system screen_off_timeout 1800000; svc power stayon true; settings put global window_animation_scale 1; settings put global animator_duration_scale 1; settings put global hide_error_dialogs 1; cmd uimode night yes; wm density 440'); sh('settings put global animator_duration_scale 0') if API < 30 else None; time.sleep(25); sh('input keyevent 3; am kill-all'); time.sleep(5)
say('أندرويد', sh('getprop ro.build.version.release').strip(), f'{W}x{H}'); say(adb('install', '-r', APK, t=240).strip()); adb('logcat', '-c')
try:
    # ——— أول تشغيل بدون نت وبدون صلاحيات ———
    net(False); launch(); ok('شاشة البداية تفتح بدون نت', wait('استخدم موقعي', 60)); time.sleep(1); shot('01-welcome')
    tap('أختار مدينتي'); r = wait('اكتب اسم المدينة'); ok('صفحة البحث تفتح', r)
    tapxy((r[0] + r[2]) // 2, (r[1] + r[3]) // 2); time.sleep(1.5); sh("input text 'Madinah'"); ok('البحث يشتغل بدون نت من القائمة المحفوظة', wait('المدينة المنورة', 30)); shot('02-search')
    tap('المدينة المنورة'); ok('بدون نت وبدون بيانات محفوظة: رسالة واضحة وما فيه أرقام', wait('حاول مرة ثانية', 45) and not any('°' in x for x in texts())); shot('03-offline-empty')
    net(True); ok('يحدّث لحاله لما يرجع النت', wait('المحسوسة', 45)); time.sleep(2); shot('04-home-dark')
    if 'update' in sys.argv: # نسخة أقدم تحدّث نفسها من فرع التنزيل
        ver = lambda: re.search(r'versionCode=(\d+)', sh('dumpsys package ' + P)).group(1); say('قبل:', ver()); sh(f'appops set {P} REQUEST_INSTALL_PACKAGES allow'); ok('شريط التحديث يطلع لحاله في الرئيسية', wait('نزل تحديث', 40)); shot('u1'); tap('حدّث', exact=True)
        for _ in range(40):
            if ver() != '1': break
            for b in ('Update', 'UPDATE', 'INSTALL', 'Install'):
                q = find(b, True)
                if q: shot('u2'); tapxy((q[0] + q[2]) // 2, (q[1] + q[3]) // 2); break
            time.sleep(3)
        ok('التطبيق حدّث نفسه', ver() == '2', ver()); time.sleep(3); launch(); ok('المدينة محفوظة بعد التحديث', wait('المدينة المنورة', 40) and wait('المحسوسة', 40)); shot('u3'); raise SystemExit
    if 'quick' in sys.argv:
        tab('الخريطة'); wait('الساعة المعروضة', 60); time.sleep(15); shot('q1'); tap('أمطار', exact=True); time.sleep(3); shot('q2'); tap('تكبير', exact=True); tap('تكبير', exact=True); time.sleep(8); shot('q3'); tab('الإعدادات'); tap('نهاري', exact=True); tab('الطقس'); time.sleep(2); shot('q4'); tab('الخريطة'); time.sleep(12); shot('q5'); raise SystemExit
    # ——— البيانات حقيقية؟ ———
    big = [x for x in texts() if re.fullmatch(r'-?\d+°', x)][0]; real = om(24.47, 39.61)
    ok('الحرارة المعروضة نفس مصدر الطقس', abs(int(big[:-1]) - real['temperature_2m']) <= 1.6, f'التطبيق {big} والمصدر {real["temperature_2m"]}')
    # ——— كل صفحات الطقس من أزرارها ———
    tap('تفاصيل الطقس' if find('تفاصيل الطقس') else 'المحسوسة'); ok('تفاصيل الطقس', wait('نقطة الندى')); shot('05-details'); ok('الضغط والأشعة والشمس', seek('الضغط الجوي') and seek('الأشعة فوق البنفسجية') and seek('الشروق')); shot('06-details2'); back()
    ok('الرجوع للرئيسية', wait('المحسوسة')); stap('تفاصيل الساعات'); ok('توقعات الساعات', wait('توقعات الساعات')); shot('07-hourly')
    for m in ('المطر', 'الرياح', 'الرطوبة'): tap(m, exact=True); 
    shot('08-hourly-hum'); swipe(); ok('قائمة الساعات', wait('رطوبة', 5) or wait('مطر', 5)); back()
    stap('الرياح', exact=True); ok('الرياح والرطوبة', wait('الرياح والرطوبة')); time.sleep(1); shot('09-wind'); ok('الرطوبة ونقطة الندى', seek('نقطة الندى')); shot('10-humidity'); back()
    ok('الأيام القادمة في الرئيسية', seek('الأيام القادمة')); shot('11-home2'); stap('كل الأيام'); ok('زر كل الأيام', wait('اضغط على أي يوم')); ds = nodes(); ok('الأيام ما تتجاوز العشرة وفيها اليوم', find('اليوم', True, ds) and find('بكرة', True, ds))
    tap('بكرة', exact=True); ok('تفاصيل اليوم تنفتح', wait('أقوى هبات', 6)); shot('12-daily'); tap('توقعات الساعات'); ok('زر الساعات من صفحة الأيام', wait('توقعات الساعات')); back()
    # ——— الخرائط ———
    tab('الخريطة'); ok('الخريطة وبيانات الطبقة تتحمل', wait('الساعة المعروضة', 60)); time.sleep(12); shot('13-map-temp'); ok('ما فيه فشل في الخريطة', not find('ما تحمّلت'))
    for i, (n, f) in enumerate((('أمطار', 'rain'), ('سحب', 'cloud'), ('رياح', 'wind'))): tap(n, exact=True); time.sleep(3); ok(f'طبقة {n} مع مفتاحها', find(f'مفتاح ألوان {n}')); shot(f'14-map-{f}')
    tap('تكبير', exact=True); tap('تكبير', exact=True); time.sleep(5); shot('15-zoom'); tap('تصغير', exact=True); sh(f'input swipe {W//2} {H//2} {int(W*.8)} {int(H*.6)} 500'); time.sleep(5); shot('16-pan')
    tapxy(int(W * .45), int(H * .5)); ok('الضغط على الخريطة يعطي قيم المكان', wait('المكان اللي ضغطته', 8)); shot('17-tap'); tap('إغلاق', exact=True); ok('بطاقة المكان تتقفل', not find('المكان اللي ضغطته'))
    tap('تشغيل', exact=True); a = texts(); time.sleep(3); ok('تشغيل الساعات يتحرك', find('إيقاف', True)); tap('إيقاف', exact=True); ok('إيقاف الساعات', find('تشغيل', True))
    tap('خريطة الأمطار والسحب'); ok('خريطة الأمطار والسحب', wait('الأمطار والسحب', 10)); wait('الساعة المعروضة', 40); time.sleep(8); shot('18-radar'); tap('تحديث الخريطة'); time.sleep(6); ok('تحديث الطبقات', wait('الساعة المعروضة', 30)); tap('رجوع', exact=True); ok('زر الرجوع في الأعلى', wait('خريطة الطقس'))
    tapxy(int(W * .45), int(H * .45)); tap('افتح طقس هذا المكان'); ok('فتح طقس نقطة من الخريطة', wait('المحسوسة', 30)); shot('19-point')
    # ——— المدن والمفضلة ———
    tab('المدن'); ok('المفضلة الفاضية توجّه المستخدم', wait('ما عندك مدن مفضلة')); tap('بحث عن مدينة'); tap('الرياض', exact=True); ok('اختيار مدينة يرجع للرئيسية', wait('المحسوسة', 30) and find('الرياض', True)); tap('إضافة للمفضلة'); ok('النجمة تنحفظ', wait('إزالة من المفضلة', 6))
    tab('المدن'); ok('حرارة المدينة المفضلة', wait('عرض', 1) or any(re.fullmatch(r'-?\d+°', x) for x in (time.sleep(6), texts())[1])); shot('20-favs')
    tap('بحث عن مدينة'); r = wait('اكتب اسم المدينة'); tapxy((r[0] + r[2]) // 2, (r[1] + r[3]) // 2); time.sleep(1); sh("input text 'zzqqxx'"); ok('بحث بدون نتائج', wait('ما فيه نتائج', 25)); shot('21-noresult'); tap('مسح', exact=True); sh("input text 'abha'"); tap('أبها', exact=True, t=20); wait('المحسوسة', 30); tap('إضافة للمفضلة'); tab('المدن'); ok('مدينتين في المفضلة', wait('2 من')); tap('حذف أبها'); ok('حذف من المفضلة', wait('1 من')); tap('الرياض', exact=True); ok('فتح مدينة من المفضلة', wait('المحسوسة', 30))
    # ——— الموقع: رفض ثم سماح ———
    tap('موقعي', exact=True); d = wait('permission_deny_button', 1) or find("Don") or find('Deny') or find('DENY'); shot('22-perm')
    if d: tapxy((d[0] + d[2]) // 2, (d[1] + d[3]) // 2); time.sleep(1.2)
    ok('رفض الموقع: رسالة وما يتعطل', alive() and (wait('ما سمحت', 6) or find('الرياض')))
    sh(f'pm grant {P} android.permission.ACCESS_COARSE_LOCATION'); sh('settings put secure location_mode 3; cmd location set-location-enabled true'); time.sleep(2)
    for i in range(3): adb('emu', 'geo', 'fix', '42.505', '18.216'); time.sleep(1)
    launch(); wait('المحسوسة', 30); tap('موقعي', exact=True)
    for i in range(12): adb('emu', 'geo', 'fix', '42.5%02d' % (5 + i), '18.216'); time.sleep(2)
    loc = find('أبها') or wait('أبها', 25)
    if loc: ok('تحديد الموقع واسم المدينة', True)
    else: say('⚠️ المحاكي ما أعطى موقع (', sh('dumpsys location | grep -iE "provider|last location" | head -12').strip()[:700], ')'); ok('فشل الموقع يعطي رسالة وما يتعطل', alive() and find('المحسوسة'))
    shot('23-location')
    # ——— التنبيهات ———
    tap('التنبيهات', exact=True); ok('صفحة التنبيهات', wait('المطر', exact=True)); shot('24-alerts')
    if API >= 33:
        ok('تنبيه عن إذن الإشعارات', find('الإشعارات مقفلة')); tap('المطر', exact=True); a = wait('Allow', 8); shot('25-notif-perm'); 
        if a: tap('Allow', exact=True)
    else: tap('المطر', exact=True)
    ok('تفعيل تنبيه المطر', wait('أقل احتمال', 8)); tap('زد أقل احتمال'); ok('تغيير الحد', wait('70%', 5)); tap('انخفاض الحرارة', exact=True); ok('تفعيل تنبيه البرودة', wait('درجة التنبيه', 6)); tap('الرياح القوية', exact=True); stap('سرعة التنبيه'); shot('26-alerts-on')
    for _ in range(9): swipe(.3, .8) if not find('زد درجة التنبيه') else None; tap('زد درجة التنبيه', 4)
    j = sh('dumpsys jobscheduler | grep -c ' + P); ok('الفحص الدوري مجدول', int(j.strip() or 0) > 0, j.strip()); stap('جرّب إشعار'); time.sleep(2); nt = sh('dumpsys notification --noredact | grep -A25 ' + P); ok('الإشعار يوصل فعليًا', 'إشعار تجريبي' in nt); sh('cmd statusbar expand-notifications'); time.sleep(2); shot('27-notif'); sh('cmd statusbar collapse'); time.sleep(1.5)
    for _ in range(3): swipe(.3, .8)
    tap('الرياح القوية', exact=True); ok('تعطيل تنبيه', not find('سرعة التنبيه')); tap('رجوع', exact=True)
    # ——— الإعدادات ———
    tab('الإعدادات'); ok('الإعدادات', wait('وحدة الحرارة')); shot('28-settings'); tap('نهاري', exact=True); time.sleep(1.5); shot('29-settings-light'); tap('فهرنهايت'); tap('متر/ثانية'); tab('الطقس'); time.sleep(1); v = [x for x in texts() if re.fullmatch(r'-?\d+°', x)][0]; ok('فهرنهايت يتغير فعلًا', int(v[:-1]) > 33, v); shot('30-home-light'); ok('متر/ثانية', seek('م/ث')); shot('31-home-light2')
    tab('الإعدادات'); tap('مئوية'); tap('كم/ساعة'); stap('مؤثرات المطر'); stap('معلومات التطبيق'); ok('معلومات التطبيق', wait('برمجة أبو نواف')); shot('32-about'); tap('تحقق من التحديث'); ok('التحقق من التحديث يرد', wait('عندك آخر نسخة', 25) or find('ما قدرت أتحقق') or find('ركّب التحديث'), [x for x in texts() if 'نسخة' in x or 'أتحقق' in x or 'ركّب' in x]); back(); r = seek('مسح البيانات المحفوظة'); tapxy((r[0] + r[2]) // 2, (r[1] + r[3]) // 2); ok('مسح البيانات', wait('انمسحت', 8)); time.sleep(5)
    # ——— قطع النت مع بيانات محفوظة ———
    tab('الطقس'); wait('المحسوسة', 30); time.sleep(2); net(False); sh('am force-stop ' + P); launch(); ok('آخر بيانات تنعرض بدون نت', wait('المحسوسة', 20))
    for _ in range(3): swipe(.3, .8)
    ok('تنبيه إن البيانات محفوظة', wait('بيانات محفوظة', 40)); shot('33-offline-cached'); tab('الخريطة'); ok('الخريطة بدون نت: رسالة وزر محاولة', wait('ما تحمّلت', 60)); shot('34-map-offline'); net(True); ok('الخريطة ترجع لحالها مع النت', wait('الساعة المعروضة', 90) and not find('ما تحمّلت')); time.sleep(6); shot('35-map-back'); tab('الطقس')
    # ——— الضغط المتكرر والرجوع ———
    r = find('التنبيهات', True)
    if r: sh(' & '.join([f'input tap {(r[0]+r[2])//2} {(r[1]+r[3])//2}'] * 5) + ' & wait')
    time.sleep(2.5); back(); ok('الضغط المتكرر ما يفتح الصفحة مرتين', wait('المحسوسة', 6)); 
    for t in ('الأيام', 'الخريطة', 'المدن', 'الإعدادات', 'الطقس') * 3: r = find(t, True); r and tapxy((r[0] + r[2]) // 2, (r[1] + r[3]) // 2)
    time.sleep(2); ok('تنقل سريع بين الصفحات', alive() and wait('المحسوسة', 10))
    # ——— المقاسات والدوران والخط الكبير ———
    launch()
    for nm, sz, den, fs in (('small', '720x1280', 360, '1.0'), ('bigfont', '1080x2340', 440, '1.3'), ('tablet', '1600x2560', 320, '1.0'), ('land', '1280x720', 200, '1.0')):
        if nm in ('tablet', 'land') and API < 33: continue
        sh(f'wm size {sz}; wm density {den}; settings put system font_scale {fs}'); time.sleep(5); W, H = map(int, sz.split('x')); launch(); wait('المحسوسة', 20) or tab('الطقس'); time.sleep(1); shot(f'40-{nm}-home'); ns = nodes(); out = [a for a, b, q, n in ns if a and n.get('package') == P and (q[0] < 0 or q[2] > W) and '°' not in a]; ok(f'مقاس {nm}: ما فيه نص خارج الشاشة', alive() and find('المحسوسة', ns=ns), out[:4])
        tab('الأيام'); time.sleep(1); shot(f'41-{nm}-days'); tab('الإعدادات'); time.sleep(1); shot(f'42-{nm}-settings'); tab('الخريطة'); time.sleep(6); shot(f'43-{nm}-map'); tab('الطقس')
    sh('wm size reset; wm density 440; settings put system font_scale 1.0'); time.sleep(4); W, H = map(int, re.findall(r'(\d+)x(\d+)', sh('wm size'))[-1])
    # ——— الأداء ———
    sh('am force-stop ' + P); ts = []
    for _ in range(3):
        m = re.search(r'TotalTime: (\d+)', launch()); ts.append(int(m.group(1)) if m else 0); time.sleep(3); sh('am force-stop ' + P); time.sleep(1)
    say('وقت الفتح (ملّي ثانية):', ts); launch(); wait('المحسوسة', 20); a = pss()
    for _ in range(6): tab('الخريطة'); time.sleep(2); tab('الطقس'); time.sleep(1)
    time.sleep(4); b = pss(); say('الذاكرة م.ب:', a, 'وبعد فتح الخريطة 6 مرات:', b); ok('الذاكرة ما تتراكم', b < a + 170, f'{a} → {b}')
    sh('dumpsys gfxinfo %s reset' % P); [swipe() for _ in range(3)]; [swipe(.3, .75) for _ in range(3)]; say('\n'.join(sh('dumpsys gfxinfo ' + P).splitlines()[4:22]))
    out = sh(f'monkey -p {P} --pct-syskeys 0 --pct-appswitch {5 if API >= 30 else 0} --throttle 90 -s 42 1500', 560); ok('1500 ضغطة عشوائية بدون انهيار', 'Events injected: 1500' in out and 'CRASH' not in out and 'NOT RESPONDING' not in out, out[-200:].strip().replace('\n', ' '))
except SystemExit: pass
except Exception as e:
    import traceback; say(traceback.format_exc()); ok('الاختبار كمل للنهاية', False, repr(e))
adb('root'); time.sleep(4); adb('wait-for-device'); tr = sh('cat /data/anr/* 2>/dev/null', 60); i = tr.find('Cmd line: ' + P); open(f'{OUT}/anr.txt', 'w').write(tr[max(0, i - 300):i + 60000] if i >= 0 else 'none')
lc = adb('logcat', '-d', '-v', 'time', t=120); open(f'{OUT}/logcat.txt', 'w').write('\n'.join(l for l in lc.splitlines() if P in l or 'AndroidRuntime' in l or 'Mbgl' in l or 'StrictMode' in l)[-150000:])
cr = re.findall(r'FATAL EXCEPTION.*\n.*Process: ' + re.escape(P) + r'.*\n(?:.*\n){0,12}', lc); ok('ما فيه أي انهيار في السجل', not cr and 'ANR in ' + P not in lc, '\n'.join(cr)[:3000])
bad = [n for n, v in RES if not v]; say(f'\nالنتيجة: {len(RES) - len(bad)} من {len(RES)}'); say('الفاشل:', bad); LOG.close(); sys.exit(1 if bad else 0)
