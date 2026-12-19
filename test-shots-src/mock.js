// بيانات تجريبية وهمية (مو حقيقية) لتصوير لوحتي • برمجة أبو نواف
(function(){
  try{localStorage.setItem('theme',location.hash.startsWith('#L')?'light':'dark')}catch(e){}
  try{localStorage.setItem('pass','demo');localStorage.setItem('seenSub','1');localStorage.setItem('seenMsg','1')}catch(e){}
  const now=Date.now(),D=864e5,day=n=>new Date(now+n*D).toISOString().slice(0,10);
  const codes=[
    {code:'AYQ1AAAABBBB',dev:'DEMO000001',exp:day(365),src:'rmz',amount:'30',cur:'SAR',pstatus:'Paid',t:now-2*36e5,act_t:now-36e5,act_cc:'SA',revoked:0,email:'demo1@example.com'},
    {code:'AYQ2CCCCDDDD',dev:'DEMO000002',exp:day(300),src:'paypal',amount:'8.00',cur:'USD',pstatus:'COMPLETED',payer:'عميل تجريبي',email:'demo2@example.com',t:now-3*D,act_t:now-3*D,act_cc:'SA',revoked:0},
    {code:'AYQ3EEEEFFFF',dev:'DEMO000003',exp:day(5),src:'rmz',amount:'30',cur:'SAR',pstatus:'Paid',t:now-360*D,act_t:null,revoked:0}];
  const orders=[
    {id:3,no:'LN-00003',status:'completed',method:'rmz',amount:'30',cur:'SAR',dev:'DEMO000001',t:now-2*36e5,name:null},
    {id:2,no:'LN-00002',status:'completed',method:'paypal',amount:'8.00',cur:'USD',dev:'DEMO000002',t:now-3*D,name:'عميل تجريبي'},
    {id:1,no:'LN-00001',status:'delivered',method:'rmz',amount:'30',cur:'SAR',dev:'DEMO000003',t:now-360*D,name:null}];
  const R={
    '/api/codes':{ok:true,codes,old:[]},
    '/api/orders':{ok:true,customers:3,total:3,status:{completed:2,delivered:1},orders},
    '/api/summary':{ok:true,money:{total:24.16,month:16.16,count:3,monthCount:2,pending:0,cur:'USD'},subsNow:2,
      expiring:[{code:'AYQ3EEEEFFFF',dev:'DEMO000003',exp:day(5),left:5,src:'rmz'}],
      trial:{total:40,inTrial:6,subbed:3,left:31,rate:9},themes:[{th:'darbi',n:12},{th:'bmw',n:7}],noTh:0,
      apps:[{app:'tv-launcher',n:20,week:4,today:1}],devs:60},
    '/api/installs':{ok:true,total:40,week:9,today:2,subs:3,countries:[{cc:'SA',n:30}],list:[]},
    '/api/messages':{ok:true,items:[]},
    '/api/offer':{ok:true,offer:null},
    '/api/products':{ok:true,products:[
      {id:'lanshrati-year',name:'اشتراك لانشراتي سنة',price:30,cur:'SAR',days:365,devices:1,active:1,type:'generated',grp:'lanshrati',featured:1,rmz_id:'150732',avail:0,sold_codes:0,bad_codes:0,sales:14,low:false},
      {id:'demo-stock',name:'منتج تجريبي بأكواد جاهزة',price:25,old_price:35,cur:'SAR',days:30,devices:2,active:1,type:'stock',grp:'demo',rmz_id:'',avail:2,sold_codes:8,bad_codes:1,sales:8,stock_low:3,low:true}]},
    '/api/customers':{ok:true,customers:[
      {id:1,no:'C0001',name:'عميل تجريبي',dev:'DEMO000002',phone:'0500000000',email:'demo2@example.com',n:2},
      {id:2,no:'C0002',name:null,dev:'DEMO000001',phone:null,email:'demo1@example.com',n:1}]}};
  R['/api/customers?id']={ok:true,customer:{id:1,no:'C0001',name:'عميل تجريبي',dev:'DEMO000002',phone:'0500000000',email:'demo2@example.com',first_t:now-370*D},
    paid:{SAR:30,USD:8},orders:[
      {id:2,no:'LN-00002',status:'completed',method:'paypal',amount:'8.00',cur:'USD',pname:'اشتراك لانشراتي سنة',code:'AYQ2CCCCDDDD',dev:'DEMO000002',sub:{start:day(-3),end:day(362),left:362,state:'active'}},
      {id:1,no:'LN-00001',status:'completed',method:'rmz',amount:'30',cur:'SAR',pname:'اشتراك لانشراتي سنة',code:'AYQ0ZZZZYYYY',dev:'DEMO000002',sub:{start:day(-368),end:day(-3),left:-3,state:'expired'}}],
    logs:[{order_id:2,no:'LN-00002',ev:'activated',note:'SA',t:now-3*D},{order_id:2,no:'LN-00002',ev:'delivered',t:now-3*D},{order_id:2,no:'LN-00002',ev:'paid',note:'paypal 8.00 USD',t:now-3*D}]};
  R['/api/orders'].orders.unshift({id:4,no:'LN-00004',status:'awaiting',method:'rmz',amount:'30',cur:'SAR',dev:'DEMO000004',t:now-6e5,pname:'اشتراك لانشراتي سنة'});
  R['/api/orders'].status={awaiting:1,completed:2,delivered:1};R['/api/orders'].total=4;
  R['/api/orders?id']={ok:true,order:{id:3,no:'LN-00003',status:'completed',method:'rmz',amount:'30',cur:'SAR',pname:'اشتراك لانشراتي سنة',product_id:'lanshrati-year',code:'AYQ1AAAABBBB',dev:'DEMO000001',t:now-2*36e5,paid_t:now-2*36e5+6e4,delivered_t:now-2*36e5+6e4,phone:'0500000001',email:'demo1@example.com',cid:2,sub:{start:day(0),end:day(365),left:365,state:'active'}},
    logs:[{ev:'activated',note:'SA',t:now-36e5},{ev:'delivered',note:'AYQ1AAAABBBB',t:now-2*36e5+6e4},{ev:'paid',note:'rmz 30 SAR',t:now-2*36e5+6e4},{ev:'awaiting',note:'rmz',t:now-2*36e5}]};
  R['/api/subs']={ok:true,count:{active:2,soon:1,expired:1,stopped:0,pending:1},subs:[
    {id:5,no:'LN-00005',pname:'اشتراك لانشراتي سنة',name:null,dev:'DEMO000003',phone:'0500000003',sub:{start:day(-360),end:day(5),left:5,state:'soon'},renewals:[]},
    {id:2,no:'LN-00002',pname:'اشتراك لانشراتي سنة',name:'عميل تجريبي',dev:'DEMO000002',sub:{start:day(-3),end:day(362),left:362,state:'active'},renewals:[{no:'LN-00001',end:day(-3)}]},
    {id:1,no:'LN-00001',pname:'اشتراك لانشراتي سنة',name:'عميل تجريبي',dev:'DEMO000002',sub:{start:day(-368),end:day(-3),left:-3,state:'expired'},renewals:[{no:'LN-00002',end:day(362)}]}]};
  R['/api/shop']={ok:true,products:[{id:'demo',name:'منتج تجريبي',descr:'وصف قصير للمنتج يكتبه أبو نواف من لوحتي',price:25,old_price:35,cur:'SAR',days:30,devices:2,featured:true,available:true},
    {id:'demo2',name:'منتج ثاني',price:10,cur:'SAR',days:7,devices:1,available:false}]};
  R['/api/alerts']={ok:true,whatsapp_api:false,count:4,nostock:[{id:9,no:'LN-00009',pname:'منتج تجريبي بأكواد جاهزة'}],low:[{id:'demo-stock',name:'منتج تجريبي بأكواد جاهزة',avail:2}],notActivated:[],
    fresh:[{id:3,no:'LN-00003',kind:'paid',name:null,phone:'0500000001',email:'demo1@example.com',dev:'DEMO000001',pname:'اشتراك لانشراتي سنة',product_id:'lanshrati-year',code:'AYQ1AAAABBBB',end:day(365),left:365}],
    reminders:[{id:5,no:'LN-00005',kind:'d3',name:null,phone:'0500000003',dev:'DEMO000003',pname:'اشتراك لانشراتي سنة',product_id:'lanshrati-year',end:day(3),left:3}]};
  R['/api/whoami']={ok:true,role:'owner',name:'المدير'};
  const dd=[];for(let i=29;i>=0;i--)dd.push({d:day(-i),n:i%5?0:1,v:i%5?0:30+i});
  R['/api/reports']={ok:true,fees:{rmz:9.33,paypal:0},usd_sar:3.75,total:{gross:390,refunds:30,fees:13.99,net:346.01,count:13,avg:30,byCur:{SAR:150,USD:64}},today:30,week:60,month:120,days:dd,
    months:[{m:day(0).slice(0,7),n:5,v:150},{m:day(-30).slice(0,7),n:8,v:240}],topProducts:[{name:'اشتراك لانشراتي سنة',n:13,v:390}],
    topCustomers:[{name:'عميل تجريبي',n:2,v:60},{name:'DEMO000001',n:1,v:30}],orders:15,expired:1,stock:[{name:'منتج تجريبي بأكواد جاهزة',avail:2,sold:8,low:true}]};
  R['/api/coupons']={ok:true,coupons:[{code:'EID30',kind:'pct',value:30,used:3,max_uses:50,end:day(10),active:1,rmz_id:'150999'},{code:'VIP5',kind:'fixed',value:5,used:0,customer:'0500000000',active:0}]};
  R['/api/staff']={ok:true,roles:{orders:'موظف إدارة طلبات',support:'موظف دعم فني',products:'موظف منتجات وأكواد'},staff:[{id:1,name:'موظف تجريبي',role:'support',active:1,last_t:now-36e5}],
    log:[{act:'renew',note:'LN-00001 → LN-00002',who:'المدير',t:now-36e5},{act:'stock-import',note:'demo-stock · 10/10',who:'المدير',t:now-2*36e5}]};
  const real=window.fetch;
  window.fetch=function(u,o){let p=String(u).replace(/^https?:\/\/[^/]+/,'');p=/\/api\/customers\?id=/.test(p)?'/api/customers?id':/\/api\/orders\?id=/.test(p)?'/api/orders?id':p.split('?')[0];
    if(R[p])return Promise.resolve(new Response(JSON.stringify(R[p]),{headers:{'Content-Type':'application/json'}}));
    return Promise.resolve(new Response(JSON.stringify({ok:true}),{headers:{'Content-Type':'application/json'}}))};

  // يفتح صفحة معينة للتصوير: #prod #cust #cust1
  addEventListener('load',()=>setTimeout(()=>{const h=location.hash.slice(1).replace(/^L/,'');if(!h)return;
    const b=document.querySelector('[data-go='+(h.startsWith('cust')?'cust':h.startsWith('prod')?'prod':h.startsWith('ord')?'ord':h)+']');if(b)b.click();
    if(h==='more'){const n=document.querySelector('nav [data-p=more]');n&&n.click()}if(h==='cust1')setTimeout(()=>custOf(1),300);if(h==='ord1')setTimeout(()=>ordOf(3),300);if(h==='prodE')setTimeout(()=>editProd(PRODS[1]),300)},500));
})();
