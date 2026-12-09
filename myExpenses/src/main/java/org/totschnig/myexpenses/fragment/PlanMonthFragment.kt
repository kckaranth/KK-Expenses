package org.totschnig.myexpenses.fragment

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.provider.CalendarContract
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.Toolbar
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.loader.app.LoaderManager
import androidx.loader.content.CursorLoader
import androidx.loader.content.Loader
import com.evernote.android.state.State
import com.evernote.android.state.StateSaver
import com.roomorama.caldroid.CaldroidFragment
import com.roomorama.caldroid.CaldroidGridAdapter
import com.roomorama.caldroid.CaldroidListener
import com.roomorama.caldroid.CalendarHelper
import com.roomorama.caldroid.CellView
import hirondelle.date4j.DateTime
import org.totschnig.myexpenses.R
import org.totschnig.myexpenses.activity.HELP_VARIANT_PLANS
import org.totschnig.myexpenses.activity.ProtectedFragmentActivity
import org.totschnig.myexpenses.dialog.OrphanedTransactionDialog
import org.totschnig.myexpenses.preference.PrefHandler
import org.totschnig.myexpenses.provider.CalendarProviderProxy
import org.totschnig.myexpenses.provider.KEY_COLOR
import org.totschnig.myexpenses.provider.KEY_INSTANCEID
import org.totschnig.myexpenses.provider.KEY_PLANID
import org.totschnig.myexpenses.provider.KEY_ROWID
import org.totschnig.myexpenses.provider.KEY_TEMPLATEID
import org.totschnig.myexpenses.provider.KEY_TRANSACTIONID
import org.totschnig.myexpenses.provider.TransactionProvider
import androidx.core.graphics.ColorUtils
import org.totschnig.myexpenses.util.Utils
import org.totschnig.myexpenses.util.ui.UiUtils
import org.totschnig.myexpenses.viewmodel.PlanInstanceInfo
import org.totschnig.myexpenses.viewmodel.data.PlanInstanceState
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

class PlanMonthFragment : CaldroidFragment(), LoaderManager.LoaderCallbacks<Cursor?> {
    private var mManager: LoaderManager? = null
    private var readOnly = false
    private var calendarPager: View? = null
    private var calendarWidthPx = 0

    private fun resizeCalendarPager(month: Int, year: Int) {
        val pager = calendarPager ?: return
        val first = java.util.Calendar.getInstance().apply { set(year, month - 1, 1) }
        val weekStart = requireArguments().getInt(START_DAY_OF_WEEK, java.util.Calendar.MONDAY)
        val offset = (first.get(java.util.Calendar.DAY_OF_WEEK) - weekStart + 7) % 7
        val weeks = (offset + first.getActualMaximum(java.util.Calendar.DAY_OF_MONTH) + 6) / 7
        val density = resources.displayMetrics.density
        // Cell height is explicit in the adapter. Reserve the complete grid plus
        // room for library padding; never shrink to a partially visible child.
        val rowHeight = calendarRowHeight()
        val height = weeks.coerceIn(4, 6) * rowHeight + kotlin.math.ceil(2 * density).toInt()
        if (pager.layoutParams.height != height) {
            pager.layoutParams = pager.layoutParams.apply { this.height = height }
            pager.requestLayout()
        }
    }

