// المنتجات والباقات ومخزون الأكواد الجاهزة (المرحلة 3 من لوحتي) • برمجة أبو نواف
// نوعين منتجات:
//   generated = كوده ينحسب لحظة الدفع من رقم الشاشة (مثل لانشراتي) — ما يحتاج مخزون، وما يتكرر أصلًا
//   stock     = أكواد جاهزة تستوردها أنت (مثل اشتراك خدمة ثانية) — تنحجز وحدة وحدة لكل طلب مدفوع
import { ordersReady } from './orders.js';

let READY = false;
export async function catalogReady(db) {
  if (READY) return;
  await ordersReady(db);
  for (const c of ['descr TEXT', 'image TEXT', "type TEXT DEFAULT 'generated'", 'grp TEXT', 'featured INTEGER DEFAULT 0',
    'old_price REAL', 'stock_low INTEGER DEFAULT 5', 'qty INTEGER', 'rmz_id TEXT', 'deleted INTEGER DEFAULT 0', 'sort INTEGER DEFAULT 0']) {
    try { await db.prepare('ALTER TABLE products ADD COLUMN ' + c).run() } catch (e) {}
  }
  await db.batch([
    db.prepare(`CREATE TABLE IF NOT EXISTS stock_codes(id INTEGER PRIMARY KEY AUTOINCREMENT, product_id TEXT, code TEXT UNIQUE,
      status TEXT DEFAULT 'available', order_id INTEGER, t INTEGER, sold_t INTEGER, note TEXT)`),
    db.prepare('CREATE INDEX IF NOT EXISTS stock_pick ON stock_codes(product_id, status, id)'),
    db.prepare(`CREATE TABLE IF NOT EXISTS admin_log(id INTEGER PRIMARY KEY AUTOINCREMENT, t INTEGER, who TEXT, act TEXT, note TEXT)`),
    db.prepare("UPDATE products SET grp=COALESCE(grp,'lanshrati'), type=COALESCE(type,'generated'), rmz_id=COALESCE(rmz_id,'150732') WHERE id='lanshrati-year'")
  ]);
  READY = true;
}

export async function adminLog(db, act, note, who) {
  try { await db.prepare('INSERT INTO admin_log(t,who,act,note) VALUES(?,?,?,?)').bind(Date.now(), who || 'admin', act, note ? String(note).slice(0, 300) : null).run() } catch (e) {}
}

const num = (v, d) => { const n = parseFloat(v); return isFinite(n) ? n : d; };
const txt = (v, n) => String(v == null ? '' : v).replace(/[\u0000-\u001f]/g, ' ').trim().slice(0, n);
const slug = s => txt(s, 40).toLowerCase().replace(/[^a-z0-9-]+/g, '-').replace(/^-+|-+$/g, '');

// يرجّع المنتجات مع أعداد المخزون والمبيعات
export async function listProducts(db, all) {
  await catalogReady(db);
  const ps = (await db.prepare(`SELECT p.*, 
      (SELECT count(*) FROM stock_codes s WHERE s.product_id=p.id AND s.status='available') avail,
      (SELECT count(*) FROM stock_codes s WHERE s.product_id=p.id AND s.status='sold') sold_codes,
      (SELECT count(*) FROM stock_codes s WHERE s.product_id=p.id AND s.status='bad') bad_codes,
      (SELECT count(*) FROM orders o WHERE o.product_id=p.id AND o.status IN ('paid','preparing','delivered','completed')) sales
    FROM products p WHERE COALESCE(p.deleted,0)=0 ${all ? '' : 'AND p.active=1'} ORDER BY COALESCE(p.sort,0), p.t`).all()).results || [];
  for (const p of ps) p.low = p.type === 'stock' && p.avail <= (p.stock_low == null ? 5 : p.stock_low);
  return ps;
}

