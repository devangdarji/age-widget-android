package com.agewidget.android.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.agewidget.android.core.AgeParts
import com.agewidget.android.model.AgeLayoutMode
import com.agewidget.android.model.AgeWidgetConfig
import com.agewidget.android.model.ConfigStore
import com.agewidget.android.model.MessageWidgetConfig
import com.agewidget.android.model.TextAlignMode
import com.agewidget.android.model.WidgetFontFamily
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Renders transparent, anti-aliased bitmaps for home-screen RemoteViews.
 * Dimensions are strictly bounded so each bitmap stays well below Android's
 * 1 MB RemoteViews Binder transaction limit.
 */
object WidgetRenderer {

    private const val MAX_BITMAP_PIXELS = 95_000f

    fun renderAgeBitmap(
        context: Context,
        config: AgeWidgetConfig,
        age: AgeParts,
        maxWidthDp: Int,
        maxHeightDp: Int
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val scaledDensity = context.resources.displayMetrics.scaledDensity

        val yearStr = age.formatSegment(age.years, config.padTwoDigits)
        val monthStr = age.formatSegment(age.months, config.padTwoDigits)
        val dayStr = age.formatSegment(age.days, config.padTwoDigits)
        val hourStr = age.formatSegment(age.hours, config.padTwoDigits)
        val sep = config.separator

        val yearColor = ConfigStore.applyOpacity(
            ConfigStore.parseHexColor(config.yearColorHex, Color.parseColor("#FF3B30")),
            config.opacityPercent
        )
        val restColor = ConfigStore.applyOpacity(
            ConfigStore.parseHexColor(config.restColorHex, Color.WHITE),
            config.opacityPercent
        )
        val labelColor = ConfigStore.applyOpacity(
            ConfigStore.parseHexColor(config.labelColorHex, Color.parseColor("#B8C0CC")),
            config.opacityPercent
        )

        val typeface = resolveTypeface(context, config.fontFamily, config.fontBold)
        val baseSizePx = config.fontSizeSp * scaledDensity

        val shadowRadius = if (config.textShadow) 3.5f * density else 0f
        val shadowDy = if (config.textShadow) 1.5f * density else 0f
        val shadowColor = ConfigStore.applyOpacity(Color.argb(170, 0, 0, 0), config.opacityPercent)

        fun makePaint(color: Int, sizePx: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = sizePx
            this.typeface = typeface
            if (config.textShadow) {
                setShadowLayer(shadowRadius, 0f, shadowDy, shadowColor)
            }
        }

        val yearPaint = makePaint(yearColor, baseSizePx)
        val restPaint = makePaint(restColor, baseSizePx)
        val pad = ceil((shadowRadius + 6f * density).toDouble()).toFloat()

        // Measure and lay out based on AgeLayoutMode
        val rawWidth: Float
        val rawHeight: Float
        val drawBlock: (Canvas, Float) -> Unit

        when (config.layout) {
            AgeLayoutMode.INLINE -> {
                val restText = "$sep$monthStr$sep$dayStr$sep$hourStr"
                val yW = yearPaint.measureText(yearStr)
                val rW = restPaint.measureText(restText)
                val fm = yearPaint.fontMetrics
                val lineH = fm.descent - fm.ascent

                rawWidth = yW + rW + pad * 2f
                rawHeight = lineH + pad * 2f
                drawBlock = { canvas, availW ->
                    val contentW = yW + rW
                    val startX = alignedStartX(config.alignment, pad, availW, contentW)
                    val baseline = pad - fm.ascent
                    canvas.drawText(yearStr, startX, baseline, yearPaint)
                    canvas.drawText(restText, startX + yW, baseline, restPaint)
                }
            }

            AgeLayoutMode.STACKED -> {
                val bigYearPaint = makePaint(yearColor, baseSizePx * 1.25f)
                val subRestPaint = makePaint(restColor, baseSizePx * 0.68f)
                val subText = "$monthStr$sep$dayStr$sep$hourStr"

                val yW = bigYearPaint.measureText(yearStr)
                val sW = subRestPaint.measureText(subText)
                val yFm = bigYearPaint.fontMetrics
                val sFm = subRestPaint.fontMetrics
                val yH = yFm.descent - yFm.ascent
                val sH = sFm.descent - sFm.ascent
                val gap = 2f * density

                rawWidth = max(yW, sW) + pad * 2f
                rawHeight = yH + gap + sH + pad * 2f
                drawBlock = { canvas, availW ->
                    val yX = alignedStartX(config.alignment, pad, availW, yW)
                    val sX = alignedStartX(config.alignment, pad, availW, sW)
                    val yBase = pad - yFm.ascent
                    val sBase = pad + yH + gap - sFm.ascent
                    canvas.drawText(yearStr, yX, yBase, bigYearPaint)
                    canvas.drawText(subText, sX, sBase, subRestPaint)
                }
            }

            AgeLayoutMode.GRID_2X2 -> {
                val row1Left = "$yearStr$sep"
                val row1Right = monthStr
                val row2Text = "$dayStr$sep$hourStr"

                val r1LW = yearPaint.measureText(row1Left)
                val r1RW = restPaint.measureText(row1Right)
                val r1W = r1LW + r1RW
                val r2W = restPaint.measureText(row2Text)
                val fm = yearPaint.fontMetrics
                val lineH = fm.descent - fm.ascent
                val gap = 2f * density

                rawWidth = max(r1W, r2W) + pad * 2f
                rawHeight = lineH * 2f + gap + pad * 2f
                drawBlock = { canvas, availW ->
                    val r1X = alignedStartX(config.alignment, pad, availW, r1W)
                    val r2X = alignedStartX(config.alignment, pad, availW, r2W)
                    val base1 = pad - fm.ascent
                    val base2 = pad + lineH + gap - fm.ascent
                    canvas.drawText(yearStr, r1X, base1, yearPaint)
                    canvas.drawText("$sep$monthStr", r1X + yearPaint.measureText(yearStr), base1, restPaint)
                    canvas.drawText(row2Text, r2X, base2, restPaint)
                }
            }

            AgeLayoutMode.LABELED -> {
                val labelPaint = makePaint(labelColor, max(10f * scaledDensity, baseSizePx * 0.30f))
                val segs = listOf(yearStr, monthStr, dayStr, hourStr)
                val labels = listOf("Y", "M", "D", "H")
                val sepW = restPaint.measureText(sep)
                val segWidths = segs.mapIndexed { idx, s ->
                    val p = if (idx == 0) yearPaint else restPaint
                    max(p.measureText(s), labelPaint.measureText(labels[idx]))
                }
                val totalW = segWidths.sum() + sepW * 3f
                val fm = yearPaint.fontMetrics
                val lFm = labelPaint.fontMetrics
                val numH = fm.descent - fm.ascent
                val lblH = if (config.showLabelsInLabeledMode) (lFm.descent - lFm.ascent) else 0f
                val gap = if (config.showLabelsInLabeledMode) 2f * density else 0f

                rawWidth = totalW + pad * 2f
                rawHeight = numH + gap + lblH + pad * 2f
                drawBlock = { canvas, availW ->
                    var x = alignedStartX(config.alignment, pad, availW, totalW)
                    val numBase = pad - fm.ascent
                    val lblBase = pad + numH + gap - lFm.ascent
                    for (i in segs.indices) {
                        val p = if (i == 0) yearPaint else restPaint
                        val sW = p.measureText(segs[i])
                        val colW = segWidths[i]
                        canvas.drawText(segs[i], x + (colW - sW) / 2f, numBase, p)
                        if (config.showLabelsInLabeledMode) {
                            val lW = labelPaint.measureText(labels[i])
                            canvas.drawText(labels[i], x + (colW - lW) / 2f, lblBase, labelPaint)
                        }
                        x += colW
                        if (i < segs.lastIndex) {
                            canvas.drawText(sep, x, numBase, restPaint)
                            x += sepW
                        }
                    }
                }
            }
        }

        val targetW = max(rawWidth, max(64f, maxWidthDp * density))
        return createBoundedBitmap(rawWidth, rawHeight, targetW) { canvas, availW ->
            drawBlock(canvas, availW)
        }
    }

