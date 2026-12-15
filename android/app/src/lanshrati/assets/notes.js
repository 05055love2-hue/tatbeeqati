/* لانشراتي: تذكير التجديد قبل أسبوع، وعرض أبو نواف للي خلصت تجربته • برمجة أبو نواف */
(function () {
  if (window.__lnNotes) return; window.__lnNotes = 1;
  var SITE = 'https://tatbeeqati-app.pages.dev';
  var home = (location.pathname.indexOf('/o/') >= 0 ? '../../' : '') + 'index.html';
  function g(k, d) { try { var v = localStorage.getItem('L_' + k); return v === null ? d : JSON.parse(v) } catch (e) { return d } }
  function s(k, v) { try { localStorage.setItem('L_' + k, JSON.stringify(v)) } catch (e) {} }
  function dev() { try { return Android.deviceId() } catch (e) { return '' } }
  function note(text, btn, done) {
    if (document.getElementById('lnNote')) return;
    var en = window.LANG === 'en';
    var box = document.createElement('div'); box.id = 'lnNote'; box.dir = en ? 'ltr' : 'rtl';
    box.style.cssText = 'position:fixed;top:14px;left:50%;transform:translateX(-50%);z-index:9998;box-sizing:border-box;width:min(640px,94vw);display:flex;align-items:center;gap:12px;flex-wrap:wrap;background:#111a2e;color:#fff;border:2px solid #f5b83d;border-radius:20px;padding:14px 18px;box-shadow:0 10px 34px rgba(0,0,0,.55);font-family:inherit';
    var t = document.createElement('div'); t.textContent = text; t.style.cssText = 'flex:1 1 260px;font-size:18px;font-weight:700;line-height:1.6';
    function mk(label, bg, fn) { var b = document.createElement('button'); b.textContent = label; b.style.cssText = 'font:inherit;font-size:17px;font-weight:800;border:0;border-radius:14px;padding:11px 20px;color:#fff;background:' + bg; b.onclick = function () { done(); box.remove(); if (fn) fn() }; return b }
    box.appendChild(t);
    box.appendChild(mk(btn, '#16a34a', function () {
      if (typeof window.openSub === 'function') window.openSub(false); else location.href = home + '#sub';
    }));
    box.appendChild(mk(en ? 'Later' : 'بعدين', '#33405c'));
    document.body.appendChild(box);
  }
  var today = function () { return new Date().toISOString().slice(0, 10) };
  // 1) قبل ما ينتهي الاشتراك بأسبوع، مرة باليوم
  function renew() {
    var L = g('lic', null), d = dev(); if (!L || L.dev !== d || d === 'VETW5XPWJZ' || d === '624VRCV7DR') return false;
    var left = Math.ceil((new Date(L.exp + 'T23:59:59').getTime() - Date.now()) / 864e5) - 1;
    if (left < 0 || left > 7 || g('renewDay', '') === today()) return false;
    var en = window.LANG === 'en';
    var when = en ? (left === 0 ? 'today' : 'in ' + left + ' day(s)') : (left === 0 ? 'اليوم' : left === 1 ? 'بكرة' : left === 2 ? 'بعد يومين' : 'بعد ' + left + ' أيام');
    note(en ? '⏳ Your subscription ends ' + when + '. Renew now, your remaining days are kept.' : '⏳ اشتراكك ينتهي ' + when + '. جدّد الحين، وأيامك الباقية ما تضيع.',
      en ? 'Renew' : 'جدّد', function () { s('renewDay', today()) });
    return true;
  }
  // 2) العرض: للي خلصت تجربته وما اشترك (كل عرض يطلع مرة باليوم لين يضغط عليه)
  function offer() {
    if (typeof window.lic !== 'function' || window.lic().state !== 'locked') return;
    fetch(SITE + '/api/offer').then(function (r) { return r.json() }).then(function (j) {
      var o = j && j.offer; if (!o || g('offerSeen', '') === o.id + ':' + today()) return;
      note('🎁 ' + o.text, window.LANG === 'en' ? 'Subscribe' : 'اشترك', function () { s('offerSeen', o.id + ':' + today()) });
    }).catch(function () {});
  }
  function run() { if (!renew()) offer() }
  setTimeout(run, 7000); setInterval(run, 3600e3);
  if (location.hash === '#sub') setTimeout(function () { if (typeof window.openSub === 'function') { history.replaceState(null, '', 'index.html'); window.openSub(false) } }, 600);
})();
