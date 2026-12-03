package com.example.m1

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.example.m1.admin.AdminThemeHelper
import com.example.m1.admin.StationManager
import com.example.m1.admin.StationModel
import com.google.android.gms.maps.model.LatLng
import kotlin.math.abs

/**
 * Unified, cohesive dialog & modal system across the entire Ahmedabad Metro app
 * (both Passenger and Admin screens). Replaces default system AlertDialogs with
 * rounded 24dp containers, consistent padding/typography, pill action buttons,
 * card-based list items, and Light/Dark + multi-language support.
 */
object MetroDialogHelper {

    enum class Tone { INFO, SUCCESS, WARNING, DANGER }

    private fun isAdminContext(context: Context): Boolean {
        val act = context as? Activity ?: return false
        if (act::class.java.name.startsWith("com.example.m1.admin.")) return true
        if (act is NotificationsActivity) {
            return act.intent?.getStringExtra(NotificationsActivity.EXTRA_AUDIENCE) == "ADMIN"
        }
        return false
    }

    private fun isDark(context: Context): Boolean {
        val act = context as? Activity
        return if (isAdminContext(context) && act != null) {
            AdminThemeHelper.isDarkModeEnabled(act)
        } else {
            UserThemeHelper.isDarkModeEnabled(context)
        }
    }

    private fun maybeLocalize(context: Context, text: String): String {
        return if (isAdminContext(context)) text else UserLanguageHelper.localizeString(context, text)
    }

    private fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    fun showMessage(
        context: Context,
        title: String,
        message: String,
        positiveText: String? = "OK",
        neutralText: String? = null,
        negativeText: String? = null,
        tone: Tone = Tone.INFO,
        subtitle: String? = null,
        iconRes: Int = R.drawable.ic_train,
        onPositive: (() -> Unit)? = null,
        onNeutral: (() -> Unit)? = null,
        onNegative: (() -> Unit)? = null
    ): AlertDialog {
        return showInternal(
            context = context,
            title = title,
            subtitle = subtitle,
            message = message,
            customView = null,
            options = null,
            selectedIndex = -1,
            isSingleChoice = false,
            positiveText = positiveText,
            neutralText = neutralText,
            negativeText = negativeText,
            tone = tone,
            iconRes = iconRes,
            onPositiveValidate = if (positiveText != null) { dialog ->
                onPositive?.invoke()
                dialog.dismiss()
            } else null,
            onNeutral = onNeutral,
            onNegative = onNegative,
            onOptionClick = null
        )
    }

    fun showCustomForm(
        context: Context,
        title: String,
        contentView: View,
        positiveText: String? = "Save",
        neutralText: String? = null,
        negativeText: String? = "Cancel",
        tone: Tone = Tone.INFO,
        subtitle: String? = null,
        iconRes: Int = R.drawable.ic_train,
        onValidatePositive: ((AlertDialog) -> Unit)? = null,
        onPositive: (() -> Unit)? = null,
        onNeutral: (() -> Unit)? = null,
        onNegative: (() -> Unit)? = null
    ): AlertDialog {
        return showInternal(
            context = context,
            title = title,
            subtitle = subtitle,
            message = null,
            customView = contentView,
            options = null,
            selectedIndex = -1,
            isSingleChoice = false,
            positiveText = positiveText,
            neutralText = neutralText,
            negativeText = negativeText,
            tone = tone,
            iconRes = iconRes,
            onPositiveValidate = when {
                onValidatePositive != null -> onValidatePositive
                positiveText != null -> { dialog ->
                    onPositive?.invoke()
                    dialog.dismiss()
                }
                else -> null
            },
            onNeutral = onNeutral,
            onNegative = onNegative,
            onOptionClick = null
        )
    }

    fun showOptions(
        context: Context,
        title: String,
        options: Array<String>,
        negativeText: String? = "Cancel",
        tone: Tone = Tone.INFO,
        subtitle: String? = null,
        iconRes: Int = R.drawable.ic_train,
        onSelected: (Int) -> Unit
    ): AlertDialog {
        return showInternal(
            context = context,
            title = title,
            subtitle = subtitle,
            message = null,
            customView = null,
            options = options,
            selectedIndex = -1,
            isSingleChoice = false,
            positiveText = null,
            neutralText = null,
            negativeText = negativeText,
            tone = tone,
            iconRes = iconRes,
            onPositiveValidate = null,
            onNeutral = null,
            onNegative = null,
            onOptionClick = onSelected
        )
    }

