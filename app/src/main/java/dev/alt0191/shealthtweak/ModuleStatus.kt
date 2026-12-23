package dev.alt0191.shealthtweak

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue


object ModuleStatus {

    const val STATE_UNKNOWN = 0
    const val STATE_ACTIVATED = 1
    const val STATE_NOT_BOUND = 2

    var state by mutableIntStateOf(STATE_UNKNOWN)
        private set
    var monitorScoped by mutableStateOf(false)
        private set
    var watchManagerScoped by mutableStateOf(false)
        private set

    // Activated = the Xposed framework service is bound and the target package is in scope.
    fun refresh(service: io.github.libxposed.service.XposedService? = null) {
        val svc = service ?: dev.alt0191.shealthtweak.prefs.ModulePrefs.serviceOrNull()
        if (svc == null) {
            state = STATE_NOT_BOUND
            monitorScoped = false
            watchManagerScoped = false
            return
        }
        val scope = runCatching { svc.scope }.getOrNull()
        state = if (scope?.contains(FeatureFlags.TARGET_PACKAGE) == true) {
            STATE_ACTIVATED
        } else {
            STATE_NOT_BOUND
        }
        monitorScoped = scope?.contains(FeatureFlags.HEALTH_MONITOR_PACKAGE) == true
        watchManagerScoped = scope?.contains(FeatureFlags.WATCH_MANAGER_PACKAGE) == true
    }

    val isActivated: Boolean get() = state == STATE_ACTIVATED
}
