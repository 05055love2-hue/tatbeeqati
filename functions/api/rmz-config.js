import { json, CORS } from '../../lib/lic.js';
import { rmzReady, PRICE_SAR } from '../../lib/rmz.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
export const onRequestGet = ({ env }) => rmzReady(env)
  ? json({ ok: true, price: PRICE_SAR })
  : json({ ok: false, msg: 'الدفع بمدى للحين ما تجهّز' }, 503);
