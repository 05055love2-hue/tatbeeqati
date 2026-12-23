import { out, opts, who, clip, body } from '../../lib/db.js';
import { ensureIndexes } from '../../lib/indexes.js';
export const onRequestOptions = opts;
async function counts(db, w) {
  await ensureIndexes(db); // فهرس: «وش صوّتت؟» يقرا أصوات هالزائر بس
  const r = await db.prepare('SELECT item, count(*) n FROM votes GROUP BY item').all();
  const c = {}; r.results.forEach(x => c[x.item] = x.n);
  const m = w ? (await db.prepare('SELECT item FROM votes WHERE who=?').bind(w).all()).results.map(x => x.item) : [];
  return { ok: true, counts: c, mine: m };
}
export async function onRequestGet({ request, env }) { if (!env.DB) return out({ ok: false, error: 'no-db' }); return out(await counts(env.DB, await who(request))) }
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const b = await body(request), item = clip(b.item, 30).replace(/[^\w-]/g, '');
  if (!item) return out({ ok: false, error: 'bad' });
  const w = await who(request);
  await env.DB.prepare('INSERT OR IGNORE INTO votes(item,who,t) VALUES(?,?,?)').bind(item, w, Date.now()).run();
  return out(await counts(env.DB, w));
}
