// اشتراكات العملاء للوحتي (بكلمة السر بس): الحالة والأيام الباقية من التواريخ المحفوظة • برمجة أبو نواف
import { out, opts } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { syncOrders, orderNo } from '../../lib/orders.js';
import { catalogReady } from '../../lib/catalog.js';
import { subOf } from '../../lib/subs.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out, ['orders']); if (g) return g; }
  const db = env.DB;
  await codesReady(db); await catalogReady(db); await syncOrders(env);
  const rows = (await db.prepare(`SELECT o.*, c.name, c.phone, c.email, p.name pname, p.days pdays, p.type ptype, k.exp kexp, k.act_t, k.revoked krev
    FROM orders o LEFT JOIN customers c ON c.id=o.customer_id LEFT JOIN products p ON p.id=o.product_id LEFT JOIN codes k ON k.code=o.code
    WHERE o.status NOT IN ('new','awaiting') ORDER BY o.t DESC LIMIT 500`).all()).results || [];
  const f = new URL(request.url).searchParams.get('state');
  const count = { active: 0, soon: 0, expired: 0, stopped: 0, pending: 0 }, hist = {};
  for (const o of rows) {
    o.no = orderNo(o.id); o.sub = subOf(o); count[o.sub.state] = (count[o.sub.state] || 0) + 1;
    const k = (o.customer_id || 0) + '|' + o.product_id; (hist[k] = hist[k] || []).push({ no: o.no, t: o.t, method: o.method, amount: o.amount, cur: o.cur, end: o.sub.end, state: o.sub.state });
  }
  const list = rows.filter(o => !f || o.sub.state === f).sort((a, b) => (a.sub.left == null ? 1e9 : a.sub.left) - (b.sub.left == null ? 1e9 : b.sub.left));
  for (const o of list) o.renewals = (hist[(o.customer_id || 0) + '|' + o.product_id] || []).filter(h => h.no !== o.no);
  return out({ ok: true, count, subs: list.slice(0, 200) });
});
