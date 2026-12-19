// الطلبات للوحتي (بكلمة السر بس): الأعداد، القائمة بالمراحل، تفاصيل الطلب وسجله، والإلغاء والاسترداد • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { syncOrders, orderNo, adminSetStatus } from '../../lib/orders.js';
import { catalogReady, adminLog, deliverFromStock } from '../../lib/catalog.js';
import { saveCode } from '../../lib/codes.js';
import { enc, sig, today, dayToDate, licSecrets } from '../../lib/lic.js';
import { subOf } from '../../lib/subs.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
const STS = ['new', 'awaiting', 'paid', 'preparing', 'delivered', 'completed', 'cancelled', 'refunded'];
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out, ['orders']); if (g) return g; }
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
  { const g = await adminGate(request, env, out, ['orders']); if (g) return g; }
  const b = await body(request), id = parseInt(b.id, 10) || 0;
  if (b.action === 'cancel' || b.action === 'refund') {
    const r = await adminSetStatus(env, id, b.action === 'cancel' ? 'cancelled' : 'refunded', String(b.note || '').slice(0, 200));
    if (r.ok) await adminLog(env.DB, 'order-' + b.action, orderNo(id));
    return out(r);
  }
  // تسليم يدوي لطلب كان ينتظر كود (بعد ما تضيف أكواد للمخزون)
  if (b.action === 'deliver') {
    const o = await env.DB.prepare('SELECT * FROM orders WHERE id=?').bind(id).first();
    if (!o || !['paid', 'preparing'].includes(o.status)) return out({ ok: false, msg: 'الطلب مو بانتظار كود' });
    const r = await deliverFromStock(env, id, o.product_id, 'admin');
    if (r.ok) await adminLog(env.DB, 'order-deliver', orderNo(id));
    return out(r.ok ? { ok: true, code: r.code } : { ok: false, msg: 'المخزون خالص، أضف أكواد أول' });
  }
  // تجديد يدوي (لو العميل دفع لك بطريقة ثانية): لانشراتي = كود جديد لنفس الشاشة يبدأ من نهاية الاشتراك الحالي
  if (b.action === 'renew') return out(await renew(env, id, b));
  return out({ ok: false, msg: 'طلب غير معروف' }, 400);
});

const BASE = Date.UTC(2026, 0, 1);
async function renew(env, id, b) {
  const db = env.DB;
  const o = await db.prepare('SELECT o.*, p.days pdays, p.type ptype, p.price pprice, p.cur pcur FROM orders o LEFT JOIN products p ON p.id=o.product_id WHERE o.id=?').bind(id).first();
  if (!o) return { ok: false, msg: 'ما لقيت الطلب' };
  const amount = b.amount === '' || b.amount == null ? null : String(parseFloat(b.amount) || 0);
  const days = Math.max(1, Math.min(3660, parseInt(b.days, 10) || o.pdays || 365));
  if (o.product_id === 'lanshrati-year') {
    if (!o.dev || o.dev.length !== 10) return { ok: false, msg: 'الطلب ما له رقم شاشة صحيح' };
    const cur = await db.prepare('SELECT max(exp) e FROM codes WHERE dev=? AND COALESCE(revoked,0)=0').bind(o.dev).first();
    const end = cur && cur.e ? Math.round((Date.parse(cur.e) - BASE) / 864e5) : 0;
    const day = Math.max(end, today()) + days;
    const code = enc(day, 3) + await sig((await licSecrets(env)).cur, o.dev, day);
    await saveCode(env, { code, dev: o.dev, exp: dayToDate(day), src: 'manual' });
    const now = Date.now();
    await db.prepare(`INSERT OR IGNORE INTO orders(pay_ref,customer_id,product_id,dev,code,day,method,amount,cur,status,t,paid_t,delivered_t)
      VALUES(?,?,?,?,?,?,'manual',?,?,'delivered',?,?,?)`).bind('code:' + code, o.customer_id, o.product_id, o.dev, code, day, amount, amount ? (b.cur || 'SAR') : null, now, amount ? now : null, now).run();
    const n = await db.prepare('SELECT id FROM orders WHERE pay_ref=?').bind('code:' + code).first();
    await db.prepare('INSERT INTO order_log(order_id,t,ev,note) VALUES(?,?,?,?)').bind(n.id, now, 'renewed', 'تجديد ' + orderNo(id) + (b.note ? ' · ' + String(b.note).slice(0, 100) : '')).run();
    await adminLog(db, 'renew', orderNo(id) + ' → ' + orderNo(n.id));
    return { ok: true, no: orderNo(n.id), code: code.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: dayToDate(day) };
  }
  if (o.ptype === 'stock') {
    const now = Date.now(), ref = 'renew:' + id + ':' + now;
    await db.prepare(`INSERT INTO orders(pay_ref,customer_id,product_id,dev,method,amount,cur,status,t,paid_t) VALUES(?,?,?,?,'manual',?,?,'paid',?,?)`)
      .bind(ref, o.customer_id, o.product_id, o.dev, amount, amount ? (b.cur || o.pcur || 'SAR') : null, now, now).run();
    const n = await db.prepare('SELECT id FROM orders WHERE pay_ref=?').bind(ref).first();
    await db.prepare('INSERT INTO order_log(order_id,t,ev,note) VALUES(?,?,?,?)').bind(n.id, now, 'renewed', 'تجديد ' + orderNo(id)).run();
    const r = await deliverFromStock(env, n.id, o.product_id, 'admin');
    await adminLog(db, 'renew', orderNo(id) + ' → ' + orderNo(n.id));
    return r.ok ? { ok: true, no: orderNo(n.id), code: r.code } : { ok: true, no: orderNo(n.id), preparing: true, msg: 'انفتح طلب التجديد بس المخزون خالص، بيتسلّم أول ما تضيف أكواد' };
  }
  return { ok: false, msg: 'هذا المنتج ما يتجدد من هنا' };
}
