/* ثيم «شعاري»: نفس توزيع شاشة هافال H9 — شريط جانبي، أربع بطاقات، وشعار سيارتك اللي تختاره من 435 شعار، مع ألوان وأشكال كثيرة • برمجة أبو نواف */
var HV_PAL=[
 {k:'orange',n:'برتقالي',a:'#e8731f',bg:'#151517',cd:'#2a2a2d',bd:'#3c3c40',tx:'#ffffff',t2:'#a3a3aa'},
 {k:'red',n:'أحمر',a:'#e5383b',bg:'#141213',cd:'#2b2425',bd:'#40353a',tx:'#ffffff',t2:'#b0a4a6'},
 {k:'blue',n:'أزرق',a:'#2f8cff',bg:'#0c1320',cd:'#1a2536',bd:'#2b3c56',tx:'#ffffff',t2:'#9fb2cc'},
 {k:'sky',n:'سماوي',a:'#22c3ee',bg:'#0b1519',cd:'#17272e',bd:'#264049',tx:'#ffffff',t2:'#9cbcc6'},
 {k:'green',n:'أخضر',a:'#22c55e',bg:'#0d1510',cd:'#1a2a1f',bd:'#2a4232',tx:'#ffffff',t2:'#a0bda9'},
 {k:'teal',n:'فيروزي',a:'#14b8a6',bg:'#0c1514',cd:'#182b29',bd:'#28433f',tx:'#ffffff',t2:'#9dbdb8'},
 {k:'gold',n:'ذهبي',a:'#e6b450',bg:'#14120e',cd:'#2a261e',bd:'#3d3628',tx:'#ffffff',t2:'#bdb39c'},
 {k:'copper',n:'نحاسي',a:'#c98a5b',bg:'#17110d',cd:'#2a2019',bd:'#3e2e22',tx:'#ffffff',t2:'#bba48f'},
 {k:'purple',n:'بنفسجي',a:'#9b6bff',bg:'#110e1b',cd:'#231d36',bd:'#352c52',tx:'#ffffff',t2:'#b2a8cc'},
 {k:'pink',n:'وردي',a:'#ff5c9a',bg:'#170f13',cd:'#2c1d24',bd:'#442c37',tx:'#ffffff',t2:'#c5a6b3'},
 {k:'lime',n:'ليموني',a:'#b8e02f',bg:'#11140b',cd:'#232918',bd:'#384126',tx:'#ffffff',t2:'#b3bd9a'},
 {k:'silver',n:'فضي',a:'#c9ced6',bg:'#111214',cd:'#25272b',bd:'#3a3d43',tx:'#ffffff',t2:'#a9adb4'},
 {k:'navy',n:'كحلي ذهبي',a:'#f0c869',bg:'#0a1124',cd:'#16213d',bd:'#273559',tx:'#ffffff',t2:'#a9b4cf'},
 {k:'day',n:'نهاري فاتح',a:'#e8731f',bg:'#e6e8ec',cd:'#ffffff',bd:'#d3d6dc',tx:'#16181c',t2:'#5d6470'}
];
var HV_SHAPES=[['round','دائري'],['sharp','حاد'],['glass','زجاج'],['line','إطار']];
var HV_LFX=[['orig','ألوانه الأصلية'],['white','أبيض']];
var HV_CLOCKS=[['flip','قلّاب'],['digital','رقمي'],['analog','عقارب']];
function hvGet(k,d){try{var v=localStorage.getItem('L_hv'+k);return v==null?d:JSON.parse(v)}catch(e){return d}}
function hvSet(k,v){try{localStorage.setItem('L_hv'+k,JSON.stringify(v))}catch(e){}}
function hvPal(){var k=hvGet('Pal','orange');for(var i=0;i<HV_PAL.length;i++)if(HV_PAL[i].k===k)return HV_PAL[i];return HV_PAL[0]}
function hvCard(p){var s=hvGet('Shape','round');
 if(s==='sharp')return 'background:'+p.cd+';border:1px solid '+p.bd+';border-radius:4px';
 if(s==='glass')return 'background:'+(p.k==='day'?'rgba(255,255,255,.6)':'rgba(255,255,255,.07)')+';border:1px solid '+(p.k==='day'?'rgba(0,0,0,.08)':'rgba(255,255,255,.16)')+';border-radius:22px;backdrop-filter:blur(14px);-webkit-backdrop-filter:blur(14px)';
 if(s==='line')return 'background:transparent;border:2px solid '+p.a+';border-radius:16px';
 return 'background:'+p.cd+';border:1px solid '+p.bd+';border-radius:16px'}
