package com.abunawaf.icons

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

const val INK = 0xFF141C2B.toInt()
const val SOFT = 0xFF5B6780.toInt()
const val BLUE = 0xFF2540E0.toInt()
const val GROUND = 0xFFE8EDF4.toInt()
const val MANGO = 0xFFFFB31A.toInt()
const val MP = ViewGroup.LayoutParams.MATCH_PARENT
const val WC = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.dp(v: Number) = (v.toFloat() * resources.displayMetrics.density + .5f).toInt()
fun Context.toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

fun Context.box(color: Int, r: Number, press: Boolean = false, line: Int = 0) = GradientDrawable().apply {
    setColor(color); cornerRadius = dp(r).toFloat(); if (line != 0) setStroke(dp(2), line)
}.let { if (press) RippleDrawable(ColorStateList.valueOf(0x22000000), it, null) else it }

fun Context.text(s: CharSequence, size: Float, color: Int = INK, bold: Boolean = false) = TextView(this).apply {
    text = s; textSize = size; setTextColor(color)
    if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    textAlignment = View.TEXT_ALIGNMENT_VIEW_START
}

fun Context.button(s: String, main: Boolean, tap: () -> Unit) = text(s, 16f, if (main) Color.WHITE else BLUE, true).apply {
    gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_GRAVITY
    background = box(if (main) BLUE else 0xFFDDE3FF.toInt(), 16, true)
    setPadding(dp(14), dp(14), dp(14), dp(14)); minHeight = dp(52)
    setOnClickListener { tap() }
}

fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
fun Context.gap(l: Int, t: Int, r: Int, b: Int, w: Int = MP, h: Int = WC) = LinearLayout.LayoutParams(w, h).apply { setMargins(dp(l), dp(t), dp(r), dp(b)) }
fun Context.col(b: LinearLayout.() -> Unit = {}) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; b() }
fun Context.row(b: LinearLayout.() -> Unit = {}) = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; b() }

fun Context.field(hint: String, on: (String) -> Unit) = EditText(this).apply {
    this.hint = hint; textSize = 16f; setTextColor(INK); setHintTextColor(SOFT); setSingleLine()
    background = box(Color.WHITE, 14); setPadding(dp(14), dp(11), dp(14), dp(11))
    textDirection = View.TEXT_DIRECTION_ANY_RTL; textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun afterTextChanged(s: Editable?) = on(s.toString())
    })
}

/** أيقونة وتحتها اسم */
class Cell(c: Context, size: Int, ink: Int, shadow: Boolean = false) : LinearLayout(c) {
    val img = ImageView(c)
    val name = c.text("", 12f, ink).apply {
        gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        if (shadow) setShadowLayer(6f, 0f, 1f, 0xB0000000.toInt())
    }
    init {
        orientation = VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
        setPadding(c.dp(3), c.dp(8), c.dp(3), c.dp(8))
        addView(img, LayoutParams(c.dp(size), c.dp(size)))
        addView(name, LayoutParams(MP, WC).apply { topMargin = c.dp(5) })
    }
}

class Holder(v: View) : RecyclerView.ViewHolder(v)

class Grid<T>(private val make: () -> View, private val bind: (View, T) -> Unit) : RecyclerView.Adapter<Holder>() {
    var data: List<T> = emptyList(); set(v) { field = v; notifyDataSetChanged() }
    override fun getItemCount() = data.size
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = Holder(make().apply { layoutParams = RecyclerView.LayoutParams(MP, WC) })
    override fun onBindViewHolder(h: Holder, i: Int) = bind(h.itemView, data[i])
}

fun <T> Context.grid(cols: Int, a: Grid<T>) = RecyclerView(this).apply {
    layoutManager = GridLayoutManager(context, cols); adapter = a; itemAnimator = null
    layoutDirection = View.LAYOUT_DIRECTION_RTL; clipToPadding = false
}

/** ورقة تطلع من تحت */
class Sheet(private val act: Activity, private val tall: Boolean = false, val fill: LinearLayout.(Sheet) -> Unit) : Dialog(act, android.R.style.Theme_Material_Light_NoActionBar) {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val w = window!!
        w.setBackgroundDrawable(ColorDrawable(0x73101828))
        w.setLayout(MP, MP)
        w.setWindowAnimations(android.R.style.Animation_InputMethod)
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        WindowCompat.setDecorFitsSystemWindows(w, false)
        w.statusBarColor = 0; w.navigationBarColor = 0
        val body = act.col {
            background = GradientDrawable().apply { setColor(GROUND); val r = act.dp(26).toFloat(); cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) }
            isClickable = true
            setPadding(act.dp(18), act.dp(20), act.dp(18), act.dp(18))
            fill(this@Sheet)
        }
        val root = FrameLayout(act).apply { setOnClickListener { dismiss() } }
        val holder: View = if (tall) body else ScrollView(act).apply { addView(body); isVerticalScrollBarEnabled = false }
        root.addView(holder, FrameLayout.LayoutParams(MP, if (tall) MP else WC, Gravity.BOTTOM).apply { if (tall) topMargin = act.dp(56) })
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, i ->
            val s = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            val top = i.getInsets(WindowInsetsCompat.Type.systemBars()).top
            body.setPadding(act.dp(18), act.dp(20), act.dp(18), act.dp(18) + s.bottom)
            root.setPadding(0, top, 0, 0); i
        }
        setContentView(root)
    }
}

fun Activity.sheet(tall: Boolean = false, f: LinearLayout.(Sheet) -> Unit): Sheet = Sheet(this, tall, f).also { if (!isFinishing) it.show() }
