// سجل العملاء والطلبات (المرحلة 2 من لوحتي) • برمجة أبو نواف
// جداول جديدة جنب جدول الأكواد (codes)، وجدول الأكواد نفسه ما يتغيّر:
//   products  = المنتجات (الحين: اشتراك لانشراتي سنة)
//   customers = العملاء (كل عميل له رقم، ومربوط بآخر شاشة له)
//   orders    = الطلبات (كل دفعة = طلب برقم فريد، ونفس الدفعة ما تنحسب مرتين)
//   order_log = سجل كل طلب (انْدفع، انْسلّم الكود، انفعّل، انوقف، انتقل…)
// مراحل الطلب: new, awaiting, paid, preparing, delivered, completed, cancelled, refunded

let READY = false;
export async function ordersReady(db) {
  if (READY) return;
  await db.batch([
    db.prepare(`CREATE TABLE IF NOT EXISTS products(id TEXT PRIMARY KEY, name TEXT, price REAL, cur TEXT, days INTEGER,
      devices INTEGER DEFAULT 1, active INTEGER DEFAULT 1, t INTEGER)`),
    db.prepare(`CREATE TABLE IF NOT EXISTS customers(id INTEGER PRIMARY KEY AUTOINCREMENT, dev TEXT UNIQUE, name TEXT,
      phone TEXT, email TEXT, cc TEXT, first_t INTEGER, last_t INTEGER)`),
    db.prepare(`CREATE TABLE IF NOT EXISTS orders(id INTEGER PRIMARY KEY AUTOINCREMENT, pay_ref TEXT UNIQUE, customer_id INTEGER,
      product_id TEXT, dev TEXT, code TEXT, day INTEGER, method TEXT, amount TEXT, cur TEXT, status TEXT,
      t INTEGER, paid_t INTEGER, delivered_t INTEGER)`),
    db.prepare(`CREATE TABLE IF NOT EXISTS order_log(id INTEGER PRIMARY KEY AUTOINCREMENT, order_id INTEGER, t INTEGER, ev TEXT, note TEXT)`),
    db.prepare('CREATE INDEX IF NOT EXISTS orders_code ON orders(code)'),
    db.prepare('CREATE INDEX IF NOT EXISTS order_log_order ON order_log(order_id)'),
    db.prepare(`INSERT OR IGNORE INTO products(id,name,price,cur,days,devices,active,t) VALUES('lanshrati-year','اشتراك لانشراتي سنة',30,'SAR',365,1,1,?)`).bind(Date.now())
  ]);
  READY = true;
}

export const orderNo = id => 'LN-' + String(id).padStart(5, '0');

// رقم الدفعة عند بوابة الدفع: نفسه ما يتكرر، فهو اللي يمنع معالجة نفس الدفعة مرتين
export function payRefOf(c) {
  const first = String(c.order_id || '').split(' / ')[0].trim();
  if (c.src === 'paypal' && first) return 'pp:' + first;
  if (c.src === 'rmz' && first) return 'rmz:' + first;
  return 'code:' + c.code;
}

async function log(db, orderId, ev, note) {
  await db.prepare('INSERT INTO order_log(order_id,t,ev,note) VALUES(?,?,?,?)').bind(orderId, Date.now(), ev, note || null).run();
}

