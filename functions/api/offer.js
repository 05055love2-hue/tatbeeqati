// عرض أبو نواف للي جرّب وما اشترك: يكتبه في لوحتي ويطلع داخل لانشراتي • برمجة أبو نواف
import { out, opts, clip, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
export const onRequestOptions = opts;
const ready = db => db.prepare('CREATE TABLE IF NOT EXISTS cfg(k TEXT PRIMARY KEY, v TEXT)').run();
export async function onRequestGet({ env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  await ready(env.DB);
  const r = await env.DB.prepare("SELECT v FROM cfg WHERE k='offer'").first();
  let offer = null; try { offer = r ? JSON.parse(r.v) : null } catch (e) {}
  return out({ ok: true, offer });
}
// نشر العرض أو إيقافه (نص فاضي = إيقاف)، بكلمة السر
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await ready(env.DB);
  const text = clip((await body(request)).text, 300);
  if (!text) await env.DB.prepare("DELETE FROM cfg WHERE k='offer'").run();
  else await env.DB.prepare("INSERT INTO cfg(k,v) VALUES('offer',?) ON CONFLICT(k) DO UPDATE SET v=excluded.v").bind(JSON.stringify({ id: Date.now(), text })).run();
  return out({ ok: true });
}
