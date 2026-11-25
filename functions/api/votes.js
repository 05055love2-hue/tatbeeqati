// تصويت «قريبًا»: الزوار يختارون التطبيق اللي يبونه ينزل أول — برمجة أبو نواف
const ITEMS = ['mercedes', 'phonelauncher', 'stickers'];
const CORS = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Methods': 'GET,POST,OPTIONS', 'Access-Control-Allow-Headers': 'Content-Type' };
const json = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store', ...CORS } });
async function hash(s) {
  const d = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s));
  return [...new Uint8Array(d)].slice(0, 12).map(b => b.toString(16).padStart(2, '0')).join('');
}
async function ready(db) {
  await db.prepare('CREATE TABLE IF NOT EXISTS votes (item TEXT NOT NULL, who TEXT NOT NULL, t INTEGER NOT NULL, PRIMARY KEY(item, who))').run();
}
async function counts(db) {
  const out = {}; for (const i of ITEMS) out[i] = 0;
  const r = await db.prepare('SELECT item, COUNT(*) n FROM votes GROUP BY item').all();
  for (const x of r.results) if (x.item in out) out[x.item] = x.n;
  return out;
}
export async function onRequestOptions() { return new Response(null, { headers: CORS }); }
export async function onRequestGet({ env }) {
  if (!env.DB) return json({ error: 'no-db' }, 503);
  await ready(env.DB);
  return json({ votes: await counts(env.DB) });
}
export async function onRequestPost({ request, env }) {
  if (!env.DB) return json({ error: 'no-db' }, 503);
  let b; try { b = await request.json(); } catch { return json({ error: 'bad' }, 400); }
  const item = String(b.item || '');
  if (!ITEMS.includes(item)) return json({ error: 'bad' }, 400);
  await ready(env.DB);
  // كل جهاز يصوّت مرة وحدة لكل تطبيق
  const who = await hash((request.headers.get('CF-Connecting-IP') || '') + '|' + (request.headers.get('User-Agent') || '') + '|vote');
  const r = await env.DB.prepare('INSERT OR IGNORE INTO votes (item, who, t) VALUES (?,?,?)').bind(item, who, Date.now()).run();
  return json({ ok: true, already: !(r.meta && r.meta.changes), votes: await counts(env.DB) });
}
