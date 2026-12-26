#!/usr/bin/env python3
"""تجربة على المحاكي: نرسل للتطبيق رسائل حقيقية مسجّلة من سماعات ونشوف النافذة • برمجة أبو نواف"""
import subprocess, sys, time, re, os, io, xml.etree.ElementTree as ET
from PIL import Image
API = int(sys.argv[1]); OUT = f"shots/{API}"; os.makedirs(OUT, exist_ok=True)
PKG = "com.abunawaf.samaati"; fails = []
def sh(*a, t=90, b=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t).stdout
    except subprocess.TimeoutExpired: r = b""
    return r if b else r.decode("utf8", "replace")
def shot(n):
    d = sh("exec-out", "screencap", "-p", b=True)
    if d: Image.open(io.BytesIO(d)).convert("RGB").save(f"{OUT}/{n}.jpg", quality=85)
def nodes():
    for _ in range(3):
        sh("shell", "uiautomator", "dump", "/sdcard/u.xml")
        try: return [n.attrib for n in ET.fromstring(sh("exec-out", "cat", "/sdcard/u.xml")).iter("node")]
        except ET.ParseError: time.sleep(1)
    return []
def find(t):
    for n in nodes():
        if t in n.get("text", "") or t in n.get("content-desc", ""): return n
def tap(t, w=10):
    end = time.time() + w
    while time.time() < end:
        n = find(t)
        if n:
            a = list(map(int, re.findall(r"\d+", n["bounds"]))); sh("shell", "input", "tap", str((a[0]+a[2])//2), str((a[1]+a[3])//2)); time.sleep(1.5); return True
        time.sleep(1)
    return False
def ok(n, c, extra=""):
    l = ("OK   " if c else "FAIL ") + n + " " + str(extra); print(l, flush=True); open(f"{OUT}/steps.txt", "a").write(l + "\n")
    if not c: fails.append(n); shot(f"fail-{len(fails)}")
def pop(): return any(w in sh("shell", "dumpsys", "window", "windows") for w in ("سماعتي}", "سماعتي paused", " سماعتي"))
def calm():
    """لانشر المحاكي يعلّق أحيانًا: نقفل رسالته. لو تطبيقنا هو اللي علّق نحسبها فشل"""
    for _ in range(4):
        n = find("isn't responding")
        if not n: return
        if "سماعتي" in n["text"]: ok("بدون رسالة تعليق", False); return
        tap("Wait", 3) or tap("Close app", 3); time.sleep(2)
W, H = 0, 0
def done():
    """زر تمام: النافذة فوق التطبيقات وما يشوفها uiautomator، فنضغط مكانه"""
    global W, H
    if not W: W, H = map(int, re.findall(r"\d+", sh("shell", "wm", "size"))[-2:])
    sh("shell", "input", "tap", str(W // 2), str(int(H * (.914 if API >= 30 else .875)))); return True
def until(f, want=True, s=8):
    end = time.time() + s
    while time.time() < end:
        if bool(f()) == want: return True
        time.sleep(.4)
    return False
def send(h, rssi=-50): sh("shell", "am", "broadcast", "-f", "0x10000000", "-n", PKG + "/.TestReceiver", "-a", PKG + ".TEST", "--es", "hex", h.replace(" ", ""), "--ei", "rssi", str(rssi))
PRO = "07 19 01 0E 20 54 AA B5 31 00 00 E0 0C A7 8A 60 4B D3 7D F4 60 4F 2C 73 E9 A7 F4"
SHUT = PRO.replace("B5 31", "B5 39")
LOW = "07 19 01 14 20 55 28 F9 51 00 04 20 50 03 CA D5 C9 AC 0F FA 84 78 94 5A 4D DF F5"

sh("wait-for-device"); time.sleep(35); W, H = map(int, re.findall(r"\d+", sh("shell", "wm", "size"))[-2:]); sh("logcat", "-c"); sh("shell", "settings", "put", "global", "hide_error_dialogs", "1")
sh("install", "-r", "out/samaati.apk", t=200)
sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(4); calm(); shot("1-first"); ok("يفتح", find("سماعتي")); ok("يعرض الخطوات الناقصة", find("خطوات"))
for p in ("BLUETOOTH_SCAN", "BLUETOOTH_CONNECT", "POST_NOTIFICATIONS", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "ACCESS_BACKGROUND_LOCATION"): sh("shell", "pm", "grant", PKG, "android.permission." + p)
sh("shell", "appops", "set", PKG, "SYSTEM_ALERT_WINDOW", "allow"); sh("shell", "dumpsys", "deviceidle", "whitelist", "+" + PKG); sh("shell", "svc", "bluetooth", "enable"); time.sleep(5)
sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(4); calm(); shot("2-ready")
s = sh("shell", "dumpsys", "activity", "services", PKG); ok("الخدمة شغالة", "isForeground=true" in s)
open(f"{OUT}/bt.txt", "w").write(s + sh("shell", "dumpsys", "bluetooth_manager")[-20000:])
down = lambda: (sh("shell", "input", "swipe", "500", "1500", "500", "700", "300"), time.sleep(1))
ok("زر التجربة", tap("جرّب النافذة", 2) or (down() and tap("جرّب النافذة", 5))); time.sleep(1.5); shot("3-demo"); ok("نافذة التجربة", pop()); ok("تتقفل بزر تمام", done() and until(pop, False))
sh("shell", "input", "keyevent", "3"); time.sleep(2)
send(PRO); ok("تطلع فوق الشاشة الرئيسية", until(pop)); time.sleep(1.6); shot("4-open"); d = sh("shell", "dumpsys", "notification", "--noredact"); ok("الأرقام صحيحة", "اليسار 100% • اليمين 100% • العلبة 50%" in d)
send(SHUT); ok("تنزل إذا تقفلت العلبة", until(pop, False))
send(PRO, -90); time.sleep(1.5); ok("تتجاهل السماعة البعيدة", not pop())
send(PRO); ok("تطلع مرة ثانية", until(pop)); time.sleep(1); ok("تقفيل", done() and until(pop, False)); send(PRO); time.sleep(1.5); ok("ما ترجع بعد ما يقفلها", not pop())
send(SHUT); time.sleep(9); sh("shell", "cmd", "uimode", "night", "yes"); time.sleep(3)
send(LOW); ok("الوضع الداكن", until(pop)); time.sleep(1.6); shot("5-dark"); ok("تتقفل من نفسها", until(pop, False, 20))
sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(4); shot("6-main-dark"); sh("shell", "input", "swipe", "500", "600", "500", "1700", "300"); time.sleep(1); ok("الشاشة تعرض السماعة", find("AirPods Pro 2"))
sh("shell", "cmd", "uimode", "night", "no"); time.sleep(3); shot("7-main-light")
sh("shell", "input", "swipe", "500", "1500", "500", "500", "300"); time.sleep(1); shot("8-bottom"); ok("الإصدار والحقوق", find("برمجة أبو نواف"))
# --- الأشكال والألوان ---
sh("shell", "input", "swipe", "500", "600", "500", "1700", "300"); time.sleep(1)
ok("شاشة الأشكال", tap("غيّر الشكل واللون") and find("شكل كلاسيك")); shot("10-looks")
ok("اختيار لون", tap("لون وردي")); time.sleep(1); shot("11-pink")
def scroll(): sh("shell", "input", "swipe", str(W//2), str(int(H*.88)), str(W//2), str(int(H*.62)), "300"); time.sleep(1)
for k in ("ساق طويلة", "حبّة", "قرص", "ساق مسطّحة", "شفافة", "رياضية", "مشبك مفتوح", "فوق الراس", "جوهرة", "قطّة", "قلب"):
    hit = False
    for _ in range(6):
        if tap("شكل " + k, 1): hit = True; break
        scroll()
    ok("شكل " + k, hit and any("شكل " + k in n.get("content-desc", "") and n.get("selected") == "true" for n in nodes()))
    if k in ("شفافة", "فوق الراس", "قلب"): shot("12-" + str(len(k)) + k[:1])
ok("يرجع", tap("تم", 5)); time.sleep(1); shot("13-main-heart")
# --- المميزات ---
def bcast(*e): sh("shell", "am", "broadcast", "-n", PKG + "/.TestReceiver", "-a", PKG + ".TEST", *e)
def down(): sh("shell", "input", "swipe", str(W//2), str(int(H*.8)), str(W//2), str(int(H*.45)), "300"); time.sleep(1)
def seek(t, n=7):
    for _ in range(n):
        n = find(t)
        # تحت شريط الجوال ما ينضغط: ننزل الصفحة أول
        if n and int(re.findall(r"\d+", n["bounds"])[3]) < H * .92 and tap(t, 1): return True
        down()
    return tap(t, 1)
send("07 19 01 14 20 2B 29 8F 01 00 04 0F 26 1A C4 2B FA 2F B9 B6 08 CD 60 CB DF 75 AB"); time.sleep(2); n = sh("shell", "dumpsys", "notification", "--noredact"); ok("تنبيه الشحن الضعيف", "شحن السماعة ضعيف" in n and "اليمين 20%" in n)
shot("19-low"); ok("ما يشغل صوت وهي في الأذن", seek("وين سماعتي") and seek("شغّل الصوت", 2) and not find("ملبوسة")); tap("تم")
time.sleep(13); send(PRO); time.sleep(2); hit = pop(); done() if hit else None; until(pop, False); n = sh("shell", "dumpsys", "notification", "--noredact"); ok("تنبيه اكتمال الشحن", "اكتمل شحن السماعة" in n)
now = int(time.time()*1000); rows = []
for d in range(45, -1, -1):
    life = 5.2 if d > 25 else 4.4
    for i in range(8):
        at = now - d*86400000 - (8-i)*1800000 - 3600000*2
        v = max(0, round((100 - i*50/life)/10)*10); rows.append(f"{at},{v},{max(0, v-(10 if i > 3 else 0))},{90 - d%5*10},1")
    rows.append(f"{now - d*86400000 - 3600000},100,100,{80 - d%5*10},0")
for k in range(0, len(rows), 60): bcast("--es", "log", "'" + ";".join(rows[k:k+60]) + "'")
time.sleep(1)
ok("سجل الشحن", seek("سجل الشحن") and find("كم تجلس معك")); shot("20-log-day"); ok("الأسبوع", tap("أسبوع")); shot("21-log-week"); ok("حساب مدة السماعة", find("حوالي 4")); ok("صحة البطارية", seek("صحة البطارية", 2) and (find("ضعفت شوي") or find("ما تغيّرت"))); tap("تم")
ok("وين سماعتي", seek("وين سماعتي") and find("آخر مكان لها")); shot("22-find")
sh("shell", "settings", "put", "secure", "location_mode", "3"); sh("emu", "geo", "fix", "39.61", "24.47"); ok("حفظ المكان", tap("احفظ مكانها")); time.sleep(2); [sh("emu", "geo", "fix", f"39.61{i}", "24.47") or time.sleep(1) for i in range(5)]; ok("المكان مشغّل", any(n.get("checked") == "true" for n in nodes())); end = time.time() + 40; k = 0
while time.time() < end and not find("افتحه في الخريطة"): k += 1; sh("emu", "geo", "fix", f"39.62{k%10}", "24.47")
if not find("افتحه في الخريطة"): print(sh("shell", "dumpsys", "location")[:6000])
ok("انحفظ المكان", find("افتحه في الخريطة")); shot("23-find-on"); ok("الصوت يحذر أول", seek("شغّل الصوت", 2) and find("ملبوسة")); shot("24-ring-ask"); tap("مو ملبوسة، شغّل") or tap("شغّل"); time.sleep(1); shot("25-ring"); tap("تم")
ok("المميزات", seek("المميزات") and find("التنبيهات")); time.sleep(1); shot("26-features"); tap("نطق الشحن"); time.sleep(4); shot("27-voice")
CLOSE = {"زجاجية": done, "ملء الشاشة": lambda: sh("shell", "input", "tap", str(W//2), "0") and None}
for i, k in enumerate(("زجاجية", "صغيرة فوق", "ملء الشاشة", "من تحت")):
    hit = seek("الشكل " + k); up = until(pop); time.sleep(1.8); shot(f"3{i}-style"); ok("نافذة " + k, hit and up)
    if k in ("زجاجية", "من تحت"): done()
    ok("تتقفل " + k, until(pop, False, 16))
for k in ("تكبير", "ارتداد", "ظهور", "انزلاق"): hit = seek("الحركة " + k); up = until(pop); time.sleep(1.2); done(); ok("حركة " + k, hit and up and until(pop, False, 16))
for k in ("قطرة", "وتر", "جرس"): ok("نغمة " + k, seek("النغمة " + k)); time.sleep(1.5)
ok("خانة الاسم", seek("اكتب اسمك")); sh("shell", "input", "text", "AbuNawaf"); sh("shell", "input", "keyevent", "4"); time.sleep(1.5); shot("40-name"); ok("الاسم انكتب", find("AbuNawaf"))
ok("زر الويدجت", seek("أضف الويدجت")); time.sleep(2); shot("41-widget-ask")
ok("الويدجت انضاف", any(tap(b, 3) for b in ("Add automatically", "ADD AUTOMATICALLY", "Add to home screen", "Add"))); time.sleep(2)
sh("shell", "input", "keyevent", "3"); time.sleep(2)
for _ in range(3):
    if find("آخر قراءة"): break
    sh("shell", "input", "swipe", str(int(W*.85)), str(H//2), str(int(W*.1)), str(H//2), "200"); time.sleep(1.5)
shot("42-widget"); ok("الويدجت يعرض الشحن", find("آخر قراءة") and find("اليسار"))
sh("shell", "input", "swipe", str(W//2), str(int(H*.85)), str(W//2), str(int(H*.2)), "250"); time.sleep(2.5); shot("43-icon")
sh("shell", "input", "keyevent", "3"); time.sleep(12)
sh("shell", "am", "broadcast", "-n", PKG + "/.TestReceiver", "-a", PKG + ".TEST", "--es", "connect", "Buds", "--ei", "battery", "70"); ok("سماعة عادية عند الاتصال", until(pop)); time.sleep(1.6); shot("9-single"); done()
# --- يشيل السماعة من أذنه والصوت شغّال ---
BOTH = "07 19 01 14 20 2B 9A 8F 01 00 04 0F 26 1A C4 2B"; ONE = BOTH.replace("20 2B", "20 23")
def tones(): return [l.split("SamaatiTone: ")[-1].strip() for l in sh("logcat", "-d", "-s", "SamaatiTone:I").splitlines() if "SamaatiTone: " in l][MARK:]
MARK = 0
def twice(h): send(h, -88); send(h, -88)
time.sleep(12); until(pop, False)
for kind, p, q in (("key", "key-pause", "key-play"), ("focus", "focus-pause", "focus-play")):
    MARK = 0; MARK = len(tones()); bcast("--es", "tone", kind); time.sleep(1.5); twice(BOTH); time.sleep(.8)
    ok(f"ما يوقف وهي في الأذن {kind}", not any("pause" in x for x in tones()), tones())
    twice(ONE); ok(f"يوقف إذا شالها {kind}", until(lambda: any(p in x for x in tones()), True, 6), tones())
    time.sleep(1); twice(BOTH); ok(f"يكمل إذا رجعها {kind}", until(lambda: any(q in x for x in tones()), True, 6), tones())
# --- يرجّعها في العلبة ثم يطلّعها ---
link = lambda: bcast("--es", "connect", "Buds", "--ei", "battery", "70"); has = lambda w: any(w in x for x in tones())
MARK = 0; MARK = len(tones()); bcast("--es", "tone", "key"); time.sleep(4); bcast("--ez", "gone", "true")
ok("رجّعها في العلبة: يوقف", until(lambda: has("key-pause"), True, 8), tones()); time.sleep(3); link(); ok("طلّعها: يكمل", until(lambda: has("key-play"), True, 8), tones())
time.sleep(3); MARK = 0; MARK = len(tones()); bcast("--ez", "gone", "true"); until(lambda: has("key-pause"), True, 8); time.sleep(4); bcast("--es", "tone", "focus"); time.sleep(5); MARK = 0; MARK = len(tones()); link(); time.sleep(4); ok("شغّل شي بنفسه: ما نتدخل", not tones(), tones())
time.sleep(1); until(pop, False, 14)
sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(2); send(BOTH, -88); ok("السطر اللي يوضح", seek("المميزات") and until(lambda: find("السماعتين في أذنك"), True, 10)); shot("50-worn"); tap("تم"); sh("shell", "input", "keyevent", "3"); time.sleep(1)
sh("shell", "input", "keyevent", "26"); time.sleep(2); sh("shell", "input", "keyevent", "224"); sh("shell", "wm", "dismiss-keyguard"); time.sleep(3)
s = sh("shell", "dumpsys", "activity", "services", PKG); ok("الخدمة باقية بعد قفل الشاشة", "isForeground=true" in s)
sh("shell", "am", "force-stop", PKG); sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(4); calm(); sh("shell", "input", "keyevent", "3"); time.sleep(2)
up = False
for i in range(3):
    send(PRO); up = until(pop, True, 5)
    if up: print("المحاولة", i + 1); break
ok("النافذة بالشكل المختار بعد إعادة التشغيل", up); time.sleep(1.8); shot("14-popup-heart")
log = sh("logcat", "-d"); L = log.split("\n"); [print("\n".join(L[i:i+14])) for i, x in enumerate(L) if "FATAL EXCEPTION" in x]; open(f"{OUT}/log.txt", "w").write("\n".join(x for x in log.split("\n") if "AndroidRuntime" in x or PKG in x or "BtGatt" in x)[-40000:])
ok("بدون انهيار", f"Process: {PKG}" not in log); ok("بدون تعليق", f"ANR in {PKG}" not in log)
open(f"{OUT}/result.txt", "w").write("PASS" if not fails else "FAIL: " + " | ".join(fails)); sys.exit(1 if fails else 0)
