# يفتح الخريطة عبر أدوات المتصفح ويسجّل الطلبات والأخطاء
import json, sys, time, urllib.request, subprocess, websocket
O = sys.argv[1]
tabs = json.load(urllib.request.urlopen('http://127.0.0.1:9222/json'))
print('tabs', [(t.get('type'), t.get('url')) for t in tabs])
page = [t for t in tabs if t.get('type') == 'page'][0]
ws = websocket.create_connection(page['webSocketDebuggerUrl'], timeout=5)
ws.settimeout(1)
N = [0]; ev = []; res = {}
def send(m, p=None):
    N[0] += 1; ws.send(json.dumps({'id': N[0], 'method': m, 'params': p or {}})); return N[0]
def pump(sec):
    end = time.time() + sec
    while time.time() < end:
        try: msg = json.loads(ws.recv())
        except websocket.WebSocketTimeoutException: continue
        except Exception as e: print('recv err', e); break
        if 'id' in msg: res[msg['id']] = msg
        else: ev.append(msg)
def ev_js(expr, wait=3):
    i = send('Runtime.evaluate', {'expression': expr, 'returnByValue': True, 'awaitPromise': False})
    pump(wait); r = res.get(i, {})
    return r.get('result', {}).get('result', {}).get('value', r)
for m in ['Runtime.enable', 'Network.enable', 'Log.enable', 'Page.enable']: send(m)
pump(2)
print('UA', ev_js('navigator.userAgent'))
print('before', ev_js("JSON.stringify({LNAV:!!window.LNAV, mode: window.LNAV&&LNAV.mode(), online:navigator.onLine, url:location.href})"))
print('open', ev_js("try{LNAV.open();'opened'}catch(e){'ERR '+e}", 2))
pump(20)
subprocess.run(['bash', '-c', 'adb exec-out screencap -p > %s/2-map-20s.png' % O])
pump(15)
D = """JSON.stringify((function(){var q=function(s){return document.querySelector(s)};var m=q('.lnv .lv-m');
var t=[].slice.call(document.querySelectorAll('.lnv .leaflet-tile'));
return {L:window.L&&L.version, any3d:window.L&&L.Browser&&L.Browser.any3d, online:navigator.onLine,
 box:q('.lnv')&&getComputedStyle(q('.lnv')).display, size:m&&[m.offsetWidth,m.offsetHeight], cls:m&&m.className,
 tiles:t.length, loaded:document.querySelectorAll('.lnv .leaflet-tile-loaded').length,
 sample:t.slice(0,4).map(function(i){return [i.src,i.naturalWidth,i.complete,i.className]}),
 msg:q('.lnv [data-n=msg]')&&q('.lnv [data-n=msg]').textContent, st:q('.lnv [data-n=st]')&&q('.lnv [data-n=st]').textContent,
 me:!!q('.lnv .lv-me'), vw:[innerWidth,innerHeight]}})())"""
print('state', ev_js(D))
urls = {}
for e in ev:
    m, p = e.get('method'), e.get('params', {})
    if m == 'Network.requestWillBeSent':
        urls[p['requestId']] = p['request']['url']
        if 'Referer' in p['request'].get('headers', {}): urls[p['requestId']] += '  [ref ' + p['request']['headers']['Referer'] + ']'
    elif m == 'Network.responseReceived':
        r = p['response']; u = r['url']
        if 'appassets' not in u or 'leaflet' in u or 'lnav' in u:
            print('RESP', r['status'], r.get('mimeType'), u[:140])
    elif m == 'Network.loadingFailed':
        print('FAIL', p.get('errorText'), p.get('blockedReason'), p.get('canceled'), urls.get(p['requestId'], '?')[:160])
    elif m == 'Runtime.consoleAPICalled':
        print('CONSOLE', p.get('type'), [a.get('value', a.get('description')) for a in p.get('args', [])])
    elif m == 'Runtime.exceptionThrown':
        d = p.get('exceptionDetails', {}); print('EXC', d.get('text'), (d.get('exception') or {}).get('description'), d.get('url'), d.get('lineNumber'))
    elif m == 'Log.entryAdded':
        en = p['entry']; print('LOG', en.get('level'), en.get('source'), en.get('text'), en.get('url', ''))
print('requests total', len(urls))
