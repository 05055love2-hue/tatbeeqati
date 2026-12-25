package com.abunawaf.samaati

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/** اختيار شكل السماعة ولونها. الاختيار ينحفظ على طول ويطلع في النافذة */
class LooksActivity : Activity() {
    private lateinit var hero: PodsView
    private val cells = ArrayList<Pair<Look, LinearLayout>>()
    private val dots = ArrayList<Pair<Tint, View>>()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !night; isAppearanceLightNavigationBars = !night }
        hero = PodsView(this).apply { bare = true }
        val colors = row { setPadding(dp(8), dp(4), dp(8), dp(4)) }
        Look.tints.forEach { t ->
            val d = View(this).apply { contentDescription = "لون ${t.name}"; setOnClickListener { State.tint = t.id; mark(); cells.forEach { c -> c.second.getChildAt(0).invalidate() }; hero.replay() } }
            dots += t to d; colors.addView(d, gap(4, 0, 4, 0, dp(44), dp(44)))
        }
        val grid = col()
        Look.all.chunked(3).forEach { r ->
            grid.addView(row {
                r.forEach { l ->
                    val cell = col {
                        gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(6), dp(10), dp(6), dp(10)); contentDescription = "شكل ${l.name}"
                        addView(PodsView(context).apply { bare = true; look = l; still(); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, lp(MP, WC))
                        addView(text(l.name, 14f, ink, true).apply { gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_GRAVITY; maxLines = 1 }, lp(MP, WC))
                        setOnClickListener { State.look = l.id; mark(); hero.replay() }
                    }
                    cells += l to cell; addView(cell, lp(0, WC, 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
                }
                repeat(3 - r.size) { addView(View(context), lp(0, 1, 1f).apply { setMargins(dp(4), 0, dp(4), 0) }) }
            }, lp(MP, WC))
        }
        val top = col {
            addView(row {
                addView(text("شكل السماعة", 24f, ink, true), lp(0, WC, 1f))
                addView(button("تم", false) { finish() }, lp(WC, WC))
            }, gap(4, 10, 4, 8))
            addView(FrameLayout(context).apply { background = box(card, 28); addView(hero, FrameLayout.LayoutParams(dp(270), WC, Gravity.CENTER)); setPadding(0, dp(8), 0, dp(4)) }, lp(MP, WC))
            addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; layoutDirection = View.LAYOUT_DIRECTION_RTL; addView(colors) }, gap(0, 8, 0, 6))
        }
        val list = ScrollView(this).apply { addView(grid); isVerticalScrollBarEnabled = false; clipToPadding = false }
        val page = col { addView(top, lp(MP, WC)); addView(list, lp(MP, 0, 1f)) }
        ViewCompat.setOnApplyWindowInsetsListener(page) { v, i ->
            val x = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(x.left + dp(14), x.top, x.right + dp(14), 0); list.setPadding(0, 0, 0, x.bottom + dp(12)); i
        }
        setContentView(page); mark(); hero.replay()
    }

    private fun mark() {
        cells.forEach { (l, v) ->
            val on = l == Look.now; v.isSelected = on
            v.background = GradientDrawable().apply { setColor(card); cornerRadius = dp(20).toFloat(); if (on) setStroke(dp(3), accent) }
        }
        dots.forEach { (t, v) ->
            val on = t == Look.tint; v.isSelected = on
            v.background = android.graphics.drawable.InsetDrawable(GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(t.c[0], t.c[1])).apply {
                shape = GradientDrawable.OVAL; setStroke(dp(if (on) 3 else 1), if (on) accent else 0x33889994)
            }, dp(if (on) 2 else 6))
        }
    }
}
