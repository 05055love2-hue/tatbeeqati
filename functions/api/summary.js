// ملخص لوحتي: الفلوس، التجربة المجانية، اللي قرب يخلص اشتراكهم، وأكثر الواجهات • برمجة أبو نواف
import { out, opts, day } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { today } from '../../lib/lic.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
const pw = v => { v = String(v || ''); try { v = decodeURIComponent(v) } catch (e) {} return v.trim() };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  const db = env.DB;
  await codesReady(db);
  try { await db.prepare('CREATE TABLE IF NOT EXISTS installs(dev TEXT PRIMARY KEY, app TEXT, first TEXT, last TEXT, ver TEXT, sub INTEGER DEFAULT 0, cc TEXT)').run() } catch (e) {}
  try { await db.prepare('ALTER TABLE installs ADD COLUMN th TEXT').run() } catch (e) {}
  const all = async (q, ...a) => (await db.prepare(q).bind(...a).all()).results;
  const one = async (q, ...a) => (await db.prepare(q).bind(...a).first()) || {};

  // 💰 الفلوس (من دفعات باي بال اللي جت من زر الدفع)
  const pays = await all("SELECT amount, cur, pstatus, t FROM codes WHERE src='paypal' AND amount IS NOT NULL");
  // دفعات مدى (رمز) بالريال: نحسبها بالدولار عشان المجموع يبقى بعملة وحدة، وهي مدفوعة
  for (const r of await all("SELECT amount, t FROM codes WHERE src='rmz' AND amount IS NOT NULL"))
    pays.push({ amount: String((parseFloat(r.amount) || 0) / 3.75), cur: 'USD', pstatus: 'COMPLETED', t: r.t });
  const now = new Date(), mStart = Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), 1);
  const money = { total: 0, month: 0, count: pays.length, monthCount: 0, pending: 0, cur: 'USD' };
  for (const p of pays) {
    const v = parseFloat(p.amount) || 0; money.total += v; if (p.cur) money.cur = p.cur;
    if ((p.t || 0) >= mStart) { money.month += v; money.monthCount++ }
    if (p.pstatus !== 'COMPLETED') money.pending += v;
  }
  money.total = +money.total.toFixed(2); money.month = +money.month.toFixed(2); money.pending = +money.pending.toFixed(2);
  const subsNow = (await one("SELECT count(*) n FROM codes WHERE act_t IS NOT NULL AND COALESCE(revoked,0)=0 AND exp>=?", day())).n || 0;

  // ⏳ اشتراكات تخلص خلال 30 يوم (أو خلصت من أقل من أسبوع)
  const in30 = new Date(Date.now() + 30 * 864e5).toISOString().slice(0, 10), ago7 = new Date(Date.now() - 7 * 864e5).toISOString().slice(0, 10);
  const expiring = await all("SELECT code, dev, exp, payer, email, src FROM codes WHERE act_t IS NOT NULL AND COALESCE(revoked,0)=0 AND exp<=? AND exp>=? ORDER BY exp", in30, ago7);
  // الأيام الباقية تنحسب هنا في الخادم من تاريخ الانتهاء المحفوظ، بنفس الحساب اللي يقفل فيه الاشتراك
  // (الكود يشتغل لين نهاية يوم الانتهاء بتوقيت غرينتش)، عشان الرقم ما يختلف بين جوال وثاني
  { const BASE = Date.UTC(2026, 0, 1), td0 = today(); for (const x of expiring) x.left = Math.round((Date.parse(x.exp) - BASE) / 864e5) - td0; }

  // 🎁 التجربة المجانية (3 أيام من أول يوم ظهرت فيه الشاشة)
  const tEnd = new Date(Date.now() - 3 * 864e5).toISOString().slice(0, 10);
  const tr = await one(`SELECT count(*) total,
     sum(CASE WHEN sub=0 AND first>? THEN 1 ELSE 0 END) inTrial,
     sum(CASE WHEN sub=1 THEN 1 ELSE 0 END) subbed,
     sum(CASE WHEN sub=0 AND first<=? THEN 1 ELSE 0 END) left_ FROM installs`, tEnd, tEnd);
  const trial = { total: tr.total || 0, inTrial: tr.inTrial || 0, subbed: tr.subbed || 0, left: tr.left_ || 0 };
  const done = trial.subbed + trial.left; trial.rate = done ? Math.round(trial.subbed * 100 / done) : 0;

  // 🎨 أكثر الواجهات استخدام
  const themes = await all("SELECT th, count(*) n FROM installs WHERE th IS NOT NULL AND th<>'' GROUP BY th ORDER BY n DESC LIMIT 15");
  const noTh = (await one("SELECT count(*) n FROM installs WHERE th IS NULL OR th=''")).n || 0;
  // 🎨 كل الواجهات: كم شاشة على كل وحدة، وكم مشترك فيها، وكم فتحوها هالأسبوع (بدون حد، عشان نعرف الواجهات اللي محد يستخدمها)
  const thW = new Date(Date.now() - 6 * 864e5).toISOString().slice(0, 10);
  const themesAll = await all("SELECT th, count(*) n, sum(CASE WHEN sub=1 THEN 1 ELSE 0 END) sub, sum(CASE WHEN last>=? THEN 1 ELSE 0 END) week FROM installs WHERE th IS NOT NULL AND th<>'' GROUP BY th ORDER BY n DESC", thW);

  // 📱 كل التطبيقات وكم جهاز مثبتها (لانشراتي من عدّاد الشاشات، والباقي من عدّاد التثبيت)
  const w = new Date(Date.now() - 6 * 864e5).toISOString().slice(0, 10), td = day();
  try { await db.prepare('CREATE TABLE IF NOT EXISTS app_installs(dev TEXT, app TEXT, first TEXT, last TEXT, ver TEXT, cc TEXT, PRIMARY KEY(dev, app))').run() } catch (e) {}
  const apps = await all("SELECT app, count(*) n, sum(CASE WHEN last>=? THEN 1 ELSE 0 END) week, sum(CASE WHEN first=? THEN 1 ELSE 0 END) today FROM app_installs GROUP BY app", w, td);
  const ls = await one("SELECT count(*) n, sum(CASE WHEN last>=? THEN 1 ELSE 0 END) week, sum(CASE WHEN first=? THEN 1 ELSE 0 END) today FROM installs", w, td);
  apps.push({ app: 'lanshrati', n: ls.n || 0, week: ls.week || 0, today: ls.today || 0 });
  const devs = (await one("SELECT count(DISTINCT dev) n FROM (SELECT dev FROM app_installs UNION SELECT dev FROM installs)")).n || 0;

  return out({ ok: true, money, subsNow, expiring, trial, themes, themesAll, noTh, apps, devs });
});