async function customerFor(db, dev, info) {
  const now = Date.now();
  if (!dev) { // مشتري من المتجر بدون رقم شاشة: نعرفه بجواله أو إيميله
    let r = info.phone ? await db.prepare('SELECT id FROM customers WHERE phone=? ORDER BY id LIMIT 1').bind(info.phone).first() : null;
    if (!r && info.email) r = await db.prepare('SELECT id FROM customers WHERE lower(email)=lower(?) ORDER BY id LIMIT 1').bind(info.email).first();
    if (r) {
      await db.prepare(`UPDATE customers SET name=COALESCE(NULLIF(name,''),?), phone=COALESCE(NULLIF(phone,''),?), email=COALESCE(NULLIF(email,''),?), last_t=? WHERE id=?`)
        .bind(info.name || null, info.phone || null, info.email || null, now, r.id).run();
      return r.id;
    }
    const ins = await db.prepare('INSERT INTO customers(dev,name,phone,email,cc,first_t,last_t) VALUES(NULL,?,?,?,?,?,?)')
      .bind(info.name || null, info.phone || null, info.email || null, info.cc || null, now, now).run();
    return ins.meta && ins.meta.last_row_id;
  }
  await db.prepare('INSERT OR IGNORE INTO customers(dev,name,phone,email,cc,first_t,last_t) VALUES(?,?,?,?,?,?,?)')
    .bind(dev, info.name || null, info.phone || null, info.email || null, info.cc || null, info.t || now, info.t || now).run();
  await db.prepare(`UPDATE customers SET name=COALESCE(NULLIF(name,''),?), phone=COALESCE(NULLIF(phone,''),?),
    email=COALESCE(NULLIF(email,''),?), last_t=max(COALESCE(last_t,0),?) WHERE dev=?`)
    .bind(info.name || null, info.phone || null, info.email || null, info.t || now, dev).run();
  const r = await db.prepare('SELECT id FROM customers WHERE dev=?').bind(dev).first();
  return r ? r.id : null;
}

// يحجز الدفعة قبل ما يطلع الكود: أول طلب يوصل يحجز رقم الدفعة، وأي تأكيد ثاني لنفس الدفعة
// (حتى لو وصل في نفس اللحظة) ياخذ نفس تاريخ الانتهاء، فيطلع نفس الكود وما تنضاف سنة زيادة
// يرجّع { id, day } أو null لو صار خطأ (ساعتها نكمل بالطريقة القديمة)
export async function claimOrder(env, o) {
  if (!env.DB) return null;
  try {
    const db = env.DB;
    await ordersReady(db);
    const now = Date.now();
    const cid = (o.dev || o.phone || o.email) ? await customerFor(db, o.dev, { name: o.name, phone: o.phone, email: o.email, t: now }) : null;
    const r = await db.prepare(`INSERT OR IGNORE INTO orders(pay_ref,customer_id,product_id,dev,day,method,amount,cur,status,t,paid_t)
      VALUES(?,?,?,?,?,?,?,?,'paid',?,?)`)
      .bind(o.pay_ref, cid, o.product || 'lanshrati-year', o.dev, o.day, o.method, o.amount == null ? null : String(o.amount), o.cur || null, now, now).run();
    let paidNow = !!(r.meta && r.meta.changes);
    if (!paidNow) { // الطلب انفتح من قبل (بانتظار الدفع): نخليه «تم تأكيد الدفع»، والتاريخ ينحفظ مرة وحدة بس
      const u = await db.prepare(`UPDATE orders SET status='paid', paid_t=?, day=COALESCE(day,?), customer_id=COALESCE(customer_id,?)
        WHERE pay_ref=? AND (status IN ('new','awaiting') OR (status='cancelled' AND code IS NULL AND paid_t IS NULL))`).bind(now, o.day == null ? null : o.day, cid, o.pay_ref).run();
      paidNow = !!(u.meta && u.meta.changes);
    }
    const row = await db.prepare('SELECT id, day, status, code FROM orders WHERE pay_ref=?').bind(o.pay_ref).first();
    if (!row) return null;
    if (paidNow) await log(db, row.id, 'paid', o.method + (o.amount != null ? ' ' + o.amount + ' ' + (o.cur || '') : ''));
    return { id: row.id, day: row.day == null ? o.day : row.day, status: row.status, code: row.code };
  } catch (e) { return null; }
}

// الكود انسلّم للعميل
export async function deliverOrder(env, id, code) {
  if (!env.DB || !id) return;
  try {
    const r = await env.DB.prepare("UPDATE orders SET code=?, status='delivered', delivered_t=? WHERE id=? AND (code IS NULL OR status='paid')")
      .bind(code, Date.now(), id).run();
    if (r.meta && r.meta.changes) await log(env.DB, id, 'delivered', code);
  } catch (e) {}
}

