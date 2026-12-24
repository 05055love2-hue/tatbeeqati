# يفحص شكل صفحات سناب العامة عشان نتأكد إن «حمّل» يقراها صح • برمجة أبو نواف
import urllib.request, re, json, os
UA = 'Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36'
out = []
def shape(x, d=0):
    if isinstance(x, dict): return {k: shape(v, d + 1) for k, v in list(x.items())[:25]} if d < 3 else '{%d}' % len(x)
    if isinstance(x, list): return ['%d' % len(x)] + ([shape(x[0], d + 1)] if x else []) if d < 4 else '[%d]' % len(x)
    return str(x)[:60]
for u in ['https://www.snapchat.com/spotlight', 'https://www.snapchat.com/@djkhaled305', 'https://www.snapchat.com/add/teamsnapchat', 'https://www.snapchat.com/spotlight/W7_EDlXWTBiXAEEniNoMPwAAYYWtidGhudGZpAX1TKn0JAX1TKnXJAAAAAA']:
    try:
        r = urllib.request.urlopen(urllib.request.Request(u, headers={'User-Agent': UA, 'Accept': 'application/json,text/plain,*/*'}), timeout=30); h = r.read().decode('utf8', 'replace')
        m = re.search(r'<script id="__NEXT_DATA__"[^>]*>([\s\S]*?)</script>', h); p = json.loads(m.group(1))['props']['pageProps'] if m else {}
        print('TAGS', re.findall(r'<script[^>]{0,160}>', h)[:12], 'next_f', h.count('__next_f'), 'contentUrl', h.count('contentUrl'), 'storyId', h.count('storyId'), 'mediaUrl', h.count('mediaUrl'), 'sc-cdn', h.count('sc-cdn'), 'og', re.findall(r'<meta[^>]+og:[^>]+>', h)[:6])
        lds = re.findall(r'<script[^>]*application/ld\+json[^>]*>([\s\S]*?)</script>', h); print('LD', len(lds))
        for x in lds:
            print('LDJ', x[:6000])
            for i in re.findall(r'snapchat\.com/spotlight/(\w{20,})', x)[:1]:
                if not out: out.append('https://www.snapchat.com/spotlight/' + i)
        for w in ('contentUrl', 'storyId', 'mediaUrl', '.mp4'):
            i = h.find(w)
            if i > 0: print('CTX', w, repr(h[max(0, i - 300):i + 400]))
        print('==', u, r.status, r.url, len(h), list(p)); print(json.dumps({k: shape(p[k], 1) for k in p if re.search('story|spotlightFeed|highlight|userProfile', k, re.I)}, ensure_ascii=False)[:3500])
        L = (p.get('spotlightFeed') or {}).get('spotlightStories') or []
        if L:
            print('META', json.dumps(shape(L[0].get('metadata'), 0), ensure_ascii=False)[:1500]); i = L[0].get('story', {}).get('storyId', {}).get('value')
            if i and not any('spotlight/' in x for x in out): out.append('https://www.snapchat.com/spotlight/' + i)
        if (p.get('story') or {}).get('snapList') and not any('/@' in x or '/add/' in x for x in out): out.append(u)
    except Exception as e: print('==', u, repr(e)[:200])
if out:
    for v in (out[0], out[0] + '/embed'):
        try:
            h = urllib.request.urlopen(urllib.request.Request(v, headers={'User-Agent': UA}), timeout=30).read().decode('utf8', 'replace'); print('ONE', v, len(h), h.count('contentUrl'))
        except Exception as e: print('ONE', v, repr(e)[:100])
out.append('https://www.snapchat.com/spotlight')
print('SNAPS', out); open(os.environ['GITHUB_OUTPUT'], 'a').write('snaps=' + ' '.join(out) + '\n')
