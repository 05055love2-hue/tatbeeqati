// طلبات رمز اللي اندفعت وما طلع لها كود: الموقع يسأل رمز عنها بنفسه • برمجة أبو نواف
// قبل: الكود يطلع بس لو صفحة الدفع بقت مفتوحة، أو لو لانشراتي الجديد سأل (api/mycode).
// لو العميل قفل الصفحة وتطبيقه نسخة قديمة ما تسأل، الطلب يبقى معلّق ومحد يدري.
// هنا نمر على الطلبات المعلّقة (آخر 3 أيام) ونستخدم نفس خطوات التأكيد (rmz-confirm) بدون أي تغيير عليها،
// فالكود ينحفظ وينربط بالطلب ويطلع في لوحتي «دفع ونجح» عشان ترسله، ونسخة لانشراتي الجديدة تاخذه لحالها.
// الأسئلة لرمز تمر من نفس التهدئة (rmzStatus)، فما نزيد الضغط عليهم.
import { licSecrets } from './lic.js';
import { makeTicket } from './rmz.js';
import { onRequestPost as rmzConfirm } from '../functions/api/rmz-confirm.js';

const WINDOW = 3 * 864e5; // نفس مدة api/mycode

// dev = شاشة وحدة (لما تطبيقها يفتح)، أو بدون = كل المعلّق (لما تفتح لوحتي). يرجّع كم كود طلع
export async function sweepRmz(env, origin, dev, limit) {
  if (!env.DB) return 0;
  let n = 0;
  try {
    const S = await licSecrets(env); if (!S.cur) return 0;
    const lim = Math.max(1, Math.min(10, parseInt(limit, 10) || 2));
    const since = Date.now() - WINDOW;
    const q = dev
      ? env.DB.prepare('SELECT ck, dev, ref, day FROM rmz_pend WHERE dev=? AND done=0 AND t>? ORDER BY t DESC LIMIT ?').bind(dev, since, lim)
      : env.DB.prepare('SELECT ck, dev, ref, day FROM rmz_pend WHERE done=0 AND t>? ORDER BY t DESC LIMIT ?').bind(since, lim);
    const pend = (await q.all()).results || [];
    for (const p of pend) {
      try {
        const tx = await makeTicket(S.cur, p.ck, p.dev, p.ref, p.day);
        const res = await rmzConfirm({ request: new Request(origin + '/api/rmz-confirm', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ tx }) }), env });
        let j = {}; try { j = await res.json() } catch (e) {}
        if (j.ok && j.code) { n++; continue; } // rmz-confirm نفسه يعلّم الطلب «خلص»
        if (res.status === 404) await env.DB.prepare('UPDATE rmz_pend SET done=2 WHERE ck=?').bind(p.ck).run(); // مو موجود في رمز
        if (res.status === 502) break; // ما قدرنا نكلم رمز: نوقف هالمرة ونرجع بعدين
      } catch (e) {}
    }
  } catch (e) {} // جدول rmz_pend مو موجود أو خطأ: ما نوقف شي
  return n;
}