    fun renderMessageBitmap(
        context: Context,
        config: MessageWidgetConfig,
        maxWidthDp: Int
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val scaledDensity = context.resources.displayMetrics.scaledDensity

        val textColor = ConfigStore.applyOpacity(
            ConfigStore.parseHexColor(config.colorHex, Color.parseColor("#F2F4F8")),
            config.opacityPercent
        )
        val shadowRadius = if (config.textShadow) 3f * density else 0f
        val shadowDy = if (config.textShadow) 1.5f * density else 0f
        val shadowColor = ConfigStore.applyOpacity(Color.argb(170, 0, 0, 0), config.opacityPercent)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = config.fontSizeSp * scaledDensity
            typeface = resolveTypeface(context, config.fontFamily, config.fontBold)
            if (config.textShadow) {
                setShadowLayer(shadowRadius, 0f, shadowDy, shadowColor)
            }
        }

        val pad = ceil((shadowRadius + 6f * density).toDouble()).toInt()
        val maxContentW = max(80, ((maxWidthDp.coerceAtLeast(120)) * density).toInt() - pad * 2)
        val displayText = config.text.ifBlank { "Tap to edit message" }

        val layoutAlign = when (config.alignment) {
            TextAlignMode.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignMode.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignMode.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val staticLayout = StaticLayout.Builder
            .obtain(displayText, 0, displayText.length, textPaint, maxContentW)
            .setAlignment(layoutAlign)
            .setIncludePad(false)
            .build()

        val rawW = (maxContentW + pad * 2).toFloat()
        val rawH = (staticLayout.height + pad * 2).toFloat()

        return createBoundedBitmap(rawW, rawH, rawW) { canvas, _ ->
            canvas.save()
            canvas.translate(pad.toFloat(), pad.toFloat())
            staticLayout.draw(canvas)
            canvas.restore()
        }
    }

