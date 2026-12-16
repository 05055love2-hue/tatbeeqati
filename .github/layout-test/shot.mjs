// يصوّر واجهة لانشراتي بمقاسات شاشات السيارة (اختبار فقط، مو للنشر)
import puppeteer from 'puppeteer';
import fs from 'fs';
const root = 'http://127.0.0.1:8765/';
const PAGES = {byd:'byd.html',zujaj:'zujaj.html',buhaira:'buhaira.html',jabal:'jabal.html',manzar:'manzar.html',jaw:'jaw.html',hadi:'hadi.html',mushaghli:'o/mushaghli/index.html',fakhama:'o/fakhama/index.html',sayarati:'o/sayarati/index.html'};
const CHECK = fs.readFileSync(new URL('./check.js', import.meta.url), 'utf8');
const themes = (process.env.THEMES || 'qamar').split(',');
const sizes = (process.env.SIZES || '1024x600').split(',');
const variants = (process.env.VARIANTS || 'base').split(',');
fs.mkdirSync('shots', { recursive: true });
const browser = await puppeteer.launch({ args: ['--no-sandbox', '--autoplay-policy=no-user-gesture-required'] });
const report = [];
for (const th of themes) for (const sz of sizes) for (const v of variants) {
  const [w, h] = sz.split('x').map(Number);
  const page = await browser.newPage();
  await page.setViewport({ width: w, height: h, deviceScaleFactor: 1 });
  await page.evaluateOnNewDocument((th, v) => {
    localStorage.setItem('L_theme', JSON.stringify(th));
    localStorage.setItem('LS_mig1', '1');
    localStorage.setItem('lite', 'off');
    const ls = { night: 'off', nightLvl: 'low', icon: 'mid', zoom: 'auto' };
    if (v.includes('z130')) ls.zoom = 130;
    if (v.includes('z115')) ls.zoom = 115;
    if (v.includes('ibig')) ls.icon = 'big';
    localStorage.setItem('LS_set', JSON.stringify(ls));
    if (v.includes('cl')) localStorage.setItem('L_cz', JSON.stringify('l'));
    // السيارة ماشية 40 كم/س
    if (v.includes('move')) {
      const fake = { watchPosition(cb) { const f = () => cb({ coords: { latitude: 24.47, longitude: 39.61, speed: 11, accuracy: 5, heading: 90 }, timestamp: Date.now() }); f(); return setInterval(f, 800); }, getCurrentPosition(cb) { cb({ coords: { latitude: 24.47, longitude: 39.61, speed: 11, accuracy: 5 }, timestamp: Date.now() }); }, clearWatch(i) { clearInterval(i); } };
      Object.defineProperty(navigator, 'geolocation', { get: () => fake });
    }
  }, th, v);
  const errs = [];
  page.on('pageerror', e => errs.push(String(e)));
  await page.goto(root + (PAGES[th] || 'index.html'), { waitUntil: 'domcontentloaded' });
  await new Promise(r => setTimeout(r, 7000));
  if (v.includes('tz120')) {
    // تقليد «حجم الخط: كبير» في شاشة السيارة (تكبير الكلام 120%)
    await page.evaluate(() => { document.querySelectorAll('#screen *').forEach(e => { const fs = parseFloat(getComputedStyle(e).fontSize); e.dataset.fz = fs; }); document.querySelectorAll('#screen *').forEach(e => { e.style.fontSize = (+e.dataset.fz * 1.2) + 'px'; }); });
    await new Promise(r => setTimeout(r, 500));
  }
  // كل عنصر يطلع برا الشاشة أو يركب على عنصر ثاني
  await page.evaluate(CHECK);
  const probs = await page.evaluate(() => window.__layoutCheck());
  const info = await page.evaluate(() => {
    if (!document.getElementById('screen')) return {};
    const sc = document.getElementById('screen'); const R = sc.getBoundingClientRect();
    const out = [];
    const chk = (sel, name) => { const e = sc.querySelector(sel); if (!e) return; const r = e.getBoundingClientRect(); out.push({ name, l: Math.round(r.left - R.left), t: Math.round(r.top - R.top), r: Math.round(r.right - R.left), b: Math.round(r.bottom - R.top), sw: e.scrollWidth, cw: e.clientWidth, sh: e.scrollHeight, ch: e.clientHeight }); };
    chk('[data-row]', 'row'); chk('[data-ytp]', 'ytp'); chk('.ytHost', 'ytHost'); chk('.dock', 'dock'); chk('[data-time]', 'time'); chk('[data-date]', 'date');
    return { screen: [Math.round(R.width), Math.round(R.height)], vw: innerWidth, vh: innerHeight, out };
  });
  const name = `${th}-${w}x${h}-${v}`;
  report.push({ name, errs, probs, info });
  console.log(name, probs.length ? 'مشاكل: ' + probs.slice(0, 8).join(' | ') : 'سليم');
  await page.screenshot({ path: `shots/${name}.png` });
  await page.close();
}
fs.writeFileSync('shots/report.json', JSON.stringify(report, null, 1));
await browser.close();
