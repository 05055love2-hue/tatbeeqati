/* شعار ماركة السيارة — نفس الكود ينحط في كل لانشرات السيارة
   يحتاج: عنصر <i class="clg-badge" data-clg></i> في الشاشة، و <div id="clgBox"></div> في الإعدادات
   والصور في مجلد logos/ (تنسخ وقت البناء) */
(function(){
const CARB=__BRANDS__;
const K='carLogo',get=()=>{try{return localStorage.getItem(K)||''}catch(e){return ''}},put=v=>{try{localStorage.setItem(K,v)}catch(e){}};
let all=false;
function draw(){const v=get(),b=CARB.find(x=>x[0]===v);
  document.querySelectorAll('[data-clg]').forEach(e=>{e.innerHTML=b?'<img src="logos/'+b[0]+'"'+(b[3]?' data-lf="'+b[3]+'"':'')+' alt="">':'';e.classList.toggle('on',!!b);e.title=b?b[1]:''});
  document.body.classList.toggle('has-clg',!!b);}
function grid(){const box=document.getElementById('clgBox');if(!box)return;
  if(!box.dataset.ok){box.dataset.ok=1;box.innerHTML='<input class="clg-q" placeholder="🔍 دوّر على الماركة… مثل: تويوتا أو Toyota" autocomplete="off"><div class="clg-grid"></div><button class="clg-more" type="button">اعرض كل الماركات (184)</button>';
    box.querySelector('.clg-q').oninput=grid;box.querySelector('.clg-more').onclick=()=>{all=true;grid()};}
  const q=box.querySelector('.clg-q').value.trim().toLowerCase(),G=box.querySelector('.clg-grid'),cur=get();
  let L=CARB.filter(b=>!q||b[1].toLowerCase().includes(q)||b[2].toLowerCase().includes(q));
  const many=!q&&!all&&L.length>24;if(many)L=L.slice(0,24);box.querySelector('.clg-more').hidden=!many;
  G.innerHTML='';
  const add=(k,html,name)=>{const x=document.createElement('button');x.type='button';x.className='clg-it'+(k===cur?' on':'');x.innerHTML=html+'<small></small>';x.lastChild.textContent=name;
    x.onclick=()=>{put(k);draw();grid();};G.appendChild(x)};
  if(!q)add('','<i class="clg-badge clg-none">✕</i>','بدون');
  L.forEach(b=>add(b[0],'<i class="clg-badge on"><img loading="lazy" src="logos/'+b[0]+'"'+(b[3]?' data-lf="'+b[3]+'"':'')+' alt=""></i>',b[1]));
  if(!G.children.length)G.innerHTML='<p class="clg-empty">ما لقيت هالماركة، جرّب تكتب اسمها بالإنجليزي</p>';}
window.carLogoDraw=draw;window.carLogoGrid=grid;
const go=()=>{draw();grid();
  /* بعض الواجهات ترسم الساعة من جديد، فنرجّع الشعار لها */
  let t=0;try{new MutationObserver(()=>{if(t)return;t=setTimeout(()=>{t=0;if(document.querySelector('[data-clg]:empty')&&get())draw();const b=document.getElementById('clgBox');if(b&&!b.dataset.ok)grid()},60)}).observe(document.body,{childList:true,subtree:true})}catch(e){}};
if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',go);else go();
})();
