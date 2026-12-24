from playwright.sync_api import sync_playwright
import re, json
U='https://snapchat.com/t/pZyerWaY'; ID='iNnQtrTcQ0ODwoyWGQCatAAAgeW9nempvY3dvAaKkovQEAaKkovF_AAAAAA'
with sync_playwright() as p:
    b=p.chromium.launch(channel='chrome',headless=False,args=['--no-sandbox']);c=b.new_context(viewport={'width':412,'height':860});g=c.new_page();med=[]
    g.on('request',lambda r: med.append((r.resource_type,r.url[:260])) if r.resource_type in('media','xhr','fetch') and 'sc-cdn' in r.url else None)
    g.goto(U,timeout=60000,wait_until='commit')
    for i in range(14):
        g.wait_for_timeout(700)
        try: print('== T',i,g.url.split('?')[0][-64:],g.evaluate("JSON.stringify([...document.querySelectorAll('video')].map(v=>[v.currentSrc.slice(0,230),v.poster.slice(0,120),v.readyState,v.error&&v.error.code]))"))
        except Exception as e: print('== T',i,repr(e)[:80])
    for m in med[:12]: print('== MED',m)
    h=c.request.get(g.url).text() if False else g.content()
    f=''.join(json.loads('"'+x+'"') for x in re.findall(r'self\.__next_f\.push\(\[1,"((?:[^"\\]|\\.)*)"\]\)',h)); print('== FLIGHT',len(f),{w:f.count(w) for w in ('videoUrl','mediaUrl','snapMediaType','snapList',ID)})
    for m in list(re.finditer(ID,f))[:6]: print('== ID',m.start(),repr(f[max(0,m.start()-500):m.start()+1100]))
    for m in list(re.finditer('"videoUrl"',f))[:2]: print('== VU',m.start(),repr(f[max(0,m.start()-900):m.start()+500]))
