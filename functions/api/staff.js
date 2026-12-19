// إدارة الموظفين (للمدير الرئيسي بس) • برمجة أبو نواف
import { out, opts, body } from '../../lib/db.js';
import { adminGate } from '../../lib/guard.js';
import { staffReady, addStaff, ROLES } from '../../lib/staff.js';
import { adminLog } from '../../lib/catalog.js';
export const onRequestOptions = opts;
const safe = f => async c => { try { return await f(c) } catch (e) { return out({ ok: false, error: 'db', msg: String(e && e.message || e).slice(0, 200) }, 500) } };
export const onRequestGet = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await staffReady(env.DB);
  const staff = (await env.DB.prepare('SELECT id, name, role, active, t, last_t FROM staff ORDER BY id').all()).results || [];
  const log = (await env.DB.prepare('SELECT * FROM admin_log ORDER BY id DESC LIMIT 60').all().catch(() => ({ results: [] }))).results || [];
  return out({ ok: true, staff, roles: ROLES, log });
});
export const onRequestPost = safe(async ({ request, env }) => {
  if (!env.DB) return out({ ok: false, error: 'no-db' });
  { const g = await adminGate(request, env, out); if (g) return g; }
  await staffReady(env.DB);
  const b = await body(request), id = parseInt(b.id, 10) || 0;
  if (b.action === 'add') { const r = await addStaff(env.DB, b.name, b.role, b.pass); if (r.ok) await adminLog(env.DB, 'staff-add', String(b.name || '') + ' · ' + b.role); return out(r); }
  if (b.action === 'toggle') { await env.DB.prepare('UPDATE staff SET active=1-active WHERE id=?').bind(id).run(); await adminLog(env.DB, 'staff-toggle', '#' + id); return out({ ok: true }); }
  if (b.action === 'delete') { await env.DB.prepare('DELETE FROM staff WHERE id=?').bind(id).run(); await adminLog(env.DB, 'staff-delete', '#' + id); return out({ ok: true }); }
  return out({ ok: false, msg: 'طلب غير معروف' }, 400);
});
