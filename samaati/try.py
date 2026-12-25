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
def send(h, rssi=-50): sh("shell", "am", "broadcast", "-n", PKG + "/.TestReceiver", "-a", PKG + ".TEST", "--es", "hex", h.replace(" ", ""), "--ei", "rssi", str(rssi))
PRO = "07 19 01 0E 20 54 AA B5 31 00 00 E0 0C A7 8A 60 4B D3 7D F4 60 4F 2C 73 E9 A7 F4"
SHUT = PRO.replace("B5 31", "B5 39")
LOW = "07 19 01 14 20 55 28 F9 51 00 04 20 50 03 CA D5 C9 AC 0F FA 84 78 94 5A 4D DF F5"

sh("wait-for-device"); time.sleep(35); sh("logcat", "-c"); sh("shell", "settings", "put", "global", "hide_error_dialogs", "1")
sh("install", "-r", "out/samaati.apk", t=200)
sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(4); calm(); shot("1-first"); ok("يفتح", find("سماعتي")); ok("يعرض الخطوات الناقصة", find("خطوات"))
for p in ("BLUETOOTH_SCAN", "BLUETOOTH_CONNECT", "POST_NOTIFICATIONS", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "ACCESS_BACKGROUND_LOCATION"): sh("shell", "pm", "grant", PKG, "android.permission." + p)
sh("shell", "appops", "set", PKG, "SYSTEM_ALERT_WINDOW", "allow"); sh("shell", "dumpsys", "deviceidle", "whitelist", "+" + PKG); sh("shell", "svc", "bluetooth", "enable"); time.sleep(5)
sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(4); calm(); shot("2-ready")
s = sh("shell", "dumpsys", "activity", "services", PKG); ok("الخدمة شغالة", "isForeground=true" in s)
open(f"{OUT}/bt.txt", "w").write(s + sh("shell", "dumpsys", "bluetooth_manager")[-20000:])
ok("زر التجربة", tap("جرّب النافذة")); time.sleep(1.5); shot("3-demo"); ok("نافذة التجربة", pop()); ok("تتقفل بزر تمام", done() and until(pop, False))
sh("shell", "input", "keyevent", "3"); time.sleep(2)
send(PRO); ok("تطلع فوق الشاشة الرئيسية", until(pop)); time.sleep(1.6); shot("4-open"); d = sh("shell", "dumpsys", "notification", "--noredact"); ok("الأرقام صحيحة", "اليسار 100% • اليمين 100% • العلبة 50%" in d)
send(SHUT); ok("تنزل إذا تقفلت العلبة", until(pop, False))
send(PRO, -90); time.sleep(1.5); ok("تتجاهل السماعة البعيدة", not pop())
send(PRO); ok("تطلع مرة ثانية", until(pop)); time.sleep(1); ok("تقفيل", done() and until(pop, False)); send(PRO); time.sleep(1.5); ok("ما ترجع بعد ما يقفلها", not pop())
send(SHUT); time.sleep(9); sh("shell", "cmd", "uimode", "night", "yes"); time.sleep(3)
send(LOW); ok("الوضع الداكن", until(pop)); time.sleep(1.6); shot("5-dark"); ok("تتقفل من نفسها", until(pop, False, 20))
sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(4); shot("6-main-dark"); ok("الشاشة تعرض السماعة", find("AirPods Pro 2"))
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
sh("shell", "input", "keyevent", "3"); time.sleep(12)
sh("shell", "am", "broadcast", "-n", PKG + "/.TestReceiver", "-a", PKG + ".TEST", "--es", "connect", "Buds", "--ei", "battery", "70"); ok("سماعة عادية عند الاتصال", until(pop)); time.sleep(1.6); shot("9-single"); done()
sh("shell", "input", "keyevent", "26"); time.sleep(2); sh("shell", "input", "keyevent", "224"); sh("shell", "wm", "dismiss-keyguard"); time.sleep(3)
s = sh("shell", "dumpsys", "activity", "services", PKG); ok("الخدمة باقية بعد قفل الشاشة", "isForeground=true" in s)
sh("shell", "am", "force-stop", PKG); sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(4); calm(); sh("shell", "input", "keyevent", "3"); time.sleep(2)
send(PRO); ok("النافذة بالشكل المختار بعد إعادة التشغيل", until(pop)); time.sleep(1.8); shot("14-popup-heart")
log = sh("logcat", "-d"); open(f"{OUT}/log.txt", "w").write("\n".join(x for x in log.split("\n") if "AndroidRuntime" in x or PKG in x or "BtGatt" in x)[-40000:])
ok("بدون انهيار", f"Process: {PKG}" not in log); ok("بدون تعليق", f"ANR in {PKG}" not in log)
open(f"{OUT}/result.txt", "w").write("PASS" if not fails else "FAIL: " + " | ".join(fails)); sys.exit(1 if fails else 0)
