// سجل الأكواد لصفحة الإدارة (بكلمة السر بس) • برمجة أبو نواف
import { out, opts } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { cleanCode, cleanDev, enc, sig, today, dayToDate, licSecrets, checkCode } from '../../lib/lic.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
const pw = v => { v = String(v || ''); try { v = decodeURIComponent(v) } catch (e) {} return v.trim() };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await codesReady(env.DB);
  const codes = (await env.DB.prepare('SELECT * FROM codes ORDER BY COALESCE(act_t,t) DESC LIMIT 300').all()).results;
  // شاشات مشتركة قبل ما نبدأ السجل (ما نعرف كودها)
  let old = [];
  try {
    old = (await env.DB.prepare(`SELECT dev,first,last,cc FROM installs WHERE sub=1
      AND NOT EXISTS (SELECT 1 FROM codes c WHERE c.act_t IS NOT NULL AND substr(installs.dev,1,16)=c.dev) ORDER BY last DESC`).all()).results;
  } catch (e) {}
  return out({ ok: true, codes, old });
});

// إيقاف كود أو ترجيعه (بكلمة السر بس)
export async function onRequestPost({ request, env }) {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  let b = {}; try { b = await request.json() } catch (e) {}
  const code = cleanCode(b.code); if (code.length !== 12) return out({ ok: false, error: 'code' }, 400);
  await codesReady(env.DB);
  if (b.move) return move(env, code, cleanDev(b.move));
  await env.DB.prepare('UPDATE codes SET revoked=? WHERE code=?').bind(b.revoke ? 1 : 0, code).run();
  // الشاشة اللي عليها الكود تنشال من «مشتركين» على طول
  if (b.revoke) { try { await env.DB.prepare("UPDATE installs SET sub=0 WHERE substr(dev,1,16)=(SELECT dev FROM codes WHERE code=?)").bind(code).run() } catch (e) {} }
  return out({ ok: true });
}

// نقل الاشتراك لشاشة ثانية: كود جديد بنفس تاريخ الانتهاء، والقديم يتوقف
async function move(env, code, dev) {
  if (dev.length !== 10) return out({ ok: false, msg: 'رقم الشاشة الجديدة لازم يكون 10 خانات' });
  const o = await env.DB.prepare('SELECT * FROM codes WHERE code=?').bind(code).first();
  if (!o) return out({ ok: false, msg: 'ما لقيت الكود' });
  if (o.revoked) return out({ ok: false, msg: 'هذا الكود موقوف' });
  if (o.dev === dev) return out({ ok: false, msg: 'هذي نفس الشاشة' });
  const ck = await checkCode(env, o.dev, code, false);
  if (!ck.ok || ck.day < today()) return out({ ok: false, msg: 'الاشتراك منتهي' });
  const nc = enc(ck.day, 3) + await sig((await licSecrets(env)).cur, dev, ck.day);
  // معلومات الدفع تنتقل مع الكود الجديد عشان الدخل ما ينحسب مرتين
  await env.DB.batch([
    env.DB.prepare(`INSERT OR REPLACE INTO codes(code,dev,exp,src,order_id,payer,email,amount,cur,pstatus,t,revoked) VALUES(?,?,?,?,?,?,?,?,?,?,?,0)`)
      .bind(nc, dev, dayToDate(ck.day), o.src, o.order_id, o.payer, o.email, o.amount, o.cur, o.pstatus, o.t),
    env.DB.prepare("UPDATE codes SET revoked=1, src='moved', order_id=NULL, amount=NULL WHERE code=?").bind(code)
  ]);
  try { await env.DB.prepare('UPDATE installs SET sub=0 WHERE substr(dev,1,16)=?').bind(o.dev).run() } catch (e) {}
  return out({ ok: true, code: nc.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3'), exp: dayToDate(ck.day) });
}
