// استعادة الاشتراك بعد إعادة تثبيت لانشراتي (الشاشة تغيّر رقمها) • برمجة أبو نواف
// المشترك يكتب إيميل الدفع، ونحوّل اشتراكه الساري على رقم شاشته الجديد (نفس المدة، بدون دفع)
import { out, opts, cc, clip, body } from '../../lib/db.js';
import { over } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { cleanDev, enc, sig, today, dayToDate, licSecrets, checkCode } from '../../lib/lic.js';
export const onRequestOptions = opts;
const fmt = c => c.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3');
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, msg: 'صار خطأ، جرّب مرة ثانية' }, 500) } };

export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, msg: 'الخدمة ما تجهّزت' }, 503);
  // نمنع التخمين: 5 محاولات كل ساعة من نفس الجهاز
  if (await over(request, env, 'restore', 5, 3600e3)) return out({ ok: false, msg: 'محاولات كثيرة، جرّب بعد ساعة' }, 429);
  const b = await body(request);
  const dev = cleanDev(b.dev), email = clip(b.email, 120).toLowerCase();
  if (dev.length !== 10) return out({ ok: false, msg: 'رقم الشاشة غير صحيح' });
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return out({ ok: false, msg: 'اكتب إيميل الدفع صح' });
  await codesReady(env.DB);
  await env.DB.prepare('CREATE TABLE IF NOT EXISTS restores(t INTEGER, email TEXT, old_dev TEXT, new_dev TEXT, cc TEXT)').run();
  const S = await licSecrets(env);
  if (!S.cur) return out({ ok: false, msg: 'الخدمة ما تجهّزت' }, 503);

  // لو هذي الشاشة عندها اشتراك ساري أصلًا ما نسوي شي
  const mine = (await env.DB.prepare('SELECT code,exp FROM codes WHERE dev=? AND revoked=0').bind(dev).all()).results || [];
  for (const m of mine) { const ck = await checkCode(env, dev, m.code, false); if (ck.ok && ck.day >= today()) return out({ ok: true, code: fmt(m.code), exp: dayToDate(ck.day), same: true }) }

  // اشتراكات هذا الإيميل (مدفوعة من باي بال أو مدى، مو موقوفة، ما انتقلت)
  const rows = (await env.DB.prepare("SELECT * FROM codes WHERE lower(email)=? AND revoked=0 AND src IN ('paypal','rmz') ORDER BY exp DESC").bind(email).all()).results || [];
  let best = null;
  for (const o of rows) {
    const ck = await checkCode(env, o.dev, o.code, false);
    if (ck.ok && ck.day >= today()) { best = { o, day: ck.day }; break }
  }
  if (!best) return out({ ok: false, msg: 'ما لقيت اشتراك ساري بهذا الإيميل. تأكد إنه نفس الإيميل اللي دفعت فيه (باي بال أو مدى)، أو تواصل مع أبو نواف' });

  const { o, day } = best;
  const nc = enc(day, 3) + await sig(S.cur, dev, day);
  await env.DB.batch([
    env.DB.prepare(`INSERT OR REPLACE INTO codes(code,dev,exp,src,order_id,payer,email,amount,cur,pstatus,t,revoked) VALUES(?,?,?,?,?,?,?,?,?,?,?,0)`)
      .bind(nc, dev, dayToDate(day), o.src, o.order_id, o.payer, o.email, o.amount, o.cur, o.pstatus, o.t),
    env.DB.prepare("UPDATE codes SET revoked=1, src='moved', order_id=NULL, amount=NULL WHERE code=?").bind(o.code),
    env.DB.prepare('INSERT INTO restores(t,email,old_dev,new_dev,cc) VALUES(?,?,?,?,?)').bind(Date.now(), email, o.dev, dev, cc(request))
  ]);
  try { await env.DB.prepare('UPDATE installs SET sub=0 WHERE substr(dev,1,16)=?').bind(o.dev).run() } catch (e) {}
  return out({ ok: true, code: fmt(nc), exp: dayToDate(day) });
});
