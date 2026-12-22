# تصوير واجهة «مجسّم» بالخريطة الحقيقية (للتجربة فقط) • برمجة أبو نواف
import json,threading,http.server,functools,os,sys,time
from playwright.sync_api import sync_playwright
A=os.path.join(os.path.dirname(__file__),'../../android/app/src/lanshrati/assets'); O='out'; os.makedirs(O,exist_ok=True)
class Q(http.server.SimpleHTTPRequestHandler):
    def log_message(s,*a): pass
srv=http.server.ThreadingHTTPServer(('127.0.0.1',8123),functools.partial(Q,directory=A)); threading.Thread(target=srv.serve_forever,daemon=True).start()
log=open(O+'/log.txt','w')
def P(*a): print(*a); print(*a,file=log,flush=True)
RUH=[24.7118,46.6744]
ROUTE=None
def run(b,name,store,js=None,wait=9000,size=(1024,600)):
    c=b.new_context(viewport={'width':size[0],'height':size[1]},timezone_id='Asia/Riyadh',locale='ar-SA'); g=c.new_page()
    g.on('pageerror',lambda e:P(name,'ERR',str(e)[:300])); g.on('console',lambda m:m.type in('error','warning') and 'GPU stall' not in m.text and P(name,'con',m.text[:200]))
    bad={}
    g.on('response',lambda r:bad.__setitem__(r.url.split('?')[0][:110],r.status) if r.status>=400 else None)
    s={'L_homeNo':'1','MJ_q':'"2"','L_loc':json.dumps(RUH),'MJ_pos':json.dumps(RUH),**store}
    g.add_init_script(f"const _s={json.dumps(s)};for(const k in _s)if(localStorage.getItem(k)===null)localStorage.setItem(k,_s[k]);")
    t=time.time(); g.goto('http://127.0.0.1:8123/mujassam.html')
    try: g.wait_for_function('window.MP&&MP.ok',timeout=60000)
    except Exception as e: P(name,'لم تتحمّل',g.evaluate("JSON.stringify([!!window.MP,window.MP&&MP.err,localStorage.MJ_why])"))
    P(name,'load',round(time.time()-t,1))
    if js: g.evaluate(js)
    g.wait_for_timeout(wait)
    g.screenshot(path=f'{O}/{name}.png',timeout=120000)
    P(name,g.evaluate("JSON.stringify([MP&&MP.q,MP&&!!MP.flat,MP&&MP.err,$('stat').textContent,MP&&MP.m?MP.m.queryRenderedFeatures().reduce((a,f)=>(a[f.layer.id]=(a[f.layer.id]||0)+1,a),{}):0])"),bad); c.close()
GPS="()=>{let i=0;const go=()=>{__gps(24.7118+i*.00004,46.6744+i*.00002,5,W.v,28);i++};go();setInterval(go,1000)}"
S="JSON.stringify({c:MP.flat?(FREE&&FREE.c||CARP.ll):MP.m.getCenter().toArray(),z:MP.flat?MP.z:+MP.m.getZoom().toFixed(2),free:!!FREE,zm:ZM,car:[$('mcar').style.left,$('mcar').style.top,$('mcar').style.visibility],home:!$('pHome').classList.contains('off')})"
def touch(b,name,q):
    c=b.new_context(viewport={'width':1024,'height':600},timezone_id='Asia/Riyadh',locale='ar-SA',has_touch=True); g=c.new_page(); g.on('pageerror',lambda e:P(name,'ERR',str(e)[:300]))
    g.add_init_script("window.W={v:0};const _s="+json.dumps({'L_homeNo':'1','MJ_q':q,'MJ_mode':'"day"','MJ_pos':json.dumps(RUH),'L_loc':json.dumps(RUH)})+";for(const k in _s)if(localStorage.getItem(k)===null)localStorage.setItem(k,_s[k]);")
    g.goto('http://127.0.0.1:8123/mujassam.html'); g.wait_for_function('window.MP&&MP.ok',timeout=60000); g.evaluate(GPS); g.wait_for_timeout(3000); P(name,'قبل',g.evaluate(S))
    d=c.new_cdp_session(g); T=lambda t,*p:d.send('Input.dispatchTouchEvent',{'type':t,'touchPoints':[{'x':x,'y':y,'id':i} for i,(x,y) in enumerate(p)]})
    T('touchStart',(500,400))
    for i in range(1,13): T('touchMove',(500-i*15,400-i*8)); g.wait_for_timeout(25)
    T('touchEnd'); g.wait_for_timeout(1500); P(name,'بعد السحب',g.evaluate(S)); g.wait_for_timeout(2500); g.screenshot(path=f'{O}/{name}-a.png')
    T('touchStart',(380,350),(480,350))
    for i in range(1,11): T('touchMove',(380+i*4,350),(480-i*4,350)); g.wait_for_timeout(40)
    T('touchEnd'); g.wait_for_timeout(1500); P(name,'بعد إصبعين',g.evaluate(S))
    g.tap('#zMe'); g.wait_for_timeout(1500); P(name,'موقعي',g.evaluate(S)); g.tap('#zIn'); g.tap('#zIn'); g.wait_for_timeout(1500); P(name,'قرّب',g.evaluate(S))
    g.tap('#pHome',position={'x':450,'y':300}); g.wait_for_timeout(900); g.screenshot(path=f'{O}/{name}-b.png'); g.tap('#goPin'); g.wait_for_timeout(5000); P(name,'روح له',g.evaluate("JSON.stringify([LNAV.isOpen(),LNAV.state().dest,document.documentElement.classList.contains('lsedOn')])"))
    g.evaluate("LNAV.close()"); g.wait_for_timeout(600); z=g.evaluate("ZM"); g.touchscreen.tap(450,300); g.touchscreen.tap(450,300); g.wait_for_timeout(900); P(name,'ضغطتين',z,g.evaluate("ZM"),g.evaluate("$('goPin').hidden"))
    T('touchStart',(450,300)); g.wait_for_timeout(1500); T('touchEnd'); g.wait_for_timeout(600); P(name,'تطويل = تعديل الأماكن',g.evaluate("[document.documentElement.classList.contains('lsedOn'),$('goPin').hidden]")); g.evaluate("[...document.querySelectorAll('#lsedUI button')].find(b=>/تم/.test(b.textContent)).click()"); g.wait_for_timeout(500)
    g.evaluate("LNAV.close();W.v=20"); g.wait_for_timeout(1500); T('touchStart',(500,400)); T('touchMove',(450,380)); T('touchMove',(400,380)); T('touchEnd'); P(name,'سحب وأنت ماشي',g.evaluate("!!FREE")); g.wait_for_timeout(13000); P(name,'رجعت لحالها',g.evaluate("!FREE")); c.close()
with sync_playwright() as p:
    b=p.chromium.launch(args=['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'])
    touch(b,'t-real','"2"'); touch(b,'t-flat','"0"')
