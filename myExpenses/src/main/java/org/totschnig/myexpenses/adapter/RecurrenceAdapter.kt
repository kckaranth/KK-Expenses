package org.totschnig.myexpenses.adapter

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import org.totschnig.myexpenses.db2.entities.Recurrence
import org.totschnig.myexpenses.R

class RecurrenceAdapter(context: Context?) : ArrayAdapter<Recurrence?>(context!!, android.R.layout.simple_spinner_item,
        arrayOf(Recurrence.NONE, Recurrence.ONETIME, Recurrence.DAILY, Recurrence.WEEKLY, Recurrence.MONTHLY, Recurrence.YEARLY, Recurrence.CUSTOM)) {
    private fun displayLabel(position: Int): String =
        if (getItem(position) == Recurrence.NONE) context.getString(R.string.arthvexa_no_schedule)
        else getItem(position)!!.label(context)

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val result = super.getView(position, convertView, parent)
        (result as TextView).text = displayLabel(position)
        result.gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
        return result
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        val result = super.getDropDownView(position, convertView, parent)
        (result as TextView).text = displayLabel(position)
        return result
    }

    init {
        setDropDownViewResource(androidx.appcompat.R.layout.support_simple_spinner_dropdown_item)
    }
}