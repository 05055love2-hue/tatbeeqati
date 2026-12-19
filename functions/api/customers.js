// ملفات العملاء للوحتي (بكلمة السر بس): بحث بالجوال أو الاسم أو رقم الطلب أو رقم الشاشة، وملف كامل لكل عميل • برمجة أبو نواف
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
  { const g = await adminGate(request, env, out, ['orders','support']); if (g) return g; }
  const db = env.DB;
  await codesReady(db); await catalogReady(db); await syncOrders(env);
  const u = new URL(request.url), id = parseInt(u.searchParams.get('id'), 10);
  if (id) {
    const c = await db.prepare('SELECT * FROM customers WHERE id=?').bind(id).first();
    if (!c) return out({ ok: false, msg: 'ما لقيت العميل' }, 404);
    const orders = (await db.prepare(`SELECT o.*, p.name pname, p.days pdays, p.type ptype, k.exp kexp, k.act_t, k.revoked krev
      FROM orders o LEFT JOIN products p ON p.id=o.product_id LEFT JOIN codes k ON k.code=o.code
      WHERE o.customer_id=? ORDER BY o.t DESC`).bind(id).all()).results || [];
    const ids = orders.map(o => o.id);
    const logs = ids.length ? ((await db.prepare(`SELECT * FROM order_log WHERE order_id IN (${ids.map(() => '?').join(',')}) ORDER BY t DESC, id DESC LIMIT 200`).bind(...ids).all()).results || []) : [];
    let paid = { SAR: 0, USD: 0 };
    for (const o of orders) {
      o.no = orderNo(o.id); o.sub = subOf(o);
      if (['paid', 'preparing', 'delivered', 'completed'].includes(o.status) && o.amount && (o.method === 'paypal' || o.method === 'rmz'))
        paid[o.cur || 'SAR'] = +((paid[o.cur || 'SAR'] || 0) + (parseFloat(o.amount) || 0)).toFixed(2);
    }
    for (const l of logs) { const o = orders.find(x => x.id === l.order_id); l.no = o ? o.no : ''; }
    // تذاكر الدعم من هالعميل (برقم شاشته أو جواله أو إيميله)
    let tickets = [];
    try {
      const sc = c.dev && c.dev.length === 10 ? c.dev.slice(0, 4) + '-' + c.dev.slice(4, 8) + '-' + c.dev.slice(8) : '#';
      tickets = (await db.prepare(`SELECT id, kind, app, body, t, reply, rt, COALESCE(status,'new') status FROM messages
        WHERE (dev=? AND dev<>'') OR reach LIKE ? OR body LIKE ? OR (?<>'' AND reach LIKE ?) OR (?<>'' AND reach LIKE ?) ORDER BY t DESC LIMIT 50`)
        .bind(c.dev || '#', '%' + sc + '%', '%' + sc + '%', c.phone || '', '%' + (c.phone || '#').slice(-9) + '%', c.email || '', '%' + (c.email || '#') + '%').all()).results || [];
    } catch (e) {}
    return out({ ok: true, customer: { ...c, no: 'C' + String(c.id).padStart(4, '0') }, orders, logs, paid, tickets });
  }
  const q = String(u.searchParams.get('q') || '').trim().slice(0, 60);
  let rows;
  const base = `SELECT c.*, (SELECT count(*) FROM orders o WHERE o.customer_id=c.id) n, (SELECT max(t) FROM orders o WHERE o.customer_id=c.id) lt FROM customers c`;
  if (!q) rows = (await db.prepare(base + ' ORDER BY COALESCE(lt,c.last_t) DESC LIMIT 50').all()).results;
  else {
    const m = q.toUpperCase().match(/^(?:LN-?)?0*(\d{1,7})$/), digits = q.replace(/\D/g, ''), dev = q.toUpperCase().replace(/[^A-Z0-9]/g, '');
    const cn = q.toUpperCase().match(/^C0*(\d{1,7})$/);
    rows = (await db.prepare(base + ` WHERE c.name LIKE ? OR c.email LIKE ? OR (length(?)>=4 AND c.phone LIKE ?) OR (length(?)>=4 AND c.dev LIKE ?)
      OR c.id IN (SELECT customer_id FROM orders WHERE id=? OR code=? OR dev LIKE ?) OR c.id=? ORDER BY COALESCE(lt,c.last_t) DESC LIMIT 50`)
      .bind('%' + q + '%', '%' + q + '%', digits, '%' + digits.slice(-9) + '%', dev, '%' + dev + '%', m ? parseInt(m[1], 10) : -1,
        dev, dev.length >= 4 ? '%' + dev + '%' : '-', cn ? parseInt(cn[1], 10) : -1).all()).results;
  }
  for (const r of rows || []) r.no = 'C' + String(r.id).padStart(4, '0');
  return out({ ok: true, customers: rows || [] });
});
