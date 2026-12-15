import re,base64,json,io,sys,os
from html.parser import HTMLParser
from PIL import Image
root=sys.argv[1]
s=open(root+'/index.html',encoding='utf8').read()
secs=re.findall(r'<section class="app[^"]*" id="([^"]+)"[^>]*>(.*?)</section>',s,re.S)
os.makedirs(root+'/shots',exist_ok=True)
for f in os.listdir(root+'/shots'): os.remove(root+'/shots/'+f)
out={}
def txt(h): return re.sub(r'\s+',' ',re.sub(r'<[^>]+>','',h)).strip()
for sid,body in secs:
    h2=txt(re.search(r'<h2>(.*?)</h2>',body,re.S).group(1))
    sm=re.search(r'</h2>\s*<small>(.*?)</small>',body,re.S)
    shots=[]
    sb=re.search(r'<div class="shots">(.*?)</div>\s*</div>|<div class="shots">(.*?)</div>',body,re.S)
    region=body.split('<div class="feats">')[0]
    region=region.split('<div class="shots"',1)[1] if '<div class="shots"' in region else ''
    imgs=[]
    for t in re.finditer(r'<img\b([^>]*)>',region):
        a=t.group(1); src=re.search(r'src="([^"]+)"',a); alt=re.search(r'alt="([^"]*)"',a)
        if not src: continue
        src=src.group(1)
        if src.startswith('data:image/'): raw=base64.b64decode(src.split(',',1)[1])
        elif src.startswith('/img/'): raw=open(root+src,'rb').read()
        else: continue
        imgs.append((raw,alt.group(1) if alt else ''))
    for i,(raw,alt) in enumerate(imgs):
        im=Image.open(io.BytesIO(raw)).convert('RGB')
        if im.width>1280: im=im.resize((1280,round(im.height*1280/im.width)))
        fn=f'{sid}-{i+1}.jpg'; im.save(root+'/shots/'+fn,quality=82)
        shots.append({'src':'shots/'+fn,'alt':alt,'w':im.width,'h':im.height})
    feats=[{'i':txt(a),'b':txt(b),'p':txt(c)} for a,b,c in re.findall(r'<div class="feat"><i>(.*?)</i><b>(.*?)</b><p>(.*?)</p></div>',body,re.S)]
    steps=[txt(x) for x in re.findall(r'<li>(.*?)</li>',body.split('<details>')[1] if '<details>' in body else '',re.S)]
    out[sid]={'n':h2,'d':txt(sm.group(1)) if sm else '','shots':shots,'feats':feats,'steps':steps}
json.dump(out,open(root+'/details.json','w',encoding='utf8'),ensure_ascii=False,indent=1)
for k,v in out.items(): print(k,v['n'],len(v['shots']),len(v['feats']),len(v['steps']))
