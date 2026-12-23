package dev.alt0191.shealthtweak.hook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityExchangeHookTest {

    @Test
    fun matchesWatchVendorAllowList() {
        assertTrue(isAcceptedWatchVendor("Samsung"))
        assertTrue(isAcceptedWatchVendor("samsung electronics"))
        assertTrue(isAcceptedWatchVendor("Verizon"))
        assertFalse(isAcceptedWatchVendor("Google"))
        assertFalse(isAcceptedWatchVendor(""))
        assertFalse(isAcceptedWatchVendor(null))
    }

    @Test
    fun changesOnlyUnsupportedVendorValue() {
        val data = linkedMapOf<String, Any?>(
            "vender" to "google",
            "modelNumber" to "Pixel 7 Pro",
        )

        assertTrue(overrideWatchCompanionVendor(data))
        assertEquals("Samsung", data["vender"])
        assertEquals("Pixel 7 Pro", data["modelNumber"])
    }

    @Test
    fun addsMissingVendorAndPreservesAcceptedVendor() {
        val missing = linkedMapOf<String, Any?>("modelNumber" to "Pixel 7 Pro")
        assertTrue(overrideWatchCompanionVendor(missing))
        assertEquals("Samsung", missing["vender"])

        val accepted = linkedMapOf<String, Any?>("vender" to "Verizon")
        assertFalse(overrideWatchCompanionVendor(accepted))
        assertEquals("Verizon", accepted["vender"])
    }
}
