// إدارة الكوبونات (للمدير الرئيسي بس) • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { couponsReady, saveCoupon, cleanCoupon } from '../../lib/coupons.js';
import { adminLog } from '../../lib/catalog.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await couponsReady(env.DB);
  return out({ ok: true, coupons: (await env.DB.prepare('SELECT * FROM coupons ORDER BY t DESC').all()).results || [] });
});
export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await couponsReady(env.DB);
  const b = await body(request), code = cleanCoupon(b.code);
  if (b.action === 'save') { const r = await saveCoupon(env.DB, b.c || {}); if (r.ok) await adminLog(env.DB, 'coupon-save', r.code); return out(r); }
  if (b.action === 'toggle') { await env.DB.prepare('UPDATE coupons SET active=1-active WHERE code=?').bind(code).run(); await adminLog(env.DB, 'coupon-toggle', code); return out({ ok: true }); }
  if (b.action === 'delete') { await env.DB.prepare('DELETE FROM coupons WHERE code=?').bind(code).run(); await adminLog(env.DB, 'coupon-delete', code); return out({ ok: true }); }
  return out({ ok: false }, 400);
});
