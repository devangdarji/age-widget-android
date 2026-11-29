package com.agewidget.android

import android.app.Activity
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.agewidget.android.core.AgeCalculator
import com.agewidget.android.model.AgeLayoutMode
import com.agewidget.android.model.AgeWidgetConfig
import com.agewidget.android.model.ConfigStore
import com.agewidget.android.model.TextAlignMode
import com.agewidget.android.model.UpdateCadence
import com.agewidget.android.model.WidgetFontFamily
import com.agewidget.android.ui.MessageEditorActivity
import com.agewidget.android.widget.AgeWidgetProvider
import com.agewidget.android.widget.WidgetRenderer
import com.agewidget.android.widget.WidgetScheduler
import java.time.LocalDate
import java.time.LocalDateTime

class MainActivity : Activity() {

    private lateinit var previewImage: ImageView
    private lateinit var btnPickDate: Button
    private lateinit var spinnerHour: Spinner
    private lateinit var spinnerLayout: Spinner
    private lateinit var spinnerCadence: Spinner
    private lateinit var spinnerFontFamily: Spinner
    private lateinit var editSeparator: EditText
    private lateinit var spinnerAlignment: Spinner
    private lateinit var switchPadDigits: Switch
    private lateinit var switchBold: Switch
    private lateinit var switchShadow: Switch
    private lateinit var switchShowAppIcon: Switch
    private lateinit var editYearColor: EditText
    private lateinit var editRestColor: EditText
    private lateinit var labelFontSize: TextView
    private lateinit var seekFontSize: SeekBar
    private lateinit var labelOpacity: TextView
    private lateinit var seekOpacity: SeekBar
    private lateinit var btnSaveAge: Button
    private lateinit var containerMessageWidgets: LinearLayout
    private lateinit var btnBatterySettings: Button
    private lateinit var btnExactAlarm: Button

    private var currentBirthDate: String = "2001-01-01"
    private var isInitializing = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setupSpinners()
        loadFromConfig()
        setupListeners()