function hvClock(p){var c=hvGet('Clock','flip');
 if(c==='digital')return '<div class="ltr" style="display:flex;align-items:baseline;justify-content:center;gap:6px;height:92px"><span data-time style="font-size:62px;font-weight:300;line-height:1"></span><span data-sec style="font-size:20px;color:'+p.a+'"></span></div>';
 if(c==='analog'){var t='';for(var i=0;i<12;i++)t+='<line x1="100" y1="12" x2="100" y2="'+(i%3?22:30)+'" stroke="'+(i%3?p.t2:p.tx)+'" stroke-width="'+(i%3?3:5)+'" stroke-linecap="round" transform="rotate('+(i*30)+' 100 100)"/>';
  return '<div style="display:flex;justify-content:center;height:92px"><svg width="92" height="92" viewBox="0 0 200 200"><circle cx="100" cy="100" r="96" fill="'+p.bg+'" stroke="'+p.bd+'" stroke-width="3"/>'+t+'<line data-bh x1="100" y1="100" x2="100" y2="52" stroke="'+p.tx+'" stroke-width="8" stroke-linecap="round"/><line data-bm x1="100" y1="100" x2="100" y2="30" stroke="'+p.tx+'" stroke-width="5" stroke-linecap="round"/><line data-bs x1="100" y1="112" x2="100" y2="24" stroke="'+p.a+'" stroke-width="2.5"/><circle cx="100" cy="100" r="7" fill="'+p.a+'"/></svg></div>'}
 var b='width:74px;height:84px;border-radius:9px;background:'+(p.k==='day'?'#e9ebef':'rgba(255,255,255,.1)')+';display:flex;align-items:center;justify-content:center;font-size:50px;font-weight:600;position:relative;overflow:hidden';
 var ln='<i style="position:absolute;left:0;right:0;top:50%;height:2px;background:'+p.cd+'"></i>';
 return '<div class="ltr" style="display:flex;justify-content:center;align-items:center;gap:8px;height:92px"><div style="'+b+'"><span data-hhs></span>'+ln+'</div><b style="font-size:34px;color:'+p.a+'">:</b><div style="'+b+'"><span data-mms></span>'+ln+'</div></div>'}
function hvIsDark(s){var L=window.HV_LOGOS||[];for(var i=0;i<L.length;i++)if(L[i][0]===s)return !!L[i][3];return false}
function hvLogoSrc(p,s){return (hvGet('LogoFx','orig')==='white'?'logos/w/':'logos/')+s+'.webp'}
/* الشعار يطلع نفس الصورة اللي في الملف بالضبط، بدون أي تأثير */
function hvLogoHtml(p){var s=hvGet('Logo','');
 if(!s)return '<div style="width:300px;height:150px;border-radius:24px;border:2px dashed '+p.a+';display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px;color:'+p.tx+'"><div style="font-size:22px;font-weight:700">شعار سيارتك</div><div style="font-size:15px;color:'+p.t2+'">اضغط هنا واختر من '+((window.HV_LOGOS||[]).length||'')+' شعار</div></div>';
 return '<img src="'+hvLogoSrc(p,s)+'" style="max-width:380px;max-height:150px;display:block"><img src="'+hvLogoSrc(p,s)+'" style="max-width:380px;max-height:150px;display:block;transform:scaleY(-1);opacity:.16;margin-top:4px;-webkit-mask-image:linear-gradient(transparent 55%,#000);mask-image:linear-gradient(transparent 55%,#000)">'}
