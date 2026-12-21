// الدفع بمدى عن طريق متجرك في رمز (rmz.gg) • برمجة أبو نواف
// يحتاج في إعدادات كلاودفلير: RMZ_PUBLIC_KEY (المفتاح العام rmz_pk_... من لوحة رمز ← الإعدادات ← التضمين)
// و RMZ_PRODUCT_ID (رقم منتج «اشتراك لانشراتي سنة» في متجرك). المفتاح العام مو سري، ينحط في صفحات الناس عادي.
export const PRICE_SAR = 30;
const BASE_URL = 'https://embed.rmz.gg/api/embed';
// المفتاح العام ورقم المنتج مو سريين (يطلعون في كود التضمين نفسه)، فنحطهم هنا،
// ولو انحطوا في إعدادات كلاودفلير يغلبون على هذي القيم.
const DEFAULT_KEY = 'rmz_pk_20955_kcuU5jPaNH4jKoayzND3wkdg';
const DEFAULT_PRODUCT = '150732';
export const rmzKey = env => String(env.RMZ_PUBLIC_KEY || DEFAULT_KEY).trim();
export const rmzProduct = env => String(env.RMZ_PRODUCT_ID || DEFAULT_PRODUCT).trim();
export const rmzReady = env => !!(rmzKey(env) && rmzProduct(env));
export async function rmz(env, path, method, body, origin) {
  const h = { Accept: 'application/json', 'Content-Type': 'application/json', 'X-Embed-Key': rmzKey(env) };
  if (origin) h.Origin = origin;
  const r = await fetch(BASE_URL + path, { method, headers: h, body: body ? JSON.stringify(body) : undefined });
  let j = {}; try { j = await r.json() } catch (e) {}
  // رمز قال «طلبات كثيرة»: نوقف أسئلة «اندفع؟» شوي عشان ما نزيد الضغط
  if (r.status === 429 || (j && j.error_code === 'RATE_LIMIT_EXCEEDED')) await setCalm(env, j && j.retry_after);
  return { status: r.status, j };
}

// ── تهدئة الأسئلة لرمز • برمجة أبو نواف ──
// رمز يسمح بعدد محدود من الطلبات (بالدقيقة والساعة واليوم)، والصفحات والتطبيق كانوا يسألون «اندفع؟» كل 5 ثواني.
// هنا كل سؤال «اندفع؟» يمر من مكان واحد: نفس الطلب ما ينسأل عنه أكثر من مرة كل شوي (مهما كثرت الصفحات المفتوحة)،
// وكل ما قدم الطلب تقل الأسئلة عنه، ولو رمز قال «طلبات كثيرة» نوقف الأسئلة كم دقيقة.
const CALM_MAX = 10 * 60e3;   // أطول توقف بعد «طلبات كثيرة»: 10 دقايق، وبعدها نجرب من جديد
async function setCalm(env, retry) {
  if (!env.DB) return;
  const ms = Math.min(CALM_MAX, Math.max(60e3, (parseInt(retry, 10) || 60) * 1000));
  try {
    await env.DB.prepare('CREATE TABLE IF NOT EXISTS cfg(k TEXT PRIMARY KEY, v TEXT)').run();
    await env.DB.prepare("INSERT INTO cfg(k,v) VALUES('rmz_calm',?) ON CONFLICT(k) DO UPDATE SET v=excluded.v").bind(String(Date.now() + ms)).run();
  } catch (e) {}
}
// كم لازم ننتظر بين سؤالين عن نفس الطلب: جديد = كل 15 ثانية، بعد ساعة = كل دقيقتين، بعد 6 ساعات = كل 15 دقيقة
export const gapFor = age => age < 36e5 ? 15e3 : age < 6 * 36e5 ? 120e3 : 15 * 60e3;
// يسأل رمز «الطلب اندفع؟» بس لو مر وقت كافي من آخر سؤال. يرجّع {skip:true} لو ما سأل (الصفحة تعتبرها «انتظر»)
export async function rmzStatus(env, ck, origin, created) {
  if (!env.DB) return rmz(env, '/payment/status/' + encodeURIComponent(ck), 'GET', null, origin);
  const db = env.DB, now = Date.now();
  try {
    await db.prepare('CREATE TABLE IF NOT EXISTS rmz_chk(ck TEXT PRIMARY KEY, t INTEGER, first INTEGER)').run();
    const calm = await db.prepare("SELECT v FROM cfg WHERE k='rmz_calm'").first().catch(() => null);
    if (calm && parseInt(calm.v, 10) > now) return { skip: true, busy: true };
    const row = await db.prepare('SELECT t, first FROM rmz_chk WHERE ck=?').bind(ck).first();
    const born = created || (row && row.first) || now;
    if (row && now - row.t < gapFor(now - born)) return { skip: true };
    // نحجز الدور قبل ما نسأل: لو جات صفحتين بنفس اللحظة وحدة بس تسأل
    const w = await db.prepare('INSERT INTO rmz_chk(ck,t,first) VALUES(?,?,?) ON CONFLICT(ck) DO UPDATE SET t=excluded.t WHERE rmz_chk.t<=?')
      .bind(ck, now, born, now - gapFor(now - born)).run();
    if (row && w && w.meta && w.meta.changes === 0) return { skip: true };
    if (Math.random() < 0.02) await db.prepare('DELETE FROM rmz_chk WHERE t<?').bind(now - 7 * 864e5).run();
  } catch (e) {}
  return rmz(env, '/payment/status/' + encodeURIComponent(ck), 'GET', null, origin);
}
// تذكرة موقّعة تربط عملية الدفع برقم الشاشة، عشان ما أحد يستخدم دفعته لشاشة ثانية
async function mac(secret, s) {
  const k = await crypto.subtle.importKey('raw', new TextEncoder().encode(secret), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const b = new Uint8Array(await crypto.subtle.sign('HMAC', k, new TextEncoder().encode('rmz|' + s)));
  return [...b.slice(0, 12)].map(x => x.toString(16).padStart(2, '0')).join('');
}
export async function makeTicket(secret, ck, dev, ref, day) {
  const s = [ck, dev, ref || '0', day].join('.');
  return s + '.' + await mac(secret, s);
}
export async function readTicket(secret, t) {
  const p = String(t || '').split('.');
  if (p.length !== 5) return null;
  const s = p.slice(0, 4).join('.');
  if (await mac(secret, s) !== p[4]) return null;
  return { ck: p[0], dev: p[1], ref: p[2] === '0' ? '' : p[2], day: parseInt(p[3], 10) };
}
