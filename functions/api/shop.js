// قائمة المنتجات اللي تنباع أونلاين (أكواد جاهزة) • برمجة أبو نواف
// لانشراتي له صفحة اشتراك خاصة فيه (buy.html)، فما يطلع هنا
import { out, opts } from '../../lib/db.js';
import { listProducts } from '../../lib/catalog.js';
export const onRequestOptions = opts;
export async function onRequestGet({ env }) {
  if (!env.DB) return out({ ok: false });
  try {
    const ps = (await listProducts(env.DB, false)).filter(p => p.type === 'stock' && p.rmz_id);
    return out({ ok: true, products: ps.map(p => ({ id: p.id, name: p.name, descr: p.descr, image: p.image, price: p.price, old_price: p.old_price,
      cur: p.cur, days: p.days, devices: p.devices, grp: p.grp, featured: !!p.featured, available: p.avail > 0 })) });
  } catch (e) { return out({ ok: false }, 500) }
}
