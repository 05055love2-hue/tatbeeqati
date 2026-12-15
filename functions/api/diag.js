// فحص شاشة السيارة: لانشراتي يرسل وش لقى في برنامج البلوتوث حق الشاشة (أسماء الأوامر بس، بدون أي معلومات شخصية)
// عشان نعرف كيف نتحكم بالبلوتوث في الشاشات اللي قافلته • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { over } from '../../lib/guard.js';
export const onRequestOptions = opts;
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const b = await body(request);
  const dev = String(b.dev || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 32);
  const part = String(b.part || '').slice(0, 80), text = String(b.text || '').slice(0, 90000);
  if (dev.length < 6 || !text) return out({ ok: false });
  await env.DB.prepare('CREATE TABLE IF NOT EXISTS diag(id INTEGER PRIMARY KEY AUTOINCREMENT, dev TEXT, part TEXT, text TEXT, t INTEGER)').run();
  const n = await env.DB.prepare('SELECT count(*) n FROM diag WHERE dev=? AND t>?').bind(dev, Date.now() - 3600e3).first();
  if (n.n > 60) return out({ ok: false, error: 'slow' });
  if (await over(request, env, 'diag', 600, 24 * 3600e3)) return out({ ok: false, error: 'slow' });
  await env.DB.prepare('INSERT INTO diag(dev,part,text,t) VALUES(?,?,?,?)').bind(dev, part, text, Date.now()).run();
  return out({ ok: true });
}
