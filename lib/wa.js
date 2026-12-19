// واتساب للأعمال (WhatsApp Cloud API من Meta) • برمجة أبو نواف
// يشتغل بس لو أبو نواف حط في إعدادات Cloudflare: WHATSAPP_TOKEN (توكن دائم) و WHATSAPP_PHONE_ID (رقم الهاتف في Meta)
// والرسائل اللي تبدأها أنت للعميل لازم تكون «قوالب» موافق عليها من Meta. أسماء القوالب (تقدر تغيّرها بمتغيرات):
//   WA_TPL_PAID, WA_TPL_ACTIVATED, WA_TPL_D7, WA_TPL_D3, WA_TPL_D1, WA_TPL_EXPIRED — وكل قالب ياخذ متغيرات نصية بالترتيب
export const waReady = env => !!(env.WHATSAPP_TOKEN && env.WHATSAPP_PHONE_ID);
const TPL = { paid: 'lawhati_paid', activated: 'lawhati_activated', d7: 'lawhati_reminder', d3: 'lawhati_reminder', d1: 'lawhati_reminder', expired: 'lawhati_expired' };
export const tplOf = (env, kind) => String(env['WA_TPL_' + kind.toUpperCase()] || TPL[kind] || '');
export const waNumber = p => { const d = String(p || '').replace(/\D/g, ''); return d.startsWith('05') && d.length === 10 ? '966' + d.slice(1) : d.length === 9 && d.startsWith('5') ? '966' + d : d; };
export async function waSend(env, to, kind, params, lang) {
  if (!waReady(env)) return { ok: false, msg: 'واتساب للأعمال مو مربوط' };
  const num = waNumber(to); if (num.length < 11) return { ok: false, msg: 'رقم الجوال غلط' };
  const r = await fetch('https://graph.facebook.com/v20.0/' + encodeURIComponent(env.WHATSAPP_PHONE_ID) + '/messages', {
    method: 'POST', headers: { Authorization: 'Bearer ' + env.WHATSAPP_TOKEN, 'Content-Type': 'application/json' },
    body: JSON.stringify({ messaging_product: 'whatsapp', to: num, type: 'template',
      template: { name: tplOf(env, kind), language: { code: lang || env.WA_LANG || 'ar' },
        components: [{ type: 'body', parameters: params.map(v => ({ type: 'text', text: String(v == null ? '' : v).slice(0, 200) })) }] } })
  });
  let j = {}; try { j = await r.json() } catch (e) {}
  if (!r.ok || !(j.messages && j.messages[0] && j.messages[0].id)) return { ok: false, msg: 'Meta رفض الرسالة: ' + ((j.error && j.error.message) || r.status) };
  return { ok: true, id: j.messages[0].id };
}
