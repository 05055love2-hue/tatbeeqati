// لوحتي: الأكواد اللي انفعّلت على أكثر من شاشة، وتشغيل/إيقاف قفل «كود واحد = شاشة وحدة» (بكلمة السر بس) • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { codesReady } from '../../lib/codes.js';
import { sharedList, setMode } from '../../lib/onescreen.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await codesReady(env.DB);
  return out({ ok: true, ...(await sharedList(env)) });
});
// تشغيل القفل أو إيقافه (ما يغيّر أي كود ولا اشتراك)
export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  const b = await body(request);
  if (b.mode !== 'on' && b.mode !== 'watch') return out({ ok: false }, 400);
  await setMode(env, b.mode);
  return out({ ok: true, mode: b.mode });
});