function hvSide(p){
 var ic=function(d){return '<svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="'+p.t2+'" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="'+d+'"/></svg>'};
 var items=(S.dock||[]).slice(0,6).map(function(a){return '<div class="tap" data-dock style="width:50px;height:46px;border-radius:12px;display:flex;align-items:center;justify-content:center">'+(a.img?'<img src="'+a.img+'" style="width:28px;height:28px;border-radius:8px;filter:grayscale(1) '+(p.k==='day'?'brightness(.75)':'brightness(1.45)')+';opacity:.9">':dIcon(a,p.t2))+'</div>'}).join('');
 return '<div style="position:absolute;left:10px;top:44px;bottom:10px;width:66px;'+hvCard(p)+';display:flex;flex-direction:column;align-items:center;justify-content:space-between;padding:10px 0">'
  +'<div class="tap" data-hv="style" title="الألوان والأشكال" style="width:50px;height:50px;border-radius:12px;display:flex;align-items:center;justify-content:center;font-size:24px">🎨</div>'
  +'<div class="tap" data-hv="logo" title="شعار السيارة" style="width:50px;height:50px;border-radius:12px;display:flex;align-items:center;justify-content:center">'+ic('M5 17h14l-1.5-6a2 2 0 0 0-2-1.5h-7a2 2 0 0 0-2 1.5z M7 17v2 M17 17v2 M7.5 14h.01 M16.5 14h.01')+'</div>'
  +items
  +'<div class="tap" data-act="set" data-lnbtn="1" title="لانشراتي" style="width:50px;height:46px;border-radius:12px;display:flex;align-items:center;justify-content:center"><svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="'+p.t2+'" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2.5l9.5 9.5-9.5 9.5-9.5-9.5z"/><path d="M8.6 12.4a3.4 3.4 0 0 0 6.8 0"/><circle cx="12" cy="9.2" r=".6" fill="'+p.t2+'"/></svg></div>'
  +'<div class="tap" data-act="themes" style="width:50px;height:50px;border-radius:12px;background:'+p.a+';display:flex;align-items:center;justify-content:center">'+'<svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z"/></svg></div></div>'}
