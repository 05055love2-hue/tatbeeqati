// عدّاد زيارات موقع تطبيقاتي (على سيرفر الموقع نفسه) — برمجة أبو نواف
const H = { 'Content-Type': 'application/json; charset=utf-8', 'Access-Control-Allow-Origin': '*', 'Cache-Control': 'no-store' };
const json = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: H });

async function hash(s) {
  const d = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s));
  return [...new Uint8Array(d)].slice(0, 12).map(b => b.toString(16).padStart(2, '0')).join('');
}

export async function onRequestGet({ request, env }) {
  if (!env.DB) return json({ error: 'no-db' }, 503);
  const db = env.DB;
  await db.prepare('CREATE TABLE IF NOT EXISTS visits (day TEXT NOT NULL, who TEXT NOT NULL, PRIMARY KEY(day, who))').run();
  const url = new URL(request.url);
  if (url.searchParams.get('hit') === '1') {
    const ip = request.headers.get('CF-Connecting-IP') || '';
    const day = new Date().toISOString().slice(0, 10);
    // كل جهاز ينحسب مرة وحدة في اليوم
    const who = await hash(ip + '|' + (request.headers.get('User-Agent') || ''));
    await db.prepare('INSERT OR IGNORE INTO visits (day, who) VALUES (?, ?)').bind(day, who).run();
    // الدولة فقط (بدون أي اسم أو رقم) — من Cloudflare نفسه
    const cc = String((request.cf && request.cf.country) || '').toUpperCase().replace(/[^A-Z]/g, '').slice(0, 2);
    if (cc && cc !== 'XX' && cc !== 'T1') {
      await db.prepare('CREATE TABLE IF NOT EXISTS visit_geo (day TEXT NOT NULL, who TEXT NOT NULL, cc TEXT NOT NULL, PRIMARY KEY(day, who))').run();
      await db.prepare('INSERT OR IGNORE INTO visit_geo (day, who, cc) VALUES (?, ?, ?)').bind(day, who, cc).run();
    }
  }
  const r = await db.prepare('SELECT COUNT(*) c FROM visits').first();
  let countries = [];
  try {
    const g = await db.prepare('SELECT cc, COUNT(*) n FROM visit_geo GROUP BY cc ORDER BY n DESC LIMIT 30').all();
    countries = g.results.map(x => ({ cc: x.cc, n: x.n }));
  } catch (e) { /* الجدول لسا ما انسوى */ }
  return json({ value: r ? r.c : 0, countries });
}
