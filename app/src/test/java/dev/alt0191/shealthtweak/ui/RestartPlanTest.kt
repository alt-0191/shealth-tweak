package dev.alt0191.shealthtweak.ui

import dev.alt0191.shealthtweak.FeatureConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class RestartPlanTest {

    private val defaults = FeatureConfig()

    @Test
    fun monitorToggleRestartsMonitorAndWatchManager() {
        val enabled = defaults.copy(healthMonitorCompat = true)
        assertEquals(
            RestartPlan(health = false, monitor = true, watchManager = true),
            restartPlan(defaults, enabled),
        )
        assertEquals(
            RestartPlan(health = false, monitor = true, watchManager = true),
            restartPlan(enabled, defaults),
        )
    }

    @Test
    fun healthToggleOnlyRestartsHealth() {
        val changed = defaults.copy(hiddenFeatures = true)
        assertEquals(
            RestartPlan(health = true, monitor = false, watchManager = false),
            restartPlan(defaults, changed),
        )
    }

    @Test
    fun countryChangeTargetsOnlyEnabledScopes() {
        val us = defaults.copy(country = "US")
        assertEquals(
            RestartPlan(health = false, monitor = false, watchManager = false),
            restartPlan(defaults, us),
        )

        val region = defaults.copy(region = true)
        val regionUs = region.copy(country = "US")
        assertEquals(
            RestartPlan(health = true, monitor = false, watchManager = false),
            restartPlan(region, regionUs),
        )

        val monitor = defaults.copy(healthMonitorCompat = true)
        val monitorUs = monitor.copy(country = "US")
        assertEquals(
            RestartPlan(health = false, monitor = true, watchManager = false),
            restartPlan(monitor, monitorUs),
        )

        val both = region.copy(healthMonitorCompat = true)
        val bothUs = both.copy(country = "US")
        assertEquals(
            RestartPlan(health = true, monitor = true, watchManager = false),
            restartPlan(both, bothUs),
        )
    }

    @Test
    fun regionToggleDoesNotAffectMonitorHookConfiguration() {
        val monitor = defaults.copy(healthMonitorCompat = true)
        val regionAndMonitor = monitor.copy(region = true)
        assertEquals(
            RestartPlan(health = true, monitor = false, watchManager = false),
            restartPlan(monitor, regionAndMonitor),
        )
    }
}
