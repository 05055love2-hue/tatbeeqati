# فحص الضغطة المطوّلة في فخامة على أندرويد فعلي • برمجة أبو نواف
import re
src = open('tools/device_test.py', encoding='utf8').read().split("adb('root')")[0]
exec(src.replace('/report.txt','/longpress.txt'))
adb('root'); time.sleep(4); adb('wait-for-device'); sh('svc power stayon true')
say(sh('getprop ro.build.version.release').strip(), re.findall(r'webview, ([\d.]+)', sh('dumpsys webviewupdate'))[:2])
adb('install', '-r', '-g', APK, t=180); sh('am start -W -n ' + ACT); time.sleep(12)
pg = Page()
EV = "window.EV=[];if(!window.__pv){window.__pv=1;['dragstart','dragend','contextmenu','touchstart','touchend','touchcancel','pointercancel','click','selectionchange'].forEach(n=>addEventListener(n,e=>{const r=n+':'+(e.target.tagName||'#')+(e.target.className&&e.target.className.baseVal===undefined?'.'+e.target.className:'');EV.push(r);if(n=='dragstart')setTimeout(()=>EV.push('منع='+e.defaultPrevented),0)},true))}"
def home():
    pg.js("localStorage.setItem('L_theme',JSON.stringify('fakhama'));localStorage.setItem('L_homeNo','1');localStorage.setItem('L_cmpTip','\"1\"');location.replace('https://appassets.androidplatform.net/assets/o/fakhama/index.html')"); time.sleep(11); pg.js(EV)
def pt(sel):
    return json.loads(pg.js("(()=>{const e=%s;const r=e.getBoundingClientRect(),d=devicePixelRatio;return JSON.stringify([(r.left+r.width/2)*d,(r.top+r.height/2)*d])})()" % sel))
def resp(): return re.findall(r'mCurrentFocus=.*', sh('dumpsys window | grep mCurrentFocus'))[:1]
def alive():
    pg.js("window.__dk=0;document.querySelectorAll('#dk button').forEach(b=>b.addEventListener('click',()=>window.__dk++,true))"); x, y = pt("document.querySelector('#dk [data-go=clock],#dk [data-go=nav]')"); sh('input tap %d %d' % (x, y)); time.sleep(1.2); return pg.js('window.__dk')
def go(name, sel, pre='', ms=2500):
    home()
    if pre: pg.js(pre); time.sleep(1.5)
    pg.js('EV=[]'); x, y = pt(sel); sh('input swipe %d %d %d %d %d' % (x, y, x, y, ms)); time.sleep(1); shot(name)
    say('##', name, (int(x), int(y)), 'أحداث', pg.js("JSON.stringify(EV)"), 'تعديل', pg.js("document.documentElement.classList.contains('lsedOn')"), 'تحديد', pg.js("getSelection().toString().slice(0,30)"), resp())
    a = alive(); ok(name + ': الشاشة تستجيب بعدها', a == 1, a); shot(name + '-after')
go('icon', "document.querySelector('#agrid .ag')", "goCard('apps',false)")
go('mapp', "document.querySelector('#mapps .mapp')||document.querySelector('#ytIn')", "goCard('media',false)")
go('dock', "document.querySelector('#dk [data-go=phone]')")
go('card', "document.querySelector('[data-k=drive]')", "goCard('drive',false)")
go('gap', "document.querySelector('#rail')", "goCard('drive',false)", 1500)
# كل التطبيقات: الضغطة المطوّلة تضيف للبطاقة، والقائمة تبقى مفتوحة وتستجيب
home(); pg.js("openAll()"); time.sleep(1.5); x, y = pt("document.querySelector('#alla .ag')"); sh('input swipe %d %d %d %d 2500' % (x, y, x, y)); time.sleep(1); x, y = pt("document.querySelector('#allOv button.x,#allOv [data-close],#allOv button')"); sh('input tap %d %d' % (x, y)); time.sleep(1); ok('قائمة التطبيقات تتقفل بعد الضغطة المطوّلة', not pg.js("document.querySelector('#allOv').classList.contains('show')")); shot('lp-all')
# يوتيوب الداخلي: ضغطة مطوّلة على القنوات، ورسالة التحديث ما تنحبس وراه
home(); pg.js("localStorage.removeItem('L_updLaterAt');mvOpen('m');YT.load('https://m.youtube.com/results?search_query=quran+live&sp=EgIQAg%253D%253D')"); time.sleep(18); shot('lp-yt-0')
for i, (x, y) in enumerate([(120, 250), (350, 300), (80, 400)]):
    sh('input swipe %d %d %d %d 2500' % (x, y, x, y)); time.sleep(1.2); shot('lp-yt-%d' % (i + 1))
pg.js("window.lnUpdT=1"); u = pg.js("!!document.getElementById('lnUpd')"); say('رسالة التحديث طالعة', u)
if u:
    x, y = pt("document.querySelector('#lnUpd [data-n]')"); sh('input tap %d %d' % (x, y)); time.sleep(1.5); ok('«لاحقًا» يستجيب ويوتيوب مفتوح', not pg.js("!!document.getElementById('lnUpd')")); shot('lp-yt-upd')
pg.js("mvClose()"); time.sleep(1); ok('الواجهة تستجيب بعد يوتيوب', alive() == 1)
say('النتيجة', all(RES), len(RES)); LOG.close(); sys.exit(0 if all(RES) else 1)
