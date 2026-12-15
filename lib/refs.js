// ادعُ صاحبك: كل واحد يشترك برمز صاحبه، صاحب الرمز ياخذ شهر مجاني • برمجة أبو نواف
export async function refsReady(db) {
  await db.prepare('CREATE TABLE IF NOT EXISTS refs(dev TEXT PRIMARY KEY, ref TEXT, t INTEGER, claimed INTEGER DEFAULT 0)').run();
}
// نسجّل إن «dev» اشترك برمز «ref» (مرة وحدة بس لكل شاشة، والرمز لازم يكون لشاشة فيها لانشراتي)
export async function addRef(env, dev, ref) {
  if (!env.DB) return;
  try {
    await refsReady(env.DB);
    const known = await env.DB.prepare('SELECT dev FROM installs WHERE dev=?').bind(ref).first().catch(() => null);
    if (!known) return;
    await env.DB.prepare('INSERT INTO refs(dev,ref,t,claimed) VALUES(?,?,?,0) ON CONFLICT(dev) DO NOTHING').bind(dev, ref, Date.now()).run();
  } catch (e) {}
}
