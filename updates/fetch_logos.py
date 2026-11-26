# يجيب شعارات ماركات السيارات من ويكيميديا كومنز (وقت التشغيل على GitHub) — برمجة أبو نواف
# يحفظ كل شعار PNG بخلفية شفافة + صورة معاينة + قائمة بمصدر كل ملف
import json, os, sys, urllib.request, urllib.parse
from PIL import Image, ImageDraw
BRANDS = {
 'toyota':'Toyota','lexus':'Lexus','nissan':'Nissan','infiniti':'Infiniti','hyundai':'Hyundai','kia':'Kia',
 'genesis':'Genesis Motor','gmc':'GMC','chevrolet':'Chevrolet','cadillac':'Cadillac','ford':'Ford Motor',
 'lincoln':'Lincoln Motor','dodge':'Dodge','jeep':'Jeep','chrysler':'Chrysler','ram':'Ram Trucks',
 'mercedes':'Mercedes-Benz','bmw':'BMW','audi':'Audi','volkswagen':'Volkswagen','porsche':'Porsche',
 'landrover':'Land Rover','honda':'Honda','mazda':'Mazda','mitsubishi':'Mitsubishi Motors','isuzu':'Isuzu',
 'suzuki':'Suzuki','subaru':'Subaru','mg':'MG Motor','changan':'Changan','geely':'Geely','chery':'Chery',
 'haval':'Haval','jetour':'Jetour','byd':'BYD','tesla':'Tesla','volvo':'Volvo Cars','peugeot':'Peugeot','renault':'Renault',
}
UA = {'User-Agent': 'tatbeeqati-logos/1.0 (github.com/05055love2-hue/tatbeeqati)'}
API = 'https://commons.wikimedia.org/w/api.php?'
def api(**q):
    q.update(format='json')
    return json.load(urllib.request.urlopen(urllib.request.Request(API + urllib.parse.urlencode(q), headers=UA), timeout=30))
out = sys.argv[1] if len(sys.argv) > 1 else 'logos'
os.makedirs(out, exist_ok=True)
src = {}
for key, name in BRANDS.items():
    try:
        r = api(action='query', list='search', srnamespace=6, srlimit=10, srsearch=f'intitle:"{name.split()[0]}" intitle:logo filetype:drawing')
        titles = [h['title'] for h in r['query']['search'] if h['title'].lower().endswith('.svg')]
        if not titles: print('none', key); continue
        t = titles[0]
        ii = api(action='query', titles=t, prop='imageinfo', iiprop='url|extmetadata', iiurlwidth=512)
        info = list(ii['query']['pages'].values())[0]['imageinfo'][0]
        data = urllib.request.urlopen(urllib.request.Request(info['thumburl'], headers=UA), timeout=30).read()
        open(f'{out}/{key}.png', 'wb').write(data)
        lic = info.get('extmetadata', {}).get('LicenseShortName', {}).get('value', '')
        src[key] = {'name': name, 'file': t, 'license': lic, 'others': titles[1:5]}
        print('ok', key, t, lic)
    except Exception as e:
        print('fail', key, e)
json.dump(src, open(f'{out}/sources.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
# صورة معاينة
keys = list(src); cols = 8; S = 160
sheet = Image.new('RGB', (cols*S, ((len(keys)+cols-1)//cols)*(S+24)), (40, 44, 60))
d = ImageDraw.Draw(sheet)
for i, k in enumerate(keys):
    im = Image.open(f'{out}/{k}.png').convert('RGBA'); im.thumbnail((S-20, S-20))
    x, y = (i % cols)*S, (i//cols)*(S+24)
    sheet.paste(im, (x+(S-im.width)//2, y+(S-im.height)//2), im)
    d.text((x+6, y+S+4), k, fill=(255, 255, 255))
sheet.save(f'{out}/_preview.png')
