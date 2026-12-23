/* لانشراتي: السرعة من GPS الشاشة • برمجة أبو نواف
   التطبيق يرسل القراءة إلى __gps، ونوصلها لكل من يطلب الموقع. ولو ما وصل شي نرجع لموقع المتصفح. */
(function () {
  var geo = navigator.geolocation;
  if (!geo || window.__gps) return;
  var watch = geo.watchPosition.bind(geo), clear = geo.clearWatch.bind(geo);
  var subs = {}, n = 0, fix = null, at = 0;
  // انقطعت الإشارة (نفق، موقف تحت الأرض) والسيارة كانت ماشية؟ نرسل سرعة صفر مرة وحدة بعد 8 ثواني، عشان ما يبقى العداد معلّق على آخر سرعة
  var lost = null, moving = false;
  function alive(c) {
    clearTimeout(lost); moving = (c.speed || 0) > 0;
    if (moving) lost = setTimeout(function () {
      moving = false;
      var z = { latitude: c.latitude, longitude: c.longitude, accuracy: 9999, speed: 0, heading: null, altitude: null, altitudeAccuracy: null };
      Object.keys(subs).forEach(function (k) { try { subs[k].ok({ coords: z, timestamp: Date.now(), lost: true }); } catch (e) {} });
    }, 8000);
  }
  function fresh() { return Date.now() - at < 5000; }
  function meters(a, b) {
    var r = Math.PI / 180, x = (b.longitude - a.longitude) * r * Math.cos((a.latitude + b.latitude) / 2 * r), y = (b.latitude - a.latitude) * r;
    return Math.sqrt(x * x + y * y) * 6371000;
  }
  window.__gps = function (lat, lon, acc, speed, bearing) {
    // bearing (اتجاه السيارة) يجي من التطبيق الجديد، والقديم ما يرسله
    var now = Date.now(), c = { latitude: lat, longitude: lon, accuracy: acc, speed: speed, heading: typeof bearing === 'number' ? bearing : null, altitude: null, altitudeAccuracy: null };
    // بعض الشاشات ما ترسل السرعة، فنحسبها من المسافة
    if (c.speed == null) {
      var dt = fix ? (now - at) / 1000 : 0;
      c.speed = dt > .5 && dt < 10 ? meters(fix.coords, c) / dt : 0;
    }
    if (c.speed < 0.8) c.speed = 0; // وأنت واقف ما يرقص الرقم
    fix = { coords: c, timestamp: now }; at = now; alive(c);
    Object.keys(subs).forEach(function (k) { try { subs[k].ok(fix); } catch (e) {} });
  };
  geo.watchPosition = function (ok, err, opt) {
    var id = ++n, s = subs[id] = { ok: ok };
    s.web = watch(function (p) { if (!fresh()) { alive(p.coords); ok(p); } }, function (e) { if (!fresh() && err) err(e); }, opt);
    return id;
  };
  geo.clearWatch = function (id) { if (subs[id]) { clear(subs[id].web); delete subs[id]; } };
})();
