// الدفع بباي بال • برمجة أبو نواف
export const PRICE = '8.00', CUR = 'USD'; // تقريبًا 30 ريال
const base = env => (env.PAYPAL_MODE === 'sandbox' ? 'https://api-m.sandbox.paypal.com' : 'https://api-m.paypal.com');
// يشيل أي مسافات أو أسطر انلصقت بالغلط مع المفتاح
const clean = v => String(v || '').replace(/\s+/g, '');
export const ppReady = env => !!(env.PAYPAL_CLIENT_ID && env.PAYPAL_SECRET);
async function token(env) {
  const r = await fetch(base(env) + '/v1/oauth2/token', {
    method: 'POST',
    headers: { Authorization: 'Basic ' + btoa(clean(env.PAYPAL_CLIENT_ID) + ':' + clean(env.PAYPAL_SECRET)), 'Content-Type': 'application/x-www-form-urlencoded' },
    body: 'grant_type=client_credentials'
  });
  const j = await r.json(); if (!j.access_token) throw new Error('AUTH:' + (j.error || r.status) + ' ' + (j.error_description || '')); return j.access_token;
}
export async function pp(env, path, method, body) {
  const t = await token(env);
  const r = await fetch(base(env) + path, { method, headers: { Authorization: 'Bearer ' + t, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
  let j = {}; try { j = await r.json() } catch (e) {}
  return { status: r.status, j };
}
