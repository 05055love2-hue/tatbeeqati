# يحط كود شعار الماركة داخل index.html لأي تطبيق (يتكرر بأمان)
import re, sys, os
R = os.path.dirname(os.path.abspath(__file__))


def brands():
    h = open(os.path.join(R, '..', 'fakhama/src/main/assets/index.html'), encoding='utf-8').read()
    return re.search(r'const BRANDS=(\[\[.*?\]\]);', h).group(1)


def inject(f):
    h = open(f, encoding='utf-8').read()
    css = open(os.path.join(R, 'car_logos.css'), encoding='utf-8').read()
    js = open(os.path.join(R, 'car_logos.js'), encoding='utf-8').read().replace('__BRANDS__', brands()) + '\n' + open(os.path.join(R, 'car_logos_fix.js'), encoding='utf-8').read()
    h = re.sub(r'/\*CLG\*/.*?/\*/CLG\*/', '', h, flags=re.S)
    h = re.sub(r'<script id="clgJs">.*?</script>', '', h, flags=re.S)
    i = h.index('</style>')
    h = h[:i] + '/*CLG*/' + css + '/*/CLG*/' + h[i:]
    i = h.rindex('</body>')
    h = h[:i] + '<script id="clgJs">' + js + '</script>\n' + h[i:]
    open(f, 'w', encoding='utf-8').write(h)


def inject_fix(f):
    h = open(f, encoding='utf-8').read()
    h = re.sub(r'<script id="clgFix">.*?</script>\n?', '', h, flags=re.S)
    i = h.rindex('</body>')
    h = h[:i] + '<script id="clgFix">' + open(os.path.join(R, 'car_logos_fix.js'), encoding='utf-8').read() + '</script>\n' + h[i:]
    open(f, 'w', encoding='utf-8').write(h)


if __name__ == '__main__':
  for m in sys.argv[1:]:
    inject(f'{m}/src/main/assets/index.html')
    print('ok', m)
