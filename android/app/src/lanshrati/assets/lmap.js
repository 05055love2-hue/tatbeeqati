/* لانشراتي: خريطة حقيقية (OpenStreetMap) في واجهة عنبر • برمجة أبو نواف */
(function () {
  var Z = 16, last = null, head = 0, KEY = 'lmapPos';
  try { last = JSON.parse(localStorage.getItem(KEY)); } catch (e) {}
  function world(lat, lon) {
    var n = 256 * Math.pow(2, Z), s = Math.sin(lat * Math.PI / 180);
    return [(lon + 180) / 360 * n, (0.5 - Math.log((1 + s) / (1 - s)) / (4 * Math.PI)) * n];
  }
  function build(box) {
    box.style.cssText += ';overflow:hidden;direction:ltr;background:#0f151e;border-radius:inherit';
    box.innerHTML = '<div class="lm-t" style="position:absolute;top:0;left:0;filter:invert(1) hue-rotate(180deg) brightness(.9) contrast(.9)"></div>' +
      '<svg class="lm-a" width="44" height="44" viewBox="-22 -22 44 44" style="position:absolute;left:50%;top:60%;margin:-22px 0 0 -22px"><circle r="20" fill="#86c8ff" opacity=".25"/><path d="M0 -13 L10 11 L0 5 L-10 11Z" fill="#fff" stroke="#2b6fd6" stroke-width="2" stroke-linejoin="round"/></svg>' +
      '<div class="lm-w" style="position:absolute;left:0;right:0;top:45%;text-align:center;direction:rtl;font-size:14px;color:#98a4b4">بانتظار الموقع…</div>' +
      '<div style="position:absolute;left:6px;bottom:3px;font-size:9px;color:#cfd6e0;opacity:.75">© OpenStreetMap</div>';
  }
  function paint(box) {
    var w = box.clientWidth, h = box.clientHeight;
    if (!w || !h) return;
    if (!box.firstChild) build(box);
    box.querySelector('.lm-w').style.display = last ? 'none' : '';
    box.querySelector('.lm-a').style.display = last ? '' : 'none';
    if (!last) return;
    var c = world(last[0], last[1]), ox = c[0] - w / 2, oy = c[1] - h * 0.6, layer = box.querySelector('.lm-t'), keep = {};
    for (var tx = Math.floor(ox / 256); tx * 256 < ox + w; tx++)
      for (var ty = Math.floor(oy / 256); ty * 256 < oy + h; ty++) {
        var k = tx + '_' + ty, im = layer.querySelector('[data-k="' + k + '"]');
        if (!im) {
          im = document.createElement('img');
          im.alt = ''; im.setAttribute('data-k', k);
          im.style.cssText = 'position:absolute;width:256px;height:256px;max-width:none';
          im.onerror = function () { this.parentNode && this.parentNode.removeChild(this); };
          im.src = 'https://tile.openstreetmap.org/' + Z + '/' + tx + '/' + ty + '.png';
          layer.appendChild(im);
        }
        im.style.left = Math.round(tx * 256 - ox) + 'px';
        im.style.top = Math.round(ty * 256 - oy) + 'px';
        keep[k] = 1;
      }
    [].slice.call(layer.children).forEach(function (i) { if (!keep[i.getAttribute('data-k')]) layer.removeChild(i); });
    box.querySelector('.lm-a').style.transform = 'rotate(' + head + 'deg)';
  }
  function draw() { [].forEach.call(document.querySelectorAll('[data-lmap]'), paint); }
  window.LMap = {
    draw: draw,
    set: function (lat, lon) {
      if (last) {
        var a = world(last[0], last[1]), b = world(lat, lon), dx = b[0] - a[0], dy = b[1] - a[1];
        // أقل من 3 بكسل (حوالي 7 متر) ما نحرّك، عشان ما ترقص وأنت واقف
        if (dx * dx + dy * dy < 9) return draw();
        head = Math.atan2(dx, -dy) * 180 / Math.PI;
      }
      last = [lat, lon];
      try { localStorage.setItem(KEY, JSON.stringify(last)); } catch (e) {}
      draw();
    }
  };
})();
