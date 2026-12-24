# يجيب روابط مقاطع سناب عامة عشان نجرب «حمّل» عليها • برمجة أبو نواف
import urllib.request, re, os
UA = 'Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36'
h = urllib.request.urlopen(urllib.request.Request('https://www.snapchat.com/spotlight', headers={'User-Agent': UA}), timeout=30).read().decode('utf8', 'replace')
full = re.search(r'"url":"(https://www\.snapchat\.com/@[^"]+/spotlight/\w+)"', h).group(1)
ids = list(dict.fromkeys(re.findall(r'W7_[A-Za-z0-9_-]{40,70}', h)))
out = [full, 'https://www.snapchat.com/spotlight/' + ids[1] + '?share_id=x', 'https://www.snapchat.com/spotlight/' + ids[2]]
print(out); open(os.environ['GITHUB_OUTPUT'], 'a').write('snaps=' + ' '.join(out) + '\n')
