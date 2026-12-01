package org.totschnig.myexpenses.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.TableLayout
import android.widget.TableRow
import org.totschnig.myexpenses.R

/** Pairs compatible stacked rows without reparenting editor controls. */
class ArthvexaTemplateTable(context: Context, attrs: AttributeSet?) : TableLayout(context, attrs) {
    var templateLayout = false
        set(value) { if (field != value) { field = value; requestLayout() } }
    private data class Slot(val view: View, val x: Int, val y: Int)
    private val slots = mutableListOf<Slot>()
    private var customLayout = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        for (index in 0 until childCount) {
            (getChildAt(index) as? ArthvexaStackedRow)?.apply {
                pairedLabelHeight = 0
                pairedControlHeight = 0
                forceLayout()
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        slots.clear()
        val density = resources.displayMetrics.density
        val width = measuredWidth - paddingLeft - paddingRight
        customLayout = templateLayout
        if (!customLayout) return
        val grid = layoutDirection == View.LAYOUT_DIRECTION_LTR && resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && width >= 560 * density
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
            val pair = grid && a is ArthvexaStackedRow && b is ArthvexaStackedRow &&
                ((a.id == R.id.TitleRow && b.id == R.id.AccountRow) ||
                 (a.id == R.id.PayeeRow && b.id == R.id.CategoryRow))
            if (pair && b != null) {
                measureRow(a, half)
                measureRow(b, half)
                val first = a as ArthvexaStackedRow
                val second = b as ArthvexaStackedRow
                if (first.childCount == 2 && second.childCount == 2 &&
                    (0..1).all { first.getChildAt(it).visibility != View.GONE && second.getChildAt(it).visibility != View.GONE }) {
                    val labelHeight = maxOf(first.getChildAt(0).measuredHeight, second.getChildAt(0).measuredHeight)
                    val controlHeight = maxOf(first.getChildAt(1).measuredHeight, second.getChildAt(1).measuredHeight)
                    for (row in listOf(first, second)) {
                        row.pairedLabelHeight = labelHeight
                        row.pairedControlHeight = controlHeight
                        row.forceLayout()
                        measureRow(row, half)
                    }
                }
                y += maxOf(place(a, paddingLeft), place(b, paddingLeft + half + gap))
                i += 2
            } else {
                if (a is ArthvexaStackedRow || a is ArthvexaTemplateAmountRow) measureRow(a, width)
                y += place(a, paddingLeft)
                i++
            }
        }
        setMeasuredDimension(measuredWidth, View.resolveSize(y + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        if (!customLayout) { super.onLayout(changed, l, t, r, b); return }
        for (slot in slots) {
            val v = slot.view
            v.layout(slot.x, slot.y, slot.x + v.measuredWidth, slot.y + v.measuredHeight)
        }
    }
}

/** Preserve TableRow identity for TransferDelegate; only ordinary templates use
 * explicit single-child measurement, independent of TableLayout column widths. */
class ArthvexaTemplateAmountRow(context: Context, attrs: AttributeSet?) : TableRow(context, attrs) {
    private val explicitWidth: Boolean
        get() = (parent as? ArthvexaTemplateTable)?.templateLayout == true

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (!explicitWidth || View.MeasureSpec.getMode(widthMeasureSpec) != View.MeasureSpec.EXACTLY || childCount != 1) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        val child = getChildAt(0)
        val lp = child.layoutParams as ViewGroup.MarginLayoutParams
        val width = View.MeasureSpec.getSize(widthMeasureSpec)
        val inner = (width - paddingLeft - paddingRight - lp.leftMargin - lp.rightMargin).coerceAtLeast(0)
        if (child.visibility != View.GONE) {
            child.measure(View.MeasureSpec.makeMeasureSpec(inner, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        }
        val height = paddingTop + paddingBottom +
            (if (child.visibility == View.GONE) 0 else child.measuredHeight + lp.topMargin + lp.bottomMargin)
        setMeasuredDimension(width, View.resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        if (!explicitWidth || childCount != 1) {
            super.onLayout(changed, l, t, r, b)
            return
        }
        val child = getChildAt(0)
        if (child.visibility == View.GONE) return
        val lp = child.layoutParams as ViewGroup.MarginLayoutParams
        val x = paddingLeft + lp.leftMargin
        val y = paddingTop + lp.topMargin
        child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
    }
}
