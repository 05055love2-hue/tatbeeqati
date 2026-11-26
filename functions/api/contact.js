// رسائل «تواصل معي» في موقع تطبيقاتي — برمجة أبو نواف
// الزائر يرسل اقتراح أو مشكلة، وأبو نواف يقرأها من صفحة #inbox بالرمز السري
const CODE_HASH = 'b5db82f43b9b4a2495780f003f2c4f5b523fffb3d22abc17e73e96b9e829ae46';
const KINDS = ['idea', 'bug', 'other', 'order'];
// تنبيه على جوال أبو نواف (تطبيق ntfy) — بدون محتوى الرسالة، بس إنه وصل شي جديد
const NTFY_TOPIC = 'abunawaf-vdytru2gzu';
function notify(ctx, title, message) {
  const p = fetch('https://ntfy.sh/', { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ topic: NTFY_TOPIC, title, message, tags: ['envelope'], click: 'https://tatbeeqati-sa.pages.dev/#inbox' }) }).catch(() => {});
  if (ctx && ctx.waitUntil) ctx.waitUntil(p);
}

const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Methods': 'GET,POST,DELETE,OPTIONS',
  'Access-Control-Allow-Headers': 'Content-Type',
};
const json = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store', ...CORS } });

async function sha(s) {
  const d = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s));
  return [...new Uint8Array(d)].map(b => b.toString(16).padStart(2, '0')).join('');
}
const clean = (s, n) => String(s || '').replace(/[\u0000-\u0008\u000B-\u001F\u007F]/g, '').trim().slice(0, n);
async function ready(db) {
  await db.prepare(`CREATE TABLE IF NOT EXISTS messages (
    id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, app TEXT, name TEXT, reach TEXT, body TEXT NOT NULL,
    cc TEXT, ip TEXT, t INTEGER NOT NULL)`).run();
}
async function allowed(request, db) {
  const code = new URL(request.url).searchParams.get('code') || '';
  if (!code || (await sha(code.trim().toUpperCase())) !== CODE_HASH) {
    // تمهيل اللي يجرّب رموز كثيرة
    await new Promise(r => setTimeout(r, 800));
    return false;
  }
  return true;
}

export async function onRequestOptions() { return new Response(null, { headers: CORS }); }

export async function onRequestPost(ctx) {
  const { request, env } = ctx;
  if (!env.DB) return json({ error: 'no-db' }, 503);
  let b; try { b = await request.json(); } catch { return json({ error: 'bad' }, 400); }
  const kind = KINDS.includes(b.kind) ? b.kind : 'other';
  const body = clean(b.text, 1000);
  if (body.length < 3) return json({ error: 'empty' }, 400);
  await ready(env.DB);
  const ip = (await sha((request.headers.get('CF-Connecting-IP') || '') + '|msg')).slice(0, 24);
  const now = Date.now();
  const n = await env.DB.prepare('SELECT COUNT(*) c FROM messages WHERE ip=? AND t>?').bind(ip, now - 36e5).first();
  if (n.c >= 3) return json({ error: 'slow' }, 429);
  const cc = String((request.cf && request.cf.country) || '').slice(0, 2);
  await env.DB.prepare('INSERT INTO messages (kind, app, name, reach, body, cc, ip, t) VALUES (?,?,?,?,?,?,?,?)')
    .bind(kind, clean(b.app, 30), clean(b.name, 40) || 'زائر', clean(b.reach, 80), body, cc, ip, now).run();
  notify(ctx, 'وصلتك رسالة جديدة 📩', ({ idea: 'اقتراح جديد', bug: 'بلاغ عن مشكلة', other: 'رسالة جديدة', order: '🛒 طلب تصميم جديد بـ٥٠ ريال' })[kind] + ' في موقع تطبيقاتي — اضغط عشان تقرأها');
  return json({ ok: true });
}

export async function onRequestGet({ request, env }) {
  if (!env.DB) return json({ error: 'no-db' }, 503);
  if (!(await allowed(request, env.DB))) return json({ error: 'code' }, 403);
  await ready(env.DB);
  const r = await env.DB.prepare('SELECT id, kind, app, name, reach, body, cc, t FROM messages ORDER BY t DESC LIMIT 200').all();
  return json({ items: r.results });
}

export async function onRequestDelete({ request, env }) {
  if (!env.DB) return json({ error: 'no-db' }, 503);
  if (!(await allowed(request, env.DB))) return json({ error: 'code' }, 403);
  await env.DB.prepare('DELETE FROM messages WHERE id=?').bind(Number(new URL(request.url).searchParams.get('id'))).run();
  return json({ ok: true });
}
