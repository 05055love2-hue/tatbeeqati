import http.client, urllib.parse, re
UA='Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36'
def one(u):
    p=urllib.parse.urlsplit(u);c=http.client.HTTPSConnection(p.netloc,timeout=30);c.request('GET',p.path+('?'+p.query if p.query else ''),headers={'User-Agent':UA,'Accept':'text/html,*/*'})
    r=c.getresponse();b=r.read().decode('utf8','replace');return r.status,r.getheader('Location'),b
for u in ('https://snapchat.com/t/pZyerWaY','https://www.snapchat.com/t/pZyerWaY'):
    print('#####',u)
    for _ in range(7):
        s,l,b=one(u);print('==',s,u[:400],'->',l,len(b))
        if s!=200: print('   BODY',repr(b[:300]))
        if not l: break
        u=urllib.parse.urljoin(u,l)
    print('   LINKS',sorted(set(re.findall(r'(?:https?:)?//[\w.]*snapchat\.com/[^"\'\\<> ]{3,200}',b)))[:25])
    print('   META',re.findall(r'<meta[^>]+(?:og:|refresh|al:)[^>]+>',b)[:14]); print('   COUNT',{w:b.count(w) for w in ('contentUrl','mediaUrl','snapUrls','videoUrl','<video','__NEXT_DATA__','application/ld+json')})
    for w in ('mediaUrl','videoUrl','contentUrl','<video','snapMediaType','location.'):
        k=b.find(w)
        if k>0: print('   CTX',w,repr(b[max(0,k-300):k+600]))
    if s==200 and len(b)<4000: print('   ALL',repr(b))