// يرتّب سجل الطلبات من جدول الأكواد: يضيف أي كود ما له طلب، ويحدّث الحالة (انفعّل، انوقف، انتقل لشاشة ثانية)
// ما يكتب في جدول الأكواد أبدًا. يتكرر بأمان (كل مرة يفتح أبو نواف لوحتي)
export async function syncOrders(env) {
  const db = env.DB;
  await ordersReady(db);
  const codes = (await db.prepare('SELECT * FROM codes').all()).results || [];
  const orders = (await db.prepare('SELECT id, pay_ref, code, dev, status, customer_id FROM orders').all()).results || [];
  const byRef = new Map(orders.map(o => [o.pay_ref, o]));
  const live = new Map(); // رقم الدفعة ← الكود الحالي (مو المنقول)
  for (const c of codes) if (c.src !== 'moved') live.set(payRefOf(c), c);
  const byCode = new Map(codes.map(c => [c.code, c]));

  for (const [ref, c] of live) {
    let o = byRef.get(ref);
    if (!o) {
      const cid = await customerFor(db, c.dev, { name: c.payer, email: c.email, cc: c.act_cc, t: c.t });
      const paid = c.src === 'paypal' || c.src === 'rmz';
      const st = c.revoked ? 'cancelled' : c.act_t ? 'completed' : 'delivered';
      const r = await db.prepare(`INSERT OR IGNORE INTO orders(pay_ref,customer_id,product_id,dev,code,method,amount,cur,status,t,paid_t,delivered_t)
        VALUES(?,?,?,?,?,?,?,?,?,?,?,?)`)
        .bind(ref, cid, 'lanshrati-year', c.dev, c.code, c.src, c.amount, c.cur, st, c.t, paid ? c.t : null, c.t).run();
      if (r.meta && r.meta.changes) {
        const row = await db.prepare('SELECT id FROM orders WHERE pay_ref=?').bind(ref).first();
        if (row) {
          if (paid) await log(db, row.id, 'paid', c.src + (c.amount ? ' ' + c.amount + ' ' + (c.cur || '') : ''));
          await log(db, row.id, 'delivered', c.code);
          if (c.act_t) await log(db, row.id, 'activated', c.act_cc || '');
          if (c.revoked) await log(db, row.id, 'cancelled', 'الكود موقوف');
        }
      }
      continue;
    }
    // طلب انحجز وما انكتب كوده (انقطع قبل التسليم): نكمّله من جدول الأكواد
    if (!o.code) {
      await db.prepare("UPDATE orders SET code=?, dev=?, status=CASE WHEN status='paid' THEN 'delivered' ELSE status END, delivered_t=COALESCE(delivered_t,?) WHERE id=?")
        .bind(c.code, c.dev, c.t || Date.now(), o.id).run();
      await log(db, o.id, 'delivered', c.code);
      o.code = c.code; if (o.status === 'paid') o.status = 'delivered';
    }
    // الكود تغيّر (انتقل لشاشة ثانية أو استرجاع)
    if (o.code !== c.code) {
      await db.prepare('UPDATE orders SET code=?, dev=? WHERE id=?').bind(c.code, c.dev, o.id).run();
      await log(db, o.id, 'moved', (o.dev || '') + ' → ' + c.dev);
      if (o.customer_id) {
        const taken = await db.prepare('SELECT id FROM customers WHERE dev=?').bind(c.dev).first();
        if (!taken) await db.prepare('UPDATE customers SET dev=? WHERE id=?').bind(c.dev, o.customer_id).run();
      }
      o.code = c.code;
    }
    if (c.revoked && o.status !== 'cancelled' && o.status !== 'refunded') {
      await db.prepare("UPDATE orders SET status='cancelled' WHERE id=?").bind(o.id).run();
      await log(db, o.id, 'cancelled', 'الكود موقوف');
    } else if (!c.revoked && o.status === 'cancelled') {
      await db.prepare("UPDATE orders SET status=? WHERE id=?").bind(c.act_t ? 'completed' : 'delivered', o.id).run();
      await log(db, o.id, 'restored', 'الكود رجع يشتغل');
    } else if (c.act_t && (o.status === 'delivered' || o.status === 'paid')) {
      await db.prepare("UPDATE orders SET status='completed' WHERE id=?").bind(o.id).run();
      await log(db, o.id, 'activated', c.act_cc || '');
    }
  }
  // طلبات كودها انتقل وما له بديل (مثل كود يدوي انتقل): نعلّمها ملغية
  for (const o of orders) {
    if (live.has(o.pay_ref) || !o.code) continue;
    const c = byCode.get(o.code);
    if (c && c.src === 'moved' && o.status !== 'cancelled') {
      await db.prepare("UPDATE orders SET status='cancelled' WHERE id=?").bind(o.id).run();
      await log(db, o.id, 'moved', 'انتقل لشاشة ثانية');
    }
  }
}

