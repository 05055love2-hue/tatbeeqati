// عدّاد التثبيت لكل تطبيقاتي: كل جهاز ينحسب مرة وحدة لكل تطبيق • برمجة أبو نواف
import { out, opts, day, cc, clip, body } from '../../lib/db.js';
export const onRequestOptions = opts;
const OWNER = ['VETW5XPWJZ', '624VRCV7DR']; // أجهزة أبو نواف ما تنحسب
const APPS = ['tv-launcher', 'taqweemi', 'widgety', 'sawti', 'hammil', 'monadhif', 'fahs', 'tatbeeqati', 'shariti', 'shatranj', 'mushaghli', 'car-theme', 'seasons', 'rawatib', 'salati', 'barri'];
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const b = await body(request);
  const dev = String(b.dev || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 32);
  const app = String(b.app || '').toLowerCase();
  if (dev.length < 8 || OWNER.includes(dev) || !APPS.includes(app)) return out({ ok: true });
  await env.DB.prepare('CREATE TABLE IF NOT EXISTS app_installs(dev TEXT, app TEXT, first TEXT, last TEXT, ver TEXT, cc TEXT, PRIMARY KEY(dev, app))').run();
  const d = day();
  await env.DB.prepare('INSERT INTO app_installs(dev,app,first,last,ver,cc) VALUES(?,?,?,?,?,?) ON CONFLICT(dev,app) DO UPDATE SET last=excluded.last, ver=excluded.ver')
    .bind(dev, app, d, d, clip(b.ver, 20), cc(request)).run();
  return out({ ok: true });
}
