// حماية كلمة سر لوحة التحكم من التخمين • برمجة أبو نواف
// كل محاولة غلط تنحسب: 10 غلط من نفس الجهاز خلال ربع ساعة = يتوقف ربع ساعة،
// و100 غلط من كل مكان خلال ربع ساعة = اللوحة كلها تتوقف ربع ساعة (هجوم)
// ما نحفظ عنوان الجهاز نفسه، بس بصمة منه
const WIN = 15 * 60 * 1000;
export const pw = v => { v = String(v || ''); try { v = decodeURIComponent(v) } catch (e) {} return v.trim() };
async function tag(request) {
  const ip = request.headers.get('CF-Connecting-IP') || '';
  const b = new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode('tq-fail|' + ip)));
  return [...b.slice(0, 8)].map(x => x.toString(16).padStart(2, '0')).join('');
}
// يرجّع 'ok' أو 'bad' أو 'locked'
export async function passCheck(request, env, given) {
  const pass = env.ADMIN_PASS ? String(env.ADMIN_PASS).trim() : '';
  const g = pw(given);
  if (!pass || !g) return 'bad'; // بدون كلمة سر = زائر عادي، ما ينحسب غلط
  if (!env.DB) return g === pass ? 'ok' : 'bad';
  const now = Date.now(), who = await tag(request);
  try {
    await env.DB.prepare('CREATE TABLE IF NOT EXISTS fails(who TEXT, t INTEGER)').run();
    const r = await env.DB.prepare('SELECT SUM(who=?) me, COUNT(*) allx FROM fails WHERE t>?').bind(who, now - WIN).first();
    if ((r && r.me >= 10) || (r && r.allx >= 100)) return 'locked';
  } catch (e) {}
  if (g === pass) return 'ok';
  try {
    await env.DB.prepare('INSERT INTO fails(who,t) VALUES(?,?)').bind(who, now).run();
    if (Math.random() < 0.1) await env.DB.prepare('DELETE FROM fails WHERE t<?').bind(now - 864e5).run();
  } catch (e) {}
  return 'bad';
}
// هل هذا الجهاز (أو الكل) موقوف بسبب محاولات غلط كثيرة؟
async function locked(request, env) {
  if (!env.DB) return false;
  try {
    const who = await tag(request);
    await env.DB.prepare('CREATE TABLE IF NOT EXISTS fails(who TEXT, t INTEGER)').run();
    const r = await env.DB.prepare('SELECT SUM(who=?) me, COUNT(*) allx FROM fails WHERE t>?').bind(who, Date.now() - WIN).first();
    return !!((r && r.me >= 10) || (r && r.allx >= 100));
  } catch (e) { return false; }
}
// للصفحات اللي تاخذ كلمة السر من X-Pass: يرجّع رد جاهز لو مو مسموح، أو null لو تمام
// need = الأدوار المسموحة للموظفين في هذي الصفحة (مثل ['orders','support']). بدونها = المدير الرئيسي بس
export async function adminGate(request, env, out, need) {
  const given = pw(request.headers.get('X-Pass')), owner = env.ADMIN_PASS ? String(env.ADMIN_PASS).trim() : '';
  if (need && need.length && given && given !== owner) {
    if (await locked(request, env)) return out({ ok: false, error: 'locked', msg: 'محاولات كثيرة غلط، جرّب بعد ربع ساعة' }, 429);
    const { staffOf } = await import('./staff.js');
    const st = await staffOf(env, given);
    if (st && need.includes(st.role)) { env.__who = st.name; env.__role = st.role; return null; }
    if (st) return out({ ok: false, error: 'role', msg: 'هذا القسم مو من صلاحياتك' }, 403);
  }
  const r = await passCheck(request, env, request.headers.get('X-Pass'));
  if (r === 'ok') { env.__who = 'المدير'; env.__role = 'owner'; return null; }
  if (r === 'locked') return out({ ok: false, error: 'locked', msg: 'محاولات كثيرة غلط، جرّب بعد ربع ساعة' }, 429);
  return out({ ok: false, error: 'pass' }, 403);
}

// عدّاد عام يمنع الإغراق: كم مرة سوّى هذا الجهاز (بصمة الآي بي) هالشي خلال الفترة
// count=true يحسب المحاولة، و peek يشيك بس • يرجّع true لو تعدّى الحد
export async function over(request, env, bucket, limit, winMs, count = true) {
  if (!env.DB) return false;
  try {
    const k = bucket + ':' + await tag(request), now = Date.now();
    await env.DB.prepare('CREATE TABLE IF NOT EXISTS hits(k TEXT, t INTEGER)').run();
    await (await import('./indexes.js')).ensureIndexes(env.DB); // فهرس: العد يقرا محاولات هالجهاز بس
    const r = await env.DB.prepare('SELECT count(*) n FROM hits WHERE k=? AND t>?').bind(k, now - winMs).first();
    if (r && r.n >= limit) return true;
    if (count) {
      await env.DB.prepare('INSERT INTO hits(k,t) VALUES(?,?)').bind(k, now).run();
      if (Math.random() < 0.05) await env.DB.prepare('DELETE FROM hits WHERE t<?').bind(now - 2 * 864e5).run();
    }
  } catch (e) {}
  return false;
}
