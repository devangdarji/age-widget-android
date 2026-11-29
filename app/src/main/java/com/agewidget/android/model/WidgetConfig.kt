package com.agewidget.android.model

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate
import java.time.LocalDateTime

enum class AgeLayoutMode {
    INLINE,     // 25.10.24.12
    STACKED,    // 25 on top, 10.24.12 below
    GRID_2X2,   // 25.10 / 24.12
    LABELED     // 25 . 10 . 24 . 12 with Y/M/D/H labels
}

enum class UpdateCadence {
    HOURLY,
    DAILY,
    EVERY_MINUTE
}

enum class TextAlignMode {
    LEFT,
    CENTER,
    RIGHT
}

enum class WidgetFontFamily(
    val displayName: String,
    val systemFontName: String?,
    val assetPath: String? = null
) {
    DEFAULT("System Default", null),
    SANS_LIGHT("Clean Light", "sans-serif-light"),
    SANS_MEDIUM("Medium", "sans-serif-medium"),
    CONDENSED("Condensed", "sans-serif-condensed"),
    SERIF("Serif", "serif"),
    MONOSPACE("Monospace", "monospace"),
    CASUAL("Casual", "casual"),
    CURSIVE("Cursive", "cursive"),
    SCRIPT_CAVEAT("Script (Caveat / Segoe-style)", "cursive", "fonts/Caveat.ttf"),
    DANCING_SCRIPT("Dancing Script", "cursive", "fonts/DancingScript.ttf"),
    PACIFICO("Brush Script (Pacifico)", "cursive", "fonts/Pacifico.ttf"),
    BEBAS_NEUE("Display (Bebas Neue)", "sans-serif-condensed", "fonts/BebasNeue.ttf"),
    PLAYFAIR("Editorial (Playfair)", "serif", "fonts/PlayfairDisplay.ttf"),
    ORBITRON("Digital (Orbitron)", "monospace", "fonts/Orbitron.ttf")
}

data class AgeWidgetConfig(
    val birthDate: String = "2001-01-01",
    val birthHour: Int = 0,
    val layout: AgeLayoutMode = AgeLayoutMode.INLINE,
    val updateMode: UpdateCadence = UpdateCadence.HOURLY,
    val alignment: TextAlignMode = TextAlignMode.LEFT,
    val separator: String = ".",
    val padTwoDigits: Boolean = true,
    val showLabelsInLabeledMode: Boolean = true,
    val fontFamily: WidgetFontFamily = WidgetFontFamily.DEFAULT,
    val fontSizeSp: Float = 36f,
    val fontBold: Boolean = true,
    val yearColorHex: String = "#FF3B30",
    val restColorHex: String = "#FFFFFF",
    val labelColorHex: String = "#B8C0CC",
    val textShadow: Boolean = true,
    val opacityPercent: Int = 100
) {
    fun getBirthDateTime(): LocalDateTime {
        val parsed = try {
            LocalDate.parse(birthDate.trim())
        } catch (_: Exception) {
            LocalDate.of(2001, 1, 1)
        }
        return parsed.atTime(birthHour.coerceIn(0, 23), 0)
    }
}

data class MessageWidgetConfig(
    val appWidgetId: Int,
    val text: String = "Stay focused. Make today count.",
    val fontFamily: WidgetFontFamily = WidgetFontFamily.DEFAULT,
    val fontSizeSp: Float = 16f,
    val fontBold: Boolean = false,
    val colorHex: String = "#F2F4F8",
    val textShadow: Boolean = true,
    val opacityPercent: Int = 95,
    val alignment: TextAlignMode = TextAlignMode.LEFT
)

object ConfigStore {
    private const val PREFS_NAME = "age_widget_prefs"

