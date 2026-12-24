from playwright.sync_api import sync_playwright
import re, json
U='https://snapchat.com/t/pZyerWaY'
with sync_playwright() as p:
    b=p.chromium.launch(channel='chrome',headless=False,args=['--no-sandbox']);c=b.new_context(viewport={'width':412,'height':860});g=c.new_page();med=[]
    g.on('response',lambda r: med.append((r.status,r.headers.get('content-type',''),r.url[:300])) if ('video' in r.headers.get('content-type','') or r.request.resource_type in('media','document')) else None)
    g.goto(U,timeout=60000,wait_until='domcontentloaded');g.wait_for_timeout(9000);h=g.content()
    print('== URL',g.url[:200],'TITLE',g.title(),len(h));print('== TEXT',repr(g.evaluate('document.body.innerText')[:500]))
    for m in med[:15]: print('== MED',m)
    print('== VID',g.evaluate("JSON.stringify([...document.querySelectorAll('video')].map(v=>[v.currentSrc,v.src,v.poster,v.innerHTML.slice(0,300)]))")[:2500])
    print('== COUNT',{w:h.count(w) for w in ('contentUrl','mediaUrl','snapUrls','videoUrl','<video','__NEXT_DATA__','application/ld+json','iNnQtrTcQ0ODwoyWGQCat')})
    for w in ('mediaUrl','snapMediaType','iNnQtrTcQ0ODwoyWGQCat','contentUrl'):
        for m in list(re.finditer(w,h))[:3]: print('== CTX',w,repr(h[max(0,m.start()-350):m.start()+650]))
    g.screenshot(path='s.png')