        isInitializing = false
        refreshPreview()
        refreshMessageWidgetList()
        refreshExactAlarmButton()
    }

    override fun onResume() {
        super.onResume()
        refreshMessageWidgetList()
        refreshExactAlarmButton()
    }

    private fun bindViews() {
        previewImage = findViewById(R.id.preview_age_image)
        btnPickDate = findViewById(R.id.btn_pick_date)
        spinnerHour = findViewById(R.id.spinner_birth_hour)
        spinnerLayout = findViewById(R.id.spinner_layout)
        spinnerCadence = findViewById(R.id.spinner_cadence)
        spinnerFontFamily = findViewById(R.id.spinner_font_family)
        editSeparator = findViewById(R.id.edit_separator)
        spinnerAlignment = findViewById(R.id.spinner_alignment)
        switchPadDigits = findViewById(R.id.switch_pad_digits)
        switchBold = findViewById(R.id.switch_bold)
        switchShadow = findViewById(R.id.switch_shadow)
        switchShowAppIcon = findViewById(R.id.switch_show_app_icon)
        editYearColor = findViewById(R.id.edit_year_color)
        editRestColor = findViewById(R.id.edit_rest_color)
        labelFontSize = findViewById(R.id.label_font_size)
        seekFontSize = findViewById(R.id.seek_font_size)
        labelOpacity = findViewById(R.id.label_opacity)
        seekOpacity = findViewById(R.id.seek_opacity)
        btnSaveAge = findViewById(R.id.btn_save_age)
        containerMessageWidgets = findViewById(R.id.container_message_widgets)
        btnBatterySettings = findViewById(R.id.btn_battery_settings)
        btnExactAlarm = findViewById(R.id.btn_exact_alarm)
    }

    private fun setupSpinners() {
        val hours = (0..23).map { "${it.toString().padStart(2, '0')}:00" }
        spinnerHour.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, hours)

        val layouts = listOf("Inline (25.10.24.12)", "Stacked", "Grid 2x2", "Labeled (Y M D H)")
        spinnerLayout.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, layouts)

        val cadences = listOf("Hourly (Recommended)", "Daily", "Every Minute")
        spinnerCadence.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, cadences)

        val fonts = WidgetFontFamily.values().map { it.displayName }
        spinnerFontFamily.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, fonts)

        val alignments = listOf("Left", "Center", "Right")
        spinnerAlignment.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, alignments)
    }

    private fun loadFromConfig() {
        val cfg = ConfigStore.loadAgeConfig(this)
        currentBirthDate = cfg.birthDate
        btnPickDate.text = cfg.birthDate
        spinnerHour.setSelection(cfg.birthHour.coerceIn(0, 23))
        spinnerLayout.setSelection(cfg.layout.ordinal)
        spinnerCadence.setSelection(cfg.updateMode.ordinal)
        spinnerFontFamily.setSelection(cfg.fontFamily.ordinal)
        editSeparator.setText(cfg.separator)
        spinnerAlignment.setSelection(cfg.alignment.ordinal)
        switchPadDigits.isChecked = cfg.padTwoDigits
        switchBold.isChecked = cfg.fontBold
        switchShadow.isChecked = cfg.textShadow
        editYearColor.setText(cfg.yearColorHex)
        editRestColor.setText(cfg.restColorHex)

        val fontProgress = (cfg.fontSizeSp.toInt() - 16).coerceIn(0, 48)
        seekFontSize.progress = fontProgress
        labelFontSize.text = "Font Size: ${fontProgress + 16} sp"

        val opacityProgress = (cfg.opacityPercent - 20).coerceIn(0, 80)
        seekOpacity.progress = opacityProgress
        labelOpacity.text = "Opacity: ${opacityProgress + 20}%"

        val aliasComponent = ComponentName(this, "com.agewidget.android.LauncherAlias")
        val state = packageManager.getComponentEnabledSetting(aliasComponent)
        switchShowAppIcon.isChecked =
            state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }

    private fun setupListeners() {
        btnPickDate.setOnClickListener {
            val parsed = try {
                LocalDate.parse(currentBirthDate)
            } catch (_: Exception) {
                LocalDate.of(2001, 1, 1)
            }
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    currentBirthDate = LocalDate.of(year, month + 1, dayOfMonth).toString()
                    btnPickDate.text = currentBirthDate
                    refreshPreview()
                },
                parsed.year,
                parsed.monthValue - 1,
                parsed.dayOfMonth
            ).show()
        }

        val itemSelected = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!isInitializing) refreshPreview()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        spinnerHour.onItemSelectedListener = itemSelected
        spinnerLayout.onItemSelectedListener = itemSelected
        spinnerCadence.onItemSelectedListener = itemSelected
        spinnerFontFamily.onItemSelectedListener = itemSelected
        spinnerAlignment.onItemSelectedListener = itemSelected

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isInitializing) refreshPreview()
            }
        }
        editSeparator.addTextChangedListener(watcher)
        editYearColor.addTextChangedListener(watcher)
        editRestColor.addTextChangedListener(watcher)

        switchPadDigits.setOnCheckedChangeListener { _, _ -> if (!isInitializing) refreshPreview() }
        switchBold.setOnCheckedChangeListener { _, _ -> if (!isInitializing) refreshPreview() }
        switchShadow.setOnCheckedChangeListener { _, _ -> if (!isInitializing) refreshPreview() }
        switchShowAppIcon.setOnCheckedChangeListener { _, isChecked ->
            if (!isInitializing) {
                val aliasComponent = ComponentName(this, "com.agewidget.android.LauncherAlias")
                val newState = if (isChecked) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                packageManager.setComponentEnabledSetting(
                    aliasComponent,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
                val msg = if (isChecked) {
                    "App icon enabled in App Drawer"
                } else {
                    "App icon hidden (tap your widget anytime to open settings)"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }

        seekFontSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                labelFontSize.text = "Font Size: ${progress + 16} sp"
                if (!isInitializing) refreshPreview()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekOpacity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                labelOpacity.text = "Opacity: ${progress + 20}%"
                if (!isInitializing) refreshPreview()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnSaveAge.setOnClickListener {
            val cfg = buildConfigFromInputs()
            ConfigStore.saveAgeConfig(this, cfg)
            AgeWidgetProvider.updateAllWidgets(this)
            WidgetScheduler.scheduleNextAgeUpdate(this)
            Toast.makeText(this, "Saved & updated Age Widget", Toast.LENGTH_SHORT).show()
        }

        btnBatterySettings.setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }

        btnExactAlarm.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
        }
    }

    private fun buildConfigFromInputs(): AgeWidgetConfig {
        val layout = AgeLayoutMode.values().getOrElse(spinnerLayout.selectedItemPosition) {
            AgeLayoutMode.INLINE
        }
        val cadence = UpdateCadence.values().getOrElse(spinnerCadence.selectedItemPosition) {
            UpdateCadence.HOURLY
        }
        val align = TextAlignMode.values().getOrElse(spinnerAlignment.selectedItemPosition) {
            TextAlignMode.LEFT
        }
        val fontFamily = WidgetFontFamily.values().getOrElse(spinnerFontFamily.selectedItemPosition) {
            WidgetFontFamily.DEFAULT
        }
        val sep = editSeparator.text?.toString()?.ifEmpty { "." } ?: "."
        return AgeWidgetConfig(
            birthDate = currentBirthDate,
            birthHour = spinnerHour.selectedItemPosition.coerceIn(0, 23),
            layout = layout,
            updateMode = cadence,
            alignment = align,
            separator = sep,
            padTwoDigits = switchPadDigits.isChecked,
            fontFamily = fontFamily,
            fontSizeSp = (seekFontSize.progress + 16).toFloat(),
            fontBold = switchBold.isChecked,
            yearColorHex = editYearColor.text?.toString()?.trim().orEmpty().ifEmpty { "#FF3B30" },
            restColorHex = editRestColor.text?.toString()?.trim().orEmpty().ifEmpty { "#FFFFFF" },
            textShadow = switchShadow.isChecked,
            opacityPercent = (seekOpacity.progress + 20).coerceIn(20, 100)
        )
    }

    private fun refreshPreview() {
        val cfg = buildConfigFromInputs()
        val age = AgeCalculator.calculate(cfg.getBirthDateTime(), LocalDateTime.now())
        val bmp = WidgetRenderer.renderAgeBitmap(this, cfg, age, 300, 110)
        previewImage.setImageBitmap(bmp)
    }

    private fun refreshMessageWidgetList() {
        containerMessageWidgets.removeAllViews()
        val ids = ConfigStore.getMessageWidgetIds(this)
        if (ids.isEmpty()) {
            val emptyView = TextView(this).apply {
                text = "No Message Widgets placed yet."
                setTextColor(0xFF6B7280.toInt())
                textSize = 13f
            }
            containerMessageWidgets.addView(emptyView)
            return
        }

        for (widgetId in ids) {
            val msgCfg = ConfigStore.loadMessageConfig(this, widgetId)
            val btn = Button(this).apply {
                text = "Widget #$widgetId: ${msgCfg.text.take(32)}"
                setOnClickListener {
                    val intent = Intent(this@MainActivity, MessageEditorActivity::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    }
                    startActivity(intent)
                }
            }
            containerMessageWidgets.addView(btn)
        }
    }

    private fun refreshExactAlarmButton() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            btnExactAlarm.visibility = if (am != null && !am.canScheduleExactAlarms()) {
                View.VISIBLE
            } else {
                View.GONE
            }
        } else {
            btnExactAlarm.visibility = View.GONE
        }
    }
}
