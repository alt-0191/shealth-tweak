package dev.alt0191.shealthtweak.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import dev.alt0191.shealthtweak.FeatureConfig
import dev.alt0191.shealthtweak.FeatureFlags
import dev.alt0191.shealthtweak.FeatureState
import dev.alt0191.shealthtweak.ModuleStatus
import dev.alt0191.shealthtweak.R
import dev.alt0191.shealthtweak.SettingsPrefs
import dev.alt0191.shealthtweak.prefs.ModulePrefs
import dev.alt0191.shealthtweak.ui.theme.AppTheme
import java.util.Locale
import kotlinx.coroutines.launch

private enum class Page { HOME, ABOUT }

internal data class RestartPlan(
    val health: Boolean,
    val monitor: Boolean,
    val watchManager: Boolean,
)

internal fun restartPlan(previous: FeatureConfig, current: FeatureConfig): RestartPlan {
    val health = previous.devMode != current.devMode ||
        previous.region != current.region ||
        (previous.country != current.country && (previous.region || current.region)) ||
        previous.hiddenFeatures != current.hiddenFeatures ||
        previous.healthAssist != current.healthAssist ||
        previous.perimenopause != current.perimenopause
    val monitor = previous.healthMonitorCompat != current.healthMonitorCompat ||
        (previous.country != current.country &&
            (previous.healthMonitorCompat || current.healthMonitorCompat))
    val watchManager = previous.healthMonitorCompat != current.healthMonitorCompat
    return RestartPlan(
        health = health,
        monitor = monitor,
        watchManager = watchManager,
    )
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsPrefs.init(this)
        applyLanguage()
        ModulePrefs.start(this)
        FeatureState.load()
        ModuleStatus.refresh()
        setContent {
            val dark = when (SettingsPrefs.darkMode) {
                SettingsPrefs.DARK_LIGHT -> false
                SettingsPrefs.DARK_DARK -> true
                else -> isSystemInDarkTheme()
            }
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(0, 0) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            AppTheme(dark) {
                SHealthTweakApp(onRecreate = ::recreate)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ModuleStatus.refresh()
    }

    private fun applyLanguage() {
        val lang = when (SettingsPrefs.language) {
            SettingsPrefs.LANG_ZH -> "zh"
            SettingsPrefs.LANG_EN -> "en"
            else -> ""
        }
        if (lang.isEmpty()) return
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        val config = resources.configuration
        config.setLocale(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}

@Composable
private fun SHealthTweakApp(onRecreate: () -> Unit) {
    val context = LocalContext.current
    val target = remember(context) { readTargetInfo(context) }
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    val back = { page = Page.HOME }
    val homeScroll = rememberScrollState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var applying by remember { mutableStateOf(false) }
    BackHandler(page != Page.HOME, onBack = back)
    val surface = MaterialTheme.colorScheme.surfaceContainerLow

    Scaffold(
        containerColor = surface,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inset ->
        Box(
            Modifier.fillMaxSize().padding(inset).consumeWindowInsets(inset),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                page,
                label = "module page",
                modifier = Modifier.widthIn(max = 620.dp).fillMaxSize().clipToBounds(),
                transitionSpec = {
                    val forward = targetState != Page.HOME
                    val direction = if (forward) SlideDirection.Start else SlideDirection.End
                    val motion = tween<IntOffset>(310, easing = FastOutSlowInEasing)
                    val enter =
                        slideIntoContainer(direction, motion) { if (forward) it else it / 4 }
                    val exit =
                        slideOutOfContainer(direction, motion) { if (forward) it / 4 else it }
                    (enter togetherWith exit).apply {
                        targetContentZIndex = if (forward) 1f else 0f
                    }.using(null)
                },
            ) { screen ->
                Box(Modifier.fillMaxSize().background(surface)) {
                    when (screen) {
                        Page.ABOUT -> AboutPage(back) {
                            FeatureState.reset()
                            back()
                        }
                        Page.HOME -> Column {
                            Box(Modifier.weight(1f)) {
                                HomePage(
                                    target = target,
                                    scroll = homeScroll,
                                    onAbout = { page = Page.ABOUT },
                                    onRecreate = onRecreate,
                                )
                            }
                            ApplyBar(
                                applying = applying,
                                onDiscard = FeatureState::discard,
                                onApply = {
                                    if (applying) return@ApplyBar
                                    applying = true
                                    val previous = FeatureState.applied
                                    val saved = FeatureState.apply()
                                    if (saved) {
                                        val current = FeatureState.applied
                                        restartAffectedApps(
                                            context,
                                            restartPlan(previous, current),
                                        )
                                    }
                                    applying = false
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            context.getString(
                                                if (saved) R.string.applied_restarting else R.string.apply_failed
                                            )
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplyBar(
    applying: Boolean,
    onDiscard: () -> Unit,
    onApply: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    AnimatedVisibility(FeatureState.isDirty || applying) {
        Surface(
            color = c.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalIconButton(
                    onClick = onDiscard,
                    enabled = !applying,
                    modifier = Modifier.size(52.dp),
                ) {
                    Glyph(
                        Symbol.RESTORE,
                        LocalContentColor.current,
                        Modifier.label(stringResource(R.string.discard_changes)),
                    )
                }
                val ready = ModuleStatus.isActivated && ModulePrefs.isAvailable
                if (ready) {
                    Button(
                        onClick = onApply,
                        enabled = !applying,
                        modifier = Modifier.weight(1f),
                    ) {
                        Glyph(Symbol.RELOAD, LocalContentColor.current, Modifier.size(19.dp))
                        Spacer(Modifier.width(9.dp))
                        Text(
                            stringResource(
                                if (applying) R.string.restarting else R.string.restart_apply
                            ),
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Text(
                        stringResource(
                            if (ModuleStatus.state == ModuleStatus.STATE_UNKNOWN) {
                                R.string.loading_framework
                            } else {
                                R.string.scope_required_to_apply
                            }
                        ),
                        color = c.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

private fun readTargetInfo(context: Context): TargetInfo? = runCatching {
    val pm = context.packageManager
    val pkg = pm.getPackageInfo(FeatureFlags.TARGET_PACKAGE, 0)
    val appInfo = pkg.applicationInfo ?: error("applicationInfo missing")
    TargetInfo(
        label = pm.getApplicationLabel(appInfo).toString(),
        versionName = pkg.versionName ?: "?",
        versionCode = PackageInfoCompat.getLongVersionCode(pkg),
    )
}.getOrNull()

private fun restartAffectedApps(context: Context, plan: RestartPlan) {
    if (!plan.health && !plan.monitor && !plan.watchManager) return
    Thread {
        val monitorInstalled = plan.monitor &&
            isPackageInstalled(context, FeatureFlags.HEALTH_MONITOR_PACKAGE)
        val watchPluginInstalled = plan.watchManager &&
            isPackageInstalled(context, FeatureFlags.WATCH_MANAGER_PACKAGE)
        val galaxyWearableInstalled = plan.watchManager &&
            isPackageInstalled(context, FeatureFlags.GALAXY_WEARABLE_PACKAGE)
        val monitorStopped = monitorInstalled && forceStop(FeatureFlags.HEALTH_MONITOR_PACKAGE)
        val watchPluginStopped = watchPluginInstalled &&
            forceStop(FeatureFlags.WATCH_MANAGER_PACKAGE)
        val galaxyWearableStopped = galaxyWearableInstalled &&
            forceStop(FeatureFlags.GALAXY_WEARABLE_PACKAGE)
        val healthStopped = plan.health && forceStop(FeatureFlags.TARGET_PACKAGE)
        Thread.sleep(900)
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            if (plan.health) am.killBackgroundProcesses(FeatureFlags.TARGET_PACKAGE)
            if (monitorInstalled) {
                am.killBackgroundProcesses(FeatureFlags.HEALTH_MONITOR_PACKAGE)
            }
            if (watchPluginInstalled) {
                am.killBackgroundProcesses(FeatureFlags.WATCH_MANAGER_PACKAGE)
            }
            if (galaxyWearableInstalled) {
                am.killBackgroundProcesses(FeatureFlags.GALAXY_WEARABLE_PACKAGE)
            }
        }

        var fallbackPackage: String? = null
        if (galaxyWearableInstalled &&
            (!galaxyWearableStopped ||
                !launchPackage(context, FeatureFlags.GALAXY_WEARABLE_PACKAGE))
        ) {
            fallbackPackage = FeatureFlags.GALAXY_WEARABLE_PACKAGE
        }
        if (watchPluginInstalled && !watchPluginStopped) {
            fallbackPackage = FeatureFlags.WATCH_MANAGER_PACKAGE
        }
        if (monitorInstalled) {
            if (!monitorStopped ||
                !launchPackage(context, FeatureFlags.HEALTH_MONITOR_PACKAGE)
            ) {
                fallbackPackage = FeatureFlags.HEALTH_MONITOR_PACKAGE
            }
        }
        if (plan.health) {
            if (!healthStopped || !launchPackage(context, FeatureFlags.TARGET_PACKAGE)) {
                fallbackPackage = FeatureFlags.TARGET_PACKAGE
            }
        }
        fallbackPackage?.let { openApplicationDetails(context, it) }
    }.start()
}

private fun forceStop(packageName: String): Boolean = runCatching {
    val process = Runtime.getRuntime().exec(
        arrayOf("sh", "-c", "su -c 'am force-stop $packageName'")
    )
    process.waitFor() == 0
}.getOrDefault(false)

private fun isPackageInstalled(context: Context, packageName: String): Boolean = runCatching {
    context.packageManager.getPackageInfo(packageName, 0)
    true
}.getOrDefault(false)

private fun launchPackage(context: Context, packageName: String): Boolean {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    val component = intent.component
    val launchedByRoot = component != null && runCatching {
        val process = Runtime.getRuntime().exec(
            arrayOf("sh", "-c", "su -c 'am start -n ${component.flattenToString()}'")
        )
        process.waitFor() == 0
    }.getOrDefault(false)
    if (launchedByRoot) return true
    return runCatching {
        context.startActivity(
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        )
    }.isSuccess
}

private fun openApplicationDetails(context: Context, packageName: String) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
