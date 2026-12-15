// أدوات الاشتراك المشتركة • برمجة أبو نواف
// الكود = 3 حروف تاريخ الانتهاء + 9 حروف توقيع، مربوط برقم الشاشة
export const AB = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
const BASE = Date.UTC(2026, 0, 1);
export const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
  'Access-Control-Allow-Headers': 'Content-Type',
  'Cache-Control': 'no-store'
};
export const json = (o, s) => new Response(JSON.stringify(o), { status: s || 200, headers: { 'Content-Type': 'application/json; charset=utf-8', ...CORS } });

export function enc(n, len) { let s = ''; for (let i = 0; i < len; i++) { s = AB[n % 32] + s; n = Math.floor(n / 32) } return s }
export function dec(s) { let n = 0; for (const c of s) { const i = AB.indexOf(c); if (i < 0) return -1; n = n * 32 + i } return n }
export const dayToDate = d => new Date(BASE + d * 864e5).toISOString().slice(0, 10);
export const today = () => Math.floor((Date.now() - BASE) / 864e5);

export async function sig(secret, dev, day) {
  const key = await crypto.subtle.importKey('raw', new TextEncoder().encode('tatbeeqati-lic:' + secret), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const b = new Uint8Array(await crypto.subtle.sign('HMAC', key, new TextEncoder().encode(dev + '|' + day)));
  let n = 0n; for (let i = 0; i < 6; i++) n = (n << 8n) | BigInt(b[i]);
  let s = ''; for (let i = 0; i < 9; i++) { s = AB[Number(n % 32n)] + s; n /= 32n }
  return s;
}
export const cleanCode = c => String(c || '').toUpperCase().replace(/[^A-Z0-9]/g, '').replace(/O/g, '0').replace(/I/g, '1');
export const cleanDev = d => String(d || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 16);
export function secretOf(env) { return env.ADMIN_PASS || '' }

// سر الأكواد صار منفصل عن كلمة سر لوحة التحكم • برمجة أبو نواف
// الأكواد الجديدة تنحسب من سر طويل عشوائي محفوظ في قاعدة البيانات (ما يطلع لأحد)
// والأكواد القديمة تبقى شغّالة: نحفظ السر القديم مرة وحدة، فلو تغيّرت كلمة سر اللوحة ما تتأثر
let SEC = null;
export async function licSecrets(env) {
  if (SEC) return SEC;
  let cur = String(env.LIC_SECRET || ''), old = '', fromDb = false;
  if (env.DB) {
    try {
      await env.DB.prepare('CREATE TABLE IF NOT EXISTS cfg(k TEXT PRIMARY KEY, v TEXT)').run();
      if (env.ADMIN_PASS) await env.DB.prepare("INSERT OR IGNORE INTO cfg(k,v) VALUES('lic_old',?)").bind(String(env.ADMIN_PASS)).run();
      if (!cur) {
        const r = new Uint8Array(32); crypto.getRandomValues(r);
        await env.DB.prepare("INSERT OR IGNORE INTO cfg(k,v) VALUES('lic_new',?)").bind([...r].map(x => x.toString(16).padStart(2, '0')).join('')).run();
      }
      const rows = (await env.DB.prepare("SELECT k,v FROM cfg WHERE k IN ('lic_old','lic_new')").all()).results || [];
      for (const x of rows) { if (x.k === 'lic_old') old = x.v; if (x.k === 'lic_new' && !cur) cur = x.v }
      fromDb = true;
    } catch (e) {}
  }
  if (!old) old = String(env.ADMIN_PASS || '');
  if (!cur) cur = old; // بدون قاعدة بيانات نرجع للطريقة القديمة
  const s = { cur, old: old && old !== cur ? old : '' };
  if (fromDb) SEC = s;
  return s;
}
// يتأكد من الكود: strict = تفعيل جديد، فالكود القديم لازم يكون مسجّل عندنا (يعني طلع منّا فعلًا)
export async function checkCode(env, devIn, codeIn, strict) {
  const dev = cleanDev(devIn), code = cleanCode(codeIn);
  if (code.length !== 12) return { ok: false, day: -1 };
  const day = dec(code.slice(0, 3)); if (day < 0) return { ok: false, day };
  const S = await licSecrets(env);
  if (S.cur && (await sig(S.cur, dev, day)) === code.slice(3)) return { ok: true, day };
  if (S.old && (await sig(S.old, dev, day)) === code.slice(3)) {
    if (!strict) return { ok: true, day, old: true };
    if (!env.DB) return { ok: true, day, old: true };
    try { const r = await env.DB.prepare('SELECT code FROM codes WHERE code=?').bind(code).first(); if (r) return { ok: true, day, old: true } } catch (e) { return { ok: true, day, old: true } }
  }
  return { ok: false, day };
}
