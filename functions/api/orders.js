// الطلبات للوحتي (بكلمة السر بس): الأعداد، القائمة بالمراحل، تفاصيل الطلب وسجله، والإلغاء والاسترداد • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { syncOrders, orderNo, adminSetStatus } from '../../lib/orders.js';
import { catalogReady, adminLog } from '../../lib/catalog.js';
import { subOf } from '../../lib/subs.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
const STS = ['new', 'awaiting', 'paid', 'preparing', 'delivered', 'completed', 'cancelled', 'refunded'];
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  const db = env.DB;
  await codesReady(db); await catalogReady(db);
  await syncOrders(env);
  const one = async (q, ...a) => (await db.prepare(q).bind(...a).first()) || {};
  const all = async (q, ...a) => (await db.prepare(q).bind(...a).all()).results || [];
  const u = new URL(request.url), id = parseInt(String(u.searchParams.get('id') || '').replace(/^LN-?/i, ''), 10);
  const SEL = `SELECT o.*, c.name, c.email, c.phone, c.id cid, p.name pname, p.days pdays, p.type ptype, k.exp kexp, k.act_t, k.revoked krev
    FROM orders o LEFT JOIN customers c ON c.id=o.customer_id LEFT JOIN products p ON p.id=o.product_id LEFT JOIN codes k ON k.code=o.code`;
  if (id) {
    const o = await db.prepare(SEL + ' WHERE o.id=?').bind(id).first();
    if (!o) return out({ ok: false, msg: 'ما لقيت الطلب' }, 404);
    o.no = orderNo(o.id); o.sub = subOf(o);
    const logs = await all('SELECT * FROM order_log WHERE order_id=? ORDER BY t DESC, id DESC', id);
    return out({ ok: true, order: o, logs });
  }
  const customers = (await one('SELECT count(*) n FROM customers')).n || 0;
  const st = {};
  for (const r of await all('SELECT status, count(*) n FROM orders GROUP BY status')) st[r.status] = r.n;
  const f = u.searchParams.get('status'), q = String(u.searchParams.get('q') || '').trim().toUpperCase().replace(/[^A-Z0-9@.\-]/g, '').slice(0, 40);
  let where = [], args = [];
  if (f && STS.includes(f)) { where.push('o.status=?'); args.push(f); }
  if (q) { const m = q.match(/^(?:LN-?)?0*(\d{1,7})$/); where.push('(o.id=? OR o.dev LIKE ? OR o.code LIKE ? OR upper(c.email) LIKE ? OR c.phone LIKE ?)'); args.push(m ? +m[1] : -1, '%' + q + '%', '%' + q + '%', '%' + q + '%', '%' + q + '%'); }
  const orders = await all(SEL + (where.length ? ' WHERE ' + where.join(' AND ') : '') + ' ORDER BY o.t DESC, o.id DESC LIMIT 100', ...args);
  for (const o of orders) { o.no = orderNo(o.id); o.sub = subOf(o); o.email = o.email || null; }
  const total = (await one('SELECT count(*) n FROM orders')).n || 0;
  return out({ ok: true, customers, status: st, total, orders });
});
export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  const b = await body(request), id = parseInt(b.id, 10) || 0;
  if (b.action === 'cancel' || b.action === 'refund') {
    const r = await adminSetStatus(env, id, b.action === 'cancel' ? 'cancelled' : 'refunded', String(b.note || '').slice(0, 200));
    if (r.ok) await adminLog(env.DB, 'order-' + b.action, orderNo(id));
    return out(r);
  }
  return out({ ok: false, msg: 'طلب غير معروف' }, 400);
});
