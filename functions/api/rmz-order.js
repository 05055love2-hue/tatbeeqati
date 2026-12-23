import { json, CORS, cleanDev, today, licSecrets } from '../../lib/lic.js';
import { rmzReady, rmz, PRICE_SAR, makeTicket, rmzProduct } from '../../lib/rmz.js';
import { openOrder } from '../../lib/orders.js';
export const onRequestOptions = () => new Response(null, { headers: CORS });
// يفتح طلب في متجر رمز ويرجّع رابط صفحة الدفع بمدى
export async function onRequestPost({ request, env }) {
  const secret = (await licSecrets(env)).cur;
  if (!rmzReady(env) || !secret) return json({ ok: false, msg: 'الدفع بمدى للحين ما تجهّز' }, 503);
  let b = {}; try { b = await request.json() } catch (e) {}
  const dev = cleanDev(b.dev); if (dev.length !== 10) return json({ ok: false, msg: 'رقم الشاشة لازم 10 خانات مثل ما يطلع في لانشراتي ← الاشتراك' }, 400);
  let ref = cleanDev(b.ref); if (ref.length < 8 || ref === dev) ref = '';
  const mob = String(b.mobile || '').replace(/[^0-9]/g, '').slice(-10);
  if (!/^05\d{8}$/.test(mob)) return json({ ok: false, msg: 'اكتب رقم جوالك صح، مثل 05xxxxxxxx' }, 400);
  const email = String(b.email || '').trim().slice(0, 120);
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return json({ ok: false, msg: 'اكتب إيميلك صح عشان توصلك الفاتورة' }, 400);
  const origin = new URL(request.url).origin;
  let r;
  try {
    r = await rmz(env, '/guest/checkout', 'POST', {
      product_id: parseInt(rmzProduct(env), 10) || rmzProduct(env), quantity: 1,
      customer_first_name: 'مشترك', customer_last_name: 'لانشراتي',
      customer_email: email, customer_phone: mob.slice(1), customer_country_code: '966',
      customer_note: 'رقم الشاشة ' + dev
    }, origin);
  } catch (e) { return json({ ok: false, msg: 'ما قدرت أكلم رمز (رمز 2)' }, 502); }
  const d = (r.j && r.j.data) || r.j || {};
  if (!d.checkout_url && (r.status === 429 || (r.j && r.j.error_code === 'RATE_LIMIT_EXCEEDED')))
    return json({ ok: false, busy: true, msg: 'صفحة الدفع زحمة الحين، جرّب بعد شوي (رمز 8)' }, 503);
  if (!d.checkout_url) return json({ ok: false, msg: 'رمز رفض بدء الدفع (رمز 3)', detail: JSON.stringify(r.j).slice(0, 300) }, 502);
  if (parseFloat(d.amount) < PRICE_SAR) return json({ ok: false, msg: 'سعر المنتج في رمز أقل من سعر الاشتراك (رمز 4)' }, 502);
  const ms = d.payment_methods || [];
  // الزبون يختار: مدى أو أبل باي أو فيزا/ماستركارد (card)
  const want = ['mada', 'applepay', 'card'].includes(b.method) ? b.method : 'mada';
  // لو رمز ما رجّع قائمة الطرق نجرّب اللي اختاره الزبون، ورمز نفسه يرفض لو الطريقة مو مفعّلة
  const pm = ms.length ? (ms.find(m => m.id === want) || ms.find(m => m.id === 'mada') || ms.find(m => m.id === 'card') || ms[0] || {}).id : want;
  if (!pm) return json({ ok: false, msg: 'متجرك في رمز ما فيه طريقة دفع مفعّلة (رمز 5)' }, 502);
  let p;
  try { p = await rmz(env, '/guest/payment/initiate', 'POST', { checkout_url: d.checkout_url, payment_method: pm }, origin); }
  catch (e) { return json({ ok: false, msg: 'ما قدرت أكلم رمز (رمز 6)' }, 502); }
  const pd = (p.j && p.j.data) || p.j || {};
  const url = pd.redirect_url || d.payment_url;
  if (!url && (p.status === 429 || (p.j && p.j.error_code === 'RATE_LIMIT_EXCEEDED')))
    return json({ ok: false, busy: true, msg: 'صفحة الدفع زحمة الحين، جرّب بعد شوي (رمز 8)' }, 503);
  if (!url) return json({ ok: false, msg: 'رمز ما عطاني صفحة الدفع (رمز 7)', detail: (p.j && (p.j.message || p.j.error)) || JSON.stringify(p.j).slice(0, 200) }, 502);
  const tx = await makeTicket(secret, d.checkout_url, dev, ref, today());
  // نحفظ الطلب عشان لو الزبون قفل الصفحة قبل ما يطلع كوده، لانشراتي يقدر يجيبه لحاله (api/mycode)
  if (env.DB) { try {
    await env.DB.prepare('CREATE TABLE IF NOT EXISTS rmz_pend(ck TEXT PRIMARY KEY, dev TEXT, ref TEXT, day INTEGER, t INTEGER, done INTEGER DEFAULT 0)').run();
    await env.DB.prepare('INSERT OR IGNORE INTO rmz_pend(ck,dev,ref,day,t) VALUES(?,?,?,?,?)').bind(d.checkout_url, dev, ref || '', today(), Date.now()).run();
  } catch (e) {}
  // جوال وإيميل المشتري ومبلغ الطلب (اللي تأكدنا منه فوق): عشان سجل العميل واسترجاع الاشتراك
  try {
    for (const c of ['mobile TEXT', 'email TEXT', 'amount TEXT']) { try { await env.DB.prepare('ALTER TABLE rmz_pend ADD COLUMN ' + c).run() } catch (e) {} }
    await env.DB.prepare('UPDATE rmz_pend SET mobile=?, email=?, amount=? WHERE ck=?').bind(mob, email.toLowerCase(), String(parseFloat(d.amount) || ''), d.checkout_url).run();
  } catch (e) { await rmzDiag(env, dev, 'rmz-order-pend', e) } }
  // سجل الطلب: «بانتظار الدفع» لين رمز يقول اندفع
  const oid = await openOrder(env, { pay_ref: 'rmz:' + d.checkout_url, dev, method: 'rmz', amount: PRICE_SAR, cur: 'SAR', phone: mob, email: email.toLowerCase() });
  if (!oid) await rmzDiag(env, dev, 'rmz-order-open', 'openOrder رجّع فاضي');
  return json({ ok: true, url, tx });
}
// لو حفظ جوال العميل أو فتح الطلب ما زبط، نكتب السبب في diag عشان نعرفه (قبل كان يضيع بصمت)
async function rmzDiag(env, dev, part, e) {
  try { await env.DB.prepare('INSERT INTO diag(dev,part,text,t) VALUES(?,?,?,?)').bind(dev, part, String(e && e.message || e).slice(0, 300), Date.now()).run() } catch (x) {}
}