// إضافة أو تعديل منتج
export async function saveProduct(db, b) {
  await catalogReady(db);
  const name = txt(b.name, 80); if (!name) return { ok: false, msg: 'اكتب اسم المنتج' };
  const price = num(b.price, NaN); if (!(price >= 0)) return { ok: false, msg: 'اكتب السعر صح' };
  const days = Math.round(num(b.days, 0)); if (!(days >= 1 && days <= 3660)) return { ok: false, msg: 'المدة لازم بين يوم و10 سنين' };
  const type = b.type === 'stock' ? 'stock' : 'generated';
  let id = slug(b.id || '');
  const exist = id ? await db.prepare('SELECT * FROM products WHERE id=?').bind(id).first() : null;
  if (exist && exist.id === 'lanshrati-year' && (type !== 'generated' || days !== exist.days))
    return { ok: false, msg: 'منتج لانشراتي الأساسي ما يتغيّر نوعه ولا مدته (الأكواد الحالية مبنية عليه)' };
  if (!exist) {
    id = id || (slug(name) || 'p') + '-' + Date.now().toString(36);
    if (await db.prepare('SELECT id FROM products WHERE id=?').bind(id).first()) id += '-' + Date.now().toString(36);
  }
  const v = [name, price, txt(b.cur || 'SAR', 3).toUpperCase() || 'SAR', days, Math.max(1, Math.min(10, Math.round(num(b.devices, 1)))),
    b.active === 0 || b.active === false ? 0 : 1, txt(b.descr, 600), txt(b.image, 400), type, txt(b.grp, 40) || null,
    b.featured ? 1 : 0, b.old_price == null || b.old_price === '' ? null : num(b.old_price, null),
    Math.max(0, Math.round(num(b.stock_low, 5))), b.qty == null || b.qty === '' ? null : Math.max(0, Math.round(num(b.qty, 0))),
    txt(b.rmz_id, 20) || null, Math.round(num(b.sort, 0))];
  if (exist) {
    await db.prepare(`UPDATE products SET name=?, price=?, cur=?, days=?, devices=?, active=?, descr=?, image=?, type=?, grp=?, featured=?,
      old_price=?, stock_low=?, qty=?, rmz_id=?, sort=? WHERE id=?`).bind(...v, id).run();
  } else {
    await db.prepare(`INSERT INTO products(name,price,cur,days,devices,active,descr,image,type,grp,featured,old_price,stock_low,qty,rmz_id,sort,id,t,deleted)
      VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0)`).bind(...v, id, Date.now()).run();
  }
  await adminLog(db, exist ? 'product-edit' : 'product-add', id + ' · ' + name + ' · ' + price);
  return { ok: true, id };
}

// حذف منتج: لو له طلبات نخفيه بس (عشان سجل العملاء ما يضيع)، ولو ما له شي ينحذف
export async function deleteProduct(db, id) {
  await catalogReady(db);
  if (id === 'lanshrati-year') return { ok: false, msg: 'منتج لانشراتي الأساسي ما ينحذف، تقدر تخفيه' };
  const used = await db.prepare('SELECT (SELECT count(*) FROM orders WHERE product_id=?) o, (SELECT count(*) FROM stock_codes WHERE product_id=?) s').bind(id, id).first();
  if ((used.o || 0) + (used.s || 0) > 0) await db.prepare('UPDATE products SET deleted=1, active=0 WHERE id=?').bind(id).run();
  else await db.prepare('DELETE FROM products WHERE id=?').bind(id).run();
  await adminLog(db, 'product-delete', id);
  return { ok: true, hidden: (used.o || 0) + (used.s || 0) > 0 };
}

// استيراد أكواد جاهزة (سطر لكل كود). المكرر ينرفض لحاله لأن الكود UNIQUE
export async function importCodes(db, productId, text) {
  await catalogReady(db);
  const p = await db.prepare('SELECT id, type FROM products WHERE id=? AND COALESCE(deleted,0)=0').bind(productId).first();
  if (!p) return { ok: false, msg: 'ما لقيت المنتج' };
  if (p.type !== 'stock') return { ok: false, msg: 'هذا المنتج كوده ينحسب لحاله، ما يحتاج مخزون' };
  const raw = String(text || '').split(/[\r\n,;]+/).map(x => x.trim()).filter(x => x.length >= 3 && x.length <= 200);
  const list = [...new Set(raw)];
  if (!list.length) return { ok: false, msg: 'ما لقيت أكواد، حط كل كود في سطر' };
  if (raw.length > 2000) return { ok: false, msg: 'بالكثير 2000 كود كل مرة' };
  let added = 0; const now = Date.now();
  for (let i = 0; i < list.length; i += 50) {
    const res = await db.batch(list.slice(i, i + 50).map(c => db.prepare('INSERT OR IGNORE INTO stock_codes(product_id,code,status,t) VALUES(?,?,?,?)').bind(productId, c, 'available', now)));
    for (const r of res) added += (r.meta && r.meta.changes) || 0;
  }
  await adminLog(db, 'stock-import', productId + ' · ' + added + '/' + list.length);
  return { ok: true, added, dup: raw.length - added };
}

