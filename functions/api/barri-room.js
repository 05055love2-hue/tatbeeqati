// برّي: غرفة الرحلة — أعضاء لين ١٥، مواقعهم، رسائل صوتية مثل اللاسلكي، وزر استغاثة • برمجة أبو نواف
import { out, opts, body, clip } from '../../lib/db.js';
import { over } from '../../lib/guard.js';
export const onRequestOptions = opts;
const MAX = 15, LIVE = 30 * 60e3, KEEP = 24 * 3600e3;
const cleanCode = v => String(v || '').replace(/\D/g, '').slice(0, 6);
const cleanDev = v => String(v || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 32);
async function ready(db) {
  await db.prepare('CREATE TABLE IF NOT EXISTS room_members(code TEXT, dev TEXT, name TEXT, lat REAL, lon REAL, t INTEGER, PRIMARY KEY(code, dev))').run();
  await db.prepare('CREATE TABLE IF NOT EXISTS room_events(id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT, dev TEXT, name TEXT, kind TEXT, lat REAL, lon REAL, audio TEXT, t INTEGER)').run();
  await (await import('../../lib/indexes.js')).ensureIndexes(db); // فهرس: أحداث الغرفة تنقرا لغرفتها بس
}
const num = v => (isFinite(Number(v)) && v !== null && v !== '' ? Number(v) : null);

export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const b = await body(request), db = env.DB;
  await ready(db);
  const dev = cleanDev(b.dev), name = clip(b.name, 24) || 'بدون اسم', now = Date.now();
  if (dev.length < 6) return out({ ok: false, msg: 'جهاز غير معروف' });
  let code = cleanCode(b.code);
  const lat = num(b.lat), lon = num(b.lon);

  let created = false;
  if (b.act === 'create') {
    created = true;
    for (let k = 0; k < 8; k++) {
      code = String(100000 + Math.floor(Math.random() * 900000));
      const used = await db.prepare('SELECT count(*) n FROM room_members WHERE code=? AND t>?').bind(code, now - KEEP).first();
      if (!used.n) break;
    }
    b.act = 'join';
  }
  if (code.length !== 6) return out({ ok: false, msg: 'كود الغرفة لازم ٦ أرقام' });
  // تخمين أكواد الغرف: الانضمام لغرفة ما فيها أحد ينحسب محاولة، و٤٠ محاولة بالساعة توقف الجهاز ساعة
  if (b.act !== 'leave' && !created) {
    const mine = await db.prepare('SELECT count(*) n FROM room_members WHERE code=? AND dev=?').bind(code, dev).first();
    if (!mine.n) {
      const others = await db.prepare('SELECT count(*) n FROM room_members WHERE code=? AND t>?').bind(code, now - KEEP).first();
      if (!others.n) {
        if (await over(request, env, 'broom-miss', 40, 3600e3)) return out({ ok: false, msg: 'محاولات كثيرة، جرّب بعد ساعة' }, 429);
        return out({ ok: false, msg: 'ما لقيت غرفة بهالكود' });
      }
    }
  }

  if (b.act === 'join') {
    const n = await db.prepare('SELECT count(*) n FROM room_members WHERE code=? AND t>? AND dev<>?').bind(code, now - LIVE, dev).first();
    if (n.n >= MAX) return out({ ok: false, msg: 'الغرفة مليانة (١٥ شخص)' });
  }
  if (b.act === 'leave') {
    await db.prepare('DELETE FROM room_members WHERE code=? AND dev=?').bind(code, dev).run();
    return out({ ok: true });
  }
  // كل طلب يحدّث العضو ومكانه
  await db.prepare('INSERT INTO room_members(code,dev,name,lat,lon,t) VALUES(?,?,?,?,?,?) ON CONFLICT(code,dev) DO UPDATE SET name=excluded.name, lat=COALESCE(excluded.lat,lat), lon=COALESCE(excluded.lon,lon), t=excluded.t')
    .bind(code, dev, name, lat, lon, now).run();

  if (b.act === 'sos' || b.act === 'voice') {
    let audio = null;
    if (b.act === 'voice') {
      audio = String(b.audio || '');
      if (!/^[A-Za-z0-9+/=]+$/.test(audio) || audio.length < 200 || audio.length > 400000) return out({ ok: false, msg: 'الصوت ما وصل' });
      const r = await db.prepare('SELECT count(*) n FROM room_events WHERE dev=? AND t>?').bind(dev, now - 60e3).first();
      if (r.n > 70) return out({ ok: false, msg: "شوي شوي" });
      // حماية من الإغراق: ٦٠٠٠ قطعة صوت بالساعة من نفس الشبكة، و٣٠٠٠ قطعة بالكثير موجودة بنفس الوقت
      if (await over(request, env, 'bvoice', 6000, 3600e3)) return out({ ok: false, msg: "شوي شوي" });
      const all = await db.prepare("SELECT count(*) n FROM room_events WHERE kind='voice' AND t>?").bind(now - KEEP).first();
      if (all.n >= 3000) await db.prepare("DELETE FROM room_events WHERE id IN (SELECT id FROM room_events WHERE kind='voice' ORDER BY id LIMIT 500)").run();
    }
    await db.prepare('INSERT INTO room_events(code,dev,name,kind,lat,lon,audio,t) VALUES(?,?,?,?,?,?,?,?)').bind(code, dev, name, b.act, lat, lon, audio, now).run();
  }
  try { await db.prepare('DELETE FROM room_events WHERE t<?').bind(now - KEEP).run(); } catch (e) {}
  return out({ ok: true, code });
}

export async function onRequestGet({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const u = new URL(request.url), db = env.DB;
  await ready(db);
  const code = cleanCode(u.searchParams.get('code'));
  if (code.length !== 6) return out({ ok: false });
  // تخمين أكواد الغرف: لو جهاز سأل عن غرف فاضية كثير نوقفه ساعة
  if (await over(request, env, 'broom-miss', 40, 3600e3, false)) return out({ ok: false, error: 'slow' }, 429);
  const vid = Number(u.searchParams.get('voice') || 0);
  if (vid) {
    const v = await db.prepare("SELECT audio FROM room_events WHERE id=? AND code=? AND kind='voice'").bind(vid, code).first();
    return out({ ok: !!v, audio: v ? v.audio : '' });
  }
  const since = Number(u.searchParams.get('since') || 0), now = Date.now();
  const mem0 = (await db.prepare('SELECT dev,name,lat,lon,t FROM room_members WHERE code=? AND t>? ORDER BY name').bind(code, now - LIVE).all()).results;
  if (!mem0.length) {
    const any = await db.prepare('SELECT count(*) n FROM room_members WHERE code=? AND t>?').bind(code, now - KEEP).first();
    if (!any.n) { await over(request, env, 'broom-miss', 1e9, 3600e3); return out({ ok: true, members: [], events: [], now }); }
  }
  const members = mem0
    .map(m => ({ id: m.dev.slice(-6), name: m.name, lat: m.lat, lon: m.lon, ago: Math.round((now - m.t) / 1000) }));
  const events = (await db.prepare('SELECT id,dev,name,kind,lat,lon,t FROM room_events WHERE code=? AND id>? ORDER BY id LIMIT 50').bind(code, since).all()).results
    .map(e => ({ id: e.id, from: e.dev.slice(-6), name: e.name, kind: e.kind, lat: e.lat, lon: e.lon, t: e.t }));
  return out({ ok: true, members, events, now });
}
