// يتأكد من كوبون قبل الدفع (للمتجر) • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { over } from '../../lib/guard.js';
import { checkCoupon } from '../../lib/coupons.js';
import { catalogReady } from '../../lib/catalog.js';
export const onRequestOptions = opts;
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false });
  if (await over(request, env, 'coupon', 30, 3600e3)) return out({ ok: false, msg: 'محاولات كثيرة، جرّب بعد شوي' }, 429);
  const b = await body(request);
  await catalogReady(env.DB);
  const p = await env.DB.prepare("SELECT * FROM products WHERE id=? AND active=1 AND COALESCE(deleted,0)=0").bind(String(b.product || '')).first();
  if (!p) return out({ ok: false, msg: 'المنتج مو متوفر' });
  const r = await checkCoupon(env.DB, b.code, p, { phone: String(b.mobile || '').replace(/\D/g, '').slice(-10), email: String(b.email || '').trim() });
  if (r.ok && !r.rmz_id && r.final < r.price) return out({ ok: false, msg: 'الكوبون صحيح بس ما يشتغل مع الدفع أونلاين للحين' });
  return out(r.ok ? { ok: true, price: r.price, discount: r.discount, final: r.final } : r);
}
