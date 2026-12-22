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
import urllib.request,math,shutil,subprocess
def route(a,b):
    u=f'https://router.project-osrm.org/route/v1/driving/{a[1]},{a[0]};{b[1]},{b[0]}?overview=full&geometries=geojson'
    r=json.load(urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'tatbeeqati-promo'}),timeout=60)); return [(y,x) for x,y in r['routes'][0]['geometry']['coordinates']]
def path(pts,step):
    R=111320; k=math.cos(math.radians(pts[0][0])); out=[]; c=0
    for p,q in zip(pts,pts[1:]):
        d=math.hypot((q[0]-p[0])*R,(q[1]-p[1])*R*k)
        while c<d: t=c/d; out.append((p[0]+(q[0]-p[0])*t,p[1]+(q[1]-p[1])*t)); c+=step
        c-=d
    # تنعيم المسار والاتجاه
    def sm(v,w): return [sum(v[max(0,i-w):i+w+1])/len(v[max(0,i-w):i+w+1]) for i in range(len(v))]
    la=sm([p[0] for p in out],12); lo=sm([p[1] for p in out],12); h=[]; 
    for i in range(len(la)-1):
        b=math.degrees(math.atan2((lo[i+1]-lo[i])*k,la[i+1]-la[i])); 
        if h: b=h[-1]+((b-h[-1]+540)%360-180)
        h.append(b)
    h=sm(h,14); return list(zip(la,lo,h))
STEP="""async([la,lo,h,ph,z,pad])=>{CARP.ll=[la,lo];const m=MP.m;const o={center:[lo,la],bearing:h,pitch:ph,zoom:z};if(pad)o.padding=pad;m.jumpTo(o);CARP.h=(h%360+360)%360;const n=['شمال','شمال شرق','شرق','جنوب شرق','جنوب','جنوب غرب','غرب','شمال غرب'][Math.round(CARP.h/45)%8];const e=$('hdgN');if(e)e.textContent=n;await Promise.race([new Promise(r=>m.once('idle',r)),new Promise(r=>setTimeout(r,2500))])}"""
def rec(b,name,mode,size,dpr,frames,vert=False,then=None):
    import datetime
    c=b.new_context(viewport={'width':size[0],'height':size[1]},device_scale_factor=dpr,timezone_id='Asia/Riyadh',locale='ar-SA'); g=c.new_page(); g.clock.set_fixed_time(datetime.datetime(2026,12,22,{'day':7,'dusk':14,'night':17}[mode],10,tzinfo=datetime.timezone.utc))
    g.on('pageerror',lambda e:P(name,'ERR',str(e)[:200])); f0=frames[0]
    g.add_init_script("const _s="+json.dumps({'L_homeNo':'1','MJ_q':'"2"','MJ_mode':f'"{mode}"','MJ_pos':json.dumps(f0[:2]),'L_loc':json.dumps(f0[:2]),'MJ_wx':'{"t":24,"c":0}'})+";for(const k in _s)if(localStorage.getItem(k)===null)localStorage.setItem(k,_s[k]);")
    g.goto('http://127.0.0.1:8123/mujassam.html'); g.wait_for_function('window.MP&&MP.ok',timeout=90000); g.wait_for_timeout(1500)
    g.evaluate("([la,lo,h])=>{__gps(la,lo,5,16.7,h)}",list(f0[:3])); g.wait_for_timeout(1500)
    g.evaluate("()=>{MP.go=()=>{};MP.m.stop();document.querySelectorAll('body>*:not(.ui)').forEach(e=>e.style.display='none')}")
    if vert: g.evaluate("""()=>{const r=$('rmap');document.body.appendChild(r);r.style.cssText='position:fixed;left:0;top:0;width:100vw;height:100vh;z-index:99;opacity:1';MP.m.resize();const a=$('mcar');document.body.appendChild(a);a.style.cssText='position:fixed;display:block;z-index:100;left:calc(50vw - 62px);top:calc(66vh - 62px);width:124px;height:124px;transform:perspective(500px) rotateX(38deg)'}""")
    d='fr_'+name; shutil.rmtree(d,ignore_errors=True); os.makedirs(d); t=time.time()
    pad={'left':0,'right':0,'top':int(size[1]*.32),'bottom':0} if vert else None
    for i,f in enumerate(frames):
        g.evaluate(STEP,[*f,pad]); g.screenshot(path=f'{d}/{i:04d}.jpg',type='jpeg',quality=94,timeout=60000)
    if then: then(g,d,len(frames))
    P(name,len(os.listdir(d)),'لقطة',round(time.time()-t),'ث'); c.close()
    subprocess.run(['ffmpeg','-y','-loglevel','error','-framerate','30','-i',f'{d}/%04d.jpg','-c:v','libx264','-crf','15','-preset','fast','-pix_fmt','yuv420p',f'{O}/{name}.mp4'],check=True)
def tapscene(g,d,n):
    g.wait_for_timeout(400); g.evaluate("pinAt({x:250,y:330})"); g.wait_for_timeout(500); g.screenshot(path=f'{O}/pin.jpg',type='jpeg',quality=95)
    g.evaluate("$('goPin').click()"); g.wait_for_timeout(9000); g.screenshot(path=f'{O}/nav.jpg',type='jpeg',quality=95); P('nav',g.evaluate("JSON.stringify(LNAV.state()).slice(0,200)"))
with sync_playwright() as p:
    b=p.chromium.launch(args=['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'])
    pts=route((24.6935,46.6850),(24.7180,46.6735)); P('نقاط',len(pts),pts[0],pts[-1])
    A=path(pts,1.1); P('طول',len(A))
    ez=lambda t:t*t*(3-2*t)
    s=max(0,len(A)//2-260)
    rec(b,'vert','dusk',(540,960),2,[(*A[s+i],66-6*ez(i/134),17.6-.5*ez(i/134)) for i in range(135)],vert=True)
    rec(b,'drive','day',(1024,600),1.25,[(*A[s+135+i],58,16.9) for i in range(150)],then=tapscene)
    q=path(pts,1.1); rec(b,'night','night',(1024,600),1.25,[(*A[s+290+i],60,17.1) for i in range(60)])
