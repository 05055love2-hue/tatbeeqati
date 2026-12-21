import { saveCode, codesReady } from '../../lib/codes.js';
import { addRef } from '../../lib/refs.js';
import { json, CORS, cleanDev, enc, sig, dayToDate, licSecrets } from '../../lib/lic.js';
import { rmzReady, rmzStatus, PRICE_SAR, readTicket } from '../../lib/rmz.js';
import { claimOrder, deliverOrder } from '../../lib/orders.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
// يسأل رمز نفسه: الطلب اندفع؟ لو إيه يطلّع كود سنة مربوط برقم الشاشة • برمجة أبو نواف
export async function onRequestPost({ request, env }) {
  const secret = (await licSecrets(env)).cur;
  if (!rmzReady(env) || !secret) return json({ ok: false, msg: 'الدفع بمدى للحين ما تجهّز' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const t = await readTicket(secret, b.tx);
  if (!t) return json({ ok: false, msg: 'رقم العملية غلط' }, 400);
  const dev = cleanDev(t.dev), ref = cleanDev(t.ref);
  if (dev.length !== 10) return json({ ok: false, msg: 'رقم الشاشة لازم 10 خانات' }, 400);
  // رمز يقول «اندفع» بس ما يعطي المبلغ، فنرجع لمبلغ الطلب اللي تأكدنا منه وقت فتح الطلب (rmz_pend)
  let pend = null;
  if (env.DB) { try { pend = await env.DB.prepare('SELECT * FROM rmz_pend WHERE ck=?').bind(t.ck).first() } catch (e) {} }
  // لو الطلب تأكد من قبل نرجّع كوده على طول بدون ما نسأل رمز
  if (env.DB) {
    try {
      await codesReady(env.DB);
      const done = await env.DB.prepare('SELECT code, dev, exp FROM codes WHERE order_id=? OR order_id LIKE ?').bind(t.ck, t.ck + ' / %').first();
      if (done) {
        try { await env.DB.prepare('UPDATE rmz_pend SET done=1 WHERE ck=? AND done=0').bind(t.ck).run() } catch (e) {}
        return json({ ok: true, code: done.code.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: done.exp, dev: done.dev });
      }
    } catch (e) {}
  }
  let r;
  try { r = await rmzStatus(env, t.ck, new URL(request.url).origin, pend && pend.t); }
  catch (e) { return json({ ok: false, wait: true, msg: 'ما قدرت أكلم رمز، جرّب بعد شوي' }, 502); }
  if (r.skip) return json({ ok: false, wait: true, msg: 'الدفع للحين ما اكتمل' }, 202);
  const d = (r.j && r.j.data) || {};
  if (r.status === 404) return json({ ok: false, msg: 'الطلب مو موجود في رمز' }, 404);
  if (!d.is_paid) return json({ ok: false, wait: true, msg: 'الدفع للحين ما اكتمل' }, 402);
  if (pend && pend.amount && parseFloat(pend.amount) < PRICE_SAR) return json({ ok: false, msg: 'مبلغ الطلب أقل من سعر الاشتراك' }, 402);
  // لو نفس الطلب تأكد من قبل نرجّع نفس الكود، ولو عنده اشتراك شغّال تنضاف السنة على نهايته (مثل باي بال)
  let day = t.day + 365;
  if (env.DB) {
    await codesReady(env.DB);
    const prior = await env.DB.prepare('SELECT code, dev, exp FROM codes WHERE order_id=? OR order_id LIKE ?').bind(t.ck, t.ck + ' / %').first();
    if (prior) return json({ ok: true, code: prior.code.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: prior.exp, dev: prior.dev });
    const cur = await env.DB.prepare('SELECT max(exp) e FROM codes WHERE dev=? AND COALESCE(revoked,0)=0').bind(dev).first();
    const BASE = Date.UTC(2026, 0, 1);
    const end = cur && cur.e ? Math.round((Date.parse(cur.e) - BASE) / 864e5) : 0;
    if (end > t.day) day = end + 365;
  }
  // نحجز الدفعة: لو وصل تأكيد ثاني لنفس الدفعة في نفس اللحظة ياخذ نفس التاريخ، فما تنضاف سنة زيادة
  const claim = await claimOrder(env, { pay_ref: 'rmz:' + t.ck, dev, day, method: 'rmz', amount: PRICE_SAR, cur: 'SAR',
    phone: pend && pend.mobile, email: pend && pend.email });
  if (claim && claim.day) day = claim.day;
  const code = enc(day, 3) + await sig(secret, dev, day);
  await saveCode(env, { code, dev, exp: dayToDate(day), src: 'rmz', order_id: t.ck + (d.order_id ? ' / ' + d.order_id : ''),
    payer: '', email: (pend && pend.email) || '', amount: String(PRICE_SAR), cur: 'SAR', pstatus: 'Paid' });
  if (claim) await deliverOrder(env, claim.id, code);
  // الطلب خلص: ما نرجع نسأل رمز عنه
  if (env.DB) { try { await env.DB.prepare('UPDATE rmz_pend SET done=1 WHERE ck=?').bind(t.ck).run() } catch (e) {} }
  if (ref.length >= 8 && ref !== dev) await addRef(env, dev, ref);
  return json({ ok: true, code: code.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: dayToDate(day), dev });
}