    fun showSingleChoice(
        context: Context,
        title: String,
        options: Array<String>,
        selectedIndex: Int,
        negativeText: String? = "Cancel",
        tone: Tone = Tone.INFO,
        iconRes: Int = R.drawable.ic_train,
        onSelected: (Int) -> Unit
    ): AlertDialog {
        return showInternal(
            context = context,
            title = title,
            subtitle = null,
            message = null,
            customView = null,
            options = options,
            selectedIndex = selectedIndex,
            isSingleChoice = true,
            positiveText = null,
            neutralText = null,
            negativeText = negativeText,
            tone = tone,
            iconRes = iconRes,
            onPositiveValidate = null,
            onNeutral = null,
            onNegative = null,
            onOptionClick = onSelected
        )
    }

    fun createFormContainer(context: Context): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 2), dp(context, 4), dp(context, 2), dp(context, 4))
        }
    }

    fun createLabel(context: Context, text: String, topMarginDp: Int = 10): TextView {
        val dark = isDark(context)
        return TextView(context).apply {
            this.text = maybeLocalize(context, text)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(if (dark) "#94A3B8" else "#475569"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, topMarginDp)
                bottomMargin = dp(context, 6)
            }
        }
    }

    fun createInput(
        context: Context,
        hint: String,
        initialValue: String = "",
        inputType: Int = InputType.TYPE_CLASS_TEXT,
        minLines: Int = 1,
        singleLine: Boolean = true
    ): EditText {
        val dark = isDark(context)
        val padH = dp(context, 14)
        val padV = dp(context, 12)
        return EditText(context).apply {
            this.hint = maybeLocalize(context, hint)
            if (initialValue.isNotEmpty()) setText(initialValue)
            this.inputType = if (singleLine) inputType else (inputType or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
            if (minLines > 1) {
                this.minLines = minLines
                gravity = android.view.Gravity.TOP or android.view.Gravity.START
            } else {
                isSingleLine = singleLine
            }
            setBackgroundResource(R.drawable.bg_station_row_card)
            backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(if (dark) "#273449" else "#F8FAFC")
            )
            setTextColor(Color.parseColor(if (dark) "#F1F5F9" else "#0F172A"))
            setHintTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            setPadding(padH, padV, padH, padV)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 8)
            }
        }
    }

    fun createSpinnerField(
        context: Context,
        items: Array<String>,
        dialogTitle: String = "Select Option",
        isStationPicker: Boolean = false
    ): Pair<LinearLayout, Spinner> {
        val dark = isDark(context)
        val wrapper = LinearLayout(context).apply {
            setBackgroundResource(R.drawable.bg_station_row_card)
            backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(if (dark) "#273449" else "#F8FAFC")
            )
            setPadding(dp(context, 8), dp(context, 2), dp(context, 8), dp(context, 2))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 48)
            ).apply {
                bottomMargin = dp(context, 8)
            }
        }
        val spinner = Spinner(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            adapter = object : ArrayAdapter<String>(
                context,
                android.R.layout.simple_spinner_item,
                items
            ) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    return super.getView(position, convertView, parent).also { v ->
                        (v as? TextView)?.apply {
                            setTextColor(Color.parseColor(if (dark) "#F1F5F9" else "#0F172A"))
                            textSize = 14f
                        }
                    }
                }
            }
        }
        if (isStationPicker) {
            attachStationDropdown(context, spinner, dialogTitle, items.toList())
        } else {
            attachChoiceDropdown(context, spinner, dialogTitle, items)
        }
        wrapper.addView(spinner)
        return wrapper to spinner
    }

    /**
     * Replaces Android's rectangular Spinner dropdown popup with our rounded bottom-sheet
     * station picker (with pill search bar, corridor filter pills, and card rows).
     */
    fun attachStationDropdown(
        context: Context,
        spinner: Spinner,
        title: String,
        stationNames: List<String>,
        initialLineFilter: String = StationManager.LINE_ALL,
        originLatLng: LatLng? = null
    ) {
        interceptSpinnerTap(context, spinner) {
            val allByName = StationManager.getStations().associateBy { it.name.lowercase() }
            val models = stationNames.mapIndexed { idx, name ->
                allByName[name.lowercase()] ?: StationModel(
                    id = "DROP-$idx",
                    name = name,
                    code = name.take(3).uppercase(),
                    line = StationManager.LINE_BLUE,
                    type = "Metro Station",
                    isActive = true
                )
            }
            val currentName = spinner.selectedItem?.toString()
            showStationPicker(
                context = context,
                title = title,
                stations = models,
                initialLineFilter = initialLineFilter,
                selectedStationName = currentName,
                originLatLng = originLatLng,
                anchorBottom = true,
                onStationSelected = { chosen ->
                    val targetIdx = stationNames.indexOfFirst {
                        it.equals(chosen.name, ignoreCase = true)
                    }
                    if (targetIdx >= 0) {
                        spinner.setSelection(targetIdx)
                    }
                }
            )
        }
    }

    /**
     * Replaces Android's rectangular Spinner dropdown popup with our rounded single-choice modal.
     */
    fun attachChoiceDropdown(
        context: Context,
        spinner: Spinner,
        title: String,
        options: Array<String>
    ) {
        interceptSpinnerTap(context, spinner) {
            showSingleChoice(
                context = context,
                title = title,
                options = options,
                selectedIndex = spinner.selectedItemPosition.coerceAtLeast(0),
                iconRes = R.drawable.ic_train
            ) { chosenIdx ->
                if (chosenIdx in options.indices) {
                    spinner.setSelection(chosenIdx)
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun interceptSpinnerTap(
        context: Context,
        spinner: Spinner,
        onTap: () -> Unit
    ) {
        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        spinner.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(event.x - downX) <= touchSlop && abs(event.y - downY) <= touchSlop) {
                        onTap()
                    }
                    true
                }
                else -> true
            }
        }
    }

    fun applyDatePickerStyle(context: Context, picker: DatePickerDialog) {
        val dark = isDark(context)
        val btnColor = Color.parseColor(if (dark) "#60A5FA" else "#1A56C4")
        picker.setOnShowListener {
            picker.getButton(DatePickerDialog.BUTTON_POSITIVE)?.apply {
                setTextColor(btnColor)
                isAllCaps = false
                typeface = Typeface.DEFAULT_BOLD
            }
            picker.getButton(DatePickerDialog.BUTTON_NEGATIVE)?.apply {
                setTextColor(Color.parseColor(if (dark) "#94A3B8" else "#64748B"))
                isAllCaps = false
                typeface = Typeface.DEFAULT_BOLD
            }
        }
    }

    fun showStationPicker(
        context: Context,
        title: String,
        stations: List<StationModel>,
        initialLineFilter: String = StationManager.LINE_ALL,
        selectedStationName: String? = null,
        originLatLng: LatLng? = null,
        anchorBottom: Boolean = true,
        onStationSelected: (StationModel) -> Unit
    ): AlertDialog {
        val isDark = isDark(context)
        val adminMode = isAdminContext(context)
        val primaryAccent = Color.parseColor(if (adminMode) "#004B8D" else "#1A56C4")
        val brightAccent = Color.parseColor(if (isDark) "#60A5FA" else if (adminMode) "#004B8D" else "#1A56C4")

        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_station_picker, null)

        val llContainer = dialogView.findViewById<LinearLayout>(R.id.ll_picker_container)
        val llBadge = dialogView.findViewById<LinearLayout>(R.id.ll_picker_badge)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tv_picker_title)
        val tvCount = dialogView.findViewById<TextView>(R.id.tv_picker_count)
        val btnCloseIcon = dialogView.findViewById<TextView>(R.id.btn_picker_close_icon)
        val llSearch = dialogView.findViewById<LinearLayout>(R.id.ll_picker_search)
        val etSearch = dialogView.findViewById<EditText>(R.id.et_picker_search)
        val btnClearSearch = dialogView.findViewById<TextView>(R.id.btn_picker_clear_search)
        val pillAll = dialogView.findViewById<TextView>(R.id.pill_picker_all)
        val pillBlue = dialogView.findViewById<TextView>(R.id.pill_picker_blue)
        val pillRed = dialogView.findViewById<TextView>(R.id.pill_picker_red)
        val pillGreen = dialogView.findViewById<TextView>(R.id.pill_picker_green)
        val listView = dialogView.findViewById<ListView>(R.id.lv_picker_stations)
        val tvEmpty = dialogView.findViewById<TextView>(R.id.tv_picker_empty)
        val btnDismiss = dialogView.findViewById<TextView>(R.id.btn_picker_dismiss)

        tvTitle.text = maybeLocalize(context, title)
        if (isDark) {
            llContainer.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E293B"))
            llBadge.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#172554"))
            tvTitle.setTextColor(Color.parseColor("#F1F5F9"))
            tvCount.setTextColor(Color.parseColor("#94A3B8"))
            btnCloseIcon.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#273449"))
            btnCloseIcon.setTextColor(Color.parseColor("#CBD5E1"))
            llSearch.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#273449"))
            etSearch.setTextColor(Color.parseColor("#F1F5F9"))
            etSearch.setHintTextColor(Color.parseColor("#94A3B8"))
            btnDismiss.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#273449"))
            btnDismiss.setTextColor(Color.parseColor("#60A5FA"))
        }

        var selectedLine = initialLineFilter
        val filtered = mutableListOf<StationModel>()
        val usingLiveGps = originLatLng != null &&
            UserLocationHelper.canUseLocation(context) &&
            UserLocationHelper.cachedLatLng != null

        val stationAdapter = object : BaseAdapter() {
            override fun getCount(): Int = filtered.size
            override fun getItem(position: Int): StationModel = filtered[position]
            override fun getItemId(position: Int): Long = position.toLong()

            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val rowView = convertView ?: LayoutInflater.from(context)
                    .inflate(R.layout.item_station_picker_row, parent, false)
                val station = filtered[position]

                val llRowCard = rowView.findViewById<LinearLayout>(R.id.ll_station_row_card)
                val llIconBox = rowView.findViewById<LinearLayout>(R.id.ll_row_icon_box)
                val ivIcon = rowView.findViewById<ImageView>(R.id.iv_row_station_icon)
                val tvName = rowView.findViewById<TextView>(R.id.tv_row_station_name)
                val tvCode = rowView.findViewById<TextView>(R.id.tv_row_station_code)
                val tvLinePill = rowView.findViewById<TextView>(R.id.tv_row_line_pill)
                val tvMeta = rowView.findViewById<TextView>(R.id.tv_row_station_meta)
                val tvCheck = rowView.findViewById<TextView>(R.id.tv_row_selected_check)
                val ivChevron = rowView.findViewById<ImageView>(R.id.iv_row_chevron)

                val isSelected = !selectedStationName.isNullOrBlank() &&
                    station.name.equals(selectedStationName, ignoreCase = true)

                tvName.text = station.name
                tvCode.text = station.code
                tvLinePill.text = station.line

                val pos = if (originLatLng != null) UserLocationHelper.stationLatLng(station) else null
                val distPart = if (originLatLng != null && pos != null) {
                    val km = UserLocationHelper.distanceKm(originLatLng, pos)
                    val prefix = if (usingLiveGps) "" else "~"
                    " • $prefix${"%.1f".format(km)} km"
                } else {
                    ""
                }
                tvMeta.text = "${station.type}$distPart"

                val (pillBg, pillFg, iconBg) = when (station.line) {
                    StationManager.LINE_RED -> Triple(
                        Color.parseColor(if (isDark) "#7F1D1D" else "#FEE2E2"),
                        Color.parseColor(if (isDark) "#FCA5A5" else "#DC2626"),
                        Color.parseColor(if (isDark) "#450A0A" else "#FEF2F2")
                    )
                    StationManager.LINE_GREEN -> Triple(
                        Color.parseColor(if (isDark) "#14532D" else "#DCFCE7"),
                        Color.parseColor(if (isDark) "#86EFAC" else "#15803D"),
                        Color.parseColor(if (isDark) "#052E16" else "#F0FDF4")
                    )
                    else -> Triple(
                        Color.parseColor(if (isDark) "#1E3A8A" else "#DBEAFE"),
                        Color.parseColor(if (isDark) "#93C5FD" else "#1D4ED8"),
                        Color.parseColor(if (isDark) "#172554" else "#EFF6FF")
                    )
                }

                llRowCard.backgroundTintList = when {
                    isSelected -> ColorStateList.valueOf(
                        Color.parseColor(if (isDark) "#1E3A5F" else "#EFF6FF")
                    )
                    isDark -> ColorStateList.valueOf(Color.parseColor("#273449"))
                    else -> null
                }
                llIconBox.backgroundTintList = ColorStateList.valueOf(iconBg)
                ivIcon.imageTintList = ColorStateList.valueOf(pillFg)
                tvLinePill.backgroundTintList = ColorStateList.valueOf(pillBg)
                tvLinePill.setTextColor(pillFg)

                if (isSelected) {
                    tvName.setTextColor(brightAccent)
                    tvCheck.visibility = View.VISIBLE
                    tvCheck.backgroundTintList = ColorStateList.valueOf(primaryAccent)
                    ivChevron.visibility = View.GONE
                } else {
                    tvName.setTextColor(Color.parseColor(if (isDark) "#F1F5F9" else "#0F172A"))
                    tvCheck.visibility = View.GONE
                    ivChevron.visibility = View.VISIBLE
                }

                if (isDark) {
                    tvCode.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#334155"))
                    tvCode.setTextColor(Color.parseColor("#CBD5E1"))
                    tvMeta.setTextColor(Color.parseColor("#94A3B8"))
                    ivChevron.imageTintList = ColorStateList.valueOf(Color.parseColor("#64748B"))
                } else {
                    tvCode.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
                    tvCode.setTextColor(Color.parseColor("#475569"))
                    tvMeta.setTextColor(Color.parseColor("#64748B"))
                    ivChevron.imageTintList = ColorStateList.valueOf(Color.parseColor("#94A3B8"))
                }

                return rowView
            }
        }
        listView.adapter = stationAdapter

        fun updateFilterPills() {
            val pills = listOf(
                Triple(pillAll, StationManager.LINE_ALL, Color.parseColor("#1A56C4")),
                Triple(pillBlue, StationManager.LINE_BLUE, Color.parseColor("#1D4ED8")),
                Triple(pillRed, StationManager.LINE_RED, Color.parseColor("#DC2626")),
                Triple(pillGreen, StationManager.LINE_GREEN, Color.parseColor("#15803D"))
            )
            for ((pill, line, accentColor) in pills) {
                val active = selectedLine == line
                if (active) {
                    pill.backgroundTintList = ColorStateList.valueOf(accentColor)
                    pill.setTextColor(Color.WHITE)
                } else {
                    val inactiveBg = when (line) {
                        StationManager.LINE_BLUE -> Color.parseColor(if (isDark) "#1E293B" else "#EFF6FF")
                        StationManager.LINE_RED -> Color.parseColor(if (isDark) "#1E293B" else "#FEF2F2")
                        StationManager.LINE_GREEN -> Color.parseColor(if (isDark) "#1E293B" else "#F0FDF4")
                        else -> Color.parseColor(if (isDark) "#273449" else "#F1F5F9")
                    }
                    val inactiveFg = when (line) {
                        StationManager.LINE_BLUE -> Color.parseColor(if (isDark) "#93C5FD" else "#1D4ED8")
                        StationManager.LINE_RED -> Color.parseColor(if (isDark) "#FCA5A5" else "#DC2626")
                        StationManager.LINE_GREEN -> Color.parseColor(if (isDark) "#86EFAC" else "#15803D")
                        else -> Color.parseColor(if (isDark) "#CBD5E1" else "#475569")
                    }
                    pill.backgroundTintList = ColorStateList.valueOf(inactiveBg)
                    pill.setTextColor(inactiveFg)
                }
            }
        }

        fun applyPickerFilter() {
            val q = etSearch.text?.toString()?.trim()?.lowercase() ?: ""
            btnClearSearch.visibility = if (q.isEmpty()) View.GONE else View.VISIBLE
            filtered.clear()
            filtered.addAll(
                stations.filter { st ->
                    val lineOk = selectedLine == StationManager.LINE_ALL ||
                        st.line.equals(selectedLine, ignoreCase = true)
                    val queryOk = q.isEmpty() ||
                        st.name.lowercase().contains(q) ||
                        st.code.lowercase().contains(q) ||
                        st.line.lowercase().contains(q) ||
                        st.type.lowercase().contains(q)
                    lineOk && queryOk
                }
            )
            tvCount.text = "${filtered.size} active stations"
            tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            listView.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
            stationAdapter.notifyDataSetChanged()
        }

        pillAll.setOnClickListener {
            selectedLine = StationManager.LINE_ALL
            updateFilterPills()
            applyPickerFilter()
        }
        pillBlue.setOnClickListener {
            selectedLine = StationManager.LINE_BLUE
            updateFilterPills()
            applyPickerFilter()
        }
        pillRed.setOnClickListener {
            selectedLine = StationManager.LINE_RED
            updateFilterPills()
            applyPickerFilter()
        }
        pillGreen.setOnClickListener {
            selectedLine = StationManager.LINE_GREEN
            updateFilterPills()
            applyPickerFilter()
        }

        btnClearSearch.setOnClickListener { etSearch.text.clear() }
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyPickerFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        updateFilterPills()
        applyPickerFilter()
        if (!adminMode) UserLanguageHelper.applyLanguage(context, dialogView)

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .create()

        btnCloseIcon.setOnClickListener { dialog.dismiss() }
        btnDismiss.setOnClickListener { dialog.dismiss() }
        listView.setOnItemClickListener { _, _, position, _ ->
            val chosen = filtered.getOrNull(position) ?: return@setOnItemClickListener
            dialog.dismiss()
            onStationSelected(chosen)
        }

        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (context.resources.displayMetrics.widthPixels * 0.94).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            if (anchorBottom) {
                setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
                attributes = attributes.apply {
                    y = dp(context, 16)
                }
            }
        }
        return dialog
    }

    fun createRadioGroupRow(
        context: Context,
        labels: List<String>,
        selectedIndex: Int
    ): Pair<RadioGroup, List<RadioButton>> {
        val dark = isDark(context)
        val group = RadioGroup(context).apply {
            orientation = RadioGroup.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 6)
            }
        }
        val tint = ColorStateList.valueOf(Color.parseColor(if (dark) "#60A5FA" else "#1A56C4"))
        val buttons = labels.mapIndexed { idx, label ->
            RadioButton(context).apply {
                id = View.generateViewId()
                text = label
                textSize = 14f
                setTextColor(Color.parseColor(if (dark) "#F1F5F9" else "#0F172A"))
                buttonTintList = tint
                setPadding(dp(context, 4), dp(context, 4), dp(context, 18), dp(context, 4))
                isChecked = idx == selectedIndex
            }.also { group.addView(it) }
        }
        return group to buttons
    }

    private fun showInternal(
        context: Context,
        title: String,
        subtitle: String?,
        message: String?,
        customView: View?,
        options: Array<String>?,
        selectedIndex: Int,
        isSingleChoice: Boolean,
        positiveText: String?,
        neutralText: String?,
        negativeText: String?,
        tone: Tone,
        iconRes: Int,
        onPositiveValidate: ((AlertDialog) -> Unit)?,
        onNeutral: (() -> Unit)?,
        onNegative: (() -> Unit)?,
        onOptionClick: ((Int) -> Unit)?
    ): AlertDialog {
        val dark = isDark(context)
        val adminMode = isAdminContext(context)
        val rootView = LayoutInflater.from(context).inflate(R.layout.dialog_metro_base, null)

        val llRoot = rootView.findViewById<LinearLayout>(R.id.ll_metro_dialog_root)
        val llBadge = rootView.findViewById<LinearLayout>(R.id.ll_dialog_icon_badge)
        val ivIcon = rootView.findViewById<ImageView>(R.id.iv_dialog_icon)
        val tvTitle = rootView.findViewById<TextView>(R.id.tv_dialog_title)
        val tvSubtitle = rootView.findViewById<TextView>(R.id.tv_dialog_subtitle)
        val btnCloseX = rootView.findViewById<TextView>(R.id.btn_dialog_close_x)
        val svBody = rootView.findViewById<ScrollView>(R.id.sv_dialog_body)
        val llBodySlot = rootView.findViewById<LinearLayout>(R.id.ll_dialog_body_slot)
        val tvMessage = rootView.findViewById<TextView>(R.id.tv_dialog_message)
        val lvOptions = rootView.findViewById<ListView>(R.id.lv_dialog_options)
        val llActions = rootView.findViewById<LinearLayout>(R.id.ll_dialog_actions)
        val btnNegative = rootView.findViewById<TextView>(R.id.btn_dialog_negative)
        val btnNeutral = rootView.findViewById<TextView>(R.id.btn_dialog_neutral)
        val btnPositive = rootView.findViewById<TextView>(R.id.btn_dialog_positive)

        // Colors per theme + tone
        val surfaceBg = Color.parseColor(if (dark) "#1E293B" else "#FFFFFF")
        val subSurfaceBg = Color.parseColor(if (dark) "#273449" else "#F1F5F9")
        val titleColor = Color.parseColor(if (dark) "#F1F5F9" else "#0F172A")
        val bodyColor = Color.parseColor(if (dark) "#CBD5E1" else "#475569")
        val primaryAccent = Color.parseColor(if (adminMode) "#004B8D" else "#1A56C4")
        val brightAccent = Color.parseColor(if (dark) "#60A5FA" else if (adminMode) "#004B8D" else "#1A56C4")

        val (badgeBg, iconTint, primaryBtnBg) = when (tone) {
            Tone.DANGER -> Triple(
                Color.parseColor(if (dark) "#450A0A" else "#FEE2E2"),
                Color.parseColor(if (dark) "#F87171" else "#DC2626"),
                Color.parseColor("#DC2626")
            )
            Tone.SUCCESS -> Triple(
                Color.parseColor(if (dark) "#052E16" else "#DCFCE7"),
                Color.parseColor(if (dark) "#4ADE80" else "#16A34A"),
                primaryAccent
            )
            Tone.WARNING -> Triple(
                Color.parseColor(if (dark) "#451A03" else "#FEF3C7"),
                Color.parseColor(if (dark) "#FBBF24" else "#D97706"),
                primaryAccent
            )
            Tone.INFO -> Triple(
                Color.parseColor(if (dark) "#172554" else "#E8EDF8"),
                brightAccent,
                primaryAccent
            )
        }

        llRoot.backgroundTintList = ColorStateList.valueOf(surfaceBg)
        llBadge.backgroundTintList = ColorStateList.valueOf(badgeBg)
        ivIcon.setImageResource(iconRes)
        ivIcon.imageTintList = ColorStateList.valueOf(iconTint)

        tvTitle.text = maybeLocalize(context, title)
        tvTitle.setTextColor(titleColor)

        if (!subtitle.isNullOrBlank()) {
            tvSubtitle.visibility = View.VISIBLE
            tvSubtitle.text = maybeLocalize(context, subtitle)
            tvSubtitle.setTextColor(Color.parseColor("#94A3B8"))
        }

        btnCloseX.backgroundTintList = ColorStateList.valueOf(subSurfaceBg)
        btnCloseX.setTextColor(Color.parseColor(if (dark) "#CBD5E1" else "#64748B"))

        // Body content
        if (options != null) {
            svBody.visibility = View.VISIBLE
            tvMessage.visibility = View.GONE
            lvOptions.visibility = View.GONE
            if (options.size > 6) {
                svBody.layoutParams = (svBody.layoutParams as LinearLayout.LayoutParams).apply {
                    height = dp(context, 320)
                }
            }
        } else if (customView != null) {
            svBody.visibility = View.VISIBLE
            tvMessage.visibility = View.GONE
            svBody.layoutParams = (svBody.layoutParams as LinearLayout.LayoutParams).apply {
                height = LinearLayout.LayoutParams.WRAP_CONTENT
            }
            llBodySlot.addView(customView)
        } else if (!message.isNullOrBlank()) {
            svBody.visibility = View.VISIBLE
            tvMessage.visibility = View.VISIBLE
            tvMessage.text = maybeLocalize(context, message)
            tvMessage.setTextColor(bodyColor)
            if (message.length > 350) {
                svBody.layoutParams = (svBody.layoutParams as LinearLayout.LayoutParams).apply {
                    height = dp(context, 300)
                }
            }
        } else {
            svBody.visibility = View.GONE
        }

        val dialog = AlertDialog.Builder(context)
            .setView(rootView)
            .create()

        btnCloseX.setOnClickListener { dialog.dismiss() }

        // Bind option cards directly inside ScrollView container so every row measures naturally
        if (options != null) {
            val localizedOptions = options.map { maybeLocalize(context, it) }
            val inflater = LayoutInflater.from(context)
            localizedOptions.forEachIndexed { position, labelText ->
                val row = inflater.inflate(R.layout.item_dialog_option_row, llBodySlot, false)
                val lp = (row.layoutParams as? LinearLayout.LayoutParams) ?: LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                if (position < localizedOptions.lastIndex) {
                    lp.bottomMargin = dp(context, 8)
                }
                row.layoutParams = lp

                val llCard = row.findViewById<LinearLayout>(R.id.ll_dialog_option_card)
                val dot = row.findViewById<View>(R.id.view_option_dot)
                val tvLabel = row.findViewById<TextView>(R.id.tv_dialog_option_label)
                val tvCheck = row.findViewById<TextView>(R.id.tv_dialog_option_check)
                val ivChevron = row.findViewById<ImageView>(R.id.iv_dialog_option_chevron)

                val isSelected = isSingleChoice && position == selectedIndex
                tvLabel.text = labelText

                if (isSelected) {
                    llCard.backgroundTintList = ColorStateList.valueOf(
                        Color.parseColor(if (dark) "#1E3A5F" else "#EFF6FF")
                    )
                    dot.backgroundTintList = ColorStateList.valueOf(brightAccent)
                    tvLabel.setTextColor(brightAccent)
                    tvCheck.visibility = View.VISIBLE
                    tvCheck.backgroundTintList = ColorStateList.valueOf(primaryAccent)
                    ivChevron.visibility = View.GONE
                } else {
                    llCard.backgroundTintList = ColorStateList.valueOf(
                        Color.parseColor(if (dark) "#273449" else "#F8FAFC")
                    )
                    dot.backgroundTintList = ColorStateList.valueOf(
                        Color.parseColor(if (dark) "#64748B" else "#94A3B8")
                    )
                    tvLabel.setTextColor(titleColor)
                    tvCheck.visibility = View.GONE
                    ivChevron.visibility = if (isSingleChoice) View.GONE else View.VISIBLE
                }

                row.setOnClickListener {
                    dialog.dismiss()
                    onOptionClick?.invoke(position)
                }
                llBodySlot.addView(row)
            }
        }

        // Bind buttons
        var hasAnyButton = false

        if (negativeText != null) {
            hasAnyButton = true
            btnNegative.visibility = View.VISIBLE
            btnNegative.text = maybeLocalize(context, negativeText)
            btnNegative.backgroundTintList = ColorStateList.valueOf(subSurfaceBg)
            btnNegative.setTextColor(Color.parseColor(if (dark) "#CBD5E1" else "#64748B"))
            btnNegative.setOnClickListener {
                onNegative?.invoke()
                dialog.dismiss()
            }
        }

        if (neutralText != null) {
            hasAnyButton = true
            btnNeutral.visibility = View.VISIBLE
            btnNeutral.text = maybeLocalize(context, neutralText)
            btnNeutral.backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(if (dark) "#1E3A5F" else "#EFF6FF")
            )
            btnNeutral.setTextColor(brightAccent)
            btnNeutral.setOnClickListener {
                onNeutral?.invoke()
                dialog.dismiss()
            }
        }

        if (positiveText != null) {
            hasAnyButton = true
            btnPositive.visibility = View.VISIBLE
            btnPositive.text = maybeLocalize(context, positiveText)
            btnPositive.backgroundTintList = ColorStateList.valueOf(primaryBtnBg)
            btnPositive.setTextColor(Color.WHITE)
            btnPositive.setOnClickListener {
                if (onPositiveValidate != null) {
                    onPositiveValidate.invoke(dialog)
                } else {
                    dialog.dismiss()
                }
            }
        }

        llActions.visibility = if (hasAnyButton) View.VISIBLE else View.GONE

        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (context.resources.displayMetrics.widthPixels * 0.90).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        return dialog
    }
}
