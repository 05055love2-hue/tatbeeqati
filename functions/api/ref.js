// ادعُ صاحبك: التطبيق يسأل «فيه أحد اشترك برمزي؟» ولو فيه يطلع له كود جديد فيه شهر زيادة عن كل واحد • برمجة أبو نواف
import { json, CORS, cleanDev, cleanCode, enc, dec, sig, dayToDate, today, licSecrets, checkCode } from '../../lib/lic.js';
import { saveCode, markActivated } from '../../lib/codes.js';
import { refsReady } from '../../lib/refs.js';
import { cc } from '../../lib/db.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
export async function onRequestPost({ request, env }) {
  if (!env.DB) return json({ ok: false, msg: 'no-db' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const dev = cleanDev(b.dev); if (dev.length < 8) return json({ ok: false, msg: 'رقم الشاشة ناقص' }, 400);
  await refsReady(env.DB);
  // نعلّم الدعوات الجديدة إنها انصرفت (مرة وحدة بس)، وعددها = عدد الأشهر
  const upd = await env.DB.prepare('UPDATE refs SET claimed=1 WHERE ref=? AND claimed=0').bind(dev).run();
  const months = (upd.meta && upd.meta.changes) || 0;
  const tot = await env.DB.prepare('SELECT count(*) n FROM refs WHERE ref=?').bind(dev).first();
  const invited = tot ? tot.n : 0;
  if (!months) return json({ ok: true, invited });
  const secret = (await licSecrets(env)).cur;
  if (!secret) { await env.DB.prepare('UPDATE refs SET claimed=0 WHERE ref=? AND claimed=1').bind(dev).run(); return json({ ok: true, invited }); }
  // نبدأ من نهاية اشتراكه الحالي (لو شغّال)، وإلا من اليوم
  let start = today();
  const code = cleanCode(b.code);
  if (code.length === 12) {
    const ck = await checkCode(env, dev, code, false);
    if (ck.ok && ck.day >= start) start = ck.day;
  }
  const day = start + 30 * months;
  const nc = enc(day, 3) + await sig(secret, dev, day);
  await saveCode(env, { code: nc, dev, exp: dayToDate(day), src: 'referral', pstatus: months + ' شهر دعوة' });
  await markActivated(env, nc, dev, dayToDate(day), cc(request));
  return json({ ok: true, invited, months, code: nc.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: dayToDate(day) });
}