    private const val KEY_BIRTH_DATE = "age_birth_date"
    private const val KEY_BIRTH_HOUR = "age_birth_hour"
    private const val KEY_LAYOUT = "age_layout"
    private const val KEY_UPDATE_MODE = "age_update_mode"
    private const val KEY_ALIGNMENT = "age_alignment"
    private const val KEY_SEPARATOR = "age_separator"
    private const val KEY_PAD_TWO_DIGITS = "age_pad_two_digits"
    private const val KEY_SHOW_LABELS = "age_show_labels"
    private const val KEY_FONT_FAMILY = "age_font_family"
    private const val KEY_FONT_SIZE = "age_font_size"
    private const val KEY_FONT_BOLD = "age_font_bold"
    private const val KEY_YEAR_COLOR = "age_year_color"
    private const val KEY_REST_COLOR = "age_rest_color"
    private const val KEY_LABEL_COLOR = "age_label_color"
    private const val KEY_TEXT_SHADOW = "age_text_shadow"
    private const val KEY_OPACITY = "age_opacity"

    private const val KEY_MSG_IDS = "msg_widget_ids"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAgeConfig(context: Context): AgeWidgetConfig {
        val p = prefs(context)
        val defaults = AgeWidgetConfig()
        return AgeWidgetConfig(
            birthDate = p.getString(KEY_BIRTH_DATE, defaults.birthDate) ?: defaults.birthDate,
            birthHour = p.getInt(KEY_BIRTH_HOUR, defaults.birthHour).coerceIn(0, 23),
            layout = parseEnum(p.getString(KEY_LAYOUT, null), defaults.layout),
            updateMode = parseEnum(p.getString(KEY_UPDATE_MODE, null), defaults.updateMode),
            alignment = parseEnum(p.getString(KEY_ALIGNMENT, null), defaults.alignment),
            separator = p.getString(KEY_SEPARATOR, defaults.separator) ?: defaults.separator,
            padTwoDigits = p.getBoolean(KEY_PAD_TWO_DIGITS, defaults.padTwoDigits),
            showLabelsInLabeledMode = p.getBoolean(KEY_SHOW_LABELS, defaults.showLabelsInLabeledMode),
            fontFamily = parseEnum(p.getString(KEY_FONT_FAMILY, null), defaults.fontFamily),
            fontSizeSp = p.getFloat(KEY_FONT_SIZE, defaults.fontSizeSp).coerceIn(12f, 96f),
            fontBold = p.getBoolean(KEY_FONT_BOLD, defaults.fontBold),
            yearColorHex = p.getString(KEY_YEAR_COLOR, defaults.yearColorHex) ?: defaults.yearColorHex,
            restColorHex = p.getString(KEY_REST_COLOR, defaults.restColorHex) ?: defaults.restColorHex,
            labelColorHex = p.getString(KEY_LABEL_COLOR, defaults.labelColorHex) ?: defaults.labelColorHex,
            textShadow = p.getBoolean(KEY_TEXT_SHADOW, defaults.textShadow),
            opacityPercent = p.getInt(KEY_OPACITY, defaults.opacityPercent).coerceIn(20, 100)
        )
    }

    fun saveAgeConfig(context: Context, config: AgeWidgetConfig) {
        prefs(context).edit()
            .putString(KEY_BIRTH_DATE, config.birthDate)
            .putInt(KEY_BIRTH_HOUR, config.birthHour.coerceIn(0, 23))
            .putString(KEY_LAYOUT, config.layout.name)
            .putString(KEY_UPDATE_MODE, config.updateMode.name)
            .putString(KEY_ALIGNMENT, config.alignment.name)
            .putString(KEY_SEPARATOR, config.separator)
            .putBoolean(KEY_PAD_TWO_DIGITS, config.padTwoDigits)
            .putBoolean(KEY_SHOW_LABELS, config.showLabelsInLabeledMode)
            .putString(KEY_FONT_FAMILY, config.fontFamily.name)
            .putFloat(KEY_FONT_SIZE, config.fontSizeSp.coerceIn(12f, 96f))
            .putBoolean(KEY_FONT_BOLD, config.fontBold)
            .putString(KEY_YEAR_COLOR, config.yearColorHex)
            .putString(KEY_REST_COLOR, config.restColorHex)
            .putString(KEY_LABEL_COLOR, config.labelColorHex)
            .putBoolean(KEY_TEXT_SHADOW, config.textShadow)
            .putInt(KEY_OPACITY, config.opacityPercent.coerceIn(20, 100))
            .apply()
    }

