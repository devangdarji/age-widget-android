package com.agewidget.android.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import com.agewidget.android.R
import com.agewidget.android.model.ConfigStore
import com.agewidget.android.model.MessageWidgetConfig
import com.agewidget.android.model.TextAlignMode
import com.agewidget.android.model.WidgetFontFamily
import com.agewidget.android.widget.MessageWidgetProvider
import com.agewidget.android.widget.WidgetRenderer

class MessageEditorActivity : Activity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isInitializing = true

    private lateinit var previewImage: ImageView
    private lateinit var editText: EditText
    private lateinit var editColor: EditText
    private lateinit var spinnerAlign: Spinner
    private lateinit var spinnerFontFamily: Spinner
    private lateinit var labelFontSize: TextView
    private lateinit var seekFontSize: SeekBar
    private lateinit var labelOpacity: TextView
    private lateinit var seekOpacity: SeekBar
    private lateinit var switchBold: Switch
    private lateinit var switchShadow: Switch
    private lateinit var btnSave: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContentView(R.layout.activity_message_editor)
        bindViews()
        setupSpinner()
        loadConfig()
        setupListeners()

        isInitializing = false
        refreshPreview()
    }

    private fun bindViews() {
        previewImage = findViewById(R.id.preview_message_image)
        editText = findViewById(R.id.edit_message_text)
        editColor = findViewById(R.id.edit_message_color)
        spinnerAlign = findViewById(R.id.spinner_message_align)
        spinnerFontFamily = findViewById(R.id.spinner_msg_font_family)
        labelFontSize = findViewById(R.id.label_msg_font_size)
        seekFontSize = findViewById(R.id.seek_msg_font_size)
        labelOpacity = findViewById(R.id.label_msg_opacity)
        seekOpacity = findViewById(R.id.seek_msg_opacity)
        switchBold = findViewById(R.id.switch_msg_bold)
        switchShadow = findViewById(R.id.switch_msg_shadow)
        btnSave = findViewById(R.id.btn_save_message)
    }

    private fun setupSpinner() {
        val alignments = listOf("Left", "Center", "Right")
        spinnerAlign.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, alignments)

        val fonts = WidgetFontFamily.values().map { it.displayName }
        spinnerFontFamily.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, fonts)
    }

    private fun loadConfig() {
        val cfg = ConfigStore.loadMessageConfig(this, appWidgetId)
        editText.setText(cfg.text)
        editColor.setText(cfg.colorHex)
        spinnerAlign.setSelection(cfg.alignment.ordinal)
        spinnerFontFamily.setSelection(cfg.fontFamily.ordinal)

        val fontProgress = (cfg.fontSizeSp.toInt() - 10).coerceIn(0, 38)
        seekFontSize.progress = fontProgress
        labelFontSize.text = "Font Size: ${fontProgress + 10} sp"

        val opacityProgress = (cfg.opacityPercent - 20).coerceIn(0, 80)
        seekOpacity.progress = opacityProgress
        labelOpacity.text = "Opacity: ${opacityProgress + 20}%"

        switchBold.isChecked = cfg.fontBold
        switchShadow.isChecked = cfg.textShadow
    }

    private fun setupListeners() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isInitializing) refreshPreview()
            }
        }
        editText.addTextChangedListener(watcher)
        editColor.addTextChangedListener(watcher)

        val itemSelected = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!isInitializing) refreshPreview()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        spinnerAlign.onItemSelectedListener = itemSelected
        spinnerFontFamily.onItemSelectedListener = itemSelected

        seekFontSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                labelFontSize.text = "Font Size: ${progress + 10} sp"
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

        switchBold.setOnCheckedChangeListener { _, _ -> if (!isInitializing) refreshPreview() }
        switchShadow.setOnCheckedChangeListener { _, _ -> if (!isInitializing) refreshPreview() }

        btnSave.setOnClickListener {
            val cfg = buildConfigFromInputs()
            ConfigStore.saveMessageConfig(this, cfg)
            MessageWidgetProvider.updateWidget(this, AppWidgetManager.getInstance(this), appWidgetId)

            val resultValue = Intent().apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            setResult(RESULT_OK, resultValue)
            finish()
        }
    }

    private fun buildConfigFromInputs(): MessageWidgetConfig {
        val align = TextAlignMode.values().getOrElse(spinnerAlign.selectedItemPosition) {
            TextAlignMode.LEFT
        }
        val fontFamily = WidgetFontFamily.values().getOrElse(spinnerFontFamily.selectedItemPosition) {
            WidgetFontFamily.DEFAULT
        }
        return MessageWidgetConfig(
            appWidgetId = appWidgetId,
            text = editText.text?.toString().orEmpty().ifBlank { "Stay focused. Make today count." },
            fontFamily = fontFamily,
            fontSizeSp = (seekFontSize.progress + 10).toFloat(),
            fontBold = switchBold.isChecked,
            colorHex = editColor.text?.toString()?.trim().orEmpty().ifEmpty { "#F2F4F8" },
            textShadow = switchShadow.isChecked,
            opacityPercent = (seekOpacity.progress + 20).coerceIn(20, 100),
            alignment = align
        )
    }

    private fun refreshPreview() {
        val cfg = buildConfigFromInputs()
        val bmp = WidgetRenderer.renderMessageBitmap(this, cfg, 280)
        previewImage.setImageBitmap(bmp)
    }
}
