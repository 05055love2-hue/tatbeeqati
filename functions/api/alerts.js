// تنبيهات لوحتي (بكلمة السر بس): تذكيرات الانتهاء (7 و3 و1 يوم، والمنتهي)، رسائل نجاح الدفع والكود،
// وتنبيهات المدير (طلب ينتظر كود، مخزون قرب يخلص، دفع وما فعّل) • برمجة أبو نواف
// الإرسال للعميل يكون منك بضغطة (واتساب أو إيميل) لين يتربط واتساب للأعمال؛ هنا نحفظ إنه انرسل عشان ما يتكرر
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { syncOrders, orderNo } from '../../lib/orders.js';
import { catalogReady, listProducts } from '../../lib/catalog.js';
import { subOf } from '../../lib/subs.js';
import { waReady, waSend } from '../../lib/wa.js';
import { sharedList } from '../../lib/onescreen.js';
import { sweepRmz } from '../../lib/rmz-sweep.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
const ready = db => db.prepare('CREATE TABLE IF NOT EXISTS notify_log(order_id INTEGER, kind TEXT, t INTEGER, channel TEXT, PRIMARY KEY(order_id, kind))').run();
// نوع التذكير حسب الأيام الباقية
const kindOf = l => l >= 4 && l <= 7 ? 'd7' : l >= 2 && l <= 3 ? 'd3' : l === 1 || l === 0 ? 'd1' : l < 0 && l >= -3 ? 'expired' : null;
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out, ['orders','support']); if (g) return g; }
  const db = env.DB;
  // قبل التنبيهات: طلبات رمز المعلّقة نسأل عنها، فاللي اندفع يطلع كوده هنا في «دفع ونجح» عشان ترسله
  try { await sweepRmz(env, new URL(request.url).origin, null, 5) } catch (e) {}
  await codesReady(db); await catalogReady(db); await ready(db); await syncOrders(env);
  const sent = new Set(((await db.prepare('SELECT order_id, kind FROM notify_log').all()).results || []).map(r => r.order_id + ':' + r.kind));
  const rows = (await db.prepare(`SELECT o.*, c.name, c.phone, c.email, p.name pname, p.days pdays, p.type ptype, k.exp kexp, k.act_t, k.revoked krev
    FROM orders o LEFT JOIN customers c ON c.id=o.customer_id LEFT JOIN products p ON p.id=o.product_id LEFT JOIN codes k ON k.code=o.code
    WHERE o.status IN ('paid','preparing','delivered','completed') ORDER BY o.t DESC LIMIT 1000`).all()).results || [];
  // آخر اشتراك لكل عميل ومنتج: ما نذكّر بانتهاء اشتراك قديم لو جدد
  const latest = {};
  for (const o of rows) { o.sub = subOf(o); const k = (o.customer_id || o.dev) + '|' + o.product_id; if (o.sub.end && (!latest[k] || o.sub.end > latest[k])) latest[k] = o.sub.end; }
  const pick = o => ({ id: o.id, no: orderNo(o.id), name: o.name, phone: o.phone, email: o.email, dev: o.dev, pname: o.pname, product_id: o.product_id,
    code: o.code, method: o.method, amount: o.amount, cur: o.cur, end: o.sub.end, left: o.sub.left, state: o.sub.state, t: o.t });
  const reminders = [], fresh = [];
  for (const o of rows) {
    const k = (o.customer_id || o.dev) + '|' + o.product_id;
    if (o.sub.end && o.sub.end === latest[k] && !o.krev && o.sub.left != null) {
      const kd = kindOf(o.sub.left);
      if (kd && !sent.has(o.id + ':' + kd)) reminders.push({ ...pick(o), kind: kd });
    }
    // دفع ونجح خلال 3 أيام: رسالة نجاح الدفع والكود (لو ما انرسلت)
    if (o.code && ['delivered', 'completed'].includes(o.status) && (o.paid_t || 0) > Date.now() - 3 * 864e5 && !sent.has(o.id + ':paid'))
      fresh.push({ ...pick(o), kind: o.act_t || o.status === 'completed' ? 'activated' : 'paid' });
  }
  reminders.sort((a, b) => a.left - b.left);
  const nostock = rows.filter(o => o.status === 'preparing').map(pick);
  const low = (await listProducts(db, true)).filter(p => p.low && p.active).map(p => ({ id: p.id, name: p.name, avail: p.avail }));
  const notAct = rows.filter(o => o.product_id === 'lanshrati-year' && o.status === 'delivered' && (o.method === 'paypal' || o.method === 'rmz') && !o.act_t).map(pick);
  const wa = waReady(env);
  // 🚨 كود انفعّل على أكثر من شاشة (للمدير بس، وما يدخل في العدّاد)
  let shared = [];
  if (env.__role === 'owner') { try { shared = (await sharedList(env)).list.map(x => ({ code: x.code, dev: x.dev, n: x.copies.length, why: x.why, last: x.last })) } catch (e) {} }
  return out({ ok: true, whatsapp_api: wa, reminders, fresh, nostock, low, notActivated: notAct, shared, count: reminders.length + fresh.length + nostock.length + low.length });
});
// تعليم إنه انرسل (بعد ما تضغط واتساب أو إيميل)
export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out, ['orders','support']); if (g) return g; }
  await ready(env.DB);
  const b = await body(request), id = parseInt(b.id, 10) || 0, kind = String(b.kind || '');
  if (!id || !['d7', 'd3', 'd1', 'expired', 'paid', 'activated'].includes(kind)) return out({ ok: false }, 400);
  const k = kind === 'activated' ? 'paid' : kind;
  // إرسال تلقائي بواتساب للأعمال (لو مربوط): ما نعلّمه «انرسل» إلا لو Meta قبل الرسالة فعلًا
  if (b.channel === 'wa-api') {
    const o = await env.DB.prepare(`SELECT o.*, c.name, c.phone, p.name pname, k.exp kexp FROM orders o LEFT JOIN customers c ON c.id=o.customer_id
      LEFT JOIN products p ON p.id=o.product_id LEFT JOIN codes k ON k.code=o.code WHERE o.id=?`).bind(id).first();
    if (!o || !o.phone) return out({ ok: false, msg: 'العميل ما له جوال' });
    const params = kind === 'paid' ? [o.name || 'عميلنا', o.pname || '', orderNo(o.id), o.code || ''] : [o.name || 'عميلنا', o.pname || '', o.kexp || ''];
    const r = await waSend(env, o.phone, kind, params);
    if (!r.ok) return out(r);
  }
  await env.DB.prepare('INSERT OR REPLACE INTO notify_log(order_id,kind,t,channel) VALUES(?,?,?,?)').bind(id, k, Date.now(), String(b.channel || 'manual').slice(0, 20)).run();
  await env.DB.prepare('INSERT INTO order_log(order_id,t,ev,note) VALUES(?,?,?,?)').bind(id, Date.now(), 'notified', k + ' · ' + String(b.channel || 'manual').slice(0, 20)).run();
  return out({ ok: true });
});
