// مين داخل لوحتي: المدير الرئيسي أو موظف (ودوره) • برمجة أبو نواف
import { out, opts } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
export const onRequestOptions = opts;
export async function onRequestGet({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const g = await adminGate(request, env, out, ['orders', 'support', 'products']); if (g) return g;
  if (env.__role !== 'owner') { try { await env.DB.prepare('UPDATE staff SET last_t=? WHERE name=?').bind(Date.now(), env.__who).run() } catch (e) {} }
  return out({ ok: true, role: env.__role, name: env.__who });
}
