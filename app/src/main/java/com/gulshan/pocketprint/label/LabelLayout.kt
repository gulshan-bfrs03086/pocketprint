package com.gulshan.pocketprint.label

/**
 * How large the Labels tab draws its content on a particular label.
 *
 * The content used to be drawn at fixed dot sizes - a heading in TSPL font "3",
 * body lines in font "2", a 70-dot barcode with 2-dot bars - that suited the
 * 75 x 75 mm label the screen starts on. On a 4 x 6 in label (812 x 1218 dots
 * at 203 dpi) the same commands drew the same small block in the top-left
 * corner and left the rest of the label blank, which was reported from a TSC
 * TE310 as "4 x 6 prints come out 75 x 75".
 *
 * So the content is scaled as one block: [scale] is the largest whole multiple
 * of the base sizes at which every line still fits across the label and the
 * whole block fits down it. Whole multiples because the printers' resident
 * fonts only scale that way (TSPL's x/y multipliers, ZPL's dot heights stay
 * proportional to them). The barcode's bar width is chosen separately - a long
 * barcode would otherwise hold every line of text at the smallest size - as
 * the widest bar, up to the scaled one, that keeps the code on the label.
 *
 * A label too small for the content even at the base size keeps the base size,
 * which is what it printed before: nothing gets smaller than it was.
 */
data class LabelLayout(
    val scale: Int,
    /** Bar width of the barcode, in dots. */
    val barcodeModule: Int,
    /** Margin on every side, in dots: [MARGIN_MM] at the label's resolution. */
    val margin: Int,
) {
    /** The base sizes and advances of one printer dialect, in dots, at scale 1. */
    data class Metrics(
        val headingCharWidth: Int,
        val headingAdvance: Int,
        val bodyCharWidth: Int,
        val line2Advance: Int,
        val line3Advance: Int,
        val barcodeHeight: Int,
        /** Room under the bars for the human-readable digits. */
        val barcodeTextRoom: Int,
        val barcodeModule: Int,
    )

    companion object {
        /**
         * Left, right, top and bottom margin. Not scaled with the content.
         *
         * In millimetres, because it was 24 dots: 3 mm at 203 dpi but 2 mm at
         * 300, and a TSC TE310's head is about 4 mm wider than a 4-inch label,
         * so on that printer the first character of every line was cut off at
         * the label's left edge. 4 mm clears that at either resolution.
         */
        const val MARGIN_MM = 4f

        fun marginDots(dpi: Int): Int = Math.round(MARGIN_MM / 25.4f * dpi)

        /** Beyond this the text is posters, not labels, and TSPL tops out at 10. */
        const val MAX_SCALE = 8

        /** TSPL: font "3" is 16 x 24 dots, font "2" is 12 x 20. */
        val TSPL = Metrics(
            headingCharWidth = 16, headingAdvance = 48,
            bodyCharWidth = 12, line2Advance = 38, line3Advance = 40,
            barcodeHeight = 70, barcodeTextRoom = 30, barcodeModule = 2,
        )

        /** ZPL: ^A0 at 40 and 28 dots high runs about 0.55 of that wide a character. */
        val ZPL = Metrics(
            headingCharWidth = 22, headingAdvance = 56,
            bodyCharWidth = 16, line2Advance = 40, line3Advance = 45,
            barcodeHeight = 80, barcodeTextRoom = 30, barcodeModule = 2,
        )

        /**
         * Code 128 width in modules: start, one symbol per character, check
         * symbol (11 each), stop (13), plus the 10-module quiet zones.
         * Characters are counted as code B, which is the widest a printer will
         * choose, so the estimate never runs off the label.
         */
        fun code128Modules(data: String): Int = 11 * (data.length + 2) + 13 + 20

        fun forLabel(
            widthDots: Int,
            heightDots: Int,
            dpi: Int,
            metrics: Metrics,
            heading: String,
            line2: String,
            line3: String,
            barcode: String,
        ): LabelLayout {
            val margin = marginDots(dpi)
            val usableWidth = widthDots - margin * 2
            val usableHeight = heightDots - margin * 2

            // The block's height and its widest line, at scale 1.
            var height = metrics.headingAdvance
            var widest = heading.length * metrics.headingCharWidth
            if (line2.isNotBlank()) {
                height += metrics.line2Advance
                widest = maxOf(widest, line2.length * metrics.bodyCharWidth)
            }
            if (line3.isNotBlank()) {
                height += metrics.line3Advance
                widest = maxOf(widest, line3.length * metrics.bodyCharWidth)
            }
            if (barcode.isNotBlank()) height += metrics.barcodeHeight + metrics.barcodeTextRoom

            var scale = 1
            while (scale < MAX_SCALE &&
                height * (scale + 1) <= usableHeight &&
                widest * (scale + 1) <= usableWidth
            ) {
                scale++
            }

            // The scaled bar width when the code fits at it, otherwise the widest
            // that does - but never below the base width, which is what every
            // label printed before and what a scanner was already reading.
            val fits = if (barcode.isBlank()) Int.MAX_VALUE else usableWidth / code128Modules(barcode)
            val module = minOf(metrics.barcodeModule * scale, fits)
                .coerceAtLeast(metrics.barcodeModule)

            return LabelLayout(scale, module, margin)
        }
    }
}
