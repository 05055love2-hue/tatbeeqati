// كود واحد = شاشة وحدة • برمجة أبو نواف
// الكود أصلًا مربوط برقم الشاشة، بس بعض الشاشات الصينية تطلع بنفس الرقم.
// عشان كذا كل نسخة من لانشراتي تسوي لها «علامة» مخفية عشوائية (inst) وترسلها مع التفعيل والتشييك اليومي.
// القاعدة: الكود يشتغل على آخر نسخة فعّلته. لو نسخة ثانية بنفس الكود تشيّك، نعلّمها ونقفلها (لو القفل شغّال).
// القفل له وضعين في جدول cfg (one_screen): 'watch' = نسجّل وننبّه بس (الافتراضي)، 'on' = نقفل النسخة الثانية.
// ما نلمس جداول الأكواد القديمة: كل شي هنا في جدولين جداد.
const DAY = 864e5;
export const cleanInst = v => String(v || '').replace(/[^A-Za-z0-9]/g, '').slice(0, 24);
export const cleanModel = v => String(v || '').replace(/[\u0000-\u001f<>"'`]/g, ' ').replace(/\s+/g, ' ').trim().slice(0, 40);

export async function oneReady(db) {
  await db.prepare(`CREATE TABLE IF NOT EXISTS code_copies(code TEXT, inst TEXT, dev TEXT, model TEXT, cc TEXT,
    first_t INTEGER, last_t INTEGER, acts INTEGER DEFAULT 0, other INTEGER DEFAULT 0, other_t INTEGER, PRIMARY KEY(code, inst))`).run();
  await db.prepare('CREATE TABLE IF NOT EXISTS code_owner(code TEXT PRIMARY KEY, inst TEXT, t INTEGER, switches INTEGER DEFAULT 0)').run();
  await db.prepare('CREATE TABLE IF NOT EXISTS cfg(k TEXT PRIMARY KEY, v TEXT)').run();
}
export async function oneMode(env) {
  try { const r = await env.DB.prepare("SELECT v FROM cfg WHERE k='one_screen'").first(); return r && r.v === 'on' ? 'on' : 'watch' } catch (e) { return 'watch' }
}
export async function setMode(env, mode) {
  await oneReady(env.DB);
  await env.DB.prepare("INSERT INTO cfg(k,v) VALUES('one_screen',?) ON CONFLICT(k) DO UPDATE SET v=excluded.v").bind(mode === 'on' ? 'on' : 'watch').run();
  await env.DB.prepare("INSERT INTO cfg(k,v) VALUES('one_screen_t',?) ON CONFLICT(k) DO UPDATE SET v=excluded.v").bind(String(Date.now())).run();
}
async function touch(db, code, inst, dev, model, cc, act) {
  const now = Date.now();
  await db.prepare(`INSERT INTO code_copies(code,inst,dev,model,cc,first_t,last_t,acts) VALUES(?,?,?,?,?,?,?,?)
    ON CONFLICT(code,inst) DO UPDATE SET last_t=excluded.last_t, acts=acts+excluded.acts,
      model=COALESCE(NULLIF(excluded.model,''),model), cc=COALESCE(NULLIF(excluded.cc,''),cc)`)
    .bind(code, inst, dev, model || '', cc || '', now, now, act ? 1 : 0).run();
}

// تفعيل جديد: النسخة هذي تصير صاحبة الكود (آخر واحد فعّل هو اللي يشتغل)
export async function noteActivate(env, code, dev, instIn, modelIn, cc) {
  const inst = cleanInst(instIn); if (!env.DB || inst.length < 8 || !code) return;
  const db = env.DB; await oneReady(db);
  await touch(db, code, inst, dev, cleanModel(modelIn), cc, true);
  const o = await db.prepare('SELECT inst FROM code_owner WHERE code=?').bind(code).first();
  if (!o) await db.prepare('INSERT INTO code_owner(code,inst,t,switches) VALUES(?,?,?,0) ON CONFLICT(code) DO NOTHING').bind(code, inst, Date.now()).run();
  else if (o.inst !== inst) await db.prepare('UPDATE code_owner SET inst=?, t=?, switches=switches+1 WHERE code=?').bind(inst, Date.now(), code).run();
}

// التشييك اليومي من لانشراتي: يرجّع { taken: true } لو الكود شغّال على نسخة ثانية والقفل شغّال
export async function notePing(env, code, dev, instIn, modelIn, cc) {
  const inst = cleanInst(instIn); if (!env.DB || inst.length < 8 || !code) return { taken: false };
  const db = env.DB; await oneReady(db);
  await touch(db, code, inst, dev, cleanModel(modelIn), cc, false);
  const o = await db.prepare('SELECT inst FROM code_owner WHERE code=?').bind(code).first();
  // اشتراك قديم (قبل التحديث) ما له صاحب: أول نسخة تشيّك تصير صاحبته
  if (!o) { await db.prepare('INSERT INTO code_owner(code,inst,t,switches) VALUES(?,?,?,0) ON CONFLICT(code) DO NOTHING').bind(code, inst, Date.now()).run(); return { taken: false } }
  if (o.inst === inst) return { taken: false };
  await db.prepare('UPDATE code_copies SET other=other+1, other_t=? WHERE code=? AND inst=?').bind(Date.now(), code, inst).run();
  return { taken: (await oneMode(env)) === 'on' };
}

// «فيه كود لهالشاشة؟»: ما نعطيه لنسخة ثانية لو صاحبته شغّالة آخر يومين (والقفل شغّال)
export async function mayPull(env, code, instIn) {
  const inst = cleanInst(instIn); if (!env.DB) return true;
  try {
    await oneReady(env.DB);
    if ((await oneMode(env)) !== 'on') return true;
    const o = await env.DB.prepare('SELECT inst FROM code_owner WHERE code=?').bind(code).first();
    if (!inst || !o || o.inst === inst) return true; // نسخة قديمة من التطبيق (بدون علامة) ما نقفلها
    const c = await env.DB.prepare('SELECT last_t FROM code_copies WHERE code=? AND inst=?').bind(code, o.inst).first();
    return !c || c.last_t < Date.now() - 2 * DAY;
  } catch (e) { return true }
}

// قائمة الأكواد المشكوك فيها للوحتي
export async function sharedList(env) {
  const db = env.DB; await oneReady(db);
  const rows = (await db.prepare(`SELECT c.*, o.inst owner, o.switches, k.exp, k.src, k.revoked, k.payer, k.email
    FROM code_copies c LEFT JOIN code_owner o ON o.code=c.code LEFT JOIN codes k ON k.code=c.code
    WHERE c.code IN (SELECT code FROM code_copies GROUP BY code HAVING count(*)>1) ORDER BY c.code, c.first_t`).all()).results || [];
  const by = {};
  for (const r of rows) (by[r.code] = by[r.code] || { code: r.code, dev: r.dev, exp: r.exp, src: r.src, revoked: r.revoked ? 1 : 0, payer: r.payer, email: r.email, switches: r.switches || 0, copies: [] })
    .copies.push({ owner: r.inst === r.owner, model: r.model || '', cc: r.cc || '', first: r.first_t, last: r.last_t, acts: r.acts || 0, other: r.other || 0, other_t: r.other_t || null });
  const list = [];
  for (const x of Object.values(by)) {
    const why = [], cp = x.copies;
    // نسختين شغّالة بنفس الوقت: وحدة ثانية شيّكت وهي مو صاحبة الكود، أو نسختين شيّكوا في نفس اليومين
    let both = cp.some(c => !c.owner && c.other > 0);
    for (let i = 0; i < cp.length && !both; i++) for (let j = i + 1; j < cp.length; j++)
      if (Math.min(cp[i].last, cp[j].last) - Math.max(cp[i].first, cp[j].first) >= 20 * 36e5) { both = true; break }
    if (both) why.push('شاشتين شغّالة بنفس الكود بنفس الوقت');
    if (new Set(cp.map(c => c.model).filter(Boolean)).size > 1) why.push('نوع الشاشة مختلف');
    if (new Set(cp.map(c => c.cc).filter(c => c && c !== 'XX')).size > 1) why.push('من أكثر من دولة');
    if (x.switches >= 2) why.push('الكود تنقّل بين الشاشات ' + x.switches + ' مرات');
    if (!why.length) continue; // غالبًا أعاد تنزيل التطبيق على نفس الشاشة
    x.why = why; x.last = Math.max(...cp.map(c => Math.max(c.last, c.other_t || 0)));
    list.push(x);
  }
  list.sort((a, b) => b.last - a.last);
  let since = null;
  try { const r = await db.prepare('SELECT min(first_t) t FROM code_copies').first(); since = r && r.t || null } catch (e) {}
  return { mode: await oneMode(env), since, list, count: list.length };
}
