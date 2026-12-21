// أكواد متجر رمز للمدير: «كم باقي» أو «سوّ أكواد جديدة» عشان تنحط في مخزون منتج رمز • برمجة أبو نواف
import { json, CORS } from '../../lib/lic.js';
import { passCheck } from '../../lib/guard.js';
import { makeVouchers, voucherCounts } from '../../lib/vouchers.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
export async function onRequestPost({ request, env }) {
  if (!env.DB) return json({ ok: false, msg: 'قاعدة البيانات مو جاهزة' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const pc = await passCheck(request, env, b.pass);
  if (pc === 'locked') return json({ ok: false, msg: 'محاولات كثيرة غلط، جرّب بعد ربع ساعة' }, 429);
  if (pc !== 'ok') return json({ ok: false, msg: 'كلمة السر غلط' }, 403);
  const n = Math.min(200, Math.max(0, parseInt(b.make, 10) || 0));
  const made = n ? await makeVouchers(env, n) : [];
  return json({ ok: true, made, ...(await voucherCounts(env)) });
}
