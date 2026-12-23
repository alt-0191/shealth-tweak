package dev.alt0191.shealthtweak.hook

import dev.alt0191.shealthtweak.FeatureFlags
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegionOverridesTest {
    @Test
    fun networkCountryDoesNotRequireASim() {
        val values = FeatureFlags.countryOf("KR").featureOverrides()
        assertEquals("450:KR", values["Common_mcc"])
        assertEquals("450:KR", values["COMMON_MCC"])
        assertNull(values["unrelated"])
    }

    @Test
    fun cscNetworkAndAccountAgreeForEveryRegion() {
        val countries = Locale.getAvailableLocales().map { it.country }.toSet()
        for (country in FeatureFlags.COUNTRIES) {
            val values = country.featureOverrides()
            val parts = values.getValue("Common_mcc").split(':')
            assertEquals(listOf(country.mcc, country.iso2), parts)
            assertEquals(values["Common_mcc"], values["COMMON_MCC"])
            assertTrue(country.iso2 in countries)
            assertEquals(country.iso2, values["Common_csc"])
            assertEquals(country.iso2, values["COMMON_CSC"])
            assertEquals(country.iso2, values["samsung_account_country_code"])
            val iso3 = Locale.Builder().setRegion(country.iso2).build().getISO3Country()
            assertEquals(iso3, values["samsung_account_three_digit_country_code"])
        }
    }
}