// طلب جديد وقت ما يفتح العميل صفحة الدفع: «بانتظار الدفع». ما ينسلّم فيه شي لين يتأكد الدفع من الخادم
export async function openOrder(env, o) {
  if (!env.DB) return null;
  try {
    const db = env.DB; await ordersReady(db);
    const now = Date.now();
    const cid = await customerFor(db, o.dev || null, { name: o.name, phone: o.phone, email: o.email, t: now });
    const r = await db.prepare(`INSERT OR IGNORE INTO orders(pay_ref,customer_id,product_id,dev,method,amount,cur,status,t)
      VALUES(?,?,?,?,?,?,?,'awaiting',?)`).bind(o.pay_ref, cid, o.product || 'lanshrati-year', o.dev || null, o.method,
      o.amount == null ? null : String(o.amount), o.cur || null, now).run();
    const row = await db.prepare('SELECT id FROM orders WHERE pay_ref=?').bind(o.pay_ref).first();
    if (row && r.meta && r.meta.changes) await log(db, row.id, 'awaiting', o.method);
    return row ? row.id : null;
  } catch (e) { return null; }
}

export async function orderLog(env, id, ev, note) { try { await log(env.DB, id, ev, note) } catch (e) {} }

// إلغاء أو استرداد من المدير. الاسترداد هنا تسجيل بس: إرجاع الفلوس نفسه يكون من باي بال أو رمز
export async function adminSetStatus(env, id, to, note) {
  const db = env.DB; await ordersReady(db);
  const o = await db.prepare('SELECT * FROM orders WHERE id=?').bind(id).first();
  if (!o) return { ok: false, msg: 'ما لقيت الطلب' };
  if (!['cancelled', 'refunded'].includes(to)) return { ok: false, msg: 'حالة غير معروفة' };
  if (o.status === to) return { ok: true };
  if (o.status === 'refunded') return { ok: false, msg: 'الطلب مسترد من قبل' };
  if (to === 'refunded' && !['paid', 'preparing', 'delivered', 'completed', 'cancelled'].includes(o.status)) return { ok: false, msg: 'الطلب ما اندفع، تقدر تلغيه بس' };
  await db.prepare('UPDATE orders SET status=? WHERE id=?').bind(to, id).run();
  await log(db, id, to, note || (to === 'refunded' ? 'تسجيل استرداد' : 'إلغاء من المدير'));
  // كود لانشراتي يتوقف (نفس زر «أوقف الكود»)
  if (o.code && o.product_id === 'lanshrati-year') {
    try {
      await db.prepare('UPDATE codes SET revoked=1 WHERE code=?').bind(o.code).run();
      await db.prepare('UPDATE installs SET sub=0 WHERE substr(dev,1,16)=(SELECT dev FROM codes WHERE code=?)').bind(o.code).run();
    } catch (e) {}
  }
  return { ok: true };
}