    fun loadMessageConfig(context: Context, appWidgetId: Int): MessageWidgetConfig {
        val p = prefs(context)
        val prefix = "msg_${appWidgetId}_"
        val defaults = MessageWidgetConfig(appWidgetId = appWidgetId)
        return MessageWidgetConfig(
            appWidgetId = appWidgetId,
            text = p.getString("${prefix}text", defaults.text) ?: defaults.text,
            fontFamily = parseEnum(p.getString("${prefix}font_family", null), defaults.fontFamily),
            fontSizeSp = p.getFloat("${prefix}font_size", defaults.fontSizeSp).coerceIn(10f, 64f),
            fontBold = p.getBoolean("${prefix}font_bold", defaults.fontBold),
            colorHex = p.getString("${prefix}color", defaults.colorHex) ?: defaults.colorHex,
            textShadow = p.getBoolean("${prefix}shadow", defaults.textShadow),
            opacityPercent = p.getInt("${prefix}opacity", defaults.opacityPercent).coerceIn(20, 100),
            alignment = parseEnum(p.getString("${prefix}alignment", null), defaults.alignment)
        )
    }

    fun saveMessageConfig(context: Context, config: MessageWidgetConfig) {
        val p = prefs(context)
        val prefix = "msg_${config.appWidgetId}_"
        val ids = (p.getStringSet(KEY_MSG_IDS, emptySet()) ?: emptySet()).toMutableSet()
        ids.add(config.appWidgetId.toString())

        p.edit()
            .putStringSet(KEY_MSG_IDS, ids)
            .putString("${prefix}text", config.text)
            .putString("${prefix}font_family", config.fontFamily.name)
            .putFloat("${prefix}font_size", config.fontSizeSp.coerceIn(10f, 64f))
            .putBoolean("${prefix}font_bold", config.fontBold)
            .putString("${prefix}color", config.colorHex)
            .putBoolean("${prefix}shadow", config.textShadow)
            .putInt("${prefix}opacity", config.opacityPercent.coerceIn(20, 100))
            .putString("${prefix}alignment", config.alignment.name)
            .apply()
    }

    fun deleteMessageConfig(context: Context, appWidgetId: Int) {
        val p = prefs(context)
        val prefix = "msg_${appWidgetId}_"
        val ids = (p.getStringSet(KEY_MSG_IDS, emptySet()) ?: emptySet()).toMutableSet()
        ids.remove(appWidgetId.toString())

        p.edit()
            .putStringSet(KEY_MSG_IDS, ids)
            .remove("${prefix}text")
            .remove("${prefix}font_family")
            .remove("${prefix}font_size")
            .remove("${prefix}font_bold")
            .remove("${prefix}color")
            .remove("${prefix}shadow")
            .remove("${prefix}opacity")
            .remove("${prefix}alignment")
            .apply()
    }

    fun getMessageWidgetIds(context: Context): List<Int> {
        val raw = prefs(context).getStringSet(KEY_MSG_IDS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.sorted()
    }

    /**
     * Parses a #RRGGBB or #AARRGGBB hex string into a 32-bit ARGB color int.
     * Pure Kotlin implementation so it works identically on Android and JVM unit tests.
     */
    fun parseHexColor(hex: String?, fallbackArgb: Int): Int {
        val cleaned = hex?.trim()?.removePrefix("#") ?: return fallbackArgb
        if (cleaned.length != 6 && cleaned.length != 8) return fallbackArgb
        val value = cleaned.toLongOrNull(16) ?: return fallbackArgb
        return if (cleaned.length == 6) {
            (0xFF000000L or value).toInt()
        } else {
            value.toInt()
        }
    }

    fun applyOpacity(argbColor: Int, opacityPercent: Int): Int {
        val clamped = opacityPercent.coerceIn(20, 100)
        val baseAlpha = (argbColor ushr 24) and 0xFF
        val scaledAlpha = (baseAlpha * clamped / 100).coerceIn(0, 255)
        return (scaledAlpha shl 24) or (argbColor and 0x00FFFFFF)
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return try {
            enumValueOf<T>(raw)
        } catch (_: Exception) {
            fallback
        }
    }
}
