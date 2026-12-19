// بيانات تجريبية وهمية (مو حقيقية) لتصوير لوحتي • برمجة أبو نواف
(function(){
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
    '/api/offer':{ok:true,offer:null}};
  const real=window.fetch;
  window.fetch=function(u,o){const p=String(u).replace(/^https?:\/\/[^/]+/,'').split('?')[0];
    if(R[p])return Promise.resolve(new Response(JSON.stringify(R[p]),{headers:{'Content-Type':'application/json'}}));
    return Promise.resolve(new Response(JSON.stringify({ok:true}),{headers:{'Content-Type':'application/json'}}))};
})();
