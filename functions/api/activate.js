import { day as today10, cc } from '../../lib/db.js';
import { markActivated, isRevoked } from '../../lib/codes.js';
import { noteActivate } from '../../lib/onescreen.js';
import { json, CORS, cleanCode, cleanDev, dayToDate, today, licSecrets, checkCode } from '../../lib/lic.js';
import { isVoucher, redeemVoucher } from '../../lib/vouchers.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
export async function onRequestPost({ request, env }) {
  const S = await licSecrets(env);
  if (!S.cur) return json({ ok: false, msg: 'خدمة التفعيل للحين ما تجهّزت' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const dev = cleanDev(b.dev), code = cleanCode(b.code);
  if (dev.length !== 10 || code.length !== 12) return json({ ok: false, msg: 'الكود غلط، تأكد منه' });
  // كود من متجر رمز (يبدأ بـ RZ): نطلّع له كود سنة مربوط بشاشته، والتطبيق ياخذه لحاله خلال ثواني (api/mycode)
  if (isVoucher(code)) {
    const v = await redeemVoucher(env, request, dev, code, cc(request));
    if (!v.ok) return json({ ok: false, msg: v.msg });
    return json({ ok: false, voucher: true, code: v.code, exp: v.exp, msg: '✅ كود المتجر انقبل، اشتراكك يتفعّل لحاله خلال ثواني…' });
  }
  const ck = await checkCode(env, dev, code, true), day = ck.day;
  if (!ck.ok) return json({ ok: false, msg: 'الكود غلط أو مو لهذي الشاشة' });
  if (await isRevoked(env, code)) return json({ ok: false, msg: 'هذا الكود موقوف، تواصل مع أبو نواف' });
  if (day < today()) return json({ ok: false, msg: 'الكود منتهي من ' + dayToDate(day) });
  await markActivated(env, code, dev, dayToDate(day), cc(request));
  // نسجّل النسخة اللي فعّلت (كود واحد = شاشة وحدة). لو صار خطأ، التفعيل يمشي عادي
  try { await noteActivate(env, code, dev, b.inst, b.model, cc(request)) } catch (e) {}
  // نسجّل الشاشة مشتركة في العدّاد على طول (لو صار خطأ، التفعيل يمشي عادي)
  try {
    const d10 = String(b.dev || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 32);
    if (env.DB && d10.length >= 8 && d10 !== 'VETW5XPWJZ' && d10 !== '624VRCV7DR') {
      await env.DB.prepare('CREATE TABLE IF NOT EXISTS installs(dev TEXT PRIMARY KEY, app TEXT, first TEXT, last TEXT, ver TEXT, sub INTEGER DEFAULT 0, cc TEXT)').run();
      const t = today10();
      await env.DB.prepare('INSERT INTO installs(dev,app,first,last,ver,sub,cc) VALUES(?,?,?,?,?,1,?) ON CONFLICT(dev) DO UPDATE SET sub=1, last=excluded.last')
        .bind(d10, 'lanshrati', t, t, '', cc(request)).run();
    }
  } catch (e) {}
  return json({ ok: true, exp: dayToDate(day) });
}
