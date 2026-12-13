package de.kartenwallet.barcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatGuideTest {

    @Test
    fun everyFormatHasGuideEntry() {
        val guided = FormatGuide.all.map { it.format }.toSet()
        BarcodeRenderer.supportedFormats.forEach { assertTrue(it.name, it.name in guided) }
    }

    @Test
    fun allSamplesRender() {
        FormatGuide.all.forEach {
            assertNotNull("Muster für ${it.format}", BarcodeRenderer.render(it.format, it.sample))
        }
    }

    @Test
    fun suggestions() {
        assertEquals("EAN_13", FormatGuide.suggest("4006381333931"))
        assertEquals("EAN_8", FormatGuide.suggest("96385074"))
        assertEquals("UPC_A", FormatGuide.suggest("036000291452"))
        assertEquals("CODE_128", FormatGuide.suggest("4006381333932")) // falsche Prüfziffer
        assertEquals("CODE_128", FormatGuide.suggest("9276 1234 5678"))
        assertEquals("QR_CODE", FormatGuide.suggest("https://example.org/karte/1234567890abcdef"))
        assertEquals(null, FormatGuide.suggest("  "))
    }

    @Test
    fun checksum() {
        assertTrue(FormatGuide.gtinValid("4006381333931"))
        assertFalse(FormatGuide.gtinValid("4006381333930"))
    }
}
