/* ===== مساعد لانشراتي: يرد على أسئلة العملاء لحاله، بدون نت، وإذا ما عرف يرسل السؤال لأبو نواف ===== */
(function () {
  const $ = id => document.getElementById(id);
  const css = document.createElement('style');
  css.textContent = `
  #askOv{z-index:32;padding:0;background:#eef2f8}
  #askOv .aHd{display:flex;align-items:center;gap:12px;padding:14px 20px;background:#fff;border-bottom:1px solid #e2e8f0}
  #askOv .aHd .av{width:44px;height:44px;border-radius:14px;display:grid;place-items:center;font-size:24px;background:linear-gradient(135deg,#0a84ff,#8e44ff);color:#fff}
  #askOv .aHd b{font-size:19px;display:block}#askOv .aHd small{color:#16a34a;font-size:13px}
  #askOv .aHd .cl{margin-inline-start:auto;background:none;border:0;font-size:26px;color:#0f172a}
  #askLog{flex:1;overflow-y:auto;padding:18px 22px;display:flex;flex-direction:column;gap:10px}
  .aM{max-width:78%;padding:12px 16px;border-radius:18px;font-size:16px;line-height:1.75;white-space:pre-line;box-shadow:0 2px 8px rgba(15,23,42,.06)}
  .aM.bot{align-self:flex-start;background:#fff;color:#0f172a;border-start-start-radius:6px}
  .aM.me{align-self:flex-end;background:#2f8cff;color:#fff;border-start-end-radius:6px}
  .aM .acts{display:flex;flex-wrap:wrap;gap:8px;margin-top:10px}
  .aM .acts button{font:inherit;font-size:14px;font-weight:700;border:0;border-radius:12px;padding:9px 14px;background:#e8f1ff;color:#0b5bd3}
  #askChips{display:flex;gap:8px;overflow-x:auto;padding:10px 22px;background:#fff;border-top:1px solid #e2e8f0}
  #askChips button{flex:none;font:inherit;font-size:14px;border:1px solid #cfe0fb;background:#f5f9ff;color:#0b5bd3;border-radius:20px;padding:8px 14px}
  #askBar{display:flex;gap:10px;padding:10px 22px 16px;background:#fff}
  #askBar input{flex:1;margin:0!important}
  #askBar button{font:inherit;font-weight:800;font-size:16px;border:0;border-radius:12px;padding:0 22px;background:#2f8cff;color:#fff}`;
  document.head.appendChild(css);

  const ov = document.createElement('div');
  ov.className = 'ov'; ov.id = 'askOv';
  ov.innerHTML = `<div class="aHd"><div class="av">💬</div><div><b>مساعد لانشراتي</b><small>● يرد عليك على طول</small></div><button class="cl" id="askX" aria-label="إغلاق">✕</button></div>
  <div id="askLog"></div><div id="askChips"></div>
  <div id="askBar"><input id="askIn" placeholder="اكتب سؤالك هنا…" maxlength="400"><button id="askGo">إرسال</button></div>`;
  document.body.appendChild(ov);

  /* توحيد الكتابة عشان يفهم السؤال مهما انكتب */
  const norm = s => String(s || '').toLowerCase()
    .replace(/[ً-ْـ]/g, '').replace(/[أإآ]/g, 'ا').replace(/ة/g, 'ه').replace(/ى/g, 'ي').replace(/ؤ/g, 'و').replace(/ئ/g, 'ي')
    .replace(/[^ء-يa-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim();

  const L = () => { try { return lic() } catch (e) { return { state: 'trial', left: 3 } } };
  const dev = () => { try { return fmtDev(DEVID) } catch (e) { return '' } };
  const close = () => ov.classList.remove('show');
  const go = f => () => { close(); f() };
  const A = {
    sub: ['🔓 افتح الاشتراك', go(() => openSub(false))],
    pay: ['💳 ادفع واشترك', go(() => { openSub(false); setTimeout(() => $('payBtn').click(), 300) })],
    set: ['⚙️ افتح الإعدادات', go(() => { $('themeOv').classList.remove('show'); openSet() })],
    ed: ['✏️ عدّل الواجهة', go(() => { $('themeOv').classList.remove('show'); try { edStart() } catch (e) { openSet() } })],
    th: ['🎨 الواجهات', go(() => openThemes())],
    upd: ['🔄 تحقق من التحديث', go(() => { try { checkUpd(true) } catch (e) { openSet() } })],
    home: ['🏠 خلّه الشاشة الرئيسية', go(() => $('homeBtn').click())],
    copy: ['📋 انسخ رقم شاشتي', () => $('cpBtn').click()],
    send: ['📨 أرسل سؤالي لأبو نواف', () => sendOwner()],
  };

  const stateTxt = () => {
    const l = L();
    if (l.state === 'sub') return l.owner ? 'شاشتك شاشة صاحب التطبيق، كل شي مفتوح دايمًا 👑' : 'أنت مشترك ✅ واشتراكك شغّال لين ' + l.exp + '.';
    if (l.state === 'trial') return 'أنت الحين في التجربة المجانية 🎁 باقي لك ' + (l.left === 1 ? 'يوم واحد' : l.left === 2 ? 'يومين' : l.left + ' أيام') + ' وكل الواجهات مفتوحة.';
    return 'التجربة المجانية خلصت عندك، ودربي ولانشري شغّالة لك مجانًا دايمًا. تشترك وتنفتح كل الواجهات سنة كاملة.';
  };

  /* الأسئلة والأجوبة: كل جواب له كلمات يعرفه منها */
  const QA = [
    { k: ['سعر', 'بكم', 'كم سعر', 'كم الاشتراك', 'قيمه', 'تكلفه', 'فلوس', 'ريال', 'غالي', 'رخيص', 'كم يكلف'], a: () => 'الاشتراك 30 ريال (8 دولار) للسنة كاملة، ويفتح لك كل الواجهات مرة وحدة.\nودربي ولانشري مجانية لك دايمًا بدون اشتراك.', x: ['pay'] },
    { k: ['اشترك', 'اشتراك', 'كيف اشترك', 'ابي اشترك', 'طريقه الاشتراك', 'افتح الواجهات', 'مقفله', 'مقفل', 'قفل', 'مسكره'], a: () => stateTxt() + '\n\nطريقة الاشتراك:\n1. اضغط «ادفع واشترك»\n2. ادفع بباي بال أو بطاقتك\n3. يرجع لك التطبيق ويتفعّل لحاله ✅', x: ['pay', 'sub'] },
    { k: ['دفع', 'ادفع', 'باي بال', 'بايبال', 'paypal', 'بطاقه', 'فيزا', 'مدى', 'ابل باي', 'stc', 'تحويل', 'بنك', 'طرق الدفع'], a: () => 'الدفع حاليًا بباي بال، وتقدر تدفع ببطاقتك (فيزا أو ماستركارد) من نفس الصفحة حتى لو ما عندك حساب باي بال.\nبعد الدفع يتفعّل الاشتراك لحاله.', x: ['pay'] },
    { k: ['دفعت', 'حولت', 'ما تفعل', 'ما اشتغل', 'ما انفتح', 'ما وصلني', 'ما جاني', 'الكود', 'كود', 'تفعيل', 'فعل', 'رمز'], a: () => 'إذا دفعت وما تفعّل:\n1. افتح «الاشتراك» واكتب الكود اللي وصلك واضغط «فعّل»\n2. تأكد إن النت شغّال في الشاشة\n3. إذا ما وصلك كود، انسخ رقم شاشتك (' + dev() + ') وأرسله لأبو نواف مع صورة الدفع، ويفعّلك.', x: ['sub', 'copy', 'send'] },
    { k: ['تجربه', 'مجاني', 'مجانا', 'ببلاش', 'كم يوم', 'تجريبي', 'تجريبيه', 'خلصت'], a: () => 'أول ما تنزّل لانشراتي تجيك تجربة مجانية 3 أيام، كل الواجهات فيها مفتوحة.\nبعدها دربي ولانشري تبقى مجانية دايمًا، والباقي بالاشتراك.\n\n' + stateTxt(), x: ['sub'] },
    { k: ['رقم شاشتي', 'رقم الشاشه', 'رقم الجهاز', 'ايدي', 'id'], a: () => 'رقم شاشتك: ' + dev() + '\nتحتاجه لو بغيت تتواصل مع أبو نواف عن الاشتراك.', x: ['copy'] },
    { k: ['جوال ثاني', 'شاشه ثانيه', 'سياره ثانيه', 'جهازين', 'شاشتين', 'انقل', 'نقل الاشتراك', 'غيرت الشاشه', 'شاشه جديده'], a: () => 'الاشتراك مربوط برقم الشاشة اللي تفعّل عليها.\nإذا غيّرت شاشتك، أرسل لأبو نواف رقم شاشتك القديمة والجديدة وينقل لك الاشتراك.', x: ['copy', 'send'] },
    { k: ['حذفت', 'مسحت', 'ارجع', 'نزلته من جديد', 'فرمت', 'فرمته', 'ضاع'], a: () => 'لا تشيل هم، اشتراكك محفوظ برقم شاشتك.\nنزّل لانشراتي واكتب نفس الكود في «الاشتراك»، وإذا ما معك الكود أرسل رقم شاشتك لأبو نواف.\nوإعداداتك تقدر ترجعها من «نسخة احتياطية» في الإعدادات لو كنت حافظها.', x: ['sub', 'send'] },
    { k: ['تجديد', 'جدد', 'انتهى', 'انتهي', 'متى ينتهي', 'ينتهي'], a: () => stateTxt() + '\nالتجديد من نفس صفحة الاشتراك، وتنضاف لك سنة جديدة.', x: ['sub'] },
    { k: ['واجهات', 'واجهه', 'ثيم', 'ثيمات', 'شكل', 'اغير الواجهه', 'كم واجهه', 'غير الشكل'], a: () => { let n = 0; try { n = Object.keys(THEMES).length } catch (e) { } return 'فيه ' + (n || 'أكثر من 20') + ' واجهة: مثل مرسيدس، بي إم، فخامة، قيادتي، دربي، لانشري، والواجهات المتحركة (القمر، مدار الأرض) وغيرها.\nتغيّرها من «مركز الواجهات»: اختر أي واحدة واضغط «استخدم هذي الواجهة».' }, x: ['th'] },
    { k: ['عدل', 'اعدل', 'عدل الواجهه', 'تعديل', 'احرك', 'اكبر', 'اصغر', 'حجم', 'مكان', 'ارتب'], a: () => 'تقدر تحرّك وتكبّر وتصغّر أي شي في الشاشة: الساعة، الأيقونات، المربعات.\nمن الإعدادات اضغط «✏️ عدّل الواجهة»، اسحب أي جزء، وإذا خلصت اضغط «تم ✓». وفيه زر «رجّع الأصل» لو حبيت ترجع مثل أول.', x: ['ed'] },
    { k: ['يوتيوب', 'youtube', 'المعدل', 'فيديو', 'مقاطع'], a: () => 'اليوتيوب: من الإعدادات تختار أي نسخة يوتيوب منزّلة عندك (حتى المعدّل)، والمربع في الواجهة يعرض اسم المقطع وتتحكم فيه (السابق، تشغيل، التالي).\nوتقدر تغيّر مكان وحجم اليوتيوب من الإعدادات كمان.', x: ['set'] },
    { k: ['اعلان', 'اعلانات', 'دعايات', 'دعايه'], a: () => 'فيه خيار «تخطّي إعلانات يوتيوب» في الإعدادات، شغّله ويشتغل في كل الواجهات.', x: ['set'] },
    { k: ['بلوتوث', 'blutooth', 'bluetooth', 'اغاني', 'موسيقى', 'جوالي', 'اوصل الجوال'], a: () => 'أول ما يتوصل جوالك بالبلوتوث، يطلع المشغّل في مربع البلوتوث بالواجهة وتتحكم في الأغاني.\nإذا ما طلع: تأكد إن الجوال متوصل، وجرّب «🎧 فحص البلوتوث» من الإعدادات.', x: ['set'] },
    { k: ['خرائط', 'خريطه', 'قوقل ماب', 'ماب', 'ويز', 'waze', 'ملاحه'], a: () => 'زر الخرائط في الشريط اللي تحت يفتح تطبيق الخرائط اللي عندك.\nوتقدر تضغط مطوّل على أي زر تحت وتبدّله بأي تطبيق تبيه.', x: [] },
    { k: ['رئيسيه', 'تلقائي', 'اول ما تشتغل', 'لانشر اساسي', 'افتراضي', 'يطلع اول'], a: () => 'عشان يطلع لانشراتي أول ما تشتغل السيارة: من الإعدادات اضغط «🏠 خلّه الشاشة الرئيسية للسيارة» واختر لانشراتي ثم «دايمًا».', x: ['home'] },
    { k: ['تحديث', 'نسخه جديده', 'اصدار', 'احدث'], a: () => { let v = ''; try { v = VER } catch (e) { } return 'نسختك الحالية: ' + (v || '-') + '\nالتطبيق يتحقق من التحديث لحاله ويطلع لك شريط «حدّث الحين» إذا فيه جديد، وتقدر تتحقق بنفسك من الإعدادات.' }, x: ['upd'] },
    { k: ['صلاه', 'اذان', 'مواقيت', 'الصلاه'], a: () => 'مواقيت الصلاة تطلع في الواجهة، وفيه تنبيه أذان (نغمة خفيفة قبل بعشر دقايق ووقت الأذان). تشغّلها أو توقفها من الإعدادات.', x: ['set'] },
    { k: ['دعاء السفر', 'سفر', 'دعاء'], a: () => 'زر دعاء السفر يطلع لحاله إذا مشيت أكثر من 20 كم، وتقدر تعرضه أي وقت من الإعدادات.', x: ['set'] },
    { k: ['واي فاي', 'وايفاي', 'wifi', 'نت', 'انترنت'], a: () => 'تقدر تشغّل وتطفّي الواي فاي من الإعدادات.\nوالاشتراك والتحديثات تحتاج نت، أما الواجهات نفسها تشتغل بدون نت.', x: ['set'] },
    { k: ['خلفيه', 'صوره', 'خلفيات'], a: () => 'كل واجهة لها خلفيات خاصة فيها، وتقدر تحط صورتك من الإعدادات في «خلفية الواجهة»، وتتحكم في وضوحها.', x: ['set'] },
    { k: ['ليلي', 'اضاءه', 'مظلم', 'غامق', 'ساطع', 'خافت'], a: () => 'فيه «الوضع الليلي» في الإعدادات يخفف الإضاءة بالليل، وتختار قوة التخفيف.', x: ['set'] },
    { k: ['خط', 'ايقونات', 'كبير', 'صغير', 'ما يركب', 'مقاس', 'الشاشه كبيره', 'الشاشه صغيره', 'طالع'], a: () => 'الواجهة تركب على مقاس شاشتك لحالها، ولو تبي تضبطها: من الإعدادات «حجم الواجهة على شاشتك» (فيه تلقائي)، وكمان حجم الخط والأيقونات.', x: ['set'] },
    { k: ['نسخه احتياطيه', 'احفظ اعداداتي', 'احتياطي', 'backup'], a: () => 'من الإعدادات «💾 احفظ نسخة» يحفظ كل إعداداتك في ملف، و«📂 رجّع نسخة» يرجعها.', x: ['set'] },
    { k: ['سرعه', 'عداد', 'حد السرعه', 'الرحله', 'كيلو'], a: () => 'السرعة وبيانات الرحلة تطلع في الواجهات اللي فيها عداد، وتقدر تحدد حد السرعة للتنبيه وتصفّر الرحلة من الإعدادات.', x: ['set'] },
    { k: ['راديو', 'اذاعه', 'محطات'], a: () => 'الراديو فيه محطات جاهزة، والتطبيق يكمل من وين وقفت أول ما تشتغل السيارة (تقدر توقف هالخاصية من الإعدادات).', x: [] },
    { k: ['يعلق', 'بطيء', 'يقفل', 'يطلع', 'مشكله', 'خربان', 'ما يشتغل', 'خطا', 'خلل'], a: () => 'جرّب هالخطوات:\n1. سكّر التطبيق وافتحه من جديد\n2. تحقق من التحديث، يمكن المشكلة انحلت في نسخة جديدة\n3. إذا باقية، اكتب لي وش يصير بالضبط وأرسله لأبو نواف.', x: ['upd', 'send'] },
    { k: ['جوال', 'ايفون', 'ايباد', 'تلفزيون', 'اندرويد', 'يدعم', 'يشتغل على'], a: () => 'لانشراتي مسوّى لشاشات السيارات اللي تشتغل أندرويد، ويشتغل كمان على أجهزة أندرويد الثانية. ما يشتغل على الآيفون.', x: [] },
    { k: ['تنزيل', 'انزل', 'تحميل', 'رابط', 'موقع'], a: () => 'تنزّل لانشراتي من موقع أبو نواف: tatbeeqati-app.pages.dev', x: [] },
    { k: ['استرجاع', 'ارجاع', 'استرداد', 'رجعوا فلوسي', 'ابي فلوسي'], a: () => 'بخصوص استرجاع المبلغ، أرسل طلبك لأبو نواف مع رقم شاشتك ويرد عليك.', x: ['send'] },
    { k: ['تواصل', 'اكلم', 'واتس', 'ايميل', 'بريد', 'صاحب التطبيق', 'المطور', 'ابو نواف'], a: () => 'تقدر ترسل لأبو نواف من هنا على طول، ويوصله تنبيه.\nأو على الإيميل: 05055love80@gmail.com', x: ['send'] },
    { k: ['شكرا', 'يعطيك العافيه', 'مشكور', 'تسلم', 'الله يعافيك', 'جزاك'], a: () => 'العفو، الله يعافيك 🌷 إذا عندك أي سؤال ثاني أنا هنا.', x: [] },
    { k: ['السلام', 'هلا', 'مرحبا', 'هاي', 'صباح', 'مساء'], a: () => 'وعليكم السلام، هلا والله 👋 اسألني عن أي شي في لانشراتي.', x: [] },
  ];

  function answer(q) {
    /* لو الواجهة بالإنجليزي: نفهم السؤال الإنجليزي بالكلمات المترجمة */
    if (window.LANG === 'en' && window.I18N_D) {
      const lq = ' ' + String(q).toLowerCase().replace(/[^a-z0-9]+/g, ' ') + ' ', ex = [];
      for (const it of QA) for (const k of it.k) { const e = window.I18N_D[k]; if (!e) continue; const el = e.toLowerCase(); if (el.length <= 4 ? lq.includes(' ' + el + ' ') : lq.includes(el)) ex.push(k); }
      if (ex.length) q = q + ' ' + ex.join(' ');
    }
    const n = ' ' + norm(q) + ' ';
    let best = null, score = 0;
    for (const it of QA) {
      let s = 0;
      for (const k of it.k) { const kk = norm(k); if (!kk) continue; if (kk.length <= 3 ? n.includes(' ' + kk + ' ') || n.includes(' ال' + kk + ' ') : n.includes(kk)) s += kk.length > 4 ? 3 : 2; }
      if (s > score) { score = s; best = it; }
    }
    return score ? best : null;
  }

  let lastQ = '';
  function add(text, who, acts) {
    const m = document.createElement('div'); m.className = 'aM ' + who; m.textContent = text; if (who === 'me') m.setAttribute('translate', 'no');
    if (acts && acts.length) {
      const d = document.createElement('div'); d.className = 'acts';
      acts.forEach(k => { const a = A[k]; if (!a) return; const b = document.createElement('button'); b.textContent = a[0]; b.onclick = a[1]; d.appendChild(b) });
      m.appendChild(d);
    }
    $('askLog').appendChild(m); $('askLog').scrollTop = 1e9;
  }
  function ask(q) {
    q = String(q || '').trim(); if (!q) return;
    add(q, 'me'); $('askIn').value = '';
    setTimeout(() => {
      const it = answer(q);
      if (it) { add(it.a(), 'bot', it.x); }
      else { lastQ = q; add('ما عرفت جواب سؤالك بالضبط 🙏\nتبي أرسله لأبو نواف؟ يوصله تنبيه ويرد عليك.', 'bot', ['send']); }
    }, 350);
  }

  let sending = false;
  async function sendOwner() {
    if (sending) return;
    const q = lastQ || [...$('askLog').querySelectorAll('.aM.me')].map(e => e.textContent).pop() || '';
    if (q.length < 3) { add('اكتب سؤالك في المربع تحت، وبعدين اضغط «أرسل سؤالي لأبو نواف».', 'bot'); lastQ = ''; return; }
    sending = true;
    try {
      const r = await fetch('https://tatbeeqati-app.pages.dev/api/messages', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ kind: 'other', app: 'لانشراتي', name: 'عميل لانشراتي', reach: 'رقم الشاشة ' + dev(), body: q + '\n\n(من مساعد لانشراتي · ' + (L().state === 'sub' ? 'مشترك' : L().state === 'trial' ? 'تجربة' : 'غير مشترك') + ')' })
      });
      const j = await r.json().catch(() => ({}));
      if (j.ok) { add('وصل سؤالك لأبو نواف ✅ ويطلع لك رده هنا على الشاشة إن شاء الله.\nرقم شاشتك انرسل معه: ' + dev(), 'bot'); lastQ = ''; }
      else add(j.error === 'slow' ? 'أرسلت رسايل كثير، انتظر شوي وجرّب.' : 'ما قدرت أرسل الحين، جرّب بعد شوي.', 'bot');
    } catch (e) { add('تأكد إن النت شغّال وجرّب مرة ثانية.', 'bot'); }
    sending = false;
  }

  const CHIPS = ['كم سعر الاشتراك؟', 'كيف أشترك؟', 'دفعت وما تفعّل', 'كم باقي من التجربة؟', 'كيف أعدّل الواجهة؟', 'البلوتوث ما يطلع', 'اليوتيوب', 'أخليه الشاشة الرئيسية', 'التحديثات', 'أكلم أبو نواف'];
  CHIPS.forEach(c => { const b = document.createElement('button'); b.textContent = c; b.onclick = () => ask(c); $('askChips').appendChild(b) });

  /* ردود أبو نواف: تنجلب من الموقع برقم الشاشة، وإذا فيه رد جديد يطلع تنبيه */
  let replies = [];
  const SEEN = 'askSeen', shown = new Set();
  const seen = () => { try { return JSON.parse(localStorage.getItem(SEEN)) || [] } catch (e) { return [] } };
  const key = r => r.id + ':' + r.rt;
  const note = document.createElement('button');
  note.id = 'replyNote'; note.textContent = '📩 وصلك رد من أبو نواف — اضغط تشوفه';
  note.style.cssText = 'position:fixed;top:14px;left:50%;transform:translateX(-50%);z-index:31;display:none;font:inherit;font-weight:800;font-size:17px;border:0;border-radius:30px;padding:13px 24px;background:#16a34a;color:#fff;box-shadow:0 8px 28px rgba(0,0,0,.45);white-space:nowrap';
  note.onclick = () => openAsk();
  document.body.appendChild(note);
  function showReplies() {
    replies.slice().reverse().forEach(r => {
      if (shown.has(key(r))) return; shown.add(key(r));
      add(String(r.body).split('\n\n(من مساعد')[0], 'me');
      add('↩️ رد أبو نواف:\n' + r.reply, 'bot');
      $('askLog').lastChild.setAttribute('translate', 'no');
    });
    try { localStorage.setItem(SEEN, JSON.stringify([...new Set([...seen(), ...replies.map(key)])].slice(-50))) } catch (e) { }
    note.style.display = 'none';
  }
  async function checkReplies() {
    try {
      const j = await (await fetch('https://tatbeeqati-app.pages.dev/api/messages?dev=' + encodeURIComponent(dev()))).json();
      if (!j.ok) return;
      replies = j.items;
      if (ov.classList.contains('show')) showReplies();
      else if (replies.some(r => !seen().includes(key(r)))) note.style.display = 'block';
    } catch (e) { }
  }
  setTimeout(checkReplies, 6000);
  setInterval(checkReplies, 180000);

  window.openAsk = function () {
    if (!$('askLog').children.length) add('هلا والله 👋 أنا مساعد لانشراتي.\nاسألني عن الاشتراك، الدفع، الواجهات، أو أي شي يخص التطبيق، وأرد عليك على طول.\n\n' + stateTxt(), 'bot');
    ov.classList.add('show'); showReplies(); checkReplies(); setTimeout(() => $('askLog').scrollTop = 1e9, 50);
  };
  $('askX').onclick = () => { close(); try { backToPage() } catch (e) { } };
  if (location.hash === '#reply') setTimeout(() => openAsk(), 300);
  $('askGo').onclick = () => ask($('askIn').value);
  $('askIn').addEventListener('keydown', e => { if (e.key === 'Enter') ask($('askIn').value) });

  /* أزرار تفتح المساعد: في مركز الواجهات، صفحة الاشتراك، والإعدادات */
  const nav = $('setBtn2');
  if (nav) { const b = document.createElement('button'); b.innerHTML = '<i>💬</i>اسأل المساعد'; b.onclick = openAsk; nav.after(b) }
  const esc = $('subEsc');
  if (esc) { const b = document.createElement('button'); b.className = 'act'; b.style.cssText = 'background:#e8f1ff;color:#0b5bd3;font-size:15px;padding:11px'; b.textContent = '💬 عندك سؤال؟ اسأل المساعد'; b.onclick = openAsk; esc.after(b) }
  const ab = $('about');
  if (ab) { const b = document.createElement('button'); b.className = 'big'; b.textContent = '💬 اسأل المساعد عن أي شي'; b.onclick = () => { $('setOv').classList.remove('show'); openAsk() }; ab.before(b) }
})();
