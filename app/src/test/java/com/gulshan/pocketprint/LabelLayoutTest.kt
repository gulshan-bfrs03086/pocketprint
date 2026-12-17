package com.gulshan.pocketprint

import com.gulshan.pocketprint.label.LabelLayout
import com.gulshan.pocketprint.model.MediaSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Labels tab drew the same small block on every label, so a 4 x 6 in label
 * from a TSC TE310 came out with its content in the top-left corner and the
 * rest blank. These hold the content to the label it is printed on.
 */
class LabelLayoutTest {

    private val dpi = 203

    // What the Labels tab starts with: a heading and a barcode, nothing else.
    private val heading = "SAMPLE LABEL"
    private val barcode = "TEST1234"

    private fun layout(
        media: MediaSize,
        line2: String = "",
        line3: String = "",
        code: String = barcode,
        dpi: Int = this.dpi,
    ) = LabelLayout.forLabel(
        media.dotsWide(dpi), media.dotsHigh(dpi), dpi, LabelLayout.TSPL, heading, line2, line3, code,
    )

    @Test
    fun `a 4 x 6 in label gets content sized to it, not the 75 mm block`() {
        val l = layout(MediaSize.LABEL_4X6)

        // 748 dots inside the margins: the 192-dot heading fits three times, not four.
        assertEquals(3, l.scale)
        // 143 modules of Code 128 in 748 dots: 5-dot bars, short of the scaled 6.
        assertEquals(5, l.barcodeModule)
    }

    @Test
    fun `the same 4 x 6 in label on a 300 dpi TE310 is laid out in its own dots`() {
        val l = layout(MediaSize.LABEL_4X6, dpi = 300)

        // 1200 dots across at 300 dpi, 1106 inside 4 mm margins: five times the heading.
        assertEquals(5, l.scale)
        assertEquals(7, l.barcodeModule)
    }

    @Test
    fun `the margin is the same distance on the label at either resolution`() {
        // 24 dots was 3 mm at 203 dpi and 2 mm at 300, which on a TE310 put the
        // first character of every line past the edge of a 4-inch label.
        assertEquals(32, LabelLayout.marginDots(203))
        assertEquals(47, LabelLayout.marginDots(300))
        assertEquals(LabelLayout.marginDots(203) / 203.0, LabelLayout.marginDots(300) / 300.0, 0.002)
    }

    @Test
    fun `a label too small to grow prints exactly what it printed before`() {
        val l = layout(MediaSize.LABEL_2X1)

        assertEquals(1, l.scale)
        assertEquals(LabelLayout.TSPL.barcodeModule, l.barcodeModule)
    }

    @Test
    fun `a long barcode narrows its own bars without holding the text back`() {
        val long = "AWB" + "1".repeat(37) // 40 characters, too wide for 2-dot bars on 4 inches
        val l = layout(MediaSize.LABEL_4X6, code = long)

        assertEquals(3, l.scale)
        // Never thinner than before, even where it cannot fit: that is a
        // printer clipping the code, which it did already, not a new failure.
        assertEquals(LabelLayout.TSPL.barcodeModule, l.barcodeModule)
    }

    @Test
    fun `more lines on the same label scale down to keep the block on it`() {
        val one = layout(MediaSize.LABEL_75X75)
        val three = layout(MediaSize.LABEL_75X75, line2 = "Bin A-01-02", line3 = "Qty 12")

        assertTrue(three.scale <= one.scale)
    }

    @Test
    fun `on every label size the scaled block stays inside the label`() {
        val m = LabelLayout.TSPL
        val line2 = "Bin A-01-02"
        val line3 = "Qty 12"
        for (media in MediaSize.LABEL_ROLLS) {
            val l = layout(media, line2, line3)
            if (l.scale == 1) continue // the base size, which nothing shrinks below

            val usableW = media.dotsWide(dpi) - l.margin * 2
            val usableH = media.dotsHigh(dpi) - l.margin * 2
            val height = (m.headingAdvance + m.line2Advance + m.line3Advance +
                m.barcodeHeight + m.barcodeTextRoom) * l.scale
            val widest = maxOf(heading.length * m.headingCharWidth, line2.length * m.bodyCharWidth) * l.scale
            val bars = LabelLayout.code128Modules(barcode) * l.barcodeModule

            assertTrue("${media.label}: block $height dots tall in $usableH", height <= usableH)
            assertTrue("${media.label}: line $widest dots wide in $usableW", widest <= usableW)
            assertTrue("${media.label}: barcode $bars dots wide in $usableW", bars <= usableW)
            assertTrue(l.scale <= LabelLayout.MAX_SCALE)
        }
    }
}
