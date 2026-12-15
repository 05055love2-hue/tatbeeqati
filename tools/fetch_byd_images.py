#!/usr/bin/env python3
"""ينزّل الصور الحقيقية لثيم «لانشر BYD» في لانشراتي: صورة الأرض (ناسا).
يشتغل في GitHub Actions فقط • برمجة أبو نواف"""
import io, json, os, sys, time, urllib.parse, urllib.request
from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else 'android/app/src/lanshrati/assets/byd'
UA = {'User-Agent': 'LanshratiBuild/1.0 (https://tatbeeqati-app.pages.dev)'}


def get(url, tries=4):
    for i in range(tries):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
                return r.read()
        except Exception as e:
            print('retry', url, e); time.sleep(3 + i * 3)
    raise SystemExit('failed: ' + url)


def api(host, **q):
    q.update(format='json', formatversion='2')
    return json.loads(get(f'https://{host}/w/api.php?' + urllib.parse.urlencode(q)))


def commons_file(title, width):
    r = api('commons.wikimedia.org', action='query', titles=title, prop='imageinfo',
            iiprop='url|extmetadata', iiurlwidth=str(width))
    ii = r['query']['pages'][0]['imageinfo'][0]
    m = ii.get('extmetadata', {})
    def v(k):
        import re
        return re.sub('<[^>]+>', '', m.get(k, {}).get('value', '')).strip()
    return ii.get('thumburl') or ii['url'], {'file': title, 'page': ii.get('descriptionurl', ''),
                                             'author': v('Artist'), 'license': v('LicenseShortName')}


def article_image(article):
    r = api('en.wikipedia.org', action='query', titles=article, prop='pageimages', piprop='name', redirects='1')
    return 'File:' + r['query']['pages'][0]['pageimage']


def save(data, path, size, q=82):
    im = Image.open(io.BytesIO(data)).convert('RGB')
    if size:
        im.thumbnail(size, Image.LANCZOS)
    im.save(path, 'WEBP', quality=q, method=6)
    print('saved', path, im.size, os.path.getsize(path))


os.makedirs(OUT, exist_ok=True)
credits = {}

# الأرض: خريطة حقيقية للنهار + خريطة الغيوم الحقيقية — تلف على الكرة وتدور
def search(q):
    r = api('commons.wikimedia.org', action='list' if False else 'query', list='search', srsearch=q, srnamespace='6', srlimit='10')
    return ['' + x['title'] for x in r['query']['search']]


def first(cands, query, out, size, q):
    tried = list(cands)
    try:
        tried += [t for t in search(query) if t not in tried]
    except Exception as e:
        print('search failed', e)
    for t in tried:
        try:
            url, c = commons_file(t, size[0])
            save(get(url), out, size, q)
            return c
        except SystemExit:
            raise
        except Exception as e:
            print('try failed', t, e)
    return None

c = first(['File:Solarsystemscope texture 2k earth daymap.jpg', 'File:Solarsystemscope texture 8k earth daymap.jpg', 'File:Land ocean ice 2048.jpg'],
          'solarsystemscope earth daymap', OUT + '/earth.webp', (2048, 1024), 90)
if c: credits['earth'] = c
c = first(['File:Solarsystemscope texture 2k earth clouds.jpg', 'File:Solarsystemscope texture 8k earth clouds.jpg', 'File:Earth clouds 2048.jpg'],
          'solarsystemscope earth clouds', OUT + '/clouds.webp', (2048, 1024), 85)
if c: credits['clouds'] = c
c = first(['File:Solarsystemscope texture 2k earth nightmap.jpg', 'File:Solarsystemscope texture 8k earth nightmap.jpg', 'File:The earth at night.jpg'],
          'solarsystemscope earth nightmap', OUT + '/night.webp', (2048, 1024), 85)
if c: credits['night'] = c

with open(OUT + '/credits.json', 'w', encoding='utf-8') as f:
    json.dump(credits, f, ensure_ascii=False, indent=1)
print(json.dumps(credits, ensure_ascii=False, indent=1))
