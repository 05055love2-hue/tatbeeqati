/* ===== مساعد موقع تطبيقاتي: يرد على الزوار لحاله بدون أي خدمة خارجية، وإذا ما عرف يرسل السؤال لأبو نواف ===== */
(function () {
  if (window.__tqAsk) return; window.__tqAsk = 1;
  const DL = 'https://github.com/05055love2-hue/tatbeeqati/releases/latest/download/';

  const css = document.createElement('style');
  css.textContent = `
  #tqFab{position:fixed;bottom:18px;left:18px;z-index:9998;width:60px;height:60px;border-radius:50%;border:0;font-size:28px;color:#fff;
    background:linear-gradient(135deg,#2bb39a,#2f8cff);box-shadow:0 8px 24px rgba(0,0,0,.45);cursor:pointer}
  #tqFab .dot{position:absolute;top:6px;right:6px;width:12px;height:12px;border-radius:50%;background:#ff4d4f;border:2px solid #fff}
  @media(max-width:520px){#tqBox{left:10px;right:10px;width:auto;bottom:84px}#tqFab{left:12px;bottom:12px}}
  #tqBox{position:fixed;bottom:90px;left:18px;z-index:9999;width:min(380px,calc(100vw - 24px));height:min(560px,calc(100vh - 120px));
    display:none;flex-direction:column;background:#f4f7fb;color:#0f172a;border:1px solid #dbe3ee;border-radius:20px;
    box-shadow:0 18px 50px rgba(15,23,42,.25);overflow:hidden;font-family:inherit;direction:rtl}
  #tqBox.show{display:flex}
  #tqBox .hd{display:flex;align-items:center;gap:10px;padding:12px 14px;background:#fff;border-bottom:1px solid #e2e8f0}
  #tqBox .hd .av{width:40px;height:40px;border-radius:12px;display:grid;place-items:center;font-size:22px;background:linear-gradient(135deg,#2bb39a,#2f8cff)}
  #tqBox .hd b{display:block;font-size:16px}#tqBox .hd small{color:#16a34a;font-size:12px}
  #tqBox .hd button{margin-inline-start:auto;background:none;border:0;color:#0f172a;font-size:22px;cursor:pointer}
  #tqLog{flex:1;overflow-y:auto;padding:14px;display:flex;flex-direction:column;gap:9px}
  .tqM{max-width:85%;padding:10px 13px;border-radius:16px;font-size:15px;line-height:1.75;white-space:pre-line;word-wrap:break-word}
  .tqM.bot{align-self:flex-start;background:#fff;box-shadow:0 2px 8px rgba(15,23,42,.06);border-start-start-radius:5px}
  .tqM.me{align-self:flex-end;background:#2f8cff;color:#fff;border-start-end-radius:5px}
  .tqM a{color:#0b5bd3}
  .tqM .acts{display:flex;flex-wrap:wrap;gap:6px;margin-top:8px}
  .tqM .acts a,.tqM .acts button{font:inherit;font-size:13px;font-weight:700;border:0;border-radius:10px;padding:7px 11px;background:#e8f1ff;color:#0b5bd3;text-decoration:none;cursor:pointer}
  #tqChips{display:flex;gap:6px;overflow-x:auto;padding:8px 12px;background:#fff;border-top:1px solid #e2e8f0}
  #tqChips button{flex:none;font:inherit;font-size:13px;border:1px solid #cfe0fb;background:#f5f9ff;color:#0b5bd3;border-radius:16px;padding:6px 11px;cursor:pointer}
  #tqBar{display:flex;gap:8px;padding:8px 12px 12px;background:#fff}
  #tqBar input{flex:1;min-width:0;font:inherit;font-size:15px;padding:10px 12px;border-radius:12px;border:1px solid #cbd5e1;background:#fff;color:#0f172a}
  #tqBar button{font:inherit;font-weight:800;border:0;border-radius:12px;padding:0 16px;background:#2bb39a;color:#fff;cursor:pointer}`;
  document.head.appendChild(css);

  const fab = document.createElement('button');
  fab.id = 'tqFab'; fab.setAttribute('aria-label', 'المساعد'); fab.innerHTML = '💬<span class="dot"></span>';
  const box = document.createElement('div');
  box.id = 'tqBox';
  box.innerHTML = `<div class="hd"><div class="av">🤖</div><div><b>مساعد أبو نواف</b><small>● يرد عليك على طول</small></div><button id="tqX" aria-label="إغلاق">✕</button></div>
    <div id="tqLog"></div><div id="tqChips"></div>
    <div id="tqBar"><input id="tqIn" placeholder="اكتب سؤالك هنا…" maxlength="400"><button id="tqGo">إرسال</button></div>`;
  document.body.appendChild(fab); document.body.appendChild(box);
  const $ = id => document.getElementById(id);
  const log = $('tqLog');

  /* توحيد الكتابة عشان يفهم السؤال مهما انكتب */
  const norm = s => String(s || '').toLowerCase()
    .replace(/[ً-ْـ]/g, '').replace(/[أإآ]/g, 'ا').replace(/ة/g, 'ه').replace(/ى/g, 'ي').replace(/ؤ/g, 'و').replace(/ئ/g, 'ي')
    .replace(/[^ء-يa-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim();

  /* داخل تطبيق «تطبيقاتي» الصفحة مختلفة: الروابط تروح للموقع، والأقسام تنزل للمكان المناسب */
  const CFG = window.TQ_ASK || {};
  const SITE = CFG.site || '';
  const go = h => () => {
    box.classList.remove('show');
    const t = CFG.map && CFG.map[h] && document.getElementById(CFG.map[h]);
    if (t) { t.scrollIntoView({ behavior: 'smooth', block: 'center' }); return }
    location.hash = ''; location.hash = h;
  };
  const L = (t, url) => ({ t, url });
  const J = (t, h) => ({ t, fn: go(h) });

  /* ===== الردود الجاهزة ===== */
  const R = [
    { id: 'hi', k: ['السلام', 'سلام', 'مرحبا', 'هلا', 'اهلا', 'صباح', 'مساء', 'hi', 'hello'],
      a: 'وعليكم السلام وحياك الله 🌹\nأنا مساعد أبو نواف، اسألني عن أي تطبيق أو طريقة التحميل أو الاشتراك.' },
    { id: 'apps', c: '📱 وش التطبيقات؟', k: ['وش التطبيقات', 'ايش التطبيقات', 'التطبيقات', 'كم تطبيق', 'وش عندك', 'قائمه'],
      a: 'عندي هالتطبيقات:\n🚗 لانشراتي: واجهات لشاشة السيارة\n🔧 فحص سيارتي: فحص السيارة بقطعة OBD2\n📺 شاشتي: لانشر للتلفزيون\n📱 لانشر الزجاج: شاشة رئيسية زجاجية للجوال\n🎧 سماعتي: شحن السماعة أول ما تفتح علبتها\n🗓️ تقويمي: محوّل التاريخ والرواتب والمواسم\n🕌 صلاتي: الأذان والقبلة\n⏰ ويدجتي: ساعة وطقس وموسيقى\n🔊 صوتي: لوحة صوت بأشكال\n⬇️ حمّل: تحميل من أي رابط\n🧹 منظّف: ينظّف الجوال',
      b: [J('تصفّح التطبيقات', '#apps')] },
    { id: 'free', c: '💰 مجانية؟', k: ['مجاني', 'مجانيه', 'ببلاش', 'بفلوس', 'سعر', 'كم سعر', 'بكم', 'تكلف', 'فلوس', 'مدفوع'],
      a: 'كل التطبيقات مجانية ✅ ما عدا لانشراتي:\nفيه 3 أيام تجربة مجانية لكل الواجهات، وواجهة «دربي» و«لانشري» مجانية دايمًا، والباقي اشتراك 30 ريال في السنة.' },
    { id: 'dl', c: '⬇️ كيف أحمّل؟', k: ['كيف احمل', 'احمل', 'تحميل', 'نزل', 'انزل', 'تنزيل', 'رابط', 'download'],
      a: 'سهلة:\n1️⃣ افتح الموقع من جهازك الأندرويد (جوال أو شاشة سيارة أو تلفزيون)\n2️⃣ روح للتطبيق اللي تبيه واضغط زر «حمّل»\n3️⃣ افتح الملف اللي نزل واضغط «تثبيت»\nولو تحمّل من جهاز ثاني، صوّر الرمز اللي تحت كل تطبيق.',
      b: [J('روح للتطبيقات', '#apps')] },
    { id: 'perm', c: '⚠️ ما يرضى يثبّت', k: ['ما يثبت', 'مايثبت', 'ما يرضى', 'مصادر', 'غير معروفه', 'محظور', 'منع', 'حظر', 'ضار', 'تحذير', 'بلاي بروتكت', 'play protect', 'السماح', 'اذن'],
      a: 'هذا طبيعي لأن التطبيق من الموقع مو من المتجر:\n• لو طلع «تثبيت تطبيقات غير معروفة» اضغط «الإعدادات» وفعّل «السماح من هذا المصدر» وارجع.\n• لو طلع تحذير Play Protect اضغط «مزيد من التفاصيل» ثم «التثبيت على أي حال».\nالتطبيقات آمنة وما فيها أي شي يضر 👍' },
    { id: 'safe', k: ['امن', 'امان', 'فايروس', 'فيروس', 'تجسس', 'سرقه', 'خصوصيه', 'بياناتي', 'موثوق'],
      a: 'التطبيقات آمنة ✅ ما تجمع معلوماتك الشخصية ولا فيها إعلانات، وكلها من برمجة أبو نواف نفسه.' },
    { id: 'iphone', c: '🍎 فيه للآيفون؟', k: ['ايفون', 'iphone', 'ios', 'ابل', 'اب ستور', 'ايباد'],
      a: 'للأسف التطبيقات حاليًا للأندرويد بس (جوال، شاشة سيارة، تلفزيون). الآيفون إن شاء الله مستقبلًا.' },
    { id: 'store', k: ['قوقل بلاي', 'جوجل بلاي', 'المتجر', 'متجر', 'play store', 'google play'],
      a: 'التطبيقات مو في المتجر حاليًا، تحمّلها من هالموقع مباشرة وهي نفس الشي وتتحدث لحالها.' },
    { id: 'lan', w: .35, c: '🚗 لانشراتي', k: ['لانشراتي', 'لانشر', 'واجهه السياره', 'واجهات', 'ثيم', 'شاشه السياره', 'شاشة سيارتي', 'الشاشه'],
      a: 'لانشراتي تطبيق واحد فيه أكثر من 20 واجهة لشاشة السيارة الأندرويد 🚗\nتقدر تغيّر الواجهة متى ما تبي، وفيه يوتيوب وبلوتوث وخرائط ومواقيت الصلاة، وتقدر تحرّك وتكبّر أي شي في الشاشة.\n3 أيام تجربة مجانية، و«دربي» و«لانشري» مجانية دايمًا.',
      b: [J('شوف لانشراتي', '#lanshrati'), L('⬇️ حمّله', DL + 'lanshrati.apk')] },
    { id: 'carfit', k: ['يشتغل على سيارتي', 'يناسب سيارتي', 'كل السيارات', 'نوع الشاشه', 'شاشتي تدعم', 'يدعم', 'كامري', 'تاهو', 'هايلكس', 'اكسنت', 'النترا'],
      a: 'لانشراتي يشتغل على أي شاشة سيارة أندرويد (الشاشات المركّبة اللي فيها متصفح وتثبيت تطبيقات)، مهما كان نوع السيارة. الشاشة الأصلية للوكالة اللي مو أندرويد ما تدعمه.\nجرّبه 3 أيام ببلاش وتتأكد بنفسك 👍' },
    { id: 'carhome', k: ['شاشه رئيسيه', 'الرئيسيه', 'يطلع اول ما', 'اول ما اشغل', 'يفتح لحاله', 'افتراضي'],
      a: 'عشان يصير لانشراتي هو الشاشة الرئيسية: افتح لانشراتي ← ⚙️ الإعدادات ← اضغط «خلّه الشاشة الرئيسية للسيارة» واختره.' },
    { id: 'sub', c: '🔓 كيف أشترك؟', k: ['اشترك', 'اشتراك', 'ادفع', 'الدفع', 'باي بال', 'بايبال', 'paypal', 'بطاقه', 'مدى', 'فيزا', 'شراء', 'اشتري'],
      a: 'الاشتراك 30 ريال في السنة ويفتح كل واجهات لانشراتي:\n1️⃣ في لانشراتي اضغط «الاشتراك» وصوّر الرمز بجوالك، أو افتح صفحة الدفع\n2️⃣ ادفع بباي بال أو ببطاقتك\n3️⃣ يطلع لك كود التفعيل على طول وينفتح لحاله 🎉',
      b: [L('💳 صفحة الاشتراك', SITE + '/buy')] },
    { id: 'code', c: '🔑 الكود ما اشتغل', k: ['الكود', 'كود', 'تفعيل', 'فعل', 'ما انفتح', 'ما فتح', 'دفعت', 'رقم شاشتي'],
      a: 'لو دفعت والواجهات ما انفتحت:\n• تأكد إنك كتبت الكود صح في لانشراتي ← «الاشتراك» ← «فعّل»\n• لازم الشاشة متصلة بالنت لحظة التفعيل\n• لو للحين ما انفتح، أرسل لي رقم الشاشة (موجود في صفحة الاشتراك) وصورة الدفع وأحلها لك بأسرع وقت.',
      b: [J('📨 راسل أبو نواف', '#contact')] },
    { id: 'trial', k: ['تجربه', 'تجريبي', 'خلصت التجربه', 'انتهت', 'ينتهي', 'تجديد', 'جدد'],
      a: 'التجربة المجانية 3 أيام لكل الواجهات. بعدها تبقى «دربي» و«لانشري» شغالة ببلاش، والباقي يرجع ينفتح إذا اشتركت (30 ريال للسنة). وتجدد الاشتراك بنفس الطريقة لما تخلص السنة.' },
    { id: 'refund', k: ['استرجاع', 'ارجاع', 'رجع فلوسي', 'استرداد', 'الغاء'],
      a: 'إذا صارت عندك مشكلة في الاشتراك راسلني من «تواصل معي» مع صورة الدفع، وأشوف موضوعك بنفسي.',
      b: [J('📨 تواصل معي', '#contact')] },
    { id: 'upd', c: '🔄 التحديثات', k: ['تحديث', 'يتحدث', 'احدث', 'نسخه جديده', 'اصدار', 'update'],
      a: 'كل التطبيقات تتحقق من التحديث لحالها، ولما ينزل تحديث يطلع لك تنبيه وتحدّث بضغطة 👍\nورقم الإصدار تلقاه داخل كل تطبيق.' },
    { id: 'fahs', w: .35, k: ['فحص سيارتي', 'فحص السياره', 'افحص', 'فحص', 'obd', 'اعطال', 'عطل', 'المكينه', 'المحرك', 'لمبه', 'قطعه'],
      a: 'تطبيق «فحص سيارتي» يفحص سيارتك من الجوال بقطعة OBD2 (بلوتوث): يقرأ الأعطال ويشرحها بالعربي، ويعرض قراءات المحرك مباشرة.',
      b: [J('شوف فحص سيارتي', '#fahs'), L('⬇️ حمّله', DL + 'fahs.apk')] },
    { id: 'tv', w: .35, k: ['تلفزيون', 'تلفاز', 'شاشتي', 'tv', 'رسيفر', 'بوكس'],
      a: 'تطبيق «شاشتي» لانشر لتلفزيون الأندرويد أو البوكس، بمشاهد حلوة ومواقيت الصلاة. طريقة التثبيت على التلفزيون مشروحة تحت التطبيق.',
      b: [J('شوف شاشتي', '#tv')] },
    { id: 'taq', w: .35, k: ['تقويمي', 'تاريخ', 'هجري', 'ميلادي', 'راتب', 'رواتب', 'حساب المواطن', 'الضمان', 'سهيل', 'الوسم', 'المربعانيه'],
      a: 'تطبيق «تقويمي» يحوّل التاريخ هجري وميلادي، وفيه مواعيد الرواتب وحساب المواطن والضمان، والفصول والمواسم مثل سهيل والوسم، وويدجتات للشاشة.',
      b: [J('شوف تقويمي', '#taqweemi'), L('⬇️ حمّله', DL + 'taqweemi.apk')] },
    { id: 'salati', w: .35, k: ['صلاتي', 'صلاه', 'الاذان', 'اذان', 'قبله', 'مواقيت', 'اذكار'],
      a: 'تطبيق «صلاتي» فيه مواقيت الصلاة وتنبيه بصوت الأذان والقبلة والأذكار.',
      b: [J('شوف صلاتي', '#salati'), L('⬇️ حمّله', DL + 'salati.apk')] },
    { id: 'samaati', w: .4, k: ['سماعتي', 'سماعه', 'سماعات', 'السماعه', 'شحن السماعه', 'ايربودز', 'airpods'],
      a: '🎧 «سماعتي» تطلع لك نافذة أول ما تفتح علبة السماعة، وفيها شحن اليمين واليسار والعلبة. مع سماعات آبل يطلع شحن كل وحدة، وأغلب السماعات الثانية يطلع لها رقم واحد إذا اتصلت. يشتغل على أندرويد 8 وأعلى، ومجاني.',
      b: [J('شوف سماعتي', '#samaati'), L('⬇️ حمّله', DL + 'samaati.apk')] },
    { id: 'glass', w: .4, k: ['لانشر الزجاج', 'لانشر الجوال', 'لانشر جوال', 'زجاج', 'زجاجي', 'شاشه رئيسيه للجوال'],
      a: '📱 «لانشر الزجاج» شاشة رئيسية لجوالك بشريط علوي زجاجي، وأيقونات تطبيقاتك مرتّبة، وتغيّر الخلفية وشكل الزجاج. يشتغل على أندرويد 9 وأعلى، ومجاني.',
      b: [J('شوف لانشر الزجاج', '#glass'), L('⬇️ حمّله', DL + 'glass-launcher.apk')] },
    { id: 'misc', w: .35, k: ['ويدجتي', 'ويدجت', 'صوتي', 'لوحه الصوت', 'منظف', 'تنظيف', 'المساحه', 'حمل', 'تحميل ملفات'],
      a: '⏰ ويدجتي: ساعة وطقس وموسيقى على شاشة الجوال\n🔊 صوتي: لوحة صوت بـ20 شكل\n🧹 منظّف: يوريك وش ماخذ المساحة وينظّف\n⬇️ حمّل: تحميل الملفات من أي رابط\nكلها مجانية.',
      b: [J('تصفّح التطبيقات', '#apps')] },
    { id: 'idea', c: '💡 عندي فكرة', k: ['فكره', 'اقتراح', 'اقترح', 'ميزه', 'اضف', 'ابي تطبيق', 'تسوي لي'],
      a: 'حيّاك! اكتب فكرتك هنا وأنا أوصلها لأبو نواف، أو اكتبها في «تواصل معي» 💡', b: [J('📨 تواصل معي', '#contact')] },
    { id: 'bug', k: ['مشكله', 'خطا', 'يعلق', 'يقفل', 'ما يشتغل', 'مايشتغل', 'خربان', 'خلل', 'بطيء'],
      a: 'آسفين على الإزعاج 🙏\nجرّب أول: حدّث التطبيق لآخر نسخة، وإذا ما زبط احذفه وثبّته من جديد.\nولو استمرت، اكتب لي وش يصير بالضبط واسم جهازك وأحلها لك.',
      b: [J('📨 بلّغ عن المشكلة', '#contact')] },
    { id: 'who', c: '👤 مين أبو نواف؟', k: ['مين انت', 'من انت', 'مين ابو نواف', 'المبرمج', 'المطور', 'مين سوى', 'مين برمج'],
      a: 'التطبيقات كلها من برمجة «المبرمج أبو نواف» 👨‍💻، يسوّيها بنفسه ويطورها دايمًا.', b: [J('اعرف عنه', '#about')] },
    { id: 'contact', c: '📨 أكلم أبو نواف', k: ['اكلم', 'تواصل', 'رقم', 'واتس', 'ايميل', 'بريد', 'جوالك', 'اتصل', 'ابو نواف'],
      a: 'تقدر تراسل أبو نواف من قسم «تواصل معي» تحت، أو اكتب رسالتك هنا وأنا أوصلها له 📨', b: [J('📨 تواصل معي', '#contact')] },
    { id: 'support', k: ['ادعم', 'دعم', 'تبرع', 'ساعدك', 'اشجعك'],
      a: 'الله يجزاك خير 💚 تقدر تدعم المشروع من قسم «ادعم»، وأي دعم يساعد على تطوير تطبيقات أكثر.', b: [J('💚 ادعم المشروع', '#support')] },
    { id: 'thx', k: ['شكرا', 'مشكور', 'يعطيك العافيه', 'تسلم', 'جزاك الله', 'الله يعطيك', 'thanks'],
      a: 'العفو، الله يعافيك 🌹 إذا عندك سؤال ثاني أنا موجود.' }
  ];

  const score = (q, r) => {
    let s = 0;
    for (const k of r.k) { const kk = norm(k); if (kk && q.includes(kk)) s = Math.max(s, kk.length + (kk.includes(' ') ? 4 : 0)) }
    return s * (r.w || 1);
  };
  const find = text => {
    const q = ' ' + norm(text) + ' ';
    let best = null, bs = 0;
    for (const r of R) { const s = score(q, r); if (s > bs) { bs = s; best = r } }
    return bs >= 1.5 ? best : null;
  };

  const add = (who, text, btns) => {
    const m = document.createElement('div');
    m.className = 'tqM ' + who; m.textContent = text;
    if (btns && btns.length) {
      const a = document.createElement('div'); a.className = 'acts';
      for (const b of btns) {
        const el = document.createElement(b.url ? 'a' : 'button');
        el.textContent = b.t;
        if (b.url) { el.href = b.url; if (/^http/.test(b.url) && !/\.apk$/.test(b.url)) el.target = '_blank' } else el.onclick = b.fn;
        a.appendChild(el);
      }
      m.appendChild(a);
    }
    log.appendChild(m); log.scrollTop = log.scrollHeight;
  };

  let pending = '';
  const sendToMe = q => {
    add('bot', 'لحظة أوصلها…');
    fetch(SITE + '/api/messages', { method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ kind: 'other', app: 'من المساعد', name: '', reach: '', body: q }) })
      .then(r => r.json()).then(d => {
        log.lastChild.remove();
        add('bot', d.ok ? 'وصلت رسالتك لأبو نواف ✅\nلو تبيه يرد عليك، اكتب رقمك أو حسابك في «تواصل معي».' : 'ما قدرت أرسلها الحين، جرّب من «تواصل معي» تحت.', [J('📨 تواصل معي', '#contact')]);
      }).catch(() => { log.lastChild.remove(); add('bot', 'ما قدرت أرسلها الحين، جرّب من «تواصل معي» تحت.', [J('📨 تواصل معي', '#contact')]) });
  };

  const ask = text => {
    text = String(text || '').trim(); if (!text) return;
    add('me', text);
    setTimeout(() => {
      const r = find(text);
      if (r) { add('bot', r.a, r.b); pending = ''; return }
      pending = text;
      add('bot', 'ما فهمت سؤالك زين 🤔 تبيني أرسله لأبو نواف يرد عليك بنفسه؟', [
        { t: '📨 إيه أرسله', fn: () => { const q = pending; pending = ''; if (q) sendToMe(q) } },
        { t: '📋 شوف الأسئلة', fn: () => add('bot', 'اختر من الأسئلة اللي تحت 👇') }
      ]);
    }, 350);
  };

  const chips = $('tqChips');
  R.filter(r => r.c).forEach(r => {
    const b = document.createElement('button'); b.textContent = r.c;
    b.onclick = () => ask(r.c.replace(/^\S+\s/, '')); chips.appendChild(b);
  });

  let opened = false;
  const open = () => {
    box.classList.add('show'); fab.querySelector('.dot') && fab.querySelector('.dot').remove();
    if (!opened) { opened = true; add('bot', 'هلا والله 👋 أنا مساعد أبو نواف.\nاسألني أي شي عن التطبيقات أو التحميل أو اشتراك لانشراتي، أو اختر سؤال من تحت.') }
    setTimeout(() => $('tqIn').focus(), 100);
  };
  fab.onclick = () => box.classList.contains('show') ? box.classList.remove('show') : open();
  $('tqX').onclick = () => box.classList.remove('show');
  $('tqGo').onclick = () => { ask($('tqIn').value); $('tqIn').value = '' };
  $('tqIn').addEventListener('keydown', e => { if (e.key === 'Enter') { ask($('tqIn').value); $('tqIn').value = '' } });
  window.tqAskTest = t => { const r = find(t); return r ? r.id : null };
})();
