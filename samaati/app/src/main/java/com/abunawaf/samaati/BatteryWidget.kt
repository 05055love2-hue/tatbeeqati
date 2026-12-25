package com.abunawaf.samaati

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** ويدجت الشحن بنفس الشكل اللي اختاره المستخدم */
class BatteryWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = draw(c, m, ids)

    companion object {
        private var shown = ""
        fun refresh(c: Context, force: Boolean = false) {
            val m = AppWidgetManager.getInstance(c) ?: return
            val ids = m.getAppWidgetIds(ComponentName(c, BatteryWidget::class.java)); if (ids.isEmpty()) return
            val key = "${Store.last()?.copy(inCase = false)}|${State.look}|${State.tint}|${State.label}|${c.night}|${Store.lastAt / 300_000}"
            if (!force && key == shown) return
            shown = key; runCatching { draw(c, m, ids) }
        }
        private fun draw(c: Context, m: AppWidgetManager, ids: IntArray) {
            val p = Store.last(); val w = 660
            val v = PodsView(c).apply { pods = p; if (p != null) still() }
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), 0); v.layout(0, 0, v.measuredWidth, v.measuredHeight)
            val b = Bitmap.createBitmap(v.measuredWidth, v.measuredHeight, Bitmap.Config.ARGB_8888); v.draw(Canvas(b))
            val r = RemoteViews(c.packageName, R.layout.widget)
            r.setImageViewBitmap(R.id.art, b); r.setContentDescription(R.id.art, p?.line() ?: "ما فيه قراءة")
            r.setTextViewText(R.id.time, if (p == null) "افتح علبة السماعة" else "آخر قراءة " + SimpleDateFormat("h:mm a", Locale("ar", "SA", "")).format(Date(Store.lastAt)).let(::latin))
            r.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            m.updateAppWidget(ids, r)
        }
        fun pin(c: Context): Boolean {
            val m = AppWidgetManager.getInstance(c)
            return m != null && m.isRequestPinAppWidgetSupported && runCatching { m.requestPinAppWidget(ComponentName(c, BatteryWidget::class.java), null, null) }.getOrDefault(false)
        }
    }
}
/** أرقام 123 بدل ١٢٣ عشان تطابق باقي التطبيق */
fun latin(s: String) = s.map { if (it in '٠'..'٩') '0' + (it - '٠') else it }.joinToString("")
