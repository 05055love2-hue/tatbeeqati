import { out, opts, day, who, cc } from '../../lib/db.js';
export const onRequestOptions = opts;
// عدّاد الزوار: العد الكامل يقرا كل صفوف الزيارات (وتكبر كل يوم)، فكان يتكرر مع كل زائر.
// الحين نعدّ مرة كل 10 دقايق ونحفظ النتيجة، وباقي الزوار ياخذون المحفوظ • برمجة أبو نواف
const CACHE_MS = 10 * 60e3;
async function count(db) {
  const t = await db.prepare('SELECT count(*) n FROM visits').first();
  const c = await db.prepare('SELECT cc, count(*) n FROM visit_geo GROUP BY cc ORDER BY n DESC').all();
  return { ok: true, total: t.n, countries: c.results };
}
async function stats(db) {
  try {
    await db.prepare('CREATE TABLE IF NOT EXISTS cfg(k TEXT PRIMARY KEY, v TEXT)').run();
    const row = await db.prepare("SELECT v FROM cfg WHERE k='visit_stats'").first();
    if (row) { const o = JSON.parse(row.v); if (o && o.ok && Date.now() - o.at < CACHE_MS) return { ok: true, total: o.total, countries: o.countries }; }
  } catch (e) {}
  const s = await count(db);
  try { await db.prepare("INSERT INTO cfg(k,v) VALUES('visit_stats',?) ON CONFLICT(k) DO UPDATE SET v=excluded.v").bind(JSON.stringify({ ...s, at: Date.now() })).run() } catch (e) {}
  return s;
}
export async function onRequestGet({ env }) { if (!env.DB) return out({ ok: false, error: 'no-db' }); return out(await stats(env.DB)) }
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const d = day(), w = await who(request);
  await env.DB.batch([
    env.DB.prepare('INSERT OR IGNORE INTO visits(day,who) VALUES(?,?)').bind(d, w),
    env.DB.prepare('INSERT OR IGNORE INTO visit_geo(day,who,cc) VALUES(?,?,?)').bind(d, w, cc(request))
  ]);
  return out(await stats(env.DB));
}
