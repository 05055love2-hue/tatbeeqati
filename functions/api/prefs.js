// هدف الدخل الشهري والملاحظات الخاصة على العملاء (للمدير الرئيسي بس، الموظفين ما يشوفونها) • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
const ready = db => db.prepare('CREATE TABLE IF NOT EXISTS owner_prefs(k TEXT PRIMARY KEY, v TEXT, t INTEGER)').run();
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await ready(env.DB);
  const rows = (await env.DB.prepare('SELECT k, v FROM owner_prefs').all()).results || [], notes = {};
  let goal = 0;
  for (const r of rows) { if (r.k === 'goal') goal = +r.v || 0; else if (r.k.startsWith('note:')) notes[r.k.slice(5)] = r.v; }
  return out({ ok: true, goal, notes });
});
export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await ready(env.DB);
  const b = await body(request);
  let k, v;
  if (b.goal !== undefined) { const n = Math.round(+b.goal); if (!isFinite(n) || n < 0 || n > 1e7) return out({ ok: false }, 400); k = 'goal'; v = String(n); }
  else { const id = parseInt(b.cid, 10) || 0; if (!id) return out({ ok: false }, 400); k = 'note:' + id; v = String(b.note || '').slice(0, 1000); }
  if (k !== 'goal' && !v.trim()) await env.DB.prepare('DELETE FROM owner_prefs WHERE k=?').bind(k).run();
  else await env.DB.prepare('INSERT INTO owner_prefs(k,v,t) VALUES(?,?,?) ON CONFLICT(k) DO UPDATE SET v=excluded.v, t=excluded.t').bind(k, v, Date.now()).run();
  return out({ ok: true });
});
