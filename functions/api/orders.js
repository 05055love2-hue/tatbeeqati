// العملاء والطلبات للوحتي (بكلمة السر بس) • برمجة أبو نواف
// يرتّب السجل من جدول الأكواد أول (بدون ما يغيّر فيه)، ويرجّع الأعداد وآخر الطلبات
import { out, opts } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { syncOrders, orderNo } from '../../lib/orders.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  const db = env.DB;
  await codesReady(db);
  await syncOrders(env);
  const one = async (q, ...a) => (await db.prepare(q).bind(...a).first()) || {};
  const all = async (q, ...a) => (await db.prepare(q).bind(...a).all()).results || [];
  const customers = (await one('SELECT count(*) n FROM customers')).n || 0;
  const st = {};
  for (const r of await all('SELECT status, count(*) n FROM orders GROUP BY status')) st[r.status] = r.n;
  const orders = await all(`SELECT o.id, o.status, o.method, o.amount, o.cur, o.dev, o.code, o.t, o.customer_id, c.name, c.email, c.phone
    FROM orders o LEFT JOIN customers c ON c.id=o.customer_id ORDER BY o.t DESC, o.id DESC LIMIT 30`);
  for (const o of orders) o.no = orderNo(o.id);
  return out({ ok: true, customers, status: st, total: orders.length ? (await one('SELECT count(*) n FROM orders')).n : 0, orders });
});
