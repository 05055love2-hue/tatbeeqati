/* نسخة مطابقة في: lanshrati/assets و mushaghli/assets و cartheme/assets — إذا عدّلت وحدة انسخها للباقي */
/* لانشراتي: اليوتيوب المعدّل (ريفانسد وأخواته) داخل مربعات اليوتيوب في الواجهات • برمجة أبو نواف
   - أول مرة يختار اليوتيوب المعدّل المنزّل في الشاشة تلقائي (والاختيار واحد لكل الواجهات)
   - يقرأ المقطع الشغّال فيه: الاسم والقناة والصورة ووين وصل (يحتاج إذن «لانشراتي - مشغّل البلوتوث» مرة وحدة)
   - YMOD.ctl: pp / play / pause / next / prev / رقم بالملّي ثانية للتقديم والترجيع
   - YMOD.mount('.selector'): يحط كرت المقطع داخل أي مربع، والضغط عليه يفتح التطبيق */
(function(){
  var W=window,HB=!!(W.BTM&&BTM.ytInfo),K='ymod_pkg';
  var NOT=/^com\.google\.android\.(youtube|apps\.youtube\.(music|kids|unplugged|creator))$/;
  var MOD=/revanced|vanced|rvx|morphe|newpipe|libretube|songtube|smarttube|youtube|يوتيوب|tube/i,BAD=/manager|microg|mgoogle|gms|installer|settings|مايكرو|إعدادات/i;
  function ls(k,v){try{if(v===undefined)return localStorage.getItem(k);localStorage.setItem(k,v)}catch(e){return null}}
  var APPS=null;
  function allApps(){if(APPS)return APPS;try{APPS=JSON.parse(W.Native&&Native.getApps?Native.getApps():W.Android&&Android.listApps?Android.listApps():'[]')}catch(e){APPS=[]}return APPS}
  function modApps(){return allApps().filter(function(a){return MOD.test(a.pkg+' '+a.n)&&!BAD.test(a.pkg+' '+a.n)&&!NOT.test(a.pkg)})
    .sort(function(a,b){return(/revanced|rvx|morphe/i.test(b.pkg)?1:0)-(/revanced|rvx|morphe/i.test(a.pkg)?1:0)})}
  var cbs=[],info={},artK=null,art='',sels=[];
  var Y=W.YMOD={has:HB,info:info,art:'',apps:modApps,
    pkg:function(){return HB?ls(K)||'':''},
    on:function(){return !!Y.pkg()},
    set:function(p){ls(K,p||'');artK=null;Y.art='';poll();cbs.forEach(function(f){try{f()}catch(e){}})},
    name:function(){var p=Y.pkg(),a=allApps().filter(function(x){return x.pkg===p})[0];return a?a.n:'يوتيوب'},
    open:function(){var p=Y.pkg();if(!p)return false;try{if(W.Native&&Native.open)return Native.open(p);if(W.Android&&Android.openApp)return Android.openApp(p)}catch(e){}return false},
    ctl:function(c){if(!Y.on())return false;var ok=false;try{ok=BTM.ytCtl(Y.pkg(),String(c))}catch(e){}setTimeout(poll,400);return ok},
    search:function(q){var p=Y.pkg(),u='intent://www.youtube.com/results?search_query='+encodeURIComponent(q)+'#Intent;scheme=https;package='+p+';end';
      try{if(W.Native&&Native.openUrl&&Native.openUrl(u))return true;if(W.Android&&Android.openIntent&&Android.openIntent(u))return true}catch(e){}return Y.open()},
    change:function(f){cbs.push(f)},
    mount:function(sel){if(sels.indexOf(sel)<0)sels.push(sel);paint()},
    /* يربط أزرار الصفحة: لما اليوتيوب المعدّل مختار تتحكم فيه، وإلا تشتغل مثل قبل.
       o={box,pp,back,fwd,next,prev,home} كلها محددات CSS */
    bind:function(o){if(o.box)Y.mount(o.box);var m={pp:'pp',back:-10000,fwd:10000,next:'next',prev:'prev'};
      Object.keys(m).concat(['home']).forEach(function(k){var el=o[k]&&document.querySelector(o[k]);if(!el)return;var orig=el.onclick;
        el.onclick=function(e){if(Y.on()){if(k==='home')Y.open();else if(!Y.ctl(m[k])&&typeof W.toast==='function')W.toast('شغّل مقطع في «'+Y.name()+'» أول');return}if(orig)return orig.call(this,e)}});
      if(Y.picked&&typeof W.toast==='function')setTimeout(function(){W.toast('المربع صار يعرض «'+Y.picked.n+'» ✅')},1500)},
    /* زر يبدّل بين اليوتيوب المعدّل وطريقة الصفحة الأصلية */
    swapBtn:function(parent,cls){if(!HB||!modApps().length||!parent)return null;var b=document.createElement('button');b.type='button';if(cls)b.className=cls;
      var lab=function(){b.textContent=Y.on()?'🔗 رجّع يوتيوب الروابط':'▶ اعرض «'+modApps()[0].n+'» في المربع'};
      b.onclick=function(e){e.preventDefault();e.stopPropagation();Y.set(Y.on()?'':modApps()[0].pkg)};Y.change(lab);lab();parent.appendChild(b);return b}};
  /* أول مرة: نختار اليوتيوب المعدّل تلقائي */
  if(HB&&ls(K)===null){var L=modApps();ls(K,L[0]?L[0].pkg:'');Y.picked=L[0]||null}
  function poll(){if(!Y.on()){Y.info=info={};paint();return}
    var i={};try{i=JSON.parse(BTM.ytInfo(Y.pkg()))}catch(e){return}
    if((i.ak||'')!==artK){artK=i.ak||'';art='';if(artK)try{art=BTM.ytArt(Y.pkg())||''}catch(e){}Y.art=art}
    Y.info=info=i;paint()}
  var css=0;
  function addCss(){if(css)return;css=1;var s=document.createElement('style');s.textContent=
    '.ymc{position:absolute;top:0;right:0;bottom:0;left:0;z-index:5;cursor:pointer;color:#fff;background:#000 radial-gradient(circle at 50% 45%,rgba(255,0,0,.28),transparent 62%);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px;text-align:center;border-radius:inherit;overflow:hidden;font-family:inherit}'+
    '.ymc .yma{position:absolute;top:0;right:0;bottom:0;left:0;background:center/cover no-repeat;display:none}.ymc.ymart .yma{display:block}'+
    '.ymc .ymi{width:74px;height:52px;border-radius:14px;background:#ff0000;display:grid;place-items:center;box-shadow:0 10px 30px rgba(255,0,0,.35)}.ymc .ymi:after{content:"";border-left:20px solid #fff;border-top:12px solid transparent;border-bottom:12px solid transparent;margin-left:5px}.ymc.ymart .ymi{display:none}'+
    '.ymc .ymt{display:flex;flex-direction:column;align-items:center;gap:4px;max-width:94%;min-width:0;position:relative}'+
    '.ymc .ymt b{font-size:20px}.ymc .ymt span{font-size:14px;opacity:.85}.ymc .ymt b,.ymc .ymt span{max-width:100%;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}'+
    '.ymc.ymart .ymt{position:absolute;left:0;right:0;bottom:0;max-width:none;align-items:flex-start;padding:60px 18px 18px;background:linear-gradient(transparent,rgba(0,0,0,.85));text-shadow:0 1px 4px #000;text-align:right}'+
    '.ymc .ymp{font:inherit;font-size:14px;font-weight:700;color:#fff;background:rgba(255,255,255,.14);border:1px solid rgba(255,255,255,.5);border-radius:12px;padding:7px 12px;position:relative}'+
    '.ymc .ymb{position:absolute;left:0;bottom:0;height:5px;width:0;background:#ff2d2d;border-radius:0 3px 3px 0;transition:width 1.4s linear}';
    document.head.appendChild(s)}
  function card(host){var c=host.querySelector(':scope>.ymc');if(c)return c;addCss();
    if(getComputedStyle(host).position==='static')host.style.position='relative';
    c=document.createElement('div');c.className='ymc';
    c.innerHTML='<div class="yma"></div><div class="ymi"></div><div class="ymt"><b></b><span></span></div><button class="ymp" hidden>فعّل الإذن عشان يطلع المقطع ⚙️</button><i class="ymb"></i>';
    c.onclick=function(e){e.stopPropagation();if(!Y.open()&&W.toast)toast('ما لقيت «'+Y.name()+'»')};
    c.querySelector('.ymp').onclick=function(e){e.stopPropagation();try{BTM.perm()}catch(x){}};
    host.appendChild(c);return c}
  function paint(){var on=Y.on(),i=info,t=i.has&&i.t?i.t:'',a=i.has?i.a||'':'',pr=i.has&&i.dur>0&&i.pos>=0?Math.min(100,i.pos/i.dur*100):-1;
    sels.forEach(function(sel){document.querySelectorAll(sel).forEach(function(h){
      if(!on){var o=h.querySelector(':scope>.ymc');if(o)o.remove();return}
      var c=card(h);if(c.dataset.k!==artK){c.dataset.k=artK;c.querySelector('.yma').style.backgroundImage=art?'url("'+art+'")':'';c.classList.toggle('ymart',!!art)}
      c.querySelector('b').textContent=t||Y.name();
      c.querySelector('.ymt span').textContent=t?(a+(i.p===false?(a?' · ':'')+'موقّف':'')):(i.perm===false?'':'اضغط هنا وافتحه، وشغّل أي مقطع');
      c.querySelector('.ymp').hidden=i.perm!==false;
      var b=c.querySelector('.ymb');b.hidden=pr<0;b.style.width=(pr<0?0:pr)+'%'})})}
  if(HB){setInterval(poll,1500);document.addEventListener('visibilitychange',function(){if(!document.hidden)poll()});setTimeout(poll,300)}
})();
