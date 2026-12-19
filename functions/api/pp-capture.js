import { saveCode, codesReady } from '../../lib/codes.js';
import { addRef } from '../../lib/refs.js';
import { json, CORS, cleanDev, enc, sig, dayToDate, licSecrets } from '../../lib/lic.js';
import { ppReady, pp, PRICE, CUR } from '../../lib/pp.js';
import { claimOrder, deliverOrder } from '../../lib/orders.js';
const BASE = Date.UTC(2026, 0, 1);
export const onRequestOptions = () => new Response(null, { headers: CORS });
// يأكد الدفع من باي بال نفسه، وبعدها يطلّع كود سنة مربوط برقم الشاشة
export async function onRequestPost({ request, env }) {
  const secret = (await licSecrets(env)).cur;
  if (!ppReady(env) || !secret) return json({ ok: false, msg: 'الدفع للحين ما تجهّز' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const id = String(b.id || '').replace(/[^A-Z0-9]/gi, ''); if (!id) return json({ ok: false, msg: 'رقم الطلب ناقص' }, 400);
  let r = await pp(env, '/v2/checkout/orders/' + id + '/capture', 'POST');
  if (r.j.status !== 'COMPLETED') r = await pp(env, '/v2/checkout/orders/' + id, 'GET');
  const o = r.j, u = (o.purchase_units || [])[0] || {};
  // «معلّقة» (PENDING) تعني إن الفلوس انخصمت من العميل ووصلت حسابك بس باي بال حاجزها فترة، فنعطيه الكود
  const caps = (u.payments || {}).captures || [];
  const cap = caps.find(c => c.status === 'COMPLETED') || caps.find(c => c.status === 'PENDING');
  if (o.status !== 'COMPLETED' || !cap) return json({ ok: false, msg: 'الدفع ما اكتمل، أرسل رقم شاشتك ورقم العملية على تيك توك @azoozz1407 ونفعّلك' }, 402);
  if (cap.amount.currency_code !== CUR || parseFloat(cap.amount.value) < parseFloat(PRICE)) return json({ ok: false, msg: 'المبلغ ناقص' }, 402);
  const cidParts = String(u.custom_id || cap.custom_id || '').split('-');
  const dev = cleanDev(cidParts[0]), ref = cleanDev(cidParts[1] || ''); if (dev.length < 8) return json({ ok: false, msg: 'رقم الشاشة ناقص' }, 400);
  const paidDay = Math.floor((Date.parse(cap.create_time || o.create_time || Date.now()) - BASE) / 864e5);
  // لو نفس الطلب تأكد من قبل نرجّع نفس الكود، ولو عنده اشتراك شغّال تنضاف السنة على نهايته
  let day = paidDay + 365, prior = null;
  if (env.DB) {
    await codesReady(env.DB);
    prior = await env.DB.prepare('SELECT code, dev, exp FROM codes WHERE order_id=? OR order_id LIKE ?').bind(id, id + ' / %').first();
    if (prior) return json({ ok: true, code: prior.code.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: prior.exp, dev: prior.dev });
    const cur = await env.DB.prepare('SELECT max(exp) e FROM codes WHERE dev=? AND COALESCE(revoked,0)=0').bind(dev).first();
    const end = cur && cur.e ? Math.round((Date.parse(cur.e) - BASE) / 864e5) : 0;
    if (end > paidDay) day = end + 365;
  }
  const py = o.payer || {}, nm = py.name || {};
  const payer = ((nm.given_name || '') + ' ' + (nm.surname || '')).trim();
  // نحجز الدفعة: لو وصل تأكيد ثاني لنفس الدفعة في نفس اللحظة ياخذ نفس التاريخ، فما تنضاف سنة زيادة
  const claim = await claimOrder(env, { pay_ref: 'pp:' + id, dev, day, method: 'paypal', amount: cap.amount.value, cur: cap.amount.currency_code,
    name: payer, email: py.email_address || '' });
  if (claim && claim.day) day = claim.day;
  const code = enc(day, 3) + await sig(secret, dev, day);
  await saveCode(env, { code, dev, exp: dayToDate(day), src: 'paypal', order_id: id + (cap.id ? ' / ' + cap.id : ''),
    payer, email: py.email_address || '',
    amount: cap.amount.value, cur: cap.amount.currency_code, pstatus: cap.status });
  if (claim) await deliverOrder(env, claim.id, code);
  if (ref.length >= 8 && ref !== dev) await addRef(env, dev, ref);
  return json({ ok: true, code: code.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: dayToDate(day), dev });
}
