import { json, CORS } from '../../lib/lic.js';
import { ppReady, PRICE, CUR } from '../../lib/pp.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
export async function onRequestGet({ env }) {
  if (!ppReady(env)) return json({ ok: false, msg: 'الدفع للحين ما تجهّز' }, 503);
  return json({ ok: true, clientId: String(env.PAYPAL_CLIENT_ID).replace(/\s+/g, ''), price: PRICE, cur: CUR, sandbox: env.PAYPAL_MODE === 'sandbox' });
}