    private fun calendarRowHeight(): Int {
        val density = resources.displayMetrics.density
        val fontScale = resources.configuration.fontScale.coerceAtLeast(1f)
        return kotlin.math.ceil(34 * density * fontScale).toInt()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawable(android.graphics.Color.TRANSPARENT.toDrawable())
            setLayout(calendarWidthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun onDestroyView() {
        calendarPager = null
        super.onDestroyView()
    }
    lateinit var stateListDrawable: StateListDrawable

    @State
    var instance2TransactionMap = HashMap<Long, Long>()

    //caldroid fragment operates on Dates set to Midnight. We want to store the exact timestamp in order
    //create the transactions with the exact date provided by the calendar
    @State
    var dateTime2TimeStampMap = HashMap<DateTime, Long>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readOnly = requireArguments().getBoolean(KEY_READ_ONLY)
        StateSaver.restoreInstanceState(this, savedInstanceState)
        caldroidListener = object : CaldroidListener() {
            override fun onChangeMonth(month: Int, year: Int) {
                requireLoader(INSTANCES_CURSOR)
                resizeCalendarPager(month, year)
            }
        }
        setupStateListDrawable()
    }

    private fun setupStateListDrawable() {
        val accountColor = requireArguments().getInt(KEY_COLOR)
        stateListDrawable = StateListDrawable()
        val surfaceColor =
            UiUtils.getColor(requireContext(), com.google.android.material.R.attr.colorSurface)
        val todayDrawableResId = R.drawable.red_border
        val today = AppCompatResources.getDrawable(requireContext(), todayDrawableResId)!!
            .mutate() as GradientDrawable
        val todaySelected = AppCompatResources.getDrawable(requireContext(), todayDrawableResId)!!
            .mutate() as GradientDrawable
        todaySelected.setColor(accountColor)
        today.setColor(surfaceColor)
        val todayStroke = (2 * resources.displayMetrics.density).toInt().coerceAtLeast(1)
        today.setStroke(todayStroke, ResourcesCompat.getColor(resources, R.color.arthvexa_primary, null))
        todaySelected.setStroke(todayStroke, if (ColorUtils.calculateLuminance(accountColor or android.graphics.Color.BLACK) > 0.179) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        stateListDrawable.addState(
            intArrayOf(android.R.attr.state_activated),
            ResourcesCompat.getColor(resources, R.color.appDefault, null).toDrawable()
        )
        stateListDrawable.addState(
            intArrayOf(
                com.caldroid.R.attr.state_date_selected,
                com.caldroid.R.attr.state_date_today
            ),
            todaySelected
        )
        stateListDrawable.addState(
            intArrayOf(com.caldroid.R.attr.state_date_selected),
            accountColor.toDrawable()
        )
        stateListDrawable.addState(
            intArrayOf(com.caldroid.R.attr.state_date_today),
            today
        )
        stateListDrawable.addState(
            intArrayOf(com.caldroid.R.attr.state_date_prev_next_month),
            ResourcesCompat.getColor(
                resources,
                R.color.caldroid_state_date_prev_next_month,
                null
            ).toDrawable()
        )
        stateListDrawable.addState(
            intArrayOf(),
            surfaceColor.toDrawable()
        )
    }

    private fun requireLoader(loaderId: Int) {
        Utils.requireLoader(mManager, loaderId, null, this)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mManager = LoaderManager.getInstance(this)
        val view = super.onCreateView(inflater, container, savedInstanceState)
        val toolbar = view!!.findViewById<Toolbar>(com.caldroid.R.id.calendar_toolbar)
        toolbar.setOnMenuItemClickListener { item: MenuItem ->
            (requireActivity() as ProtectedFragmentActivity).dispatchCommand(
                item.itemId,
                HELP_VARIANT_PLANS
            )
            true
        }
        toolbar.setBackgroundColor(ResourcesCompat.getColor(resources, R.color.arthvexa_surface_container_low, null))
        toolbar.setTitleTextColor(ResourcesCompat.getColor(resources, R.color.arthvexa_on_surface, null))
        toolbar.inflateMenu(R.menu.help_with_icon)
        toolbar.title = requireArguments().getString(TOOLBAR_TITLE)
        requireLoader(INSTANCE_STATUS_CURSOR)
        val surface = ResourcesCompat.getColor(resources, R.color.arthvexa_surface_container_low, null)
        val foreground = ResourcesCompat.getColor(resources, R.color.arthvexa_on_surface, null)
        fun styleHeader(node: View) {
            if (node is android.widget.GridView) {
                node.setBackgroundColor(surface)
                node.verticalSpacing = 0
                node.horizontalSpacing = 0
                node.setPadding(0, 0, 0, 0)
                node.isVerticalScrollBarEnabled = false
                node.isHorizontalScrollBarEnabled = false
                node.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                    for (i in 0 until node.childCount) {
                        (node.getChildAt(i) as? TextView)?.apply {
                            setTextColor(foreground)
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                        }
                    }
                }
                return
            }
            if (node is android.widget.AdapterView<*>) {
                node.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                    for (i in 0 until node.childCount) {
                        (node.getChildAt(i) as? TextView)?.apply {
                            setTextColor(foreground)
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                        }
                    }
                }
                return
            }
            if (node is android.widget.AdapterView<*> || node.javaClass.name.contains("ViewPager") || node is Toolbar) return
            if (node is android.widget.ImageButton || node is android.widget.Button) return
            if (node is ViewGroup) {
                node.setBackgroundColor(surface)
                for (i in 0 until node.childCount) styleHeader(node.getChildAt(i))
            } else if (node is TextView && node !is android.widget.Button && !node.isClickable) {
                node.setTextColor(foreground)
                node.setBackgroundColor(surface)
                node.setTypeface(node.typeface, android.graphics.Typeface.BOLD)
            }
        }
        styleHeader(view)
        view.background = GradientDrawable().apply {
            setColor(surface)
            cornerRadius = 16 * resources.displayMetrics.density
        }
        view.clipToOutline = true
        val legend = TextView(requireContext()).apply {
            text = "… ${getString(R.string.plan_instance_state_open)}   ✓ ${getString(R.string.plan_instance_state_applied)}   × ${getString(R.string.plan_instance_state_cancelled)}\n${getString(R.string.arthvexa_calendar_date_legend)}"
            setTextColor(foreground)
            val styled = android.text.SpannableString(text)
            val firstLineEnd = text.indexOf('\n').let { if (it < 0) text.length else it }
            styled.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, firstLineEnd, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text = styled
            textSize = 12f
            gravity = android.view.Gravity.CENTER
            val pad = (4 * resources.displayMetrics.density).toInt()
            includeFontPadding = false
            setPadding(pad, pad, pad, pad)
        }
        // Caldroid's pager needs a finite height even when its parent scrolls.
        // Keep the original calendar hierarchy and its listeners intact.
        val density = resources.displayMetrics.density
        val landscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val calendarWidth = (minOf(if (landscape) 380 else 320, resources.configuration.screenWidthDp - 32).coerceAtLeast(1) * density).toInt()
        calendarWidthPx = calendarWidth
        fun boundPager(node: View) {
            if (node is android.widget.GridView) {
                node.setBackgroundColor(surface)
                node.verticalSpacing = 0
                node.horizontalSpacing = 0
                node.setPadding(0, 0, 0, 0)
            }
            if (node.javaClass.name.contains("ViewPager")) {
                calendarPager = node
                node.layoutParams = node.layoutParams.apply {
                    height = 6 * ((calendarWidth + 6) / 7) + (8 * density).toInt()
                    if (this is android.widget.LinearLayout.LayoutParams) weight = 0f
                }
                return
            }
            if (node is ViewGroup) for (i in 0 until node.childCount) boundPager(node.getChildAt(i))
        }
        boundPager(view)
        resizeCalendarPager(month, year)
        toolbar.minimumHeight = (40 * density).toInt()
        toolbar.layoutParams = toolbar.layoutParams.apply { height = (40 * density).toInt() }
        val content = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(surface)
                cornerRadius = 16 * resources.displayMetrics.density
            }
            clipToOutline = true
            addView(view, android.widget.LinearLayout.LayoutParams(-1, -2))
        }
        val scroll = android.widget.ScrollView(requireContext()).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isNestedScrollingEnabled = true
            isVerticalScrollBarEnabled = true
            addView(content, android.widget.FrameLayout.LayoutParams(-1, -2))
        }
        return android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(calendarWidth, -2)
            background = GradientDrawable().apply {
                setColor(surface)
                cornerRadius = 16 * density
            }
            clipToOutline = true
            // Measure against the dialog window constraint; the calendar scrolls
            // when necessary while the legend retains its measured height.
            addView(scroll, android.widget.LinearLayout.LayoutParams(-1, -2, 1f))
            addView(legend, android.widget.LinearLayout.LayoutParams(-1, -2))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        StateSaver.saveInstanceState(this, outState)
    }

    override fun getNewDatesGridAdapter(month: Int, year: Int): CaldroidGridAdapter {
        return CaldroidCustomAdapter(activity, month, year, getCaldroidData(), extraData)
    }

    override fun onCreateLoader(id: Int, args: Bundle?): Loader<Cursor?> {
        when (id) {
            INSTANCES_CURSOR -> {
                // Construct the query with the desired date range.
                val builder = CalendarProviderProxy.INSTANCES_URI.buildUpon()
                val startOfMonth = DateTime(year, month, 1, 0, 0, 0, 0)
                val start = startOfMonth.minusDays(7)
                    .getMilliseconds(TimeZone.getDefault())
                val end = startOfMonth.endOfMonth.plusDays(7)
                    .getMilliseconds(TimeZone.getDefault())
                ContentUris.appendId(builder, start)
                ContentUris.appendId(builder, end)
                return CursorLoader(
                    requireActivity(),
                    builder.build(),
                    null, String.format(
                        Locale.US, CalendarContract.Instances.EVENT_ID + " = %d",
                        requireArguments().getLong(KEY_PLANID)
                    ),
                    null,
                    null
                )
            }

            INSTANCE_STATUS_CURSOR -> return CursorLoader(
                requireActivity(),
                TransactionProvider.PLAN_INSTANCE_STATUS_URI, arrayOf(
                    KEY_TEMPLATEID,
                    KEY_INSTANCEID,
                    KEY_TRANSACTIONID
                ),
                "$KEY_TEMPLATEID = ?", arrayOf(templateId.toString()),
                null
            )
        }
        throw IllegalArgumentException()
    }

    private val templateId: Long
        get() = requireArguments().getLong(KEY_ROWID)

    override fun onLoadFinished(loader: Loader<Cursor?>, data: Cursor?) {
        if (data == null) {
            return
        }
        when (loader.id) {
            INSTANCES_CURSOR -> {
                val calendar = Calendar.getInstance()
                data.moveToFirst()
                clearSelectedDates()
                dateTime2TimeStampMap.clear()
                while (!data.isAfterLast) {
                    val timeInMillis = data.getLong(
                        data.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                    )
                    calendar.timeInMillis = timeInMillis
                    val dateTime = CalendarHelper.convertDateToDateTime(calendar.time)
                    selectedDates.add(dateTime)
                    dateTime2TimeStampMap[dateTime] = timeInMillis
                    data.moveToNext()
                }
                refreshView()
            }

            INSTANCE_STATUS_CURSOR -> {
                data.moveToFirst()
                instance2TransactionMap.clear()
                while (!data.isAfterLast) {
                    instance2TransactionMap[data.getLong(
                        data.getColumnIndexOrThrow(
                            KEY_INSTANCEID
                        )
                    )] =
                        data.getLong(data.getColumnIndexOrThrow(KEY_TRANSACTIONID))
                    data.moveToNext()
                }
                refreshView()
            }
        }
    }

    override fun onLoaderReset(loader: Loader<Cursor?>) {}

    private fun getState(id: Long): PlanInstanceState {
        val transactionId = instance2TransactionMap[id]
        return if (transactionId == null) {
            PlanInstanceState.OPEN
        } else if (transactionId != 0L) {
            PlanInstanceState.APPLIED
        } else {
            PlanInstanceState.CANCELLED
        }
    }

    private inner class CaldroidCustomAdapter(
        context: Context?, private val displayedMonth: Int, year: Int,
        caldroidData: Map<String?, Any?>?,
        extraData: Map<String?, Any?>?
    ) : CaldroidGridAdapter(
        context, displayedMonth, year, caldroidData,
        extraData
    ) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            //noinspection InflateParams
            val frameLayout = (convertView ?: localInflater.inflate(R.layout.plan_calendar_cell, null)) as CellView

            (parent as? android.widget.GridView)?.let { grid ->
                if (grid.verticalSpacing != 0) grid.verticalSpacing = 0
                if (grid.horizontalSpacing != 0) grid.horizontalSpacing = 0
                grid.isVerticalScrollBarEnabled = false
                grid.isHorizontalScrollBarEnabled = false
                grid.setBackgroundColor(ResourcesCompat.getColor(resources, R.color.arthvexa_surface_container_low, null))
            }
            val state = frameLayout.findViewById<ImageView>(R.id.state)
            val text = frameLayout.findViewById<TextView>(R.id.calendar_tv)
            customizeCell(position, frameLayout, text)
            frameLayout.layoutParams = android.widget.AbsListView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, calendarRowHeight()
            )
            val dateTime = datetimeList[position]
            // The middle cell always belongs to the represented month, even when
            // Caldroid reuses an adapter for a different page.
            val adjacentMonth = dateTime.month != datetimeList[datetimeList.size / 2].month
            val calculateId = CalendarProviderProxy.calculateId(dateTime)
            val planInstanceState = getState(calculateId)
            val accountColor = requireArguments().getInt(KEY_COLOR) or android.graphics.Color.BLACK
            val today = CalendarHelper.convertDateToDateTime(java.util.Date())
            val overdue = planInstanceState == PlanInstanceState.OPEN && dateTime.lt(today)
            val surface = ResourcesCompat.getColor(resources, R.color.arthvexa_surface_container_low, null)
            val accent = when {
                overdue -> android.graphics.Color.rgb(210, 90, 75)
                planInstanceState == PlanInstanceState.CANCELLED -> ResourcesCompat.getColor(resources, R.color.arthvexa_on_surface, null)
                else -> accountColor
            }
            val strength = when (planInstanceState) {
                PlanInstanceState.APPLIED -> 0.46f
                PlanInstanceState.CANCELLED -> 0.12f
                PlanInstanceState.OPEN -> if (overdue) 0.24f else 0.28f
            }
            val cellColor = ColorUtils.blendARGB(surface, accent, if (adjacentMonth) strength * 0.65f else strength)
            val foreground = if (ColorUtils.calculateLuminance(cellColor) > 0.179) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            val themeResId = if (foreground == android.graphics.Color.BLACK) R.style.LightBackground else R.style.DarkBackground
            val occurrence = selectedDates.contains(dateTime)
            val applied = occurrence && planInstanceState == PlanInstanceState.APPLIED
            val style = when {
                applied && adjacentMonth -> android.graphics.Typeface.BOLD_ITALIC
                applied -> android.graphics.Typeface.BOLD
                adjacentMonth -> android.graphics.Typeface.ITALIC
                else -> android.graphics.Typeface.NORMAL
            }
            text.typeface = android.graphics.Typeface.create("sans-serif", style)
            text.paint.isFakeBoldText = false
            text.paint.textSkewX = 0f
            text.paintFlags = text.paintFlags and (android.graphics.Paint.STRIKE_THRU_TEXT_FLAG or android.graphics.Paint.UNDERLINE_TEXT_FLAG).inv()
            state.clearColorFilter()
            state.setImageDrawable(null)
            state.visibility = View.GONE
            frameLayout.setOnLongClickListener(null)
            frameLayout.isLongClickable = false
            text.translationX = 0f
            text.translationY = 0f
            state.alpha = 1f
            frameLayout.setOnClickListener(null)
            val neutralForeground = ResourcesCompat.getColor(resources, R.color.arthvexa_on_surface, null)
            val neutralOutline = ResourcesCompat.getColor(resources, R.color.arthvexa_outline_variant, null)
            val density = resources.displayMetrics.density
            val neutral = GradientDrawable().apply {
                setColor(surface)
                cornerRadius = 6 * density
                setStroke((density * if (dateTime == today) 2 else 1).toInt().coerceAtLeast(1),
                    if (dateTime == today) neutralForeground else neutralOutline)
            }
            frameLayout.background = android.graphics.drawable.InsetDrawable(neutral, density.toInt().coerceAtLeast(1))
            text.setTextColor(neutralForeground)
            val transactionId = instance2TransactionMap[calculateId]
            if (selectedDates.contains(dateTime)) {
                val rounded = GradientDrawable().apply {
                    setColor(cellColor)
                    cornerRadius = 6 * density
                    setStroke((density * if (dateTime == today) 2 else 1).toInt().coerceAtLeast(1),
                        if (dateTime == today) foreground else accent)
                }
                frameLayout.background = android.graphics.drawable.InsetDrawable(rounded, density.toInt().coerceAtLeast(1))
                state.visibility = View.VISIBLE
                text.translationX = -2 * density
                text.translationY = -2 * density
                when (planInstanceState) {
                    PlanInstanceState.OPEN -> {
                        state.setImageBitmap(
                            UiUtils.getTintedBitmapForTheme(
                                context,
                                R.drawable.ic_stat_open,
                                themeResId
                            )
                        )
                        frameLayout.contentDescription =
                            getString(R.string.plan_instance_state_open)
                    }

                    PlanInstanceState.APPLIED -> {
                        state.setImageBitmap(
                            UiUtils.getTintedBitmapForTheme(
                                context,
                                R.drawable.ic_stat_applied,
                                themeResId
                            )
                        )
                        frameLayout.contentDescription =
                            getString(R.string.plan_instance_state_applied)
                    }

                    PlanInstanceState.CANCELLED -> {
                        state.setImageBitmap(
                            UiUtils.getTintedBitmapForTheme(
                                context,
                                R.drawable.ic_stat_cancelled,
                                themeResId
                            )
                        )
                        frameLayout.contentDescription =
                            getString(R.string.plan_instance_state_cancelled)
                    }
                }
                text.setTextColor(foreground)
                when (planInstanceState) {
                    PlanInstanceState.APPLIED -> Unit
                    PlanInstanceState.CANCELLED -> text.paintFlags = text.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                    PlanInstanceState.OPEN -> {
                        if (overdue) text.paintFlags = text.paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
                    }
                }
                state.setColorFilter(foreground)
                val occurrenceTimestamp = dateTime2TimeStampMap[dateTime]
                if (!readOnly && occurrenceTimestamp != null) {
                    val templatesList = requireParentFragment() as TemplatesList
                    templatesList.configureOnClickPopup(
                        frameLayout,
                        PlanInstanceInfo(
                            templateId,
                            calculateId,
                            occurrenceTimestamp,
                            transactionId,
                            planInstanceState
                        ), null, null
                    )
                }
            } else if (planInstanceState === PlanInstanceState.APPLIED) {
                state.visibility = View.VISIBLE
                text.translationX = -2 * density
                text.translationY = -2 * density
                state.setImageResource(R.drawable.ic_warning)
                if (!readOnly) {
                    frameLayout.setOnClickListener {
                        val relinkCandidate = selectedDates.map {
                            it to CalendarProviderProxy.calculateId(it)
                        }
                            .filter { getState(it.second) == PlanInstanceState.OPEN }
                            .minByOrNull { abs(it.first.day - dateTime.day) }?.let {
                                PlanInstanceInfo(
                                    templateId,
                                    it.second,
                                    dateTime2TimeStampMap[it.first],
                                    transactionId,
                                    PlanInstanceState.OPEN
                                )
                            }
                        OrphanedTransactionDialog.newInstance(transactionId!!, relinkCandidate)
                            .show(requireActivity().supportFragmentManager, "ORPHANED_TRANSACTIONS")
                    }
                }
            } else {
                state.visibility = View.GONE
                frameLayout.setOnClickListener(null)
            }
            frameLayout.contentDescription = java.text.DateFormat.getDateInstance(java.text.DateFormat.FULL).format(
                java.util.Calendar.getInstance().apply { set(dateTime.year, dateTime.month - 1, dateTime.day) }.time
            ) + (if (dateTime == today) ", " + getString(R.string.arthvexa_calendar_today) else "") +
                (if (adjacentMonth) ", " + getString(R.string.arthvexa_calendar_adjacent_month) else "") +
                if (selectedDates.contains(dateTime)) ", " + when (planInstanceState) {
                    PlanInstanceState.OPEN -> getString(if (overdue) R.string.arthvexa_calendar_overdue else R.string.plan_instance_state_open)
                    PlanInstanceState.APPLIED -> getString(R.string.plan_instance_state_applied)
                    PlanInstanceState.CANCELLED -> getString(R.string.plan_instance_state_cancelled)
                } else if (planInstanceState == PlanInstanceState.APPLIED) ", " + getString(R.string.arthvexa_calendar_orphan) else ", " + getString(R.string.arthvexa_calendar_no_occurrence)
            frameLayout.isClickable = frameLayout.hasOnClickListeners()
            frameLayout.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            return frameLayout
        }

        override fun resetCustomResources(cellView: View, tv: TextView) {
            cellView.background = stateListDrawable.mutate().constantState!!.newDrawable()
            tv.setTextColor(defaultTextColorRes)
        }

        override fun isEnabled(position: Int): Boolean {
            return selectedDates.contains(datetimeList[position])
        }
    }

    companion object {
        private const val TOOLBAR_TITLE = "toolbarTitle"
        private const val KEY_READ_ONLY = "readOnly"
        const val INSTANCES_CURSOR = 1
        const val INSTANCE_STATUS_CURSOR = 2
        fun newInstance(
            title: String?,
            templateId: Long,
            planId: Long,
            color: Int,
            readOnly: Boolean,
            prefHandler: PrefHandler,
        ): PlanMonthFragment {
            val f = PlanMonthFragment()
            val args = Bundle()
            args.putString(TOOLBAR_TITLE, title)
            args.putInt(THEME_RESOURCE, R.style.CaldroidCustom)
            args.putLong(KEY_PLANID, planId)
            args.putInt(KEY_COLOR, color)
            args.putLong(KEY_ROWID, templateId)
            args.putBoolean(SIX_WEEKS_IN_CALENDAR, false)
            args.putBoolean(KEY_READ_ONLY, readOnly)
            args.putInt(
                START_DAY_OF_WEEK,
                prefHandler.weekStartWithFallback()
            )
            f.arguments = args
            return f
        }
    }
}