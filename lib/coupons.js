// الكوبونات (المرحلة 7) • برمجة أبو نواف
// نسبة مئوية أو مبلغ ثابت، بتاريخ بداية ونهاية، وحد أقصى للاستخدام، ومنتجات محددة، أو لعميل معين (جواله أو إيميله أو رقم شاشته)
// الدفع بمدى يكون عن طريق منتج في رمز، ورمز ما يقبل نغيّر السعر من عندنا. فالكوبون يشتغل أونلاين لو حطيت له
// «منتج في رمز بسعر الخصم» (rmz_id)، والخادم يتأكد إن السعر في رمز يطابق السعر بعد الخصم
let READY = false;
export async function couponsReady(db) {
  if (READY) return;
  await db.prepare(`CREATE TABLE IF NOT EXISTS coupons(code TEXT PRIMARY KEY, kind TEXT, value REAL, start TEXT, end TEXT, max_uses INTEGER,
    used INTEGER DEFAULT 0, products TEXT, customer TEXT, active INTEGER DEFAULT 1, rmz_id TEXT, t INTEGER)`).run();
  for (const c of ['coupon TEXT', 'discount TEXT']) { try { await db.prepare('ALTER TABLE orders ADD COLUMN ' + c).run() } catch (e) {} }
  READY = true;
}
export const cleanCoupon = c => String(c || '').toUpperCase().replace(/[^A-Z0-9_-]/g, '').slice(0, 30);
const riyadhDay = () => new Date(Date.now() + 3 * 36e5).toISOString().slice(0, 10);
// يحسب الخصم أو يرجّع السبب
export async function checkCoupon(db, codeIn, product, who) {
  await couponsReady(db);
  const code = cleanCoupon(codeIn); if (!code) return { ok: false, msg: 'اكتب الكوبون' };
  const c = await db.prepare('SELECT * FROM coupons WHERE code=?').bind(code).first();
  if (!c || !c.active) return { ok: false, msg: 'الكوبون غير صحيح' };
  const d = riyadhDay();
  if (c.start && d < c.start) return { ok: false, msg: 'الكوبون يبدأ ' + c.start };
  if (c.end && d > c.end) return { ok: false, msg: 'الكوبون انتهى' };
  if (c.max_uses && c.used >= c.max_uses) return { ok: false, msg: 'الكوبون خلص استخدامه' };
  const ps = String(c.products || '').split(',').map(x => x.trim()).filter(Boolean);
  if (ps.length && !ps.includes(product.id)) return { ok: false, msg: 'الكوبون ما يشمل هذا المنتج' };
  if (c.customer) {
    const w = [who.phone, who.email, who.dev].filter(Boolean).map(x => String(x).toLowerCase());
    if (!w.includes(String(c.customer).toLowerCase())) return { ok: false, msg: 'الكوبون خاص بعميل ثاني' };
  }
  const price = parseFloat(product.price) || 0;
  const off = c.kind === 'pct' ? price * Math.min(100, Math.max(0, c.value)) / 100 : Math.min(price, Math.max(0, c.value));
  const final = Math.round((price - off) * 100) / 100;
  return { ok: true, code, price, discount: Math.round(off * 100) / 100, final, rmz_id: c.rmz_id || null };
}
export async function saveCoupon(db, b) {
  await couponsReady(db);
  const code = cleanCoupon(b.code); if (code.length < 3) return { ok: false, msg: 'الكوبون لازم 3 حروف أو أكثر (إنجليزي وأرقام)' };
  const kind = b.kind === 'fixed' ? 'fixed' : 'pct', value = parseFloat(b.value);
  if (!(value > 0) || (kind === 'pct' && value > 100)) return { ok: false, msg: 'قيمة الخصم غلط' };
  const day = v => /^\d{4}-\d{2}-\d{2}$/.test(String(v || '')) ? String(v) : null;
  await db.prepare(`INSERT INTO coupons(code,kind,value,start,end,max_uses,products,customer,active,rmz_id,t,used) VALUES(?,?,?,?,?,?,?,?,?,?,?,0)
    ON CONFLICT(code) DO UPDATE SET kind=excluded.kind, value=excluded.value, start=excluded.start, end=excluded.end, max_uses=excluded.max_uses,
    products=excluded.products, customer=excluded.customer, active=excluded.active, rmz_id=excluded.rmz_id`)
    .bind(code, kind, value, day(b.start), day(b.end), parseInt(b.max_uses, 10) > 0 ? parseInt(b.max_uses, 10) : null,
      String(b.products || '').replace(/[^a-z0-9,-]/g, '').slice(0, 300) || null, String(b.customer || '').trim().slice(0, 80) || null,
      b.active === 0 || b.active === false ? 0 : 1, String(b.rmz_id || '').replace(/\D/g, '').slice(0, 20) || null, Date.now()).run();
  return { ok: true, code };
}
