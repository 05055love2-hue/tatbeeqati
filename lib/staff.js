// الموظفين والصلاحيات (المرحلة 7) • برمجة أبو نواف
// المدير الرئيسي = كلمة سر لوحة التحكم (ADMIN_PASS) وله كل شي.
// الموظف له كلمة سر خاصة فيه (محفوظة مشفّرة PBKDF2 بملح لكل موظف، ما تنحفظ كنص) ودور واحد:
//   orders   = موظف إدارة طلبات (الطلبات والعملاء والاشتراكات والتنبيهات)
//   support  = موظف دعم فني (الرسائل والتذاكر والعملاء)
//   products = موظف منتجات وأكواد (المنتجات والمخزون)
export const ROLES = { orders: 'موظف إدارة طلبات', support: 'موظف دعم فني', products: 'موظف منتجات وأكواد' };
const hex = b => [...new Uint8Array(b)].map(x => x.toString(16).padStart(2, '0')).join('');
export async function hashPass(pass, salt) {
  const k = await crypto.subtle.importKey('raw', new TextEncoder().encode(pass), 'PBKDF2', false, ['deriveBits']);
  return hex(await crypto.subtle.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: new TextEncoder().encode(salt), iterations: 5000 }, k, 256));
}
export async function staffReady(db) {
  await db.prepare(`CREATE TABLE IF NOT EXISTS staff(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, role TEXT, salt TEXT, hash TEXT,
    active INTEGER DEFAULT 1, t INTEGER, last_t INTEGER)`).run();
}
// يلقى الموظف من كلمة السر (لو فيه موظفين أصلًا)
export async function staffOf(env, pass) {
  if (!env.DB || !pass) return null;
  try {
    const rows = (await env.DB.prepare('SELECT * FROM staff WHERE active=1').all()).results || [];
    for (const s of rows) if ((await hashPass(pass, s.salt)) === s.hash) return s;
  } catch (e) {}
  return null;
}
export async function addStaff(db, name, role, pass) {
  await staffReady(db);
  name = String(name || '').trim().slice(0, 40);
  if (!name) return { ok: false, msg: 'اكتب اسم الموظف' };
  if (!ROLES[role]) return { ok: false, msg: 'اختر الدور' };
  if (String(pass || '').length < 10) return { ok: false, msg: 'كلمة سر الموظف لازم 10 حروف أو أكثر' };
  const r = new Uint8Array(16); crypto.getRandomValues(r); const salt = hex(r);
  await db.prepare('INSERT INTO staff(name,role,salt,hash,active,t) VALUES(?,?,?,?,1,?)').bind(name, role, salt, await hashPass(String(pass), salt), Date.now()).run();
  return { ok: true };
}
