// يفتح طلب شراء منتج من المتجر في رمز (مدى) • برمجة أبو نواف
import { json, CORS, today, licSecrets } from '../../lib/lic.js';
import { rmz, makeTicket } from '../../lib/rmz.js';
import { over } from '../../lib/guard.js';
import { catalogReady } from '../../lib/catalog.js';
import { openOrder } from '../../lib/orders.js';
import { checkCoupon } from '../../lib/coupons.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
export async function onRequestPost({ request, env }) {
  const secret = (await licSecrets(env)).cur;
  if (!env.DB || !secret) return json({ ok: false, msg: 'المتجر للحين ما تجهّز' }, 503);
  if (await over(request, env, 'shop-order', 20, 3600e3)) return json({ ok: false, msg: 'محاولات كثيرة، جرّب بعد شوي' }, 429);
  let b = {}; try { b = await request.json() } catch (e) {}
  await catalogReady(env.DB);
  const p = await env.DB.prepare("SELECT p.*, (SELECT count(*) FROM stock_codes s WHERE s.product_id=p.id AND s.status='available') avail FROM products p WHERE p.id=? AND p.active=1 AND COALESCE(p.deleted,0)=0").bind(String(b.product || '')).first();
  if (!p || p.type !== 'stock' || !p.rmz_id) return json({ ok: false, msg: 'المنتج مو متوفر' }, 404);
  if (!(p.avail > 0)) return json({ ok: false, msg: 'نفذت الكمية، جرّب بعدين' }, 409);
  const mob = String(b.mobile || '').replace(/[^0-9]/g, '').slice(-10);
  if (!/^05\d{8}$/.test(mob)) return json({ ok: false, msg: 'اكتب رقم جوالك صح، مثل 05xxxxxxxx' }, 400);
  const email = String(b.email || '').trim().slice(0, 120).toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return json({ ok: false, msg: 'اكتب إيميلك صح' }, 400);
  const name = String(b.name || '').replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, 60);
  // كوبون: لازم يكون له منتج في رمز بسعر الخصم، والسعر هناك يطابق السعر بعد الخصم
  let price = parseFloat(p.price), rmzId = p.rmz_id, cp = null;
  if (b.coupon) {
    cp = await checkCoupon(env.DB, b.coupon, p, { phone: mob, email });
    if (!cp.ok) return json({ ok: false, msg: cp.msg }, 400);
    if (cp.final < price) { if (!cp.rmz_id) return json({ ok: false, msg: 'الكوبون صحيح بس ما يشتغل مع الدفع أونلاين للحين' }, 400); rmzId = cp.rmz_id; price = cp.final; }
  }
  const origin = new URL(request.url).origin;
  let r;
  try {
    r = await rmz(env, '/guest/checkout', 'POST', { product_id: parseInt(rmzId, 10) || rmzId, quantity: 1,
      customer_first_name: name || 'عميل', customer_last_name: 'المتجر', customer_email: email, customer_phone: mob.slice(1), customer_country_code: '966',
      customer_note: 'طلب ' + p.name }, origin);
  } catch (e) { return json({ ok: false, msg: 'ما قدرت أكلم رمز' }, 502); }
  const d = (r.j && r.j.data) || r.j || {};
  if (!d.checkout_url) return json({ ok: false, msg: 'رمز رفض بدء الدفع' }, 502);
  if (parseFloat(d.amount) < price) return json({ ok: false, msg: 'سعر المنتج في رمز أقل من سعره في المتجر' }, 502);
  const ms = d.payment_methods || [], want = ['mada', 'applepay', 'card'].includes(b.method) ? b.method : 'mada';
  const pm = ms.length ? (ms.find(m => m.id === want) || ms.find(m => m.id === 'mada') || ms.find(m => m.id === 'card') || ms[0] || {}).id : want;
  let q;
  try { q = await rmz(env, '/guest/payment/initiate', 'POST', { checkout_url: d.checkout_url, payment_method: pm }, origin); }
  catch (e) { return json({ ok: false, msg: 'ما قدرت أكلم رمز' }, 502); }
  const pd = (q.j && q.j.data) || q.j || {}, url = pd.redirect_url || d.payment_url;
  if (!url) return json({ ok: false, msg: 'رمز ما عطاني صفحة الدفع' }, 502);
  await openOrder(env, { pay_ref: 'rmz:' + d.checkout_url, product: p.id, method: 'rmz', amount: price, cur: p.cur, phone: mob, email, name });
  if (cp && cp.ok) { try { await env.DB.prepare('UPDATE orders SET coupon=?, discount=? WHERE pay_ref=?').bind(cp.code, String(cp.discount), 'rmz:' + d.checkout_url).run() } catch (e) {} }
  const tx = await makeTicket(secret, d.checkout_url, 'SHOP', p.id, today());
  return json({ ok: true, url, tx });
}
