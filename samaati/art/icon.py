#!/usr/bin/env python3
"""يرسم أيقونة التطبيق: سماعتين على خلفية زرقاء • برمجة أبو نواف"""
import os,re
here=os.path.dirname(os.path.abspath(__file__)); R=here+'/../app/src/main/res/'
exec(open(here+'/make.py').read().split('out=[]')[0])
def g(a,b,y0,y1): return f'<aapt:attr name="android:fillColor"><gradient android:type="linear" android:startX="0" android:startY="{y0}" android:endX="0" android:endY="{y1}" android:startColor="{a}" android:endColor="{b}"/></aapt:attr>'
def bud(m,cx,cy,k,rot):
    P=[(el(20,-12,8,10.5),'#C4D0DA','#8595A4',-22,-1),(el(24.5,-12,2.6,5.6),'#4A5966','#2F3C48',-18,-6),(rr(-21,-16,0,37,10.5),'#FFFFFF','#CBD7E2',-16,37),
       (el(-1,-15,22,21),'#FFFFFF','#DDE6EE',-36,6),(rr(-21,20,0,24.5,0),'#30D47B','#22B866',20,24.5),(el(-7,-23,8,5),'#FFFFFF','#F4F8FB',-28,-18)]
    s=f'<group android:translateX="{cx}" android:translateY="{cy}" android:rotation="{rot}" android:scaleX="{-m*k}" android:scaleY="{k}">'
    return s+''.join(f'<path android:pathData="{d}">{g(a,b,y0,y1)}</path>' for d,a,b,y0,y1 in P)+'</group>'
H='<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">'
open(R+'drawable/ic_fg.xml','w').write(H+bud(-1,38.5,54.5,.54,-12)+bud(1,69.5,54.5,.54,12)+'</vector>\n')
open(R+'drawable/ic_bg.xml','w').write(H+'<path android:pathData="M0,0h108v108h-108z">'+g('#5AC8FA','#1769E8',14,94)+'</path></vector>\n')
def svg(f):
    s=open(R+f).read(); i=0; o=''
    for m in re.finditer(r'<group ([^>]*)>|</group>|<path android:pathData="([^"]*)">.*?startY="([^"]*)".*?endY="([^"]*)".*?startColor="([^"]*)".*?endColor="([^"]*)".*?</path>',s):
        if m[0][1]=='g':
            a=dict(re.findall(r'android:(\w+)="([^"]*)"',m[1])); o+=f'<g transform="translate({a["translateX"]} {a["translateY"]}) rotate({a["rotation"]}) scale({a["scaleX"]} {a["scaleY"]})">'
        elif m[0]=='</group>': o+='</g>'
        else: i+=1; q=f[-6:-4]+str(i); o+=f'<linearGradient id="{q}" gradientUnits="userSpaceOnUse" x1="0" x2="0" y1="{m[3]}" y2="{m[4]}"><stop stop-color="{m[5]}"/><stop offset="1" stop-color="{m[6]}"/></linearGradient><path fill="url(#{q})" d="{m[2]}"/>'
    return o
if os.path.isdir('/tmp/art'): open('/tmp/art/i.html','w').write('<body style="background:#ddd"><style>svg{margin:14px}</style>'+''.join(f'<svg width="{w}" height="{w}" viewBox="18 18 72 72" style="border-radius:{r}">{svg("drawable/ic_bg.xml")}{svg("drawable/ic_fg.xml")}</svg>' for w,r in((260,'24%'),(260,'50%'),(80,'24%'))))
