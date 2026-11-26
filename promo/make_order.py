# يصنع مقطع دعاية «اطلب واجهة سيارتك» (15 ثانية، طولي للتيك توك) — برمجة أبو نواف
# الاستخدام: python make_order.py            ← المقطع كامل في out/order.mp4
#           python make_order.py --preview  ← صور من لحظات مختلفة بس
import os, sys, shutil, subprocess, wave
import numpy as np
from playwright.sync_api import sync_playwright

FPS, SR = 30, 44100
# لو فيه صوت معلّق (voices/order.mp3) المقطع يصير 19 ثانية وتتمدد المشاهد عشان تمشي مع الكلام
VOICE = 'voices/order.mp3'
HAS_VOICE = os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), VOICE))
DUR = 19 if HAS_VOICE else 15
# (وقت المقطع الجديد ← وقت المشاهد الأصلي)
KN = [(0,0),(3.0,3.1),(8.0,8.3),(8.3,8.8),(9.0,9.4),(10.0,10.0),(13.2,11.4),(14.3,11.7),(16.0,12.6),(16.9,13.1),(19,15)] if HAS_VOICE else [(0,0),(15,15)]
HITS = [(3.0,.5),(8.0,.4),(14.3,.8)] if HAS_VOICE else [(3.1,.5),(8.3,.4),(11.7,.8)]
def warp(t):
    for (a,x),(b,y) in zip(KN,KN[1:]):
        if t<=b: return x+(y-x)*(t-a)/(b-a)
    return KN[-1][1]
HERE = os.path.dirname(os.path.abspath(__file__))
os.chdir(HERE); os.makedirs('out', exist_ok=True)

def music(path, seconds=DUR, bpm=112):
    """موسيقى خلفية من صنعنا (بدون حقوق): نغمات + باص + إيقاع، وضربة قوية وقت ظهور السعر"""
    n = int(SR*seconds); t = np.arange(n)/SR; out = np.zeros(n)
    beat = 60/bpm; bar = beat*4
    chords = [[57,60,64],[53,57,60],[48,55,60],[55,59,62]]
    f = lambda m: 440*2**((m-69)/12)
    for i in range(int(seconds/bar)+1):
        s = int(i*bar*SR); e = min(n, int((i+1)*bar*SR))
        if s >= n: break
        tt = t[s:e]-t[s]; env = np.minimum(1, tt/0.3)*np.minimum(1, (bar-tt)/0.3)
        for m in chords[i%4]:
            for h, a in [(1,1),(2,.3),(3,.12)]:
                out[s:e] += a*0.045*env*np.sin(2*np.pi*f(m)*h*tt)
        out[s:e] += 0.1*env*np.sin(2*np.pi*f(chords[i%4][0]-12)*tt)
    k = 0
    while k*beat < seconds:
        s = int(k*beat*SR); L = int(0.25*SR); tt = np.arange(min(L, n-s))/SR
        if k*beat > 2.9:  # الإيقاع يدخل بعد البداية
            out[s:s+len(tt)] += 0.4*np.exp(-tt*18)*np.sin(2*np.pi*(55+90*np.exp(-tt*30))*tt)
        h = int((k+0.5)*beat*SR); Lh = int(0.04*SR)
        if h+Lh < n: out[h:h+Lh] += 0.035*np.random.randn(Lh)*np.exp(-np.arange(Lh)/SR*90)
        k += 1
    for at, amp in HITS:  # ضربات عند تغيّر المشاهد
        s = int(at*SR); L = int(0.9*SR); tt = np.arange(L)/SR
        out[s:s+L] += amp*np.exp(-tt*5)*np.sin(2*np.pi*(45+60*np.exp(-tt*12))*tt)
        out[s:s+L] += amp*0.15*np.random.randn(L)*np.exp(-tt*14)
    fade = np.ones(n); fi = int(0.3*SR); fo = int(1.2*SR)
    fade[:fi] = np.linspace(0, 1, fi); fade[-fo:] = np.linspace(1, 0, fo)
    out = out*fade; out = out/np.max(np.abs(out))*0.85
    data = (np.stack([out, out], 1)*32767).astype(np.int16)
    with wave.open(path, 'wb') as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())

preview = '--preview' in sys.argv
chrome = shutil.which('google-chrome') or shutil.which('chromium')
with sync_playwright() as p:
    b = p.chromium.launch(executable_path=chrome)
    pg = b.new_page(viewport={'width': 540, 'height': 960}, device_scale_factor=2)
    pg.goto('file://' + os.path.join(HERE, 'order.html')); pg.wait_for_timeout(1200)
    if preview:
        for t in [1.8, 4.6, 6.4, 7.9, 10.6, 13.8]:
            pg.evaluate(f'render({warp(t)})'); pg.screenshot(path=f'out/pv_{t}.png')
        sys.exit()
    d = '/tmp/fr_order'; shutil.rmtree(d, ignore_errors=True); os.makedirs(d)
    for i in range(FPS*DUR):
        pg.evaluate(f'render({warp(i/FPS)})'); pg.screenshot(path=f'{d}/{i:04d}.jpg', type='jpeg', quality=93)
    b.close()
music('out/music_order.wav')
if HAS_VOICE:
    # الصوت يبدأ بعد 0.4 ثانية، والموسيقى تنخفض وقت الكلام
    fc = ('[1:a]aresample=44100,adelay=400|400,apad,asplit=2[v1][v2];'
          '[2:a]volume=0.4[m];[m][v1]sidechaincompress=threshold=0.02:ratio=8:attack=15:release=350[md];'
          f'[md][v2]amix=inputs=2:normalize=0,loudnorm=I=-14:TP=-1.5:LRA=11,atrim=0:{DUR}[a]')
    ins = ['-i', VOICE, '-i', 'out/music_order.wav']
else:
    fc = '[1:a]loudnorm=I=-14:TP=-1.5:LRA=11[a]'
    ins = ['-i', 'out/music_order.wav']
subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(FPS), '-i', f'{d}/%04d.jpg', *ins,
    '-filter_complex', fc, '-map', '0:v', '-map', '[a]',
    '-c:v', 'libx264', '-preset', 'veryfast', '-crf', '18', '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '192k',
    '-t', str(DUR), '-movflags', '+faststart', 'out/order.mp4'], check=True)
os.remove('out/music_order.wav'); shutil.rmtree(d); print('done out/order.mp4')
