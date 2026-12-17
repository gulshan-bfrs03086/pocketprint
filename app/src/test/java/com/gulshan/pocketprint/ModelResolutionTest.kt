package com.gulshan.pocketprint

import com.gulshan.pocketprint.print.dpiForModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Setup took every label printer for 203 dpi, so a TSC TE310 - 300 dpi - printed
 * everything at two thirds of its size. The model it reports says which it is.
 */
class ModelResolutionTest {

    @Test
    fun `a TE310 is 300 dpi and a TE210 is 203`() {
        assertEquals(300, dpiForModel("TE310"))
        assertEquals(203, dpiForModel("TE210"))
    }

    @Test
    fun `the other TSC families follow the same digit`() {
        assertEquals(203, dpiForModel("TTP-244 Pro"))
        assertEquals(203, dpiForModel("TTP-247"))
        assertEquals(300, dpiForModel("TTP-344M"))
        assertEquals(300, dpiForModel("RE310"))
        assertEquals(300, dpiForModel("TC300"))
        assertEquals(600, dpiForModel("TX600"))
        assertEquals(300, dpiForModel(" te310 "))
    }

    @Test
    fun `other makers' names are not guessed at`() {
        // A Zenpert 3R20P is 203 dpi; reading its leading 3 as 300 would break it.
        assertNull(dpiForModel("3R20P"))
        assertNull(dpiForModel("4B-2044PA-5AD2"))
        assertNull(dpiForModel("Dual-SPP"))
        assertNull(dpiForModel(null))
        assertNull(dpiForModel(""))
    }
}