var HV_THEME={n:'شعاري',d:'نفس توزيع شاشة هافال H9: أربع بطاقات للساعة والموسيقى والصلاة والرحلة، وتحتها شعار سيارتك من أكثر من 560 شعار، مع 14 لون و4 أشكال و3 ساعات',f:['شعار سيارتك','14 لون','أشكال كثيرة'],pv:'linear-gradient(135deg,#2a2a2d,#151517 60%,#e8731f)',c:'#e8731f',
 html:function(){var lp=document.getElementById('lnPill');if(lp)lp.remove();var p=hvPal(),C=hvCard(p),view=hvGet('View','logo'),day=p.k==='day';
  var ttl='font-size:15px;text-align:center;color:'+p.tx+';margin-bottom:8px;white-space:nowrap';
  var row='display:flex;justify-content:space-between;align-items:baseline;font-size:14px;color:'+p.t2+';margin:7px 0';
  var val='color:'+p.tx+';font-size:17px';
  var glow=day?'rgba(0,0,0,.18)':'rgba(230,230,240,.5)';
  var mid=view==='map'
   ?'<div class="tap" data-act="nav" style="width:430px;height:190px;border-radius:20px;overflow:hidden;position:relative;'+C+'"><svg width="100%" height="100%" viewBox="0 0 430 190" preserveAspectRatio="xMidYMid slice" style="position:absolute;top:0;right:0;bottom:0;left:0"><rect width="430" height="190" fill="'+(day?'#dfe3ea':'#1d2027')+'"/><path d="M0 120 C90 90 140 150 230 110 S360 60 430 80" stroke="'+(day?'#fff':'#343844')+'" stroke-width="18" fill="none"/><path d="M120 0 L170 190 M300 0 L260 190" stroke="'+(day?'#fff':'#2c3039')+'" stroke-width="10"/><path d="M60 160 C130 130 190 120 230 110 S330 70 380 40" stroke="'+p.a+'" stroke-width="6" fill="none" stroke-linecap="round"/><circle cx="230" cy="110" r="10" fill="'+p.a+'" stroke="#fff" stroke-width="3"/></svg><div style="position:absolute;bottom:10px;right:12px;background:rgba(0,0,0,.55);color:#fff;border-radius:10px;padding:5px 10px;font-size:14px">اضغط وافتح الملاحة</div></div>'
   :'<div class="tap" data-hv="logo" style="display:flex;flex-direction:column;align-items:center">'+hvLogoHtml(p)+'</div>';
  return '<div style="position:absolute;top:0;right:0;bottom:0;left:0;background:'+p.bg+';color:'+p.tx+';overflow:hidden">'
  +'<div style="position:absolute;left:150px;right:150px;bottom:-20px;height:170px;background:radial-gradient(ellipse at center,'+glow+' 0%,'+p.a+'22 38%,transparent 70%)"></div>'
  +hvSide(p)
  +'<div data-row class="ltr" style="position:absolute;top:44px;left:90px;right:20px;height:282px;display:flex;flex-direction:row-reverse;gap:14px">'
  /* بيانات الرحلة والسيارة */
  +'<div style="flex:1;min-width:0;direction:rtl;'+C+';padding:14px 16px;display:flex;flex-direction:column">'
   +'<div style="'+ttl+'">بيانات السيارة</div>'
   +'<div style="'+row+'"><span>الوقود</span><span style="font-size:13px">مع قطعة الفحص</span></div>'
   +'<div style="height:9px;border-radius:5px;background:'+p.bd+';overflow:hidden"><div data-speedbar style="height:100%;width:0;background:'+p.a+';transition:width .5s"></div></div>'
   +'<div style="'+row+'"><span>مدة القيادة</span><b data-dur style="'+val+';font-weight:400">0:00</b></div>'
   +'<div style="'+row+'"><span>متوسط السرعة</span><span style="'+val+'"><b data-avg style="font-weight:400">0</b> كم/س</span></div>'
   +'<div style="'+row+'"><span>الطقس</span><b data-wx-big style="'+val+';font-weight:400;white-space:nowrap">—</b></div>'
   +'<div data-hvalert style="margin-top:auto;border-radius:10px;padding:8px 10px;font-size:13px;background:'+p.a+'22;color:'+p.tx+'">✓ لا توجد تنبيهات</div></div>'
  /* أوقات الصلاة */
  +'<div style="flex:1;min-width:0;direction:rtl;'+C+';padding:14px 14px">'
   +'<div style="'+ttl+'">أوقات الصلاة</div><div data-prayer style="font-size:12px;color:'+p.t2+';text-align:center;margin:-4px 0 6px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis"></div><div data-hvpr></div></div>'
  /* الموسيقى ويوتيوب */
  +'<div data-ytp style="flex:var(--ytw,1);min-width:0;direction:rtl;'+C+';padding:12px;display:flex;flex-direction:column;gap:7px">'
   +ytBox(64,day?'#e9ebef':'rgba(255,255,255,.07)',p.a)
   +'<div style="font-size:14px;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;flex-shrink:0;text-align:center" data-yt-title>جاهز للتشغيل</div>'
   +ytCtl(day?p.a:p.tx,p.bd,'transparent',1)+'</div>'
  /* الساعة والتاريخ والطقس */
  +'<div style="flex:1;min-width:0;direction:rtl;'+C+';padding:14px 16px;display:flex;flex-direction:column">'
   +'<div style="'+ttl+'" data-date></div>'+hvClock(p)
   +'<div style="font-size:13px;color:'+p.t2+';text-align:center;margin-top:6px" data-hijri></div>'
   +'<div style="margin-top:auto;border-top:1px solid '+p.bd+';padding-top:10px;display:flex;align-items:center;justify-content:space-between"><b data-wx-big style="font-size:26px;font-weight:400;white-space:nowrap">—</b><span style="font-size:13px;color:'+p.a+'">الطقس الحين</span></div></div>'
  +'</div>'
  /* الشعار أو الخريطة + السرعة والمسافة */
  +'<div style="position:absolute;top:336px;left:90px;right:20px;bottom:10px">'
   +'<div style="position:absolute;top:0;left:50%;transform:translateX(-50%);display:flex;'+'border-radius:18px;border:1px solid '+p.bd+';background:'+(day?'#fff':'rgba(0,0,0,.3)')+';padding:2px">'
    +'<button class="tap" data-hv="view:map" style="height:30px;padding:0 16px;border:0;border-radius:15px;font-size:14px;background:'+(view==='map'?p.a:'transparent')+';color:'+(view==='map'?'#fff':p.t2)+'">الخريطة</button>'
    +'<button class="tap" data-hv="view:logo" style="height:30px;padding:0 16px;border:0;border-radius:15px;font-size:14px;background:'+(view==='logo'?p.a:'transparent')+';color:'+(view==='logo'?'#fff':p.t2)+'">الشعار</button></div>'
   +'<div style="position:absolute;top:44px;left:0;right:0;display:flex;justify-content:center">'+mid+'</div>'
   +'<div style="position:absolute;left:24px;top:50px;text-align:center"><div style="font-size:66px;font-weight:300;line-height:1" data-speed>0</div><div style="font-size:15px;color:'+p.t2+';margin-top:6px">كم/س · السرعة</div></div>'
   +'<div style="position:absolute;right:30px;top:56px;text-align:center"><div style="font-size:14px;color:'+p.t2+'">المسافة المقطوعة</div><div style="font-size:32px;margin-top:4px"><span data-trip>0</span> <small style="font-size:16px">كم</small></div></div>'
  +'</div></div>'}};

/* أوقات الصلاة الخمس، والقادمة ملوّنة */
function hvPaint(){var sc=document.getElementById('screen');if(!sc||typeof prTimes!=='function')return;var el=sc.querySelector('[data-hvpr]');if(!el)return;
 var p=hvPal(),l=(typeof st!=='undefined'&&st.get('loc',null)),lat=l?+l[0]:24.71,lng=l?+l[1]:46.68,d=new Date(),t=prTimes(new Date(d.getFullYear(),d.getMonth(),d.getDate()),lat,lng),n=prNext(),h='';
 for(var i=0;i<5;i++){var at=new Date(new Date(d.getFullYear(),d.getMonth(),d.getDate()).getTime()+t[i]*3600e3),on=n&&n.i===i;
  h+='<div style="display:flex;justify-content:space-between;align-items:center;height:36px;padding:0 10px;border-radius:9px;margin-bottom:3px;font-size:16px;'+(on?'background:'+p.a+';color:#fff':'color:'+p.tx)+'"><span>'+PR_N[i]+'</span><span class="ltr">'+prFmt(at)+'</span></div>'}
 el.innerHTML=h;
 var al=sc.querySelector('[data-hvalert]');if(al){var sp=typeof speed!=='undefined'?speed:0;
  if(sp>S.lim){al.textContent='⚠ تجاوزت حد السرعة '+S.lim;al.style.background='#d9363e';al.style.color='#fff'}
  else if(n&&(n.at-Date.now())<15*60000){al.textContent='🕌 قرّب أذان '+PR_N[n.i];al.style.background=p.a;al.style.color='#fff'}
  else{al.textContent='✓ لا توجد تنبيهات';al.style.background=p.a+'22';al.style.color=p.tx}}}
setInterval(function(){if(typeof S!=='undefined'&&S.theme==='haval')hvPaint()},5000);

/* الأزرار داخل الثيم */
function hvAct(k){if(k==='logo')return hvLogoPick();if(k==='style')return hvStyle();
 if(k.indexOf('view:')===0){hvSet('View',k.slice(5));render()}}
document.addEventListener('click',function(e){var el=e.target.closest&&e.target.closest('#screen [data-hv]');if(!el)return;e.stopPropagation();e.preventDefault();hvAct(el.dataset.hv)},true);

function hvOv(id,title){var o=document.getElementById(id);if(o)o.remove();o=document.createElement('div');o.id=id;
 o.style.cssText='position:fixed;top:0;right:0;bottom:0;left:0;z-index:9500;background:rgba(6,8,12,.94);color:#fff;display:flex;flex-direction:column;padding:16px 22px;gap:12px;font-family:inherit';
 o.innerHTML='<div style="display:flex;align-items:center;gap:12px"><b style="font-size:22px;flex:1">'+title+'</b><button data-x style="height:44px;padding:0 20px;border-radius:22px;border:0;background:#fff;color:#111;font-size:17px;font-weight:700">تم</button></div><div data-b style="flex:1;overflow:auto;-webkit-overflow-scrolling:touch"></div>';
 document.body.appendChild(o);o.querySelector('[data-x]').onclick=function(){o.remove()};return o}

