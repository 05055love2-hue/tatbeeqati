/* يخلّي شعار الماركة يبان على أي خلفية: الشعار الأسود يصير أبيض على الشاشة الغامقة، والأبيض يصير غامق على الفاتحة */
(function(){
function rgba(c){const m=String(c).match(/[\d.]+/g);if(!m||m.length<3)return null;return {l:(0.299*m[0]+0.587*m[1]+0.114*m[2])/255,a:m.length>3?+m[3]:1}}
/* الشاشة غامقة؟ نشوف أول خلفية واضحة، وإذا ما فيه نشوف لون الكلام */
function isDark(el){const u=el.closest&&el.closest('[data-ui]');if(u)return u.getAttribute('data-ui')==='dark';for(let e=el;e&&e.nodeType===1;e=e.parentElement){const s=getComputedStyle(e),b=rgba(s.backgroundColor);if(b&&b.a>0.6)return b.l<0.5;const t=rgba(s.color);if(t&&t.a>0.6&&e!==document.documentElement)return t.l>0.55}return true}
function fix(){document.querySelectorAll('img[data-lf]').forEach(im=>{const f=im.getAttribute('data-lf');const p=im.parentElement;if(!p)return;
  const darkUI=isDark(p);
  const inv=(f==='d'&&darkUI)||(f==='w'&&!darkUI);
  const v=inv?'invert(1) hue-rotate(180deg)':'';if(im.style.filter!==v)im.style.filter=v})}
window.carLogoFix=fix;
let t=0;const kick=()=>{if(t)return;t=setTimeout(()=>{t=0;fix()},50)};
const go=()=>{fix();try{new MutationObserver(kick).observe(document.body,{childList:true,subtree:true,attributes:true,attributeFilter:['class','data-theme']})}catch(e){}setInterval(fix,3000)};
if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',go);else go();
})();