// يحجز كود متاح للطلب في خطوة وحدة (ما يقدر طلبين ياخذون نفس الكود حتى لو وصلوا سوا)
export async function reserveCode(db, productId, orderId) {
  await catalogReady(db);
  const prev = await db.prepare("SELECT code FROM stock_codes WHERE order_id=? AND status='sold' ORDER BY id DESC LIMIT 1").bind(orderId).first();
  if (prev) return prev.code; // الطلب نفسه أخذ كود من قبل
  // خطوة وحدة: ما يحجز إلا لو الطلب ما عنده كود مباع، فلو وصل تأكيدين لنفس الطلب سوا ما ينحجز له كودين
  const r = await db.prepare(`UPDATE stock_codes SET status='sold', order_id=?, sold_t=?
      WHERE id=(SELECT id FROM stock_codes WHERE product_id=? AND status='available' ORDER BY id LIMIT 1) AND status='available'
      AND NOT EXISTS (SELECT 1 FROM stock_codes x WHERE x.order_id=? AND x.status='sold') RETURNING code`)
    .bind(orderId, Date.now(), productId, orderId).first();
  if (r) return r.code;
  const again = await db.prepare("SELECT code FROM stock_codes WHERE order_id=? AND status='sold' ORDER BY id DESC LIMIT 1").bind(orderId).first();
  return again ? again.code : null;
}

// كود تالف: المدير يعلّمه ويعطي العميل كود ثاني من المخزون
export async function replaceCode(db, stockId, note) {
  await catalogReady(db);
  const s = await db.prepare('SELECT * FROM stock_codes WHERE id=?').bind(stockId).first();
  if (!s) return { ok: false, msg: 'ما لقيت الكود' };
  await db.prepare("UPDATE stock_codes SET status='bad', note=? WHERE id=?").bind(txt(note, 200) || 'تالف', stockId).run();
  let code = null;
  if (s.order_id) {
    code = await reserveCode(db, s.product_id, s.order_id);
    if (code) {
      await db.prepare('UPDATE orders SET code=? WHERE id=?').bind(code, s.order_id).run();
      await db.prepare('INSERT INTO order_log(order_id,t,ev,note) VALUES(?,?,?,?)').bind(s.order_id, Date.now(), 'replaced', 'كود بدل التالف').run();
    } else {
      await db.prepare('INSERT INTO order_log(order_id,t,ev,note) VALUES(?,?,?,?)').bind(s.order_id, Date.now(), 'replace-failed', 'المخزون خلص').run();
    }
  }
  await adminLog(db, 'stock-bad', s.product_id + ' #' + stockId);
  return { ok: true, code, order_id: s.order_id || null, msg: s.order_id && !code ? 'انعلّم تالف، بس المخزون خلص فما انعطى بديل' : '' };
}

// تسليم طلب مدفوع من المخزون: يحجز كود ويسلّمه، ولو المخزون خالص يصير الطلب «جارٍ تجهيز الاشتراك» وينبّه المدير
// ما يعتبر التسليم ناجح إلا لو انحجز كود فعلًا
export async function deliverFromStock(env, orderId, productId, by) {
  const db = env.DB; await catalogReady(db);
  const code = await reserveCode(db, productId, orderId);
  if (code) {
    const r = await db.prepare("UPDATE orders SET code=?, status='delivered', delivered_t=COALESCE(delivered_t,?) WHERE id=? AND status IN ('paid','preparing')")
      .bind(code, Date.now(), orderId).run();
    if (r.meta && r.meta.changes) await db.prepare('INSERT INTO order_log(order_id,t,ev,note) VALUES(?,?,?,?)').bind(orderId, Date.now(), by === 'admin' ? 'admin-deliver' : 'delivered', code).run();
    return { ok: true, code };
  }
  const r = await db.prepare("UPDATE orders SET status='preparing' WHERE id=? AND status='paid'").bind(orderId).run();
  if (r.meta && r.meta.changes) {
    await db.prepare('INSERT INTO order_log(order_id,t,ev,note) VALUES(?,?,?,?)').bind(orderId, Date.now(), 'no-stock', productId).run();
    await db.prepare("INSERT INTO cfg(k,v) VALUES('alert_nostock',?) ON CONFLICT(k) DO UPDATE SET v=excluded.v").bind(String(Date.now())).run();
  }
  return { ok: false, preparing: true };
}

// بعد ما تستورد أكواد: الطلبات اللي كانت تنتظر كود تاخذ حقها على طول (الأقدم أول)
export async function fillWaiting(env, productId) {
  const db = env.DB;
  const ws = (await db.prepare("SELECT id FROM orders WHERE product_id=? AND status='preparing' ORDER BY paid_t, id LIMIT 200").bind(productId).all()).results || [];
  let n = 0;
  for (const w of ws) { const r = await deliverFromStock(env, w.id, productId); if (r.ok) n++; else break; }
  return n;
}
