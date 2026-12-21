// يتأكد من رمز نفسه إن الطلب اندفع، وبعدها يسلّم كود من المخزون • برمجة أبو نواف
// الخطوات: يتحقق من الطلب ← يحجز كود متاح ← يربطه بالعميل والطلب ← الاشتراك يبدأ من التسليم ← يرجّع الكود ← يحفظ كل شي في سجل الطلب
// لو ما فيه كود: الطلب ما يضيع، يصير «جارٍ تجهيز الاشتراك» وينبّه المدير
import { json, CORS, today, licSecrets } from '../../lib/lic.js';
import { rmzStatus, readTicket } from '../../lib/rmz.js';
import { claimOrder } from '../../lib/orders.js';
import { catalogReady, deliverFromStock } from '../../lib/catalog.js';
import { couponsReady } from '../../lib/coupons.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
const BASE = Date.UTC(2026, 0, 1);
export async function onRequestPost({ request, env }) {
  const secret = (await licSecrets(env)).cur;
  if (!env.DB || !secret) return json({ ok: false, msg: 'المتجر للحين ما تجهّز' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const t = await readTicket(secret, b.tx);
  if (!t || t.dev !== 'SHOP' || !t.ref) return json({ ok: false, msg: 'رقم العملية غلط' }, 400);
  await catalogReady(env.DB); await couponsReady(env.DB);
  const db = env.DB, ref = 'rmz:' + t.ck;
  const show = async o => {
    const p = await db.prepare('SELECT name, days FROM products WHERE id=?').bind(o.product_id).first() || {};
    const st = o.delivered_t || Date.now(), end = new Date(BASE + (Math.floor((st - BASE) / 864e5) + (p.days || 0)) * 864e5).toISOString().slice(0, 10);
    return json({ ok: true, code: o.code, product: p.name || '', start: new Date(st).toISOString().slice(0, 10), end, no: 'LN-' + String(o.id).padStart(5, '0') });
  };
  let o = await db.prepare('SELECT * FROM orders WHERE pay_ref=?').bind(ref).first();
  if (!o) return json({ ok: false, msg: 'ما لقيت الطلب' }, 404);
  if (o.code && ['delivered', 'completed'].includes(o.status)) return show(o);
  if (o.status === 'refunded') return json({ ok: false, msg: 'الطلب مسترد' }, 410);
  if (o.status === 'preparing') return json({ ok: true, preparing: true, no: 'LN-' + String(o.id).padStart(5, '0'), msg: 'دفعتك وصلت ✅ والكود يتجهّز، ارجع لهالصفحة بعد شوي' });
  let r;
  try { r = await rmzStatus(env, t.ck, new URL(request.url).origin, o.t); }
  catch (e) { return json({ ok: false, wait: true, msg: 'ما قدرت أكلم رمز، جرّب بعد شوي' }, 502); }
  if (r.skip) return json({ ok: false, wait: true, msg: 'الدفع للحين ما اكتمل' }, 202);
  const d = (r.j && r.j.data) || {};
  if (r.status === 404) return json({ ok: false, msg: 'الطلب مو موجود في رمز' }, 404);
  if (!d.is_paid) return json({ ok: false, wait: true, msg: 'الدفع للحين ما اكتمل' }, 402);
  const p = await db.prepare('SELECT price FROM products WHERE id=?').bind(o.product_id).first();
  if (p && !o.coupon && o.amount && parseFloat(o.amount) < parseFloat(p.price)) return json({ ok: false, msg: 'مبلغ الطلب أقل من سعر المنتج' }, 402);
  const c = await claimOrder(env, { pay_ref: ref, dev: null, day: null, method: 'rmz', amount: o.amount, cur: o.cur, product: o.product_id });
  if (!c) return json({ ok: false, wait: true, msg: 'صار خطأ بسيط، جرّب بعد شوي' }, 500);
  if (d.order_id) { try { await db.prepare('INSERT INTO order_log(order_id,t,ev,note) SELECT ?,?,?,? WHERE NOT EXISTS (SELECT 1 FROM order_log WHERE order_id=? AND ev=?)').bind(c.id, Date.now(), 'rmz-order', String(d.order_id), c.id, 'rmz-order').run() } catch (e) {} }
  // الكوبون ينحسب استخدامه مرة وحدة لما يتأكد الدفع
  if (o.coupon && c.status === 'paid') { try { await db.prepare('UPDATE coupons SET used=used+1 WHERE code=? AND NOT EXISTS (SELECT 1 FROM order_log WHERE order_id=? AND ev=?)').bind(o.coupon, c.id, 'coupon').run();
    await db.prepare('INSERT INTO order_log(order_id,t,ev,note) SELECT ?,?,?,? WHERE NOT EXISTS (SELECT 1 FROM order_log WHERE order_id=? AND ev=?)').bind(c.id, Date.now(), 'coupon', o.coupon, c.id, 'coupon').run() } catch (e) {} }
  const dl = await deliverFromStock(env, c.id, o.product_id);
  o = await db.prepare('SELECT * FROM orders WHERE id=?').bind(c.id).first();
  if (o.code && ['delivered', 'completed'].includes(o.status)) return show(o);
  return json({ ok: true, preparing: true, no: 'LN-' + String(o.id).padStart(5, '0'), msg: 'دفعتك وصلت ✅ والكود يتجهّز، ارجع لهالصفحة بعد شوي' });
}
