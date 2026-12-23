package com.abunawaf.ioslauncher

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/** كل اختيارات المستخدم، محفوظة في الجوال • برمجة أبو نواف */
object Prefs {
    private lateinit var sp: SharedPreferences
    var blur by mutableStateOf(45f)
    var clear by mutableStateOf(70f)
    var shine by mutableStateOf(60f)
    var bar by mutableStateOf("float")
    /** color الطقم الملوّن، glass زجاجية، own أيقونات التطبيقات الأصلية، pack حزمة من المتجر */
    var iconStyle by mutableStateOf("own")
    var pack by mutableStateOf("")
    var packName by mutableStateOf("")
    var wall by mutableStateOf("")
    val home = mutableStateListOf<String>()
    val dock = mutableStateListOf<String>()
    var ready = false
    private val counts = HashMap<String, Int>()
    var countsTick by mutableStateOf(0)

    fun load(c: Context) {
        if (::sp.isInitialized) return
        sp = c.getSharedPreferences("glass", Context.MODE_PRIVATE)
        blur = sp.getFloat("blur", 45f)
        clear = sp.getFloat("clear", 70f)
        shine = sp.getFloat("shine", 60f)
        bar = sp.getString("bar", "float")!!
        // من 1.0.8 الأيقونات الحقيقية هي الأساس: ننقل النسخ القديمة لها مرة وحدة، وبعدها يبقى اختيار المستخدم
        if (!sp.getBoolean("ownIcons", false)) sp.edit().putBoolean("ownIcons", true).putString("iconStyle", "own").apply()
        iconStyle = sp.getString("iconStyle", "own")!!
        pack = sp.getString("pack", "")!!
        packName = sp.getString("packName", "")!!
        wall = sp.getString("wall", "")!!
        ready = sp.getBoolean("ready", false)
        home.addAll(sp.getString("home", "")!!.split("\n").filter { it.isNotEmpty() })
        dock.addAll(sp.getString("dock", "")!!.split("\n").filter { it.isNotEmpty() })
        runCatching {
            val o = JSONObject(sp.getString("counts", "{}")!!)
            o.keys().forEach { counts[it] = o.getInt(it) }
        }
    }

    fun save() {
        sp.edit().putFloat("blur", blur).putFloat("clear", clear).putFloat("shine", shine)
            .putString("bar", bar).putString("iconStyle", iconStyle).putString("wall", wall)
            .putString("pack", pack).putString("packName", packName)
            .putBoolean("ready", ready)
            .putString("home", home.joinToString("\n")).putString("dock", dock.joinToString("\n")).apply()
    }

    fun count(id: String) = counts[id] ?: 0

    fun opened(id: String) {
        counts[id] = count(id) + 1
        countsTick++
        sp.edit().putString("counts", JSONObject(counts as Map<*, *>).toString()).apply()
    }

    var lastCheck: Long
        get() = sp.getLong("lastCheck", 0)
        set(v) { sp.edit().putLong("lastCheck", v).apply() }
}
