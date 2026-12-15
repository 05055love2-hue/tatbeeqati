import { out, opts, day, who, cc } from '../../lib/db.js';
export const onRequestOptions = opts;
async function stats(db) {
  const t = await db.prepare('SELECT count(*) n FROM visits').first();
  const c = await db.prepare('SELECT cc, count(*) n FROM visit_geo GROUP BY cc ORDER BY n DESC').all();
  return { ok: true, total: t.n, countries: c.results };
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
