import { saveCode } from '../../lib/codes.js';
import { json, CORS, cleanDev, enc, sig, dayToDate, today, secretOf, licSecrets } from '../../lib/lic.js';
import { passCheck } from '../../lib/guard.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
export async function onRequestPost({ request, env }) {
  const secret = secretOf(env);
  if (!secret) return json({ ok: false, msg: 'لازم تضيف كلمة السر ADMIN_PASS في إعدادات Cloudflare' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const pc = await passCheck(request, env, b.pass);
  if (pc === 'locked') return json({ ok: false, msg: 'محاولات كثيرة غلط، جرّب بعد ربع ساعة' }, 429);
  if (pc !== 'ok') return json({ ok: false, msg: 'كلمة السر غلط' }, 403);
  const dev = cleanDev(b.dev);
  if (dev.length !== 10) return json({ ok: false, msg: 'رقم الشاشة لازم 10 خانات مثل ما يطلع في لانشراتي ← الاشتراك' });
  const days = Math.max(1, Math.min(3660, parseInt(b.days, 10) || 365));
  const day = today() + days;
  const code = enc(day, 3) + await sig((await licSecrets(env)).cur, dev, day);
  await saveCode(env, { code, dev, exp: dayToDate(day), src: 'manual' });
  return json({ ok: true, code: code.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: dayToDate(day), dev });
}
