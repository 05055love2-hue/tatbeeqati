// برّي: «أنا بالبر الحين» — كل جهاز يرسل مكانه، والتطبيق يشوف وين الناس متجمعين (بدون أسماء ولا أماكن دقيقة) • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
export const onRequestOptions = opts;
const HOURS = 12;                 // التواجد يبقى ظاهر ١٢ ساعة
const CELL = 0.05;                // نقرّب المكان لمربع حوالي ٥ كم عشان الخصوصية
const r = v => Math.round(v / CELL) * CELL;
const ok = (lat, lon) => isFinite(lat) && isFinite(lon) && lat > 12 && lat < 34 && lon > 32 && lon < 60;
async function ready(db) {
  await db.prepare('CREATE TABLE IF NOT EXISTS barri_here(dev TEXT PRIMARY KEY, lat REAL, lon REAL, t INTEGER)').run();
}
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const b = await body(request);
  const dev = String(b.dev || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 32);
  const lat = Number(b.lat), lon = Number(b.lon);
  if (dev.length < 6) return out({ ok: false });
  await ready(env.DB);
  if (b.leave) { await env.DB.prepare('DELETE FROM barri_here WHERE dev=?').bind(dev).run(); return out({ ok: true }); }
  if (!ok(lat, lon)) return out({ ok: false, error: 'place' });
  await env.DB.prepare('INSERT INTO barri_here(dev,lat,lon,t) VALUES(?,?,?,?) ON CONFLICT(dev) DO UPDATE SET lat=excluded.lat, lon=excluded.lon, t=excluded.t')
    .bind(dev, r(lat), r(lon), Date.now()).run();
  return out({ ok: true });
}
export async function onRequestGet({ env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  await ready(env.DB);
  const since = Date.now() - HOURS * 3600e3;
  try { await env.DB.prepare('DELETE FROM barri_here WHERE t<?').bind(since).run(); } catch (e) {}
  const rows = (await env.DB.prepare('SELECT lat, lon, count(*) n FROM barri_here WHERE t>=? GROUP BY lat, lon ORDER BY n DESC LIMIT 500').bind(since).all()).results;
  const total = rows.reduce((s, x) => s + x.n, 0);
  return out({ ok: true, total, spots: rows });
}
