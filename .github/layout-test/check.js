// فحص الواجهة: هل فيه كلام طالع برا الشاشة، أو مقصوص، أو راكب على كلام ثاني، أو مغطّى بشي ثاني؟
// يرجّع قائمة المشاكل. يشتغل داخل الصفحة (puppeteer page.evaluate)
window.__layoutCheck = function () {
  const W = innerWidth, H = innerHeight, probs = [];
  const vis = e => { for (let x = e; x && x.nodeType === 1; x = x.parentElement) { const s = getComputedStyle(x); if (s.display === 'none' || s.visibility === 'hidden' || +s.opacity < 0.05) return false; } return true; };
  const skip = e => e.closest('#toast,.toast,#lnPill,#lsedUI,.ov:not(.show),[aria-hidden="true"],script,style,svg,canvas,marquee,.marq,[data-marq],[data-ticker]');
  const texts = [];
  const tw = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  let n; while ((n = tw.nextNode())) {
    if (!n.nodeValue.trim()) continue; const e = n.parentElement; if (!e || skip(e) || !vis(e)) continue;
    const rg = document.createRange(); rg.selectNodeContents(n); const rs = [...rg.getClientRects()].filter(r => r.width > 1 && r.height > 1); if (!rs.length) continue;
    const r = { l: Math.min(...rs.map(x => x.left)), t: Math.min(...rs.map(x => x.top)), r: Math.max(...rs.map(x => x.right)), b: Math.max(...rs.map(x => x.bottom)) };
    texts.push({ e, r, s: n.nodeValue.trim().slice(0, 24) });
  }
  const nm = t => '«' + t.s + '»';
  for (const t of texts) {
    const r = t.r;
    if (r.l < -3 || r.t < -3 || r.r > W + 3 || r.b > H + 3) { probs.push('برا الشاشة ' + nm(t)); continue; }
    // مقصوص داخل مربع
    for (let a = t.e.parentElement; a && a !== document.body; a = a.parentElement) {
      const s = getComputedStyle(a); if (s.overflow === 'visible' && s.overflowX === 'visible' && s.overflowY === 'visible') continue;
      if (s.textOverflow === 'ellipsis' || getComputedStyle(t.e).textOverflow === 'ellipsis') break;
      const ar = a.getBoundingClientRect(); const cut = Math.max(ar.top - r.t, r.b - ar.bottom, ar.left - r.l, r.r - ar.right);
      if (cut > (r.b - r.t) * 0.35) { probs.push('مقصوص ' + nm(t)); }
      break;
    }
    // مغطّى بشي ثاني
    const cx = (r.l + r.r) / 2, cy = (r.t + r.b) / 2;
    if (cx > 0 && cy > 0 && cx < W && cy < H) {
      const top = document.elementFromPoint(cx, cy);
      if (top && top !== t.e && !t.e.contains(top) && !top.contains(t.e) && !skip(top)) {
        const z = top.closest('[data-lnmv]'); if (!z) probs.push('مغطّى ' + nm(t) + ' تحت ' + (top.className || top.tagName).toString().slice(0, 20));
      }
    }
  }
  // كلام راكب على كلام
  for (let i = 0; i < texts.length; i++) for (let j = i + 1; j < texts.length; j++) {
    const a = texts[i], b = texts[j]; if (a.e === b.e || a.e.contains(b.e) || b.e.contains(a.e)) continue;
    const w = Math.min(a.r.r, b.r.r) - Math.max(a.r.l, b.r.l), h = Math.min(a.r.b, b.r.b) - Math.max(a.r.t, b.r.t);
    if (w > 3 && h > 3) { const ar = Math.min((a.r.r - a.r.l) * (a.r.b - a.r.t), (b.r.r - b.r.l) * (b.r.b - b.r.t)); if (w * h > ar * 0.15) probs.push('راكب ' + nm(a) + ' على ' + nm(b)); }
  }
  return [...new Set(probs)];
};
