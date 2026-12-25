package com.abunawaf.icons

/** أسماء التطبيقات المشهورة: عشان ملف اسمه whatsapp.png أو واتساب.png يروح لتطبيقه */
object Names {
    private val byPkg = HashMap<String, List<String>>()

    private fun put(pkgs: String, names: String) {
        val n = names.split(",").map { norm(it) }
        pkgs.split(",").forEach { byPkg[it.trim()] = n }
    }

    init {
        put("com.whatsapp", "whatsapp,واتساب,واتس اب")
        put("com.whatsapp.w4b", "whatsapp business,واتساب الاعمال")
        put("com.snapchat.android", "snapchat,snap,سناب شات,سناب")
        put("com.zhiliaoapp.musically,com.ss.android.ugc.trill", "tiktok,تيك توك")
        put("com.google.android.youtube", "youtube,يوتيوب")
        put("com.google.android.apps.youtube.music", "youtube music,yt music")
        put("com.instagram.android", "instagram,insta,انستقرام,انستغرام")
        put("com.twitter.android", "twitter,x,تويتر,اكس")
        put("org.telegram.messenger,org.telegram.messenger.web", "telegram,تيليجرام,تلقرام")
        put("com.facebook.katana,com.facebook.lite", "facebook,fb,فيسبوك")
        put("com.facebook.orca", "messenger,facebook messenger,ماسنجر")
        put("com.instagram.barcelona", "threads")
        put("com.netflix.mediaclient", "netflix,نتفلكس")
        put("net.mbc.shahid", "shahid,شاهد")
        put("com.spotify.music", "spotify,سبوتيفاي")
        put("com.anghami", "anghami,انغامي")
        put("com.discord", "discord,ديسكورد")
        put("com.reddit.frontpage", "reddit")
        put("com.pinterest", "pinterest,بنترست")
        put("com.linkedin.android", "linkedin")
        put("com.amazon.mShop.android.shopping", "amazon,امازون")
        put("com.noon.buyerapp", "noon,نون")
        put("com.ubercab", "uber,اوبر")
        put("com.careem.acma", "careem,كريم")
        put("com.hungerstation.android.web", "hungerstation,هنقرستيشن")
        put("com.logistics.rider.jahez,net.jahez.jahezapp", "jahez,جاهز")
        put("sa.gov.moi", "absher,ابشر")
        put("com.tawakkalna.superapp,sa.gov.nic.tawakkalna", "tawakkalna,توكلنا")
        put("com.lean.sehhaty", "sehhaty,صحتي")
        put("com.openai.chatgpt", "chatgpt,openai")
        put("com.anthropic.claude", "claude")
        put("com.google.android.apps.bard", "gemini")
        put("com.microsoft.teams", "teams,microsoft teams")
        put("us.zoom.videomeetings", "zoom")
        put("com.microsoft.office.outlook", "outlook")
        put("com.android.chrome", "chrome,google chrome,browser,كروم,المتصفح")
        put("com.sec.android.app.sbrowser", "samsung internet,internet,browser,المتصفح,الانترنت")
        put("com.android.browser,com.huawei.browser,com.mi.globalbrowser,org.chromium.webview_shell", "browser,internet,المتصفح")
        put("com.apple.android.music", "apple music")
        put("com.google.android.googlequicksearchbox", "google,google search,قوقل")
        put("com.google.android.gm", "gmail,google mail,mail,email,البريد")
        put("com.samsung.android.email.provider,com.android.email,com.huawei.email", "email,mail,البريد")
        put("com.google.android.apps.maps", "google maps,maps,map,خرائط,الخرائط")
        put("com.waze", "waze")
        put("com.android.vending", "play store,google play,google play store,playstore,store,المتجر,بلاي")
        put("com.sec.android.app.samsungapps", "galaxy store,samsung store")
        put("com.huawei.appmarket", "appgallery,app gallery")
        put("com.google.android.apps.docs", "google drive,drive")
        put("com.google.android.apps.tachyon", "google meet,meet,duo")
        put("com.google.android.apps.translate", "google translate,translate,الترجمه")
        put("com.google.android.apps.photos", "google photos,photos,gallery,الصور,المعرض")
        put("com.sec.android.gallery3d,com.miui.gallery,com.huawei.photos,com.android.gallery3d,com.coloros.gallery3d,com.oneplus.gallery,com.vivo.gallery,com.hihonor.photos", "gallery,photos,photo,الصور,المعرض,الاستوديو")
        put("com.google.android.calendar", "google calendar,calendar,التقويم")
        put("com.samsung.android.calendar,com.android.calendar,com.huawei.calendar,com.xiaomi.calendar,com.hihonor.calendar,com.coloros.calendar", "calendar,التقويم")
        put("com.google.android.deskclock,com.sec.android.app.clockpackage,com.android.deskclock,com.huawei.deskclock,com.coloros.alarmclock,com.hihonor.deskclock,com.oneplus.deskclock", "clock,alarm,alarm clock,الساعه,المنبه")
        put("com.google.android.apps.nbu.files,com.sec.android.app.myfiles,com.google.android.documentsui,com.android.documentsui,com.mi.android.globalFileexplorer,com.huawei.filemanager,com.huawei.hidisk,com.coloros.filemanager,com.hihonor.filemanager,com.android.fileexplorer", "files,file manager,my files,folder,الملفات,ملفاتي")
        put("com.android.settings", "settings,setting,الاعدادات,الضبط")
        put("com.google.android.calculator,com.sec.android.app.popupcalculator,com.miui.calculator,com.android.calculator2,com.huawei.calculator,com.coloros.calculator,com.hihonor.calculator", "calculator,calc,الحاسبه,الاله الحاسبه")
        put("com.google.android.keep", "keep,google keep,notes,note,الملاحظات")
        put("com.samsung.android.app.notes,com.miui.notes,com.huawei.notepad,com.example.android.notepad,com.coloros.note,com.hihonor.notepad", "notes,note,notepad,الملاحظات")
        put("com.sec.android.app.music,com.miui.player,com.huawei.music,com.android.mediacenter,com.hihonor.music", "music,الموسيقى")
        put("com.google.android.contacts,com.samsung.android.app.contacts,com.android.contacts,com.huawei.contacts,com.hihonor.contacts", "contacts,contact,people,جهات الاتصال,الاسماء")
        put("com.google.android.dialer,com.samsung.android.dialer,com.android.dialer", "phone,dialer,call,الهاتف,الاتصال")
        put("com.google.android.apps.messaging,com.samsung.android.messaging,com.android.mms,com.android.messaging", "messages,message,messaging,sms,الرسائل")
        put("com.google.android.GoogleCamera,com.sec.android.app.camera,com.android.camera,com.android.camera2,com.huawei.camera,com.oplus.camera,com.hihonor.camera", "camera,cam,الكاميرا")
        put("com.google.android.apps.recorder,com.sec.android.app.voicenote,com.android.soundrecorder,com.huawei.soundrecorder,com.coloros.soundrecorder", "recorder,voice recorder,sound recorder,المسجل")
        put("com.google.android.apps.weather,com.sec.android.daemonapp,com.miui.weather2,com.huawei.android.totemweather", "weather,الطقس")
        put("com.samsung.android.spay,com.google.android.apps.walletnfcrel", "wallet,pay,المحفظه")
        put("com.sec.android.app.shealth", "samsung health,health,الصحه")
    }