/* اختيار الشعار من 435 شعار */
function hvLogoPick(){var o=hvOv('hvLogoOv','🚗 اختر شعار سيارتك');var b=o.querySelector('[data-b]'),cur=hvGet('Logo','');
 b.innerHTML='<input data-q placeholder="ابحث: تويوتا، نيسان، Haval…" style="width:100%;height:48px;border-radius:14px;border:1px solid #333;background:#16181c;color:#fff;font-size:18px;padding:0 16px;margin-bottom:12px"><button data-none style="height:40px;padding:0 16px;border-radius:12px;border:1px solid #444;background:'+(cur?'transparent':'#e8731f')+';color:#fff;font-size:15px;margin-bottom:12px">بدون شعار</button><div data-g style="display:grid;grid-template-columns:repeat(6,1fr);gap:10px"></div>';
 var g=b.querySelector('[data-g]'),q=b.querySelector('[data-q]');
 function draw(){var s=q.value.trim().toLowerCase(),L=(window.HV_LOGOS||[]).filter(function(x){return !s||x[1].toLowerCase().indexOf(s)>=0||(x[2]&&x[2].indexOf(s)>=0)||x[0].indexOf(s)>=0});
  g.innerHTML=L.slice(0,s?160:2000).map(function(x){return '<button data-s="'+x[0]+'" style="height:104px;border-radius:14px;border:2px solid '+(x[0]===cur?'#e8731f':'#2a2d33')+';background:#f4f5f7;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;padding:6px"><img loading="lazy" src="logos/'+x[0]+'.webp" style="max-width:90%;max-height:58px"><span style="font-size:12px;color:#333;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:100%">'+(x[2]||x[1])+'</span></button>'}).join('')||'<p style="opacity:.7">ما لقيت شي بهالاسم</p>';
  g.querySelectorAll('[data-s]').forEach(function(el){el.onclick=function(){hvSet('Logo',el.dataset.s);hvSet('View','logo');o.remove();render();toast&&toast('تم تغيير الشعار')}})}
 q.oninput=draw;b.querySelector('[data-none]').onclick=function(){hvSet('Logo','');o.remove();render()};draw()}

/* الألوان والأشكال */
function hvStyle(){var o=hvOv('hvStyleOv','🎨 ألوان وأشكال الواجهة');var b=o.querySelector('[data-b]');
 function chip(on){return 'height:46px;padding:0 18px;border-radius:14px;border:2px solid '+(on?'#fff':'#333')+';background:'+(on?'#fff':'#16181c')+';color:'+(on?'#111':'#fff')+';font-size:16px;font-weight:700'}
 function draw(){var pk=hvGet('Pal','orange'),sh=hvGet('Shape','round'),ck=hvGet('Clock','flip'),lf=hvGet('LogoFx','orig');if(lf==='auto')lf='orig';
  b.innerHTML='<div style="font-size:17px;opacity:.8;margin:4px 0 10px">الألوان ('+HV_PAL.length+')</div><div style="display:grid;grid-template-columns:repeat(7,1fr);gap:10px">'
   +HV_PAL.map(function(p){return '<button data-p="'+p.k+'" style="height:84px;border-radius:16px;border:3px solid '+(p.k===pk?'#fff':'transparent')+';background:'+p.bg+';display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px"><i style="width:30px;height:30px;border-radius:50%;background:'+p.a+';display:block;box-shadow:0 0 0 4px '+p.cd+'"></i><span style="font-size:13px;color:'+p.tx+'">'+p.n+'</span></button>'}).join('')+'</div>'
   +'<div style="font-size:17px;opacity:.8;margin:18px 0 10px">شكل البطاقات</div><div style="display:flex;gap:10px;flex-wrap:wrap">'+HV_SHAPES.map(function(s){return '<button data-sh="'+s[0]+'" style="'+chip(s[0]===sh)+'">'+s[1]+'</button>'}).join('')+'</div>'
   +'<div style="font-size:17px;opacity:.8;margin:18px 0 10px">لون الشعار</div><div style="display:flex;gap:10px;flex-wrap:wrap">'+HV_LFX.map(function(s){return '<button data-lf="'+s[0]+'" style="'+chip(s[0]===lf)+'">'+s[1]+'</button>'}).join('')+'<button data-hvlogo style="'+chip(false)+'">🚗 تغيير الشعار</button></div>'
   +'<div style="font-size:17px;opacity:.8;margin:18px 0 10px">شكل الساعة</div><div style="display:flex;gap:10px;flex-wrap:wrap">'+HV_CLOCKS.map(function(s){return '<button data-ck="'+s[0]+'" style="'+chip(s[0]===ck)+'">'+s[1]+'</button>'}).join('')+'</div>';
  b.querySelectorAll('[data-p]').forEach(function(el){el.onclick=function(){hvSet('Pal',el.dataset.p);render();draw()}});
  b.querySelectorAll('[data-sh]').forEach(function(el){el.onclick=function(){hvSet('Shape',el.dataset.sh);render();draw()}});
  b.querySelectorAll('[data-lf]').forEach(function(el){el.onclick=function(){hvSet('LogoFx',el.dataset.lf);render();draw()}});
  b.querySelector('[data-hvlogo]').onclick=function(){o.remove();hvLogoPick()};
  b.querySelectorAll('[data-ck]').forEach(function(el){el.onclick=function(){hvSet('Clock',el.dataset.ck);render();draw()}})}
 draw()}
