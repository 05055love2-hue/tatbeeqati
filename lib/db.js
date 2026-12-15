// أدوات قاعدة البيانات للموقع • برمجة أبو نواف
export const H = { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store', 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Methods': 'GET, POST, DELETE, OPTIONS', 'Access-Control-Allow-Headers': 'Content-Type, X-Pass' };
export const out = (o, s) => new Response(JSON.stringify(o), { status: s || 200, headers: H });
export const opts = () => new Response(null, { headers: H });
export const day = () => new Date().toISOString().slice(0, 10);
// بصمة مجهولة للزائر (ما نحفظ الآي بي نفسه)
export async function who(request) {
  const ip = request.headers.get('CF-Connecting-IP') || '', ua = request.headers.get('User-Agent') || '';
  const b = new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode('tq|' + ip + '|' + ua)));
  return [...b.slice(0, 8)].map(x => x.toString(16).padStart(2, '0')).join('');
}
export const cc = request => ((request.cf && request.cf.country) || 'XX').toUpperCase();
export const clip = (v, n) => String(v || '').replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, n);
export const hasLink = t => /(https?:|www\.|\.com|\.net|\.sa\b|@\w|\d[\d\s-]{7,})/i.test(t);
export async function body(request) { try { return await request.json() } catch (e) { return {} } }