    private val noise = setOf("icons8", "icon", "icons", "ic", "logo", "app", "png", "svg", "launcher", "round", "foreground",
        "2x", "3x", "xxhdpi", "xxxhdpi", "xhdpi", "hdpi", "ios", "android", "copy", "new", "color", "ايقونه", "شعار", "تطبيق")

    fun norm(s: String) = s.lowercase().map {
        when (it) { 'أ', 'إ', 'آ' -> 'ا'; 'ة' -> 'ه'; 'ى' -> 'ي'; else -> it }
    }.filter { it.isLetterOrDigit() }.joinToString("")

    /** يقسم اسم الملف كلمات ويشيل الزوايد (الأرقام وكلمة icon وغيرها) */
    fun words(s: String): List<String> {
        val sp = s.replace(Regex("([a-z])([A-Z])"), "$1 $2").lowercase()
        val all = sp.split(Regex("[^\\p{L}\\p{N}]+")).map { norm(it) }.filter { it.isNotEmpty() }
        val w = all.filter { it !in noise && !it.all { c -> c.isDigit() } }
        return w.ifEmpty { all }
    }

    fun of(pkg: String, label: String): List<String> {
        val l = norm(label)
        return ((byPkg[pkg] ?: emptyList()) + l).filter { it.isNotEmpty() }.distinct()
    }

    /** 0..100 */
    fun score(words: List<String>, names: List<String>): Int {
        val whole = words.joinToString("")
        var best = 0
        for ((i, n) in names.withIndex()) {
            if (whole == n) return 100 - minOf(i, 9)
            if (n.length < 4) continue
            for (a in words.indices) {
                var s = ""
                for (b in a until words.size) {
                    s += words[b]
                    if (s.length > n.length) break
                    if (s == n) best = maxOf(best, 80 * n.length / whole.length)
                }
            }
        }
        return if (best >= 40) best else 0
    }
}
