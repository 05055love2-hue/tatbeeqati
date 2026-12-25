#!/usr/bin/env python3
"""تجربة حقيقية على المحاكي: نضيف ملف ZIP من مدير الملفات، ثم حزمة APK، ثم نركّبها شاشة رئيسية • برمجة أبو نواف"""
import subprocess, sys, time, re, os, zipfile, io, xml.etree.ElementTree as ET
from PIL import Image, ImageDraw
API = int(sys.argv[1]); OUT = f"shots/{API}"; os.makedirs(OUT, exist_ok=True)
PKG = "com.abunawaf.icons"
fails = []
def sh(*a, t=90, b=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t).stdout
    except subprocess.TimeoutExpired: r = b""
    return r if b else r.decode("utf8", "replace")
def shot(n):
    d = sh("exec-out", "screencap", "-p", b=True)
    if d: Image.open(io.BytesIO(d)).convert("RGB").save(f"{OUT}/{n}.jpg", quality=85)
def nodes():
    for _ in range(4):
        sh("shell", "uiautomator", "dump", "/sdcard/u.xml")
        try: l = [n.attrib for n in ET.fromstring(sh("exec-out", "cat", "/sdcard/u.xml")).iter("node")]
        except ET.ParseError: time.sleep(1); continue
        # تطبيق ثاني في المحاكي علّق: نضغط انتظار. لو تطبيقنا هو اللي علّق نحسبها فشل
        hang = [n for n in l if "isn't responding" in n.get("text", "")]
        if not hang: return l
        if "أيقوناتي" in hang[0]["text"]: fails.append("التطبيق علّق"); return l
        for n in l:
            if n.get("text") == "Wait":
                a = list(map(int, re.findall(r"\d+", n["bounds"]))); sh("shell", "input", "tap", str((a[0]+a[2])//2), str((a[1]+a[3])//2)); time.sleep(3)
    return []
def find(t, exact=False):
    for n in nodes():
        for k in ("text", "content-desc"):
            v = n.get(k, "")
            if v == t or (not exact and t in v): return n
def tap(t, wait=15, exact=False, long=False, last=False):
    end = time.time() + wait
    while time.time() < end:
        n = ([x for x in nodes() if re.sub("[\u200e\u200f\u202a-\u202e]", "", x.get("text", "")) == t] or [None])[-1] if last else find(t, exact)
        if n:
            a = list(map(int, re.findall(r"\d+", n["bounds"]))); x, y = (a[0]+a[2])//2, (a[1]+a[3])//2
            if long: sh("shell", "input", "swipe", str(x), str(y), str(x), str(y), "900")
            else: sh("shell", "input", "tap", str(x), str(y))
            time.sleep(1.5); return True
        time.sleep(1)
    return False
def ok(name, c, extra=""):
    line = ("OK   " if c else "FAIL ") + name + " " + extra
    print(line, flush=True); open(f"{OUT}/steps.txt", "a").write(line + "\n")
    if not c: fails.append(name); shot("fail-" + str(len(fails)))
def wait(t, s=30):
    end = time.time() + s
    while time.time() < end:
        n = find(t)
        if n: return n.get("text") or n.get("content-desc")
        time.sleep(1)
def choose(fn):
    """يختار الملف من مدير ملفات الجوال نفسه"""
    time.sleep(2)
    if tap(fn, 6): return True
    for d in ("Show roots", "إظهار الجذور"): 
        if tap(d, 3): break
    for r in ("Downloads", "sdk_gphone", "Android SDK", "Download"):
        if tap(r, 4, exact=(r == "Downloads")):
            if tap(fn, 6): return True
    shot("picker"); return False

# --- ملف أيقونات للتجربة ---
def png(col, k, bg=True):
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    if bg: d.rounded_rectangle((8, 8, 248, 248), 60, fill=col)
    W = (255, 255, 255, 255)
    [lambda: d.ellipse((78, 78, 178, 178), outline=W, width=18), lambda: d.polygon([(98, 78), (98, 178), (184, 128)], fill=W),
     lambda: d.rounded_rectangle((68, 90, 188, 172), 20, fill=W), lambda: d.line([(80, 80), (176, 176)], fill=W, width=24),
     lambda: d.pieslice((70, 70, 186, 186), 30, 330, fill=W)][k % 5]()
    b = io.BytesIO(); im.save(b, "PNG"); return b.getvalue()
inner = io.BytesIO()
with zipfile.ZipFile(inner, "w") as z: z.writestr("res/drawable-xxhdpi/com.android.settings.png", png((40, 60, 80), 0))
with zipfile.ZipFile("icons-test.zip", "w") as z:
    for i, (n, c) in enumerate([("icons8-youtube-96", (230, 30, 60)), ("Google Chrome", (20, 150, 110)), ("camera", (90, 60, 200)), ("messages", (0, 150, 230)),
                                ("phone_icon", (30, 180, 80)), ("Gallery", (240, 140, 0)), ("clock", (30, 30, 40)), ("calendar", (220, 70, 40)), ("Maps", (60, 170, 90)),
                                ("gmail", (200, 50, 90)), ("contacts", (100, 120, 140)), ("files", (0, 110, 200)), ("browser", (0, 90, 160)), ("calculator", (60, 60, 70))]):
        z.writestr(f"My Icons/{n}.png", png(c, i))
    z.writestr("My Icons/play store.svg", '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><rect width="100" height="100" rx="24" fill="#222"/><path d="M35 25L75 50L35 75Z" fill="#7CFFB2"/></svg>')
    z.writestr("icons", inner.getvalue())       # ملف مضغوط داخل ملف (مثل ثيمات شاومي وهواوي)
    z.writestr("__MACOSX/._x.png", b"junk"); z.writestr("readme.txt", "hi")
# ملف مثل أيقونات الآيفون: الاسم في المجلد، وله نسخة غامقة، وصورة بضغط أبل، وخلفية نص شفافة حول الأيقونة
import zlib, struct
def cgbi(im):
    w, h = im.size; raw = b""
    for y in range(h):
        raw += b"\0"
        for x in range(w): r, g, b, a = im.getpixel((x, y)); raw += bytes((b*a//255, g*a//255, r*a//255, a))
    c = zlib.compressobj(9, zlib.DEFLATED, -15); d = c.compress(raw) + c.flush()
    ch = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + ch(b"CgBI", b"\x50\0\x20\2") + ch(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + ch(b"IDAT", d) + ch(b"IEND", b"")
def veil(col):
    im = Image.new("RGBA", (256, 256), (150, 180, 210, 150)); ImageDraw.Draw(im).rounded_rectangle((16, 16, 239, 239), 56, fill=col); b = io.BytesIO(); im.save(b, "PNG"); return b.getvalue()
with zipfile.ZipFile("ios.zip", "w") as z:
    z.writestr("iOS/Settings.app/AppIcon60x60@2x.png", png((10, 200, 60), 0)); z.writestr("iOS/Settings.app/AppIcon-dark60x60@2x.png", png((5, 5, 5), 0))
    z.writestr("iOS/com.apple.MobileAddressBook/AppIcon.png", cgbi(Image.new("RGBA", (120, 120), (250, 120, 0, 255))))
    z.writestr("iOS/Files/AppIcon.png", veil((200, 0, 200))); z.writestr("iOS/preview.png", (lambda b: (Image.new("RGB", (900, 400)).save(b, "PNG"), b.getvalue())[1])(io.BytesIO()))
open("not-icons.zip", "wb").write(b""); 
with zipfile.ZipFile("not-icons.zip", "w") as z: z.writestr("a.txt", "x")

sh("wait-for-device"); sh("shell", "settings", "put", "system", "user_rotation", "0")
sh("shell", "settings", "put", "global", "hide_error_dialogs", "1"); time.sleep(40); sh("logcat", "-c")
# نفس بناء ملف أبو نواف: ٣ أشكال، كل أيقونة PNG و SVG داخله صورة، ومربع بخلفية ملونة
import base64
with zipfile.ZipFile("styles.zip", "w") as z, zipfile.ZipFile("iconsapp/app/src/main/assets/ready.zip") as src:
    for n in src.namelist():
        t, k = n.split("/"); st, bg = {"كلاسيكي": ("01_iOS18_Classic", (240, 245, 252)), "زجاجي": ("02_iOS18_Glass", (150, 180, 215)), "داكن": ("03_iOS18_Dark", (20, 25, 38))}[t]
        im = Image.new("RGB", (512, 512), bg); ic = Image.open(io.BytesIO(src.read(n))).resize((452, 452)); im.paste(ic, (30, 28), ic); b = io.BytesIO(); im.save(b, "PNG"); b = b.getvalue()
        z.writestr(f"{st}/{k}", b); z.writestr(f"{st}/{k[:-4]}.svg", '<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512"><image width="512" height="512" href="data:image/png;base64,' + base64.b64encode(b).decode() + '"/></svg>')
for f, n in (("styles.zip",)*2, ("ios.zip",)*2, ("icons-test.zip",)*2, ("not-icons.zip",)*2, ("pack.apk",)*2):
    for _ in range(12):
        if "Download" in sh("shell", "ls", "/sdcard/"): break
        sh("shell", "mkdir", "-p", "/sdcard/Download"); time.sleep(5)
    sh("push", f if f != "pack.apk" else "out-pack.apk", f"/sdcard/Download/{n}")
    sh("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", f"file:///sdcard/Download/{n}")
sh("shell", "content", "call", "--uri", "content://media/", "--method", "scan_volume", "--arg", "external_primary")
time.sleep(5); open(f"{OUT}/steps.txt", "w").write(sh("shell", "ls", "-la", "/sdcard/Download") + sh("shell", "content", "query", "--uri", "content://media/external/file", "--projection", "_data", "--where", "\"_data like '%Download/%'\""))
print(sh("install", "-r", "out/ayqunati.apk", t=200))
OLD = sh("shell", "cmd", "package", "resolve-activity", "--brief", "-c", "android.intent.category.HOME", "-a", "android.intent.action.MAIN").split("\n")[-2:]
sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); time.sleep(6)
shot("1-first"); ok("يفتح", bool(wait("أضف ملف أيقونات")))
ok("ما يسأل عن الشاشة الرئيسية من نفسه", PKG not in "".join(OLD), str(OLD))

time.sleep(6); shot("1b-ready"); ok("المجموعات الجاهزة موجودة ومختارة", bool(find("كلاسيكي")) and bool(find("لقينا أيقونة")), str((find("لقينا أيقونة") or {}).get("text")))
tap("+ أضف ملف أيقونات"); ok("اختيار ZIP من مدير الملفات", choose("icons-test.zip"))
if fails: sys.exit(1)
wait("icons-test", 40); time.sleep(6); t = wait("لقينا أيقونة", 10); shot("2-zip"); m = re.search(r"لـ (\d+) من (\d+)", t or "")
ok("طابق الأيقونات", bool(m) and int(m[1]) >= (6 if API >= 30 else 5), t or "")

apps = [n["text"] for n in nodes() if n.get("text")]
name = next((x for x in ("Chrome", "Camera", "Calendar", "Clock") if x in apps), None)
ok("فيه تطبيق نجربه", bool(name), str(apps))
tap(name, exact=True); shot("3-edit"); ok("قبل وبعد", bool(wait("قبل", 5)))
tap("اختر من"); time.sleep(3); shot("4-choose"); ok("اختيار يدوي", tap("play store", 8)); time.sleep(3); shot("5-manual")
tap(name, exact=True); ok("انحفظ الاختيار", tap("رجّع الاختيار التلقائي", 8))

tap("+ أضف ملف أيقونات"); choose("not-icons.zip"); ok("ملف بدون أيقونات يعطي رسالة", bool(wait("ما لقيت أي أيقونات", 15))); shot("6-error")
ok("اختر ملف ثاني", tap("اختر ملف ثاني")); ok("اختيار APK", choose("pack.apk"))
end = time.time() + 30
while time.time() < end and not find("Test Pack"): time.sleep(1)
time.sleep(5); t = wait("لقينا أيقونة") or ""; shot("7-apk"); ok("حزمة APK اشتغلت", bool(find("Test Pack")) and re.search(r"لـ [56] من", t) is not None, t)
tap("icons-test"); time.sleep(4)

tap("ركّبها على جوالي"); shot("8-how"); ok("خيارات التركيب", tap("على شاشتي الحالية")); tap(name, exact=True); time.sleep(2); shot("9-pin")
added = any(tap(x, 4) for x in ("Add automatically", "Add to home screen", "ADD AUTOMATICALLY", "Add")); ok("إضافة على الشاشة الحالية", added); time.sleep(2)
sh("shell", "input", "keyevent", "3"); time.sleep(3); shot("10-oldhome")
sh("shell", "am", "start", "-n", PKG + "/.MainActivity"); time.sleep(3); tap("خلصت", 6)
tap("ركّبها على جوالي"); tap("كلها مرة وحدة"); time.sleep(4); shot("11-role")
open(f"{OUT}/role.txt", "w").write("\n".join(str({k: n.get(k) for k in ("text", "class", "bounds", "package")}) for n in nodes()))
tap("أيقوناتي", 6, last=True)
def role_on(): return any(n.get("text", "").lower() == "set as default" and n.get("enabled") == "true" for n in nodes())
if API >= 30:
    W, H = map(int, re.findall(r"\d+", sh("shell", "wm", "size"))[:2])
    for y in (.58, .60, .56):
        if role_on(): break
        sh("shell", "input", "tap", str(W // 2), str(int(H * y))); time.sleep(1.5)
any(tap(x, 3, exact=True) for x in ("Set as default", "SET AS DEFAULT"))
time.sleep(5); shot("12-home")
h = sh("shell", "cmd", "package", "resolve-activity", "--brief", "-c", "android.intent.category.HOME", "-a", "android.intent.action.MAIN")
ok("صارت الشاشة الرئيسية", PKG in h, h.strip()[-80:])
sh("shell", "input", "keyevent", "3"); time.sleep(3); ok("زر الهوم يفتحها", bool(wait("ابحث عن تطبيق", 8))); shot("13-home")
ok("يفتح تطبيق", tap("Settings", 3, exact=True) or (sh("shell", "input", "swipe", "200", "900", "900", "900", "200") == "" and tap("Settings", 6, exact=True)))
time.sleep(3); f = sh("shell", "dumpsys", "activity", "activities"); ok("الإعدادات انفتحت", "com.android.settings" in "".join(x for x in f.split("\n") if "esumed" in x)); shot("14-open")
sh("shell", "input", "keyevent", "3"); time.sleep(2); tap("ابحث عن تطبيق"); sh("shell", "input", "text", "calen"); time.sleep(2); shot("15-search"); ok("البحث", bool(find("Calendar", True)) and not find("Clock", True))
sh("shell", "input", "keyevent", "4"); sh("shell", "input", "keyevent", "4"); time.sleep(1)
n = next((x for x in ("Calendar", "Clock", "Contacts", "Settings") if find(x, True)), "Settings"); tap(n, exact=True, long=True); shot("16-menu"); ok("قائمة الضغط المطوّل", tap("غيّر الأيقونة", 6)); time.sleep(2); shot("17-from-home"); ok("يفتح تعديل الأيقونة", bool(wait("قبل", 6)))
sh("shell", "input", "keyevent", "4"); time.sleep(1)
ok("رجوع الشاشة القديمة", tap("مركّبة على جوالك") and tap("رجّع شاشتي القديمة")); time.sleep(2); sh("shell", "input", "keyevent", "3"); time.sleep(4); shot("18-back")
ok("الشاشة القديمة رجعت", not find("ابحث عن تطبيق"))
sh("shell", "am", "force-stop", PKG); sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); ok("يحفظ بعد الإغلاق", bool(wait("لقينا أيقونة", 15))); shot("19-reopen")
# --- ملف بأسلوب الآيفون ---
def px(label, dy=0.30):
    for n in nodes():
        if n.get("content-desc") == label:
            a = list(map(int, re.findall(r"\d+", n["bounds"]))); im = Image.open(io.BytesIO(sh("exec-out", "screencap", "-p", b=True))).convert("RGB")
            w = a[2]-a[0]; return im.getpixel((a[0]+w//2, a[1]+int(w*.12))), im.getpixel((a[0]+1, a[1]+1))
near = lambda a, b: a is not None and all(abs(x-y) < 26 for x, y in zip(a, b))
tap("+ أضف ملف أيقونات"); ok("اختيار ملف الآيفون", choose("ios.zip")); time.sleep(8); shot("25-ios")
f = "Files"; r = {k: px(k) for k in ("Settings", "Contacts", f)}
ok("الاسم من المجلد، والعادية قبل الغامقة", near(r["Settings"] and r["Settings"][0], (10, 200, 60)), str(r))
ok("صور أبل المضغوطة", near(r["Contacts"] and r["Contacts"][0], (250, 120, 0)))
ok("انشال المربع الشفاف", near(r[f] and r[f][0], (200, 0, 200)) and near(r[f][1], (232, 237, 244)))
tap("icons-test", exact=True); time.sleep(5)
tap("Test Pack", exact=True); time.sleep(6); shot("26-apk-square"); q = px("Contacts")
def left(label):
    for n in nodes():
        if n.get("content-desc") == label:
            a = list(map(int, re.findall(r"\d+", n["bounds"]))); im = Image.open(io.BytesIO(sh("exec-out", "screencap", "-p", b=True))).convert("RGB"); return im.getpixel((a[0]+4, (a[1]+a[3])//2))
ok("حزمة APK بخلفية مربعة: الخلفية انقصّت والزوايا دائرية", bool(q) and near(q[0], (200, 30, 90)) and near(q[1], (232, 237, 244)) and near(left("Contacts"), (200, 30, 90)), str((q, left("Contacts"))))
for nm, c in (("Files", (240, 160, 0)), ("Phone", (80, 40, 180))):
    q = px(nm); ok("إطار مختلف أو نص شفاف: " + nm, bool(q) and near(q[0], c) and near(q[1], (232, 237, 244)) and near(left(nm), c), str((q, left(nm))))
tap("icons-test", exact=True); time.sleep(5)
# --- ملف فيه ٣ أشكال ---
tap("+ أضف ملف أيقونات"); ok("اختيار ملف الأشكال", choose("styles.zip")); wait("iOS18 Classic", 60); time.sleep(8); shot("27-styles")
def corners(label):
    for n in nodes():
        if n.get("content-desc") == label:
            a = list(map(int, re.findall(r"\d+", n["bounds"]))); im = Image.open(io.BytesIO(sh("exec-out", "screencap", "-p", b=True))).convert("RGB")
            return [im.getpixel(p) for p in ((a[0]+2, a[1]+2), (a[2]-3, a[1]+2), (a[0]+2, a[3]-3), (a[2]-3, a[3]-3))]
ok("كل شكل مجموعة لحاله", bool(find("iOS18 Classic", True)) and bool(find("iOS18 Glass", True)))
for k in ("Settings", "Contacts", "Phone"): c = corners(k); ok("زوايا نظيفة: " + k, bool(c) and all(near(x, (232, 237, 244)) for x in c), str(c))
tap("iOS18 Glass", exact=True); time.sleep(6); shot("28-glass"); c = corners("Settings"); ok("الزجاجي بزوايا نظيفة", bool(c) and all(near(x, (232, 237, 244)) for x in c), str(c))
sh("shell", "input", "swipe", "300", "560", "900", "560", "300"); time.sleep(1)
for _ in range(4):
    if tap("icons-test", 3, exact=True): break
    n = find("iOS18 Glass") or find("ios", True); a = list(map(int, re.findall(r"\d+", n["bounds"]))); y = str((a[1]+a[3])//2); sh("shell", "input", "swipe", "300", y, "800", y, "400"); time.sleep(1)
time.sleep(5)
# --- هونر: الأيقونات بس ---
sh("shell", "mkdir", "-p", "/sdcard/Honor/Themes"); sh("shell", "touch", "/sdcard/Honor/Themes/Ayqunati_5.hnt"); sh("shell", "am", "force-stop", PKG); sh("shell", "am", "start", "-W", "-n", PKG + "/.MainActivity"); wait("لقينا أيقونة", 15); time.sleep(4)
tap("ركّبها على جوالي"); shot("20-honor"); ok("خيار الأيقونات بس", tap("الأيقونات بس")); ok("يطلب السماح", bool(wait("نحتاج سماح", 8))); shot("21-allow")
if API >= 30:
    sh("shell", "appops", "set", PKG, "MANAGE_EXTERNAL_STORAGE", "allow"); sh("shell", "input", "keyevent", "4"); time.sleep(1); tap("ركّبها على جوالي"); tap("الأيقونات بس"); shot("22-allow-page")
else:
    sh("shell", "pm", "grant", PKG, "android.permission.WRITE_EXTERNAL_STORAGE"); sh("shell", "input", "keyevent", "4"); time.sleep(1); tap("ركّبها على جوالي"); tap("الأيقونات بس"); shot("22-allow-page")
ok("انحفظ الملف ويشرح الخطوات", bool(wait("أيقوناتك جاهزة", 25))); shot("23-ready")
sh("pull", "/sdcard/Honor/Themes/Ayqunati_6.hnt", f"{OUT}/theme.hnt")
try:
    z = zipfile.ZipFile(f"{OUT}/theme.hnt"); i = zipfile.ZipFile(io.BytesIO(z.read("icons"))); names = i.namelist()
    ET.fromstring(z.read("description.xml")); assert z.testzip() is None and i.testzip() is None and "preview/" in z.namelist()
    im = Image.open(io.BytesIO(i.read("com.android.settings.png"))); im.load()
    mk = Image.open(io.BytesIO(i.read("icon_mask.png"))); ok("القالب والتطبيقات الباقية بزوايا دائرية", mk.size == (192, 192) and mk.getpixel((96, 96))[3] == 255 and mk.getpixel((10, 10))[3] == 0 and all(Image.open(io.BytesIO(i.read(x))).convert("RGBA").getpixel((9, 9))[3] < 60 for x in names if x.endswith(".png") and "/" not in x) and "com.abunawaf.icons.png" in names)
    ok("ملف السمة سليم", im.size == (192, 192) and im.getpixel((96, 20))[:3] == (40, 60, 80), str(names))
    Image.open(io.BytesIO(z.read("preview/cover.jpg"))).save(f"{OUT}/24-cover.jpg")
except Exception as e: ok("ملف السمة سليم", False, repr(e))
log = sh("logcat", "-d"); open(f"{OUT}/log.txt", "w").write("\n".join(x for x in log.split("\n") if "AndroidRuntime" in x or " icons " in x or PKG in x)[-40000:])
ok("بدون انهيار", f"Process: {PKG}" not in log)
ok("بدون تعليق", f"ANR in {PKG}" not in log)
open(f"{OUT}/result.txt", "w").write("PASS" if not fails else "FAIL: " + " | ".join(fails))
sys.exit(1 if fails else 0)
