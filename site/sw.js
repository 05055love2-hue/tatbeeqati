// يخلي الموقع يفتح مثل التطبيق، ويفتح حتى لو النت ضعيف — برمجة أبو نواف
// دايم يجيب أحدث نسخة من النت أول، والنسخة المحفوظة احتياط بس
const C = 'tatbeeqati-v1';
self.addEventListener('install', e => {
  e.waitUntil(caches.open(C).then(c => c.addAll(['/', '/icon-192.png', '/icon-512.png', '/manifest.webmanifest'])).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== C).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  const r = e.request, u = new URL(r.url);
  // بس صفحات الموقع نفسه، مو الأرقام ولا التحميلات ولا الفيديوهات
  if (r.method !== 'GET' || u.origin !== location.origin || u.pathname.startsWith('/api/') || u.pathname.startsWith('/p/')) return;
  e.respondWith(fetch(r).then(res => {
    if (res.ok && (r.mode === 'navigate' || u.pathname.endsWith('.png'))) { const cp = res.clone(); caches.open(C).then(c => c.put(r.mode === 'navigate' ? '/' : r, cp)); }
    return res;
  }).catch(() => caches.match(r.mode === 'navigate' ? '/' : r)));
});
