import { out, opts, who, cc, clip, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { ensureIndexes } from '../../lib/indexes.js';
export const onRequestOptions = opts;
const pw = v => { v = String(v || ''); try { v = decodeURIComponent(v) } catch (e) {} return v.trim() };
// ينشئ جدول الرسائل لو ما كان موجود (القاعدة الجديدة بعد نقل الموقع كانت بدونه)
const ready = db => db.prepare('CREATE TABLE IF NOT EXISTS messages(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT, app TEXT, name TEXT, reach TEXT, body TEXT, cc TEXT, ip TEXT, t INTEGER)').run();
// أعمدة الرد تنضاف للجدول مرة وحدة
let COLS = false; // أعمدة الرد انضافت؟ (عشان سؤال الشاشات كل 3 دقايق ما يعيد الإضافة كل مرة)
const replyCols = async db => { if (COLS) return; for (const c of ['reply TEXT', 'rt INTEGER', 'dev TEXT', "status TEXT DEFAULT 'new'", 'st_t INTEGER']) { try { await db.prepare('ALTER TABLE messages ADD COLUMN ' + c).run() } catch (e) {} } COLS = true; };
// رقم الشاشة (XXXX-XXXX-XX) من خانة التواصل أو من نص الرسالة
const screenOf = t => { const m = String(t || '').toUpperCase().match(/(?<![A-Z0-9])([A-Z0-9]{4})-([A-Z0-9]{4})-([A-Z0-9]{2})(?![A-Z0-9])/); return m ? m[1] + m[2] + m[3] : '' };
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
// إشعار على جوال أبو نواف (تطبيق ntfy) — بدون نص الرسالة ولا معلومات المرسل
const TOPIC = 'abunawaf-msg-7832b250393b';
const KN = { appidea: '🚀 فكرة تطبيق', idea: '💡 اقتراح', bug: '🐞 مشكلة', other: '💬 رسالة' };
const notify = (env, kind, app) => fetch('https://ntfy.sh/', {
  method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ topic: env.NTFY_TOPIC || TOPIC, title: '📩 رسالة جديدة في موقعك', message: (KN[kind] || '💬 رسالة') + (app ? ' · ' + app : '') + ' — اضغط عشان تفتح صفحة الإدارة', click: 'https://tatbeeqati-app.pages.dev/admin?inbox=1', tags: ['envelope'] })
}).catch(() => {});
// يرسل الزائر رسالة
export const onRequestPost = safe(async ({ request, env, waitUntil }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  await ready(env.DB);
  const b = await body(request);
  // تذكرة دعم: تغيير الحالة (جديدة، قيد المعالجة، مغلقة)
  if (new URL(request.url).searchParams.has('status')) {
    const g = await adminGate(request, env, out, ['support']); if (g) return g;
    await replyCols(env.DB);
    const st = ['new', 'progress', 'closed'].includes(b.status) ? b.status : null;
    if (!st) return out({ ok: false }, 400);
    await env.DB.prepare('UPDATE messages SET status=?, st_t=? WHERE id=?').bind(st, Date.now(), parseInt(b.id, 10) || 0).run();
    return out({ ok: true });
  }
  // رد أبو نواف على رسالة (بكلمة السر)، ويطلع للعميل داخل لانشراتي
  if (new URL(request.url).searchParams.has('reply')) {
    const g = await adminGate(request, env, out, ['support']); if (g) return g;
    await replyCols(env.DB);
    const m = await env.DB.prepare('SELECT reach, body FROM messages WHERE id=?').bind(parseInt(b.id, 10) || 0).first();
    const dev = m ? screenOf(m.reach) || screenOf(m.body) : '', reply = String(b.reply || '').trim().slice(0, 800);
    if (!dev || !reply) return out({ ok: false, error: 'no-screen', msg: 'الرسالة ما فيها رقم شاشة' });
    await env.DB.prepare("UPDATE messages SET reply=?, rt=?, dev=?, status=CASE WHEN COALESCE(status,'new')='new' THEN 'progress' ELSE status END WHERE id=?").bind(reply, Date.now(), dev, parseInt(b.id, 10)).run();
    return out({ ok: true });
  }
  const kind = ['idea', 'bug', 'other', 'appidea'].includes(b.kind) ? b.kind : 'other';
  const text = clip(b.body, 1500);
  if (text.length < 3) return out({ ok: false, error: 'empty' });
  const w = await who(request);
  const recent = await env.DB.prepare('SELECT count(*) n FROM messages WHERE ip=? AND t>?').bind(w, Date.now() - 600e3).first();
  if (recent.n >= 5) return out({ ok: false, error: 'slow' });
  await env.DB.prepare('INSERT INTO messages(kind,app,name,reach,body,cc,ip,t) VALUES(?,?,?,?,?,?,?,?)')
    .bind(kind, clip(b.app, 40), clip(b.name, 40), clip(b.reach, 80), text, cc(request), w, Date.now()).run();
  const n = notify(env, kind, clip(b.app, 40));
  if (waitUntil) waitUntil(n); else await n;
  return out({ ok: true });
});
// صندوق الرسائل (لك بس، بكلمة السر)
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  // الشاشة تسأل عن الردود اللي تخصها (برقمها)
  const q = new URL(request.url).searchParams.get('dev');
  if (q !== null) {
    const dev = q.toUpperCase().replace(/[^A-Z0-9]/g, '');
    if (dev.length !== 10) return out({ ok: false, error: 'dev' });
    await ready(env.DB); await replyCols(env.DB); await ensureIndexes(env.DB);
    const r = await env.DB.prepare('SELECT id, substr(body,1,200) body, reply, rt FROM messages WHERE dev=? AND reply IS NOT NULL ORDER BY rt DESC LIMIT 10').bind(dev).all();
    return out({ ok: true, items: r.results });
  }
  { const g = await adminGate(request, env, out, ['support']); if (g) return g; }
  await ready(env.DB); await replyCols(env.DB);
  const r = await env.DB.prepare("SELECT id,kind,app,name,reach,body,cc,t,reply,rt,COALESCE(status,'new') status FROM messages ORDER BY t DESC LIMIT 300").all();
  return out({ ok: true, items: r.results.map(m => ({ ...m, screen: screenOf(m.reach) || screenOf(m.body) })) });
});
export const onRequestDelete = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out, ['support']); if (g) return g; }
  const id = parseInt(new URL(request.url).searchParams.get('id'), 10);
  await env.DB.prepare('DELETE FROM messages WHERE id=?').bind(id).run();
  return out({ ok: true });
});
