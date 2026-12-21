// أكواد متجر رمز (قسائم) • برمجة أبو نواف
// المشتري من متجر رمز ياخذ كود قسيمة يبدأ بـ RZ (رمز يسلّمه لحاله بعد الدفع من مخزون الأكواد).
// يكتبه في لانشراتي ← الاشتراك ← «فعّل»، والموقع يتأكد إنه قسيمة صحيحة ما انستخدمت، ويطلّع له كود سنة مربوط برقم شاشته،
// والتطبيق ياخذ الكود الحقيقي لحاله خلال ثواني. ما نسأل رمز أي شي، فما يأثر عليه حد «طلبات كثيرة».
import { codesReady, saveCode } from './codes.js';
import { AB, enc, sig, dayToDate, today, licSecrets } from './lic.js';
import { claimOrder, deliverOrder } from './orders.js';
import { over } from './guard.js';
export const VPRE = 'RZ';
export const isVoucher = c => typeof c === 'string' && c.length === 12 && c.startsWith(VPRE);
const fmt = c => c.replace(/(.{4})(.{4})(.{4})/, '$1-$2-$3');
export async function vouchersReady(db) {
  await db.prepare('CREATE TABLE IF NOT EXISTS rmz_vouchers(code TEXT PRIMARY KEY, made_t INTEGER, used_t INTEGER, dev TEXT, real_code TEXT, cc TEXT)').run();
}
// يصنع قسائم جديدة (للمدير): ترجع القائمة عشان تنحط في مخزون منتج رمز
export async function makeVouchers(env, n) {
  const db = env.DB; await vouchersReady(db);
  const out = [], now = Date.now();
  while (out.length < n) {
    const r = crypto.getRandomValues(new Uint8Array(10));
    const c = VPRE + [...r].map(x => AB[x % 32]).join('');
    const w = await db.prepare('INSERT OR IGNORE INTO rmz_vouchers(code,made_t) VALUES(?,?)').bind(c, now).run();
    if (w && w.meta && w.meta.changes) out.push(fmt(c));
  }
  return out;
}
export async function voucherCounts(env) {
  const db = env.DB; await vouchersReady(db);
  const r = await db.prepare('SELECT COUNT(*) all_n, SUM(used_t IS NOT NULL) used FROM rmz_vouchers').first();
  return { all: (r && r.all_n) || 0, used: (r && r.used) || 0 };
}
// يستعمل القسيمة لهالشاشة. يرجّع {ok:true, code, exp} أو {ok:false, msg}
export async function redeemVoucher(env, request, dev, v, cc) {
  if (!env.DB) return { ok: false, msg: 'الخدمة للحين ما تجهّزت' };
  const db = env.DB; await vouchersReady(db);
  // 20 محاولة غلط بالساعة من نفس الجهاز وبعدها نوقف (ما ينحسب إلا الغلط)
  if (await over(request, env, 'vbad', 20, 3600e3, false)) return { ok: false, msg: 'محاولات كثيرة، جرّب بعد ساعة' };
  const row = await db.prepare('SELECT * FROM rmz_vouchers WHERE code=?').bind(v).first();
  if (!row) { await over(request, env, 'vbad', 20, 3600e3, true); return { ok: false, msg: 'كود المتجر غلط، تأكد منه' } }
  if (row.used_t) {
    if (row.dev === dev && row.real_code) {
      const c = await db.prepare('SELECT exp FROM codes WHERE code=?').bind(row.real_code).first();
      return { ok: true, code: fmt(row.real_code), exp: c && c.exp, again: true };
    }
    return { ok: false, msg: 'كود المتجر هذا انستخدم لشاشة ثانية' };
  }
  // نحجز القسيمة لهالشاشة: لو جات محاولتين بنفس اللحظة وحدة بس تمشي
  const w = await db.prepare('UPDATE rmz_vouchers SET used_t=?, dev=?, cc=? WHERE code=? AND used_t IS NULL').bind(Date.now(), dev, cc || '', v).run();
  if (!w || !w.meta || !w.meta.changes) return { ok: false, msg: 'كود المتجر هذا انستخدم لشاشة ثانية' };
  const secret = (await licSecrets(env)).cur;
  // سنة كاملة، ولو عنده اشتراك شغّال تنضاف على نهايته (مثل باي بال ومدى)
  await codesReady(db);
  let day = today() + 365;
  const cur = await db.prepare('SELECT max(exp) e FROM codes WHERE dev=? AND COALESCE(revoked,0)=0').bind(dev).first();
  const BASE = Date.UTC(2026, 0, 1);
  const end = cur && cur.e ? Math.round((Date.parse(cur.e) - BASE) / 864e5) : 0;
  if (end > today()) day = end + 365;
  const claim = await claimOrder(env, { pay_ref: 'rmzv:' + v, dev, day, method: 'rmz', amount: 30, cur: 'SAR' });
  if (claim && claim.day) day = claim.day;
  const code = enc(day, 3) + await sig(secret, dev, day);
  await saveCode(env, { code, dev, exp: dayToDate(day), src: 'rmz', order_id: 'voucher:' + v, amount: '30', cur: 'SAR', pstatus: 'Paid' });
  if (claim) await deliverOrder(env, claim.id, code);
  await db.prepare('UPDATE rmz_vouchers SET real_code=? WHERE code=?').bind(code, v).run();
  return { ok: true, code: fmt(code), exp: dayToDate(day) };
}
