// صور تجربة لانشر الصفاء بمقاس شاشة السيارة 1024×600 (تشتغل في GitHub فقط، ما تدخل التطبيق)
const {chromium}=require('playwright');const http=require('http'),fs=require('fs'),path=require('path');
const ROOT=path.join(__dirname,'..','android/app/src/lanshrati/assets');fs.mkdirSync('shots',{recursive:true});
const TY={'.html':'text/html; charset=utf-8','.js':'text/javascript','.css':'text/css','.jpg':'image/jpeg','.png':'image/png','.webp':'image/webp','.svg':'image/svg+xml','.json':'application/json'};
const srv=http.createServer((q,r)=>{const f=path.join(ROOT,decodeURIComponent(q.url.split('?')[0]));fs.readFile(f,(e,b)=>{if(e){r.writeHead(404);r.end();return}r.writeHead(200,{'content-type':TY[path.extname(f)]||'application/octet-stream'});r.end(b)})}).listen(8765);
const ic=(c1,c2,t)=>'data:image/svg+xml;utf8,'+encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 96 96"><defs><linearGradient id="g" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${c1}"/><stop offset="1" stop-color="${c2}"/></linearGradient></defs><rect width="96" height="96" rx="22" fill="url(#g)"/><text x="48" y="62" font-size="44" text-anchor="middle" fill="#fff" font-family="sans-serif">${t}</text></svg>`);
const APPS=[['خرائط Google','#34d399','#0ea5e9','M'],['YouTube','#ff5f6d','#e11d48','▶'],['Chrome','#60a5fa','#2563eb','C'],['الهاتف','#4ade80','#16a34a','☎'],['الراديو','#fb923c','#ea580c','R'],['الإعدادات','#9ca3af','#4b5563','⚙'],['الموسيقى','#f472b6','#db2777','♪'],['بلوتوث','#38bdf8','#1d4ed8','B'],['Android Auto','#a3e635','#16a34a','A'],['الصور','#fbbf24','#f97316','✿'],['الملفات','#93c5fd','#3b82f6','F'],['الكاميرا','#6b7280','#111827','◉'],['سناب شات','#fde047','#facc15','S'],['واتساب','#4ade80','#15803d','W']].map(([n,a,b,t],i)=>({n,pkg:'app.'+i,img:ic(a,b,t)}));
(async()=>{const br=await chromium.launch();
 async function shot(name,{lang='ar',mode=1,act,logo=''}={}){const ctx=await br.newContext({viewport:{width:1024,height:600},deviceScaleFactor:1});
  await ctx.addInitScript(([lang,mode,apps,logo])=>{if(logo)localStorage.setItem('SF_logo',JSON.stringify(logo));localStorage.setItem('L_lang',JSON.stringify(lang));localStorage.setItem('SF_mode',String(mode));
   window.Android={listApps:()=>JSON.stringify(apps),openApp:()=>true,openIntent:()=>true,openSettings:()=>true,version:()=>'1.0.999',toast:()=>{}}},[lang,mode,APPS,logo]);
  const pg=await ctx.newPage();const errs=[];pg.on('pageerror',e=>errs.push(e.message));
  await pg.goto('http://localhost:8765/safa.html');await pg.waitForTimeout(2500);
  if(act)await pg.evaluate(act);await pg.waitForTimeout(900);
  await pg.screenshot({path:'shots/'+name+'.png'});console.log(name,'errors:',JSON.stringify(errs));await ctx.close()}
 await shot('home-day');
 await shot('home-night',{mode:2});
 await shot('apps',{act:()=>document.querySelector('#fav [data-go="apps"]').click()});
 await shot('settings',{act:()=>document.querySelector('#rail [data-go="set"]').click()});
 await shot('logo',{act:()=>document.getElementById('emb').click()});
 await shot('home-en',{lang:'en'});
 await shot('home-pink',{act:()=>document.querySelectorAll('#oCol .chip')[3].click()});
 await shot('home-mazda',{logo:'n-mazda'});
 await shot('night-mazda',{mode:2,logo:'n-mazda'});
 {const ctx=await br.newContext({viewport:{width:1024,height:600}});await ctx.addInitScript(()=>{const base={listApps:()=>'[]',openApp:()=>true,openIntent:()=>true,openSettings:()=>true,version:()=>'1.0.999',toast:()=>{},getTextZoom:()=>100};window.Android=new Proxy(base,{get:(o,k)=>k in o?o[k]:(()=>'')})});
  const pg=await ctx.newPage();const errs=[];pg.on('pageerror',e=>errs.push(e.message));await pg.goto('http://localhost:8765/safa.html');await pg.waitForTimeout(2500);
  await pg.click('[data-lnbtn]');await pg.waitForTimeout(2500);console.log('LNBTN url:',pg.url(),'errors:',JSON.stringify(errs));
  const open=await pg.evaluate(()=>{const v=[...document.querySelectorAll('*')].filter(e=>/الإعدادات|Settings/.test(e.textContent)&&e.children.length===0&&e.offsetParent);return v.map(e=>e.textContent.trim()).slice(0,5)});console.log('LNBTN settings text:',JSON.stringify(open));
  await pg.screenshot({path:'shots/lnbtn.png'});await ctx.close()}
 await br.close();srv.close()})();
