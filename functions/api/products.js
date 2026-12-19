// المنتجات والباقات ومخزون الأكواد للوحتي (بكلمة السر بس) • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { listProducts, saveProduct, deleteProduct, importCodes, replaceCode, catalogReady, fillWaiting } from '../../lib/catalog.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out, ['products']); if (g) return g; }
  const u = new URL(request.url), pid = u.searchParams.get('stock');
  if (pid) {
    await catalogReady(env.DB);
    const codes = (await env.DB.prepare('SELECT id, code, status, order_id, t, sold_t, note FROM stock_codes WHERE product_id=? ORDER BY id DESC LIMIT 200').bind(pid).all()).results || [];
    return out({ ok: true, codes });
  }
  return out({ ok: true, products: await listProducts(env.DB, true) });
});
export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out, ['products']); if (g) return g; }
  const b = await body(request);
  if (b.action === 'save') return out(await saveProduct(env.DB, b.p || {}));
  if (b.action === 'delete') return out(await deleteProduct(env.DB, String(b.id || '')));
  if (b.action === 'import') {
    const r = await importCodes(env.DB, String(b.id || ''), b.codes);
    if (r.ok) r.filled = await fillWaiting(env, String(b.id || '')); // طلبات كانت تنتظر كود
    return out(r);
  }
  if (b.action === 'bad') return out(await replaceCode(env.DB, parseInt(b.stock, 10) || 0, b.note));
  return out({ ok: false, msg: 'طلب غير معروف' }, 400);
});
