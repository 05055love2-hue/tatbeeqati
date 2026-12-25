package com.abunawaf.icons

/** أسماء صور الأيقونات داخل الملفات والمجلدات (نفس طريقة لانشراتي: اسم الصورة، ولو كان عام مثل AppIcon ناخذ اسم مجلدها) */
object PicNames {
    private val ext = Regex("\\.(png|webp|jpe?g|svg|ico|icns|bmp|gif|heic|avif|app|icon|bundle|appiconset)$", RegexOption.IGNORE_CASE)
    private val size = Regex("@[23]x|~ipad|~iphone|\\d+(\\.\\d+)?x\\d+(\\.\\d+)?|[-_ ]?\\(\\d+\\)|[-_ ]\\d+$", RegexOption.IGNORE_CASE)
    private val word = Regex("app[-_ ]?icon|(?<![a-z])(icon|logo|large|small|dark|light|tinted|clear|default|any|ios|copy|image)(?![a-z])", RegexOption.IGNORE_CASE)
    private val edge = Regex("^[-_ .]+|[-_ .]+$")
    private val dotted = Regex("[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+){2,}")
    // مجلدات ما لها علاقة باسم التطبيق
    private val skip = Regex("(drawable|mipmap)([-_].*)?|res|assets?|png|svg|output|export|payload|contents|resources|images", RegexOption.IGNORE_CASE)

    private fun clean(s: String) = s.replace(ext, "").replace(size, "").replace(word, "").replace(edge, "")

    /** المستوى اللي فيه الاسم الحقيقي */
    private fun part(path: String): String? = path.split('/', '\\').reversed().firstOrNull { p ->
        val n = Names.norm(clean(p)); n.isNotEmpty() && !n.all { it.isDigit() } && !skip.matches(p)
    }

    /** أسماء الصورة، والأول هو الأساسي. فاضية لو كل الأسماء أرقام */
    fun of(path: String): List<String> {
        val c = clean(part(path) ?: return emptyList())
        return listOfNotNull(Names.norm(c), if (dotted.matches(c)) Names.norm(c.substringAfterLast('.')) else null).distinct()
    }

    /** الاسم جاي من الملف نفسه، مو من مجلده */
    fun byFile(path: String) = part(path) == path.replace('\\', '/').substringAfterLast('/')
    /** مجلد عام ما يعني شي (drawable-xxhdpi مثلاً) */
    fun plain(dir: String) = dir.isEmpty() || skip.matches(dir)

    fun show(path: String): String = part(path)?.let { p -> if (p == path.substringAfterLast('/')) p.replace(ext, "") else clean(p) }
        ?: path.substringAfterLast('/').replace(ext, "")

    fun dark(path: String) = path.lowercase().let { "dark" in it || "tinted" in it || Regex("(?<![a-z])clear(?![a-z])").containsMatchIn(it) }
}
