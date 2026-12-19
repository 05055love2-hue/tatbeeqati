// حساب الاشتراك من التواريخ المحفوظة في قاعدة البيانات (مو من عدّاد في الجهاز) • برمجة أبو نواف
// لانشراتي: النهاية = تاريخ انتهاء الكود (يشتغل لين آخر يوم الانتهاء بتوقيت غرينتش)
// المنتجات الثانية: النهاية = يوم التسليم + مدة المنتج
import { today } from './lic.js';
const BASE = Date.UTC(2026, 0, 1);
const dayOf = iso => Math.round((Date.parse(iso) - BASE) / 864e5);
const iso = d => new Date(BASE + d * 864e5).toISOString().slice(0, 10);
export const SOON_DAYS = 7;
export function subOf(o) {
  const startT = o.delivered_t || o.paid_t || o.t || null;
  const start = startT ? new Date(startT).toISOString().slice(0, 10) : null;
  let end = null;
  if (o.kexp) end = o.kexp;
  else if (o.ptype === 'stock' && startT && o.pdays) end = iso(Math.floor((startT - BASE) / 864e5) + o.pdays);
  let state;
  if (o.status === 'cancelled' || o.status === 'refunded' || o.krev) state = 'stopped';
  else if (o.status === 'paid' || o.status === 'preparing' || o.status === 'awaiting' || o.status === 'new') state = 'pending';
  else if (o.status === 'delivered' && o.ptype !== 'stock' && !o.act_t) state = 'pending';
  else if (!end) state = 'pending';
  else {
    const left = dayOf(end) - today();
    state = left < 0 ? 'expired' : left <= SOON_DAYS ? 'soon' : 'active';
  }
  const left = end ? dayOf(end) - today() : null;
  return { start, end, left, state };
}
