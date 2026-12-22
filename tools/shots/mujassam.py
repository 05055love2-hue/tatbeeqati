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
GPS="()=>{let i=0;const go=()=>{__gps(24.7118+i*.00004,46.6744+i*.00002,5,14,HH);i++};go();setInterval(go,1000)}"
with sync_playwright() as p:
    b=p.chromium.launch(args=['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'])
    run(b,'1-day',{'MJ_mode':'"day"'},GPS.replace('HH','28')); run(b,'2-night',{'MJ_mode':'"night"'},GPS.replace('HH','28')); run(b,'3-dusk-close',{'MJ_mode':'"dusk"','MJ_view':'1'},GPS.replace('HH','118'))
    run(b,'4-top',{'MJ_mode':'"day"','MJ_view':'2'},GPS.replace('HH','28')); run(b,'5-q1',{'MJ_mode':'"day"','MJ_q':'"1"'},GPS.replace('HH','200')); run(b,'6-flat',{'MJ_mode':'"day"','MJ_q':'"0"'},GPS.replace('HH','28')); run(b,'7-flat-night',{'MJ_mode':'"night"','MJ_q':'"0"'},GPS.replace('HH','28'))
    run(b,'8-route',{'MJ_mode':'"day"'},"()=>{__gps(24.7118,46.6744,5,10,28);act('nav');setTimeout(()=>LNAV.open({lat:24.7743,lng:46.7386,n:'المطار القديم'}),2500);setTimeout(()=>{document.querySelector('.lnv [data-n=start]').click();LNAV.close();__gps(24.71185,46.6744,5,10,28)},12000)}",20000)
    run(b,'9-wide',{'MJ_mode':'"night"','L_loc':'[21.5433,39.1728]','MJ_pos':'[21.5433,39.1728]'},None,9000,(1280,720)); run(b,'10-set',{'MJ_mode':'"day"'},"()=>act('set')",2500)
