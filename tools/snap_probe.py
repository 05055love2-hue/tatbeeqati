# فحص مؤقت لصفحات سناب العامة
import urllib.request, urllib.error, re
UA='Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36'
def get(u,acc):
    try:
        r=urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':UA,'Accept':acc}),timeout=30);return r.status,r.url,r.read().decode('utf8','replace')
    except urllib.error.HTTPError as e: return e.code,u,e.read().decode('utf8','replace')
J='application/json,text/plain,*/*';H='text/html,application/xhtml+xml,*/*;q=0.8'
s,_,h=get('https://www.snapchat.com/spotlight',J)
m=re.search(r'"url":"(https://www\.snapchat\.com/@[^"]+/spotlight/(\w+))"',h);full,i=m.group(1),m.group(2);user=full.split('/@')[1].split('/')[0]
ids=list(dict.fromkeys(re.findall(r'W7_[A-Za-z0-9_-]{40,70}',h)));print('IDS',len(ids),ids[:4])
base='https://www.snapchat.com/'
for u in [full,base+'spotlight/'+i,base+'@'+user,base+'add/'+user,base+'spotlight/'+i+'/embed',base+'embed/spotlight/'+i,base+'@'+user+'/embed']+[base+'spotlight/'+x+'/embed' for x in ids[1:3]]:
    for n,a in (('J',J),('H',H)):
        s,f,b=get(u,a);print('==',n,s,u,'->',f,len(b),{w:b.count(w) for w in ('contentUrl','mediaUrl','VideoObject','snapUrls','.mp4','<video','__NEXT_DATA__')})
        if s!=200: print('   BODY',repr(re.sub(r'\s+',' ',b)[:250]))
        elif 'embed' in u and n=='H':
            for w in ('mediaUrl','<video','.27.','snapMediaType','videoUrl'):
                k=b.find(w)
                if k>0: print('   CTX',w,repr(b[max(0,k-250):k+450]))
