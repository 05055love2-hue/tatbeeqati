// الدفع بمدى عن طريق متجرك في رمز (rmz.gg) • برمجة أبو نواف
// يحتاج في إعدادات كلاودفلير: RMZ_PUBLIC_KEY (المفتاح العام rmz_pk_... من لوحة رمز ← الإعدادات ← التضمين)
// و RMZ_PRODUCT_ID (رقم منتج «اشتراك لانشراتي سنة» في متجرك). المفتاح العام مو سري، ينحط في صفحات الناس عادي.
export const PRICE_SAR = 30;
const BASE_URL = 'https://embed.rmz.gg/api/embed';
// المفتاح العام ورقم المنتج مو سريين (يطلعون في كود التضمين نفسه)، فنحطهم هنا،
// ولو انحطوا في إعدادات كلاودفلير يغلبون على هذي القيم.
const DEFAULT_KEY = 'rmz_pk_20955_kcuU5jPaNH4jKoayzND3wkdg';
const DEFAULT_PRODUCT = '150732';
export const rmzKey = env => String(env.RMZ_PUBLIC_KEY || DEFAULT_KEY).trim();
export const rmzProduct = env => String(env.RMZ_PRODUCT_ID || DEFAULT_PRODUCT).trim();
export const rmzReady = env => !!(rmzKey(env) && rmzProduct(env));
export async function rmz(env, path, method, body, origin) {
  const h = { Accept: 'application/json', 'Content-Type': 'application/json', 'X-Embed-Key': rmzKey(env) };
  if (origin) h.Origin = origin;
  const r = await fetch(BASE_URL + path, { method, headers: h, body: body ? JSON.stringify(body) : undefined });
  let j = {}; try { j = await r.json() } catch (e) {}
  return { status: r.status, j };
}
// تذكرة موقّعة تربط عملية الدفع برقم الشاشة، عشان ما أحد يستخدم دفعته لشاشة ثانية
async function mac(secret, s) {
  const k = await crypto.subtle.importKey('raw', new TextEncoder().encode(secret), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const b = new Uint8Array(await crypto.subtle.sign('HMAC', k, new TextEncoder().encode('rmz|' + s)));
  return [...b.slice(0, 12)].map(x => x.toString(16).padStart(2, '0')).join('');
}
export async function makeTicket(secret, ck, dev, ref, day) {
  const s = [ck, dev, ref || '0', day].join('.');
  return s + '.' + await mac(secret, s);
}
export async function readTicket(secret, t) {
  const p = String(t || '').split('.');
  if (p.length !== 5) return null;
  const s = p.slice(0, 4).join('.');
  if (await mac(secret, s) !== p[4]) return null;
  return { ck: p[0], dev: p[1], ref: p[2] === '0' ? '' : p[2], day: parseInt(p[3], 10) };
}
