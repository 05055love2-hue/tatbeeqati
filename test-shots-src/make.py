# يجهّز صفحة معاينة من لوحتي نفسها + بيانات وهمية • python3 make.py <index.html> <mock.js> <out.html>
import sys
src, mock, out = sys.argv[1:4]
s = open(src, encoding='utf-8').read()
m = open(mock, encoding='utf-8').read()
s = s.replace('<script>', '<script>' + m + '</script>\n<script>', 1)
open(out, 'w', encoding='utf-8').write(s)
