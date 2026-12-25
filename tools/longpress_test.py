# فحص الضغطة المطوّلة في فخامة على أندرويد فعلي • برمجة أبو نواف
import re
src = open('tools/device_test.py', encoding='utf8').read().split("adb('root')")[0]
exec(src)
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
go('all', "document.querySelector('#alla .ag')", "openAll()")
# يوتيوب داخل الواجهة: ضغطة مطوّلة على قناة
home(); say('يوتيوب', pg.js("typeof YT+typeof LNYT")); pg.js("YTN.setMode('https://m.youtube.com/results?search_query=quran+live&sp=EgIQAg%253D%253D','');YTN.show(20,60,700,420)"); time.sleep(20); shot('yt-0')
for i, (x, y) in enumerate([(120, 250), (350, 300), (80, 400)]):
    sh('input swipe %d %d %d %d 2500' % (x, y, x, y)); time.sleep(1.5); shot('yt-%d' % (i + 1)); say('يوتيوب ضغطة', i, resp(), 'سجل', len(sh('logcat -d | grep -iE "ANR in|drag" | tail -5')), sh('logcat -d | grep -iE "ANR in|startDrag|DragState" | tail -4')[:500])
pg.js('YTN.hide()'); time.sleep(1); ok('الواجهة تستجيب بعد يوتيوب', alive() == 1)
say('النتيجة', all(RES), len(RES)); LOG.close()