    private fun resolveTypeface(
        context: Context,
        fontFamily: WidgetFontFamily,
        bold: Boolean
    ): Typeface {
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        val assetPath = fontFamily.assetPath
        if (assetPath != null) {
            try {
                val base = Typeface.createFromAsset(context.assets, assetPath)
                return Typeface.create(base, style)
            } catch (_: Exception) {
                // Fall back to closest system font if asset isn't bundled
            }
        }
        val familyName = fontFamily.systemFontName
        return if (familyName != null) {
            Typeface.create(familyName, style)
        } else {
            if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    private fun alignedStartX(
        align: TextAlignMode,
        pad: Float,
        availW: Float,
        contentW: Float
    ): Float = when (align) {
        TextAlignMode.LEFT -> pad
        TextAlignMode.CENTER -> max(pad, (availW - contentW) / 2f)
        TextAlignMode.RIGHT -> max(pad, availW - pad - contentW)
    }

    private fun createBoundedBitmap(
        rawWidth: Float,
        rawHeight: Float,
        preferredWidth: Float,
        draw: (Canvas, Float) -> Unit
    ): Bitmap {
        val w = max(16f, max(rawWidth, preferredWidth))
        val h = max(16f, rawHeight)
        val totalPixels = w * h
        val scale = if (totalPixels > MAX_BITMAP_PIXELS) {
            sqrt(MAX_BITMAP_PIXELS / totalPixels)
        } else {
            1f
        }

        val bmpW = max(16, ceil((w * scale).toDouble()).toInt())
        val bmpH = max(16, ceil((h * scale).toDouble()).toInt())

        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (scale < 1f) {
            canvas.scale(scale, scale)
        }
        draw(canvas, w)
        return bitmap
    }
}
