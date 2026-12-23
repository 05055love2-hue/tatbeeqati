// فهارس قاعدة البيانات: عشان البحث برقم الشاشة أو الكود ما يقرا الجدول كله كل مرة • برمجة أبو نواف
// Cloudflare (الخطة المجانية) تحسب كل صف ينقرا، والحد 5 مليون صف باليوم. بدون فهرس، سؤال «فيه رد لهالشاشة؟»
// أو «كم مرة سأل هالجهاز؟» يقرا كل صفوف الجدول، ومع مئات الشاشات اللي تسأل كل كم دقيقة يخلص الحد.
// الفهرس ما يغيّر أي بيانات ولا أي نتيجة، بس يخلي البحث يقرا الصفوف اللي تخصه بس.
// ينشئها مرة وحدة لكل نسخة شغّالة من الموقع، ولو الجدول مو موجود للحين نتجاهله ونجرب المرة الجاية.
const LIST = [
  ['idx_messages_dev', 'messages(dev)'],
  ['idx_hits_k_t', 'hits(k, t)'],
  ['idx_hits_t', 'hits(t)'],
  ['idx_codes_dev', 'codes(dev)'],
  ['idx_rmz_pend_dev', 'rmz_pend(dev)'],
  ['idx_votes_who', 'votes(who)'],
  ['idx_room_events_code', 'room_events(code, id)']
];
const done = new Set();
export async function ensureIndexes(db) {
  if (!db || done.size === LIST.length) return;
  for (const [name, on] of LIST) {
    if (done.has(name)) continue;
    try { await db.prepare('CREATE INDEX IF NOT EXISTS ' + name + ' ON ' + on).run(); done.add(name) } catch (e) {}
  }
}
