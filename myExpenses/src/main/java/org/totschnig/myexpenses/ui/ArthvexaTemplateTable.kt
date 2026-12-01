package org.totschnig.myexpenses.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.TableLayout
import org.totschnig.myexpenses.R

/** Pairs compatible stacked rows without reparenting editor controls. */
class ArthvexaTemplateTable(context: Context, attrs: AttributeSet?) : TableLayout(context, attrs) {
    var templateLayout = false
        set(value) { if (field != value) { field = value; requestLayout() } }
    private data class Slot(val view: View, val x: Int, val y: Int)
    private val slots = mutableListOf<Slot>()
    private var grid = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        slots.clear()
        val density = resources.displayMetrics.density
        val width = measuredWidth - paddingLeft - paddingRight
        grid = templateLayout && layoutDirection == View.LAYOUT_DIRECTION_LTR && resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && width >= 560 * density
        if (!grid) return
        val gap = (12 * density).toInt()
        val half = (width - gap) / 2
        val visible = (0 until childCount).map { getChildAt(it) }.filter { it.visibility != View.GONE }
        var y = paddingTop
        var i = 0
        fun measureRow(row: View, w: Int) {
            val lp = row.layoutParams as ViewGroup.MarginLayoutParams
            row.measure(View.MeasureSpec.makeMeasureSpec((w - lp.leftMargin - lp.rightMargin).coerceAtLeast(0), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        }
        fun place(row: View, x: Int): Int {
            val lp = row.layoutParams as ViewGroup.MarginLayoutParams
            slots.add(Slot(row, x + lp.leftMargin, y + lp.topMargin))
            return row.measuredHeight + lp.topMargin + lp.bottomMargin
        }
        while (i < visible.size) {
            val a = visible[i]
            val b = visible.getOrNull(i + 1)
            val pair = a is ArthvexaStackedRow && b is ArthvexaStackedRow &&
                ((a.id == R.id.TitleRow && b.id == R.id.AccountRow) ||
                 (a.id == R.id.PayeeRow && b.id == R.id.CategoryRow))
            if (pair && b != null) {
                measureRow(a, half)
                measureRow(b, half)
                y += maxOf(place(a, paddingLeft), place(b, paddingLeft + half + gap))
                i += 2
            } else {
                y += place(a, paddingLeft)
                i++
            }
        }
        setMeasuredDimension(measuredWidth, View.resolveSize(y + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        if (!grid) { super.onLayout(changed, l, t, r, b); return }
        for (slot in slots) {
            val v = slot.view
            v.layout(slot.x, slot.y, slot.x + v.measuredWidth, slot.y + v.measuredHeight)
        }
    }
}
