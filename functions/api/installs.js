// عدّاد شاشات لانشراتي: كل شاشة تنحسب مرة وحدة بس • برمجة أبو نواف
import { out, opts, day, cc, clip, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { isRevoked, checkSub } from '../../lib/codes.js';
import { cleanCode, cleanDev } from '../../lib/lic.js';
import { notePing } from '../../lib/onescreen.js';
import { sweepRmz } from '../../lib/rmz-sweep.js';
import { ensureIndexes } from '../../lib/indexes.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
const OWNER = ['VETW5XPWJZ', '624VRCV7DR']; // شاشة أبو نواف ما تنحسب
const pw = v => { v = String(v || ''); try { v = decodeURIComponent(v) } catch (e) {} return v.trim() };
async function ready(db) {
  await db.prepare('CREATE TABLE IF NOT EXISTS installs(dev TEXT PRIMARY KEY, app TEXT, first TEXT, last TEXT, ver TEXT, sub INTEGER DEFAULT 0, cc TEXT)').run();
  try { await db.prepare('ALTER TABLE installs ADD COLUMN th TEXT').run() } catch (e) {} // الواجهة اللي يستخدمها
}
// التطبيق يقول: «أنا انفتحت على هذي الشاشة»
export async function onRequestPost({ request, env, waitUntil }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  const b = await body(request);
  const dev = String(b.dev || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 32);
  if (dev.length < 8 || OWNER.includes(dev)) return out({ ok: true });
  await ready(env.DB); await ensureIndexes(env.DB);
  const d = day(), ver = clip(b.ver, 20), th = clip(b.th, 24).replace(/[^\w-]/g, '') || null;
  // لو كوده موقوف نقول للتطبيق يقفل الاشتراك
  // نتأكد من الكود نفسه (مو بس إنه موقوف): لازم يكون صحيح لهذي الشاشة وما خلص، ولو دفعته كانت معلّقة نسأل باي بال وش صار فيها
  let revoked = false, exp = null;
  if (b.code || b.sub) { const c = await checkSub(env, b.dev, b.code); revoked = c.bad; exp = c.exp; }
  // كود واحد = شاشة وحدة: لو الكود شغّال على نسخة ثانية (شاشة بنفس الرقم) نقفل هذي
  let taken = false;
  if (!revoked && b.code && b.inst) { try { taken = (await notePing(env, cleanCode(b.code), cleanDev(b.dev), b.inst, b.model, cc(request))).taken } catch (e) {} }
  if (taken) revoked = true;
  const sub = b.sub && !revoked ? 1 : 0;
  await env.DB.prepare('INSERT INTO installs(dev,app,first,last,ver,sub,cc,th) VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(dev) DO UPDATE SET last=excluded.last, ver=excluded.ver, sub=excluded.sub, th=COALESCE(excluded.th,th)')
    .bind(dev, 'lanshrati', d, d, ver, sub, cc(request), th).run();
  // نرجّع أول يوم ظهرت فيه الشاشة، عشان التجربة المجانية ما ترجع لو حذف التطبيق ونزّله من جديد
  const r = await env.DB.prepare('SELECT first FROM installs WHERE dev=?').bind(dev).first();
  // دفع من رمز وما طلع له كود (صفحة الدفع انقفلت أو التطبيق قديم ما يسأل): نسأل رمز بعد الرد بدون ما نأخر التطبيق
  if (!sub) { const job = sweepRmz(env, new URL(request.url).origin, dev, 2).catch(() => {}); if (waitUntil) waitUntil(job); else await job; }
  return out({ ok: true, first: r ? r.first : d, revoked, taken, exp, now: Date.now() }); /* وقت الموقع: يحمي التجربة لو تغيّر تاريخ الشاشة */
}
// الأرقام (لك بس، بكلمة السر)
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await ready(env.DB);
  const d = day(), w = new Date(Date.now() - 6 * 864e5).toISOString().slice(0, 10);
  const one = async (q, ...a) => (await env.DB.prepare(q).bind(...a).first()).n;
  const total = await one('SELECT count(*) n FROM installs');
  const subs = await one('SELECT count(*) n FROM installs WHERE sub=1');
  const today = await one('SELECT count(*) n FROM installs WHERE first=?', d);
  const week = await one('SELECT count(*) n FROM installs WHERE last>=?', w);
  const c = await env.DB.prepare('SELECT cc, count(*) n FROM installs GROUP BY cc ORDER BY n DESC').all();
  const last = await env.DB.prepare('SELECT dev,first,last,ver,sub,cc FROM installs ORDER BY last DESC, first DESC LIMIT 50').all();
  return out({ ok: true, total, subs, today, week, countries: c.results, list: last.results });
});
