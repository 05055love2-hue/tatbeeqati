// برّي: صور المطر والسيول والربيع اللي يرسلها الناس (تبقى ١٠ أيام، وتنشال إذا بلّغ عليها ٣) • برمجة أبو نواف
import { out, opts, body, clip, hasLink } from '../../lib/db.js';
import { over } from '../../lib/guard.js';
export const onRequestOptions = opts;
const KEEP = 10 * 24 * 3600e3;
const KINDS = ['rain', 'flood', 'spring'];
const cleanDev = v => String(v || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 32);
async function ready(db) {
  await db.prepare('CREATE TABLE IF NOT EXISTS barri_photos(id INTEGER PRIMARY KEY AUTOINCREMENT, dev TEXT, kind TEXT, note TEXT, lat REAL, lon REAL, img TEXT, reports TEXT DEFAULT \',\', t INTEGER)').run();
}
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const b = await body(request), db = env.DB, now = Date.now();
  await ready(db);
  const dev = cleanDev(b.dev);
  if (dev.length < 6) return out({ ok: false });
  if (b.act === 'report') {
    const id = Number(b.id) || 0;
    await db.prepare("UPDATE barri_photos SET reports = reports || ? || ',' WHERE id=? AND instr(reports, ',' || ? || ',')=0").bind(dev, id, dev).run();
    return out({ ok: true });
  }
  if (b.act === 'delete') {
    await db.prepare('DELETE FROM barri_photos WHERE id=? AND dev=?').bind(Number(b.id) || 0, dev).run();
    return out({ ok: true });
  }
  const lat = Number(b.lat), lon = Number(b.lon), img = String(b.img || ''), note = clip(b.note, 120), kind = KINDS.includes(b.kind) ? b.kind : 'rain';
  if (!isFinite(lat) || !isFinite(lon) || lat < 12 || lat > 34 || lon < 32 || lon > 60) return out({ ok: false, msg: 'المكان برا المملكة' });
  if (!/^data:image\/jpeg;base64,[A-Za-z0-9+/=]+$/.test(img) || img.length > 450000) return out({ ok: false, msg: 'الصورة كبيرة أو مو صورة' });
  if (hasLink(note)) return out({ ok: false, msg: 'بدون روابط أو أرقام' });
  const n = await db.prepare('SELECT count(*) n FROM barri_photos WHERE dev=? AND t>?').bind(dev, now - 24 * 3600e3).first();
  if (n.n >= 10) return out({ ok: false, msg: 'وصلت الحد اليومي (١٠ صور)' });
  // حماية من الإغراق: ٦٠ صورة باليوم من نفس الشبكة، و٣٠٠ صورة بالكثير موجودة بنفس الوقت
  if (await over(request, env, 'bphoto', 60, 24 * 3600e3)) return out({ ok: false, msg: 'وصلت الحد اليومي' });
  const all = await db.prepare('SELECT count(*) n FROM barri_photos WHERE t>?').bind(now - KEEP).first();
  if (all.n >= 300) return out({ ok: false, msg: 'الصور كثيرة الحين، جرّب بعدين' });
  await db.prepare('INSERT INTO barri_photos(dev,kind,note,lat,lon,img,t) VALUES(?,?,?,?,?,?,?)').bind(dev, kind, note, lat, lon, img, now).run();
  try { await db.prepare('DELETE FROM barri_photos WHERE t<?').bind(now - KEEP).run(); } catch (e) {}
  return out({ ok: true });
}
export async function onRequestGet({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const u = new URL(request.url), db = env.DB;
  await ready(db);
  const id = Number(u.searchParams.get('id') || 0);
  // التقرير: عدد البلاغات = عدد الفواصل ناقص ١
  const okRep = "(length(reports) - length(replace(reports, ',', ''))) < 4";
  if (id) {
    const p = await db.prepare('SELECT img FROM barri_photos WHERE id=? AND ' + okRep).bind(id).first();
    return out({ ok: !!p, img: p ? p.img : '' });
  }
  const dev = cleanDev(u.searchParams.get('dev'));
  const rows = (await db.prepare('SELECT id,dev,kind,note,lat,lon,t FROM barri_photos WHERE t>? AND ' + okRep + ' ORDER BY id DESC LIMIT 300').bind(Date.now() - KEEP).all()).results
    .map(p => ({ id: p.id, kind: p.kind, note: p.note, lat: p.lat, lon: p.lon, t: p.t, mine: !!dev && p.dev === dev }));
  return out({ ok: true, photos: rows });
}
