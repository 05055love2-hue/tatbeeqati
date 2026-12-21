// الكود يوصل للمشترك لحاله • برمجة أبو نواف
// لانشراتي يسأل: «فيه اشتراك مدفوع لهالشاشة؟» ونرجّع كوده، عشان لو دفع وقفل صفحة الدفع قبل ما يطلع الكود
// (أو دفع من جوال ثاني وما كتب الكود) يتفعّل التطبيق لحاله. الكود مربوط برقم الشاشة، فما يشتغل على شاشة ثانية.
import { over } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { json, CORS, cleanDev, today, dayToDate, licSecrets, checkCode } from '../../lib/lic.js';
import { makeTicket } from '../../lib/rmz.js';
import { mayPull } from '../../lib/onescreen.js';
import { onRequestPost as rmzConfirm } from './rmz-confirm.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
const fmt = c => c.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3');

export async function onRequestPost(ctx) {
  const { request, env } = ctx;
  try {
    if (!env.DB) return json({ ok: false });
    // نمنع الإغراق: 120 سؤال بالساعة من نفس الجهاز
    if (await over(request, env, 'mycode', 120, 3600e3)) return json({ ok: false, msg: 'busy' }, 429);
    let b = {}; try { b = await request.json() } catch (e) {}
    const dev = cleanDev(b.dev);
    if (dev.length !== 10) return json({ ok: false });
    const S = await licSecrets(env); if (!S.cur) return json({ ok: false });
    await codesReady(env.DB);
    // 1) كود ساري محفوظ لهالشاشة (مو موقوف) — ناخذ اللي ينتهي آخر
    const rows = (await env.DB.prepare('SELECT code FROM codes WHERE dev=? AND COALESCE(revoked,0)=0').bind(dev).all()).results || [];
    let best = null;
    for (const r of rows) { const ck = await checkCode(env, dev, r.code, false); if (ck.ok && ck.day >= today() && (!best || ck.day > best.day)) best = { code: r.code, day: ck.day } }
    if (best) {
      // كود واحد = شاشة وحدة: ما نعطي الكود لنسخة ثانية والأصلية شغّالة
      if (!(await mayPull(env, best.code, b.inst))) return json({ ok: true, code: null, taken: true });
      return json({ ok: true, code: fmt(best.code), exp: dayToDate(best.day) });
    }
    // 2) دفع بمدى (رمز) وما طلع له كود: نسأل رمز عن طلباته اللي ما خلصت (آخر 3 أيام)
    try {
      await env.DB.prepare('CREATE TABLE IF NOT EXISTS rmz_pend(ck TEXT PRIMARY KEY, dev TEXT, ref TEXT, day INTEGER, t INTEGER, done INTEGER DEFAULT 0)').run();
      const pend = (await env.DB.prepare('SELECT ck, ref, day FROM rmz_pend WHERE dev=? AND done=0 AND t>? ORDER BY t DESC LIMIT 2').bind(dev, Date.now() - 3 * 864e5).all()).results || [];
      for (const p of pend) {
        const tx = await makeTicket(S.cur, p.ck, dev, p.ref, p.day);
        const res = await rmzConfirm({ request: new Request(request.url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ tx }) }), env });
        let j = {}; try { j = await res.json() } catch (e) {}
        if (j.ok && j.code) {
          await env.DB.prepare('UPDATE rmz_pend SET done=1 WHERE ck=?').bind(p.ck).run();
          return json({ ok: true, code: j.code, exp: j.exp });
        }
        if (res.status === 404) await env.DB.prepare('UPDATE rmz_pend SET done=2 WHERE ck=?').bind(p.ck).run();
      }
    } catch (e) {}
    return json({ ok: true, code: null });
  } catch (e) { return json({ ok: false }, 500) }
}
