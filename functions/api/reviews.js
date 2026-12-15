import { out, opts, day, who, clip, hasLink, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
export const onRequestOptions = opts;
const pw = v => { v = String(v || ''); try { v = decodeURIComponent(v) } catch (e) {} return v.trim() };
// خانة «رد أبو نواف» على كل تعليق (تنضاف للجدول أول مرة لو ما كانت موجودة)
async function ready(db) {
  try { await db.prepare('ALTER TABLE reviews ADD COLUMN reply TEXT').run() } catch (e) {}
  try { await db.prepare('ALTER TABLE reviews ADD COLUMN rt INTEGER').run() } catch (e) {}
}
async function rows(db) {
  try { return (await db.prepare('SELECT rowid id, app, stars, name, body, t, reply, rt FROM reviews ORDER BY t DESC LIMIT 2000').all()).results }
  catch (e) { await ready(db); return (await db.prepare('SELECT rowid id, app, stars, name, body, t, reply, rt FROM reviews ORDER BY t DESC LIMIT 2000').all()).results }
}
const TOPIC = 'abunawaf-msg-7832b250393b';
const notify = (env, app, stars) => fetch('https://ntfy.sh/', {
  method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ topic: env.NTFY_TOPIC || TOPIC, title: '⭐ تقييم جديد', message: '★'.repeat(stars) + ' · ' + app + ' — افتح تطبيقاتي عشان ترد عليه', tags: ['star'] })
}).catch(() => {});

export async function onRequestGet({ env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const apps = {};
  for (const x of await rows(env.DB)) {
    const a = apps[x.app] || (apps[x.app] = { sum: 0, count: 0, items: [] });
    a.sum += x.stars; a.count++;
    a.items.push({ id: x.id, name: x.name, stars: x.stars, text: x.body, t: x.t, reply: x.reply || '', rt: x.rt || 0 });
  }
  for (const k in apps) { apps[k].avg = Math.round(apps[k].sum / apps[k].count * 10) / 10; delete apps[k].sum }
  return out({ ok: true, apps });
}

export async function onRequestPost({ request, env, waitUntil }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const b = await body(request);
  // رد أبو نواف على تعليق
  if (b.reply !== undefined) {
    { const g = await adminGate(request, env, out); if (g) return g; }
    const id = parseInt(b.id, 10);
    if (!id) return out({ ok: false, error: 'bad' });
    await ready(env.DB);
    const r = clip(b.reply, 400);
    await env.DB.prepare('UPDATE reviews SET reply=?, rt=? WHERE rowid=?').bind(r || null, r ? Date.now() : null, id).run();
    return out({ ok: true });
  }
  const app = clip(b.app, 30).replace(/[^\w-]/g, ''), stars = parseInt(b.stars, 10);
  if (!app || !(stars >= 1 && stars <= 5)) return out({ ok: false, error: 'bad' });
  const name = clip(b.name, 30), text = clip(b.text, 400);
  if (hasLink(name + ' ' + text)) return out({ ok: false, error: 'links' });
  const w = await who(request), key = w + '|' + day();
  const dup = await env.DB.prepare('SELECT 1 FROM reviews WHERE app=? AND ip=?').bind(app, key).first();
  if (dup) return out({ ok: false, error: 'once' });
  const recent = await env.DB.prepare('SELECT count(*) n FROM reviews WHERE ip LIKE ? AND t>?').bind(w + '|%', Date.now() - 60e3).first();
  if (recent.n >= 3) return out({ ok: false, error: 'slow' });
  await env.DB.prepare('INSERT INTO reviews(app,stars,name,body,ip,t) VALUES(?,?,?,?,?,?)').bind(app, stars, name, text, key, Date.now()).run();
  const p = notify(env, app, stars); if (waitUntil) waitUntil(p);
  return out({ ok: true });
}
