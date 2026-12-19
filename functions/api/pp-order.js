import { json, CORS, cleanDev } from '../../lib/lic.js';
import { ppReady, pp, PRICE, CUR } from '../../lib/pp.js';
import { openOrder } from '../../lib/orders.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
export async function onRequestPost({ request, env }) {
  if (!ppReady(env)) return json({ ok: false, msg: 'الدفع للحين ما تجهّز' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const dev = cleanDev(b.dev); if (dev.length !== 10) return json({ ok: false, msg: 'رقم الشاشة لازم 10 خانات مثل ما يطلع في لانشراتي ← الاشتراك' }, 400);
  // رمز اللي دعاه (ادعُ صاحبك): ينحفظ مع الطلب، وبعد الدفع ياخذ صاحب الرمز شهر مجاني
  const ref = cleanDev(b.ref); const cid = ref.length >= 8 && ref !== dev ? dev + '-' + ref : dev;
  let r;
  try { r = await pp(env, '/v2/checkout/orders', 'POST', {
    intent: 'CAPTURE',
    purchase_units: [{ custom_id: cid, description: 'اشتراك لانشراتي سنة - ' + dev, amount: { currency_code: CUR, value: PRICE } }],
    application_context: { brand_name: 'لانشراتي', shipping_preference: 'NO_SHIPPING', user_action: 'PAY_NOW' }
  }); } catch (e) {
    const auth = String(e.message).startsWith('AUTH');
    return json({ ok: false, msg: auth ? 'مفاتيح باي بال غلط أو ناقصة (رمز 1)' : 'ما قدرت أكلم باي بال (رمز 2)', detail: String(e.message).slice(0, 200) }, 502);
  }
  if (!r.j.id) return json({ ok: false, msg: 'باي بال رفض بدء الدفع (رمز 3)', detail: ((r.j.name || '') + ' ' + (r.j.message || '') + ' ' + JSON.stringify(r.j.details || '')).slice(0, 300) }, 502);
  // سجل الطلب: «بانتظار الدفع» لين باي بال يأكد
  await openOrder(env, { pay_ref: 'pp:' + String(r.j.id).replace(/[^A-Z0-9]/gi, ''), dev, method: 'paypal', amount: PRICE, cur: CUR });
  return json({ ok: true, id: r.j.id });
}
