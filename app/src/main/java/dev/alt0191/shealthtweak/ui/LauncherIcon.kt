package dev.alt0191.shealthtweak.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

internal object LauncherIcon {
    private const val ALIAS = ".ui.LauncherAlias"

    private fun alias(context: Context) =
        ComponentName(context.packageName, context.packageName + ALIAS)

    fun isHidden(context: Context): Boolean? = runCatching {
        val state = context.packageManager.getComponentEnabledSetting(alias(context))
        state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
    }.getOrNull()

    fun setHidden(context: Context, hidden: Boolean): Boolean = runCatching {
        context.packageManager.setComponentEnabledSetting(
            alias(context),
            if (hidden) {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            },
            PackageManager.DONT_KILL_APP,
        )
        isHidden(context) == hidden
    }.getOrDefault(false)
}
