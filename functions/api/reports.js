// التقارير والأرباح (للمدير الرئيسي بس) • برمجة أبو نواف
// يفرّق بين: إجمالي المبيعات، المبالغ المستردة، رسوم بوابة الدفع (نسبة تحددها أنت)، وصافي الأرباح
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { syncOrders, orderNo } from '../../lib/orders.js';
import { catalogReady, listProducts, adminLog } from '../../lib/catalog.js';
import { subOf } from '../../lib/subs.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
const USD_SAR = 3.75, R = v => Math.round(v * 100) / 100;
// رسوم رمز: من طلب حقيقي (30 ريال وصل منها 27.20) = 9.33%. باي بال: حدّدها أنت
const DEF_FEES = { rmz: 9.33, paypal: 0 };
async function fees(db) {
  const r = await db.prepare("SELECT v FROM cfg WHERE k='fees'").first().catch(() => null);
  try { return Object.assign({}, DEF_FEES, r ? JSON.parse(r.v) : {}); } catch (e) { return { ...DEF_FEES }; }
}
const csvCell = v => { v = v == null ? '' : String(v); return /[",\n]/.test(v) ? '"' + v.replace(/"/g, '""') + '"' : v; };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  const db = env.DB;
  await codesReady(db); await catalogReady(db); await syncOrders(env);
  const F = await fees(db);
  const rows = (await db.prepare(`SELECT o.*, c.name, c.phone, c.email, p.name pname, p.days pdays, p.type ptype, k.exp kexp, k.act_t, k.revoked krev
    FROM orders o LEFT JOIN customers c ON c.id=o.customer_id LEFT JOIN products p ON p.id=o.product_id LEFT JOIN codes k ON k.code=o.code ORDER BY o.t`).all()).results || [];
  const u = new URL(request.url);
  if (u.searchParams.get('csv') === 'orders') {
    const head = ['رقم الطلب', 'التاريخ', 'الحالة', 'المنتج', 'طريقة الدفع', 'المبلغ', 'العملة', 'العميل', 'الجوال', 'الإيميل', 'رقم الشاشة', 'بداية الاشتراك', 'نهاية الاشتراك'];
    const lines = [head.join(',')].concat(rows.map(o => { const s = subOf(o); return [orderNo(o.id), new Date(o.t).toISOString().slice(0, 16).replace('T', ' '), o.status, o.pname || o.product_id,
      o.method, o.amount, o.cur, o.name, o.phone, o.email, o.dev, s.start, s.end].map(csvCell).join(','); }));
    return out({ ok: true, name: 'orders-' + new Date().toISOString().slice(0, 10) + '.csv', csv: '\ufeff' + lines.join('\r\n') });
  }
  const paidSt = ['paid', 'preparing', 'delivered', 'completed', 'refunded'];
  const sar = o => (parseFloat(o.amount) || 0) * (o.cur === 'USD' ? USD_SAR : 1);
  const tot = { gross: 0, refunds: 0, fees: 0, net: 0, count: 0, byCur: {}, byMethod: {} };
  const day = {}, mon = {}, prod = {}, cust = {};
  for (const o of rows) {
    if (!paidSt.includes(o.status) || !o.amount || !(parseFloat(o.amount) > 0)) continue;
    const v = sar(o), fee = v * (F[o.method] || 0) / 100;
    tot.gross += v; tot.fees += fee; tot.count++;
    tot.byCur[o.cur || 'SAR'] = R((tot.byCur[o.cur || 'SAR'] || 0) + (parseFloat(o.amount) || 0));
    tot.byMethod[o.method] = R((tot.byMethod[o.method] || 0) + v);
    if (o.status === 'refunded') tot.refunds += v;
    const t = o.paid_t || o.t, d = new Date(t + 3 * 36e5).toISOString().slice(0, 10), m = d.slice(0, 7); // بتوقيت الرياض
    (day[d] = day[d] || { d, n: 0, v: 0 }); day[d].n++; day[d].v += v;
    (mon[m] = mon[m] || { m, n: 0, v: 0 }); mon[m].n++; mon[m].v += v;
    const pk = o.pname || o.product_id; (prod[pk] = prod[pk] || { name: pk, n: 0, v: 0 }); prod[pk].n++; prod[pk].v += v;
    const ck = o.customer_id || o.dev; if (ck) { (cust[ck] = cust[ck] || { id: o.customer_id, name: o.name || o.dev || o.phone || '', n: 0, v: 0 }); cust[ck].n++; cust[ck].v += v; }
  }
  tot.net = tot.gross - tot.refunds - tot.fees;
  for (const k of ['gross', 'refunds', 'fees', 'net']) tot[k] = R(tot[k]);
  tot.avg = tot.count ? R(tot.gross / tot.count) : 0;
  const now = Date.now() + 3 * 36e5, today = new Date(now).toISOString().slice(0, 10), m0 = today.slice(0, 7);
  const days = []; for (let i = 29; i >= 0; i--) { const d = new Date(now - i * 864e5).toISOString().slice(0, 10); days.push({ d, n: (day[d] || {}).n || 0, v: R((day[d] || {}).v || 0) }); }
  const months = Object.values(mon).sort((a, b) => a.m < b.m ? 1 : -1).slice(0, 12).map(x => ({ ...x, v: R(x.v) }));
  const wk = days.slice(-7).reduce((a, x) => a + x.v, 0);
  // الصافي لكل مدة، ومقارنته بالمدة اللي قبلها بنفس عدد الأيام (عشان الشهر الناقص ما ينقارن بشهر كامل)
  const back = (d, n) => new Date(Date.parse(d) - n * 864e5).toISOString().slice(0, 10);
  const sumOf = (a, b) => { const x = { gross: 0, refunds: 0, fees: 0, net: 0, count: 0 };
    for (const o of rows) { if (!paidSt.includes(o.status) || !(parseFloat(o.amount) > 0)) continue;
      const d = new Date((o.paid_t || o.t) + 3 * 36e5).toISOString().slice(0, 10); if (d < a || d > b) continue;
      const v = sar(o); x.gross += v; x.count++; x.fees += v * (F[o.method] || 0) / 100; if (o.status === 'refunded') x.refunds += v; }
    x.net = x.gross - x.refunds - x.fees; for (const k of ['gross', 'refunds', 'fees', 'net']) x[k] = R(x[k]); return x; };
  const pmEnd = back(m0 + '-01', 1), pm = pmEnd.slice(0, 7), pmDay = pm + today.slice(7) < pmEnd ? pm + today.slice(7) : pmEnd, y = today.slice(0, 4);
  const PR = { today: [today, today, back(today, 1), back(today, 1)], week: [back(today, 6), today, back(today, 13), back(today, 7)],
    month: [m0 + '-01', today, pm + '-01', pmDay], year: [y + '-01-01', today, (y - 1) + '-01-01', (y - 1) + today.slice(4)] };
  const periods = {}; for (const k in PR) { const [a, b, c, d] = PR[k]; periods[k] = { ...sumOf(a, b), prev: sumOf(c, d).net }; }
  let expired = 0; for (const o of rows) if (['delivered', 'completed'].includes(o.status) && subOf(o).state === 'expired') expired++;
  const stock = (await listProducts(db, true)).filter(p => p.type === 'stock').map(p => ({ name: p.name, avail: p.avail, sold: p.sold_codes, low: p.low }));
  return out({ ok: true, fees: F, usd_sar: USD_SAR, total: tot,
    today: R((day[today] || {}).v || 0), week: R(wk), month: R((mon[m0] || {}).v || 0), days, months, periods,
    topProducts: Object.values(prod).sort((a, b) => b.v - a.v).slice(0, 5).map(x => ({ ...x, v: R(x.v) })),
    topCustomers: Object.values(cust).sort((a, b) => b.v - a.v).slice(0, 5).map(x => ({ ...x, v: R(x.v) })),
    orders: rows.length, expired, stock });
});
export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  const b = await body(request);
  if (b.action === 'fees') {
    const f = {}; for (const k of ['rmz', 'paypal']) { const v = parseFloat(b[k]); if (isFinite(v) && v >= 0 && v <= 50) f[k] = v; }
    await env.DB.prepare('CREATE TABLE IF NOT EXISTS cfg(k TEXT PRIMARY KEY, v TEXT)').run();
    await env.DB.prepare("INSERT INTO cfg(k,v) VALUES('fees',?) ON CONFLICT(k) DO UPDATE SET v=excluded.v").bind(JSON.stringify(f)).run();
    await adminLog(env.DB, 'fees', JSON.stringify(f));
    return out({ ok: true, fees: f });
  }
  return out({ ok: false }, 400);
});
