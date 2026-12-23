package dev.alt0191.shealthtweak.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.alt0191.shealthtweak.FeatureFlags
import dev.alt0191.shealthtweak.FeatureState
import dev.alt0191.shealthtweak.ModuleStatus
import dev.alt0191.shealthtweak.R
import dev.alt0191.shealthtweak.SettingsPrefs
import dev.alt0191.shealthtweak.prefs.ModulePrefs

internal data class TargetInfo(
    val label: String,
    val versionName: String,
    val versionCode: Long,
)

private enum class AppearanceDialog { THEME, LANGUAGE }

@Composable
internal fun HomePage(
    target: TargetInfo?,
    scroll: ScrollState,
    onAbout: () -> Unit,
    onRecreate: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 24.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onAbout) {
                Glyph(
                    Symbol.HELP,
                    c.onSurfaceVariant,
                    Modifier.size(25.dp).label(stringResource(R.string.about)),
                )
            }
        }

        ModulePanel(target, onAbout)

        Section(R.string.section_features) {
            ToggleRow(
                Symbol.CODE,
                stringResource(R.string.feature_dev_mode),
                stringResource(R.string.feature_dev_mode_desc),
                FeatureState.devMode,
                rowShape(first = true),
            ) {
                FeatureState.setDevMode(it)
            }
            Column {
                ToggleRow(
                    Symbol.GLOBE,
                    stringResource(R.string.feature_region),
                    stringResource(R.string.feature_region_desc),
                    FeatureState.region,
                    rowShape(last = !FeatureState.region && !FeatureState.healthMonitorCompat),
                ) {
                    FeatureState.setRegion(it)
                }
                AnimatedVisibility(FeatureState.region || FeatureState.healthMonitorCompat) {
                    RegionPicker()
                }
            }
        }

        Section(R.string.section_experimental) {
            ToggleRow(
                Symbol.CODE,
                stringResource(R.string.feature_hidden_features),
                stringResource(R.string.feature_hidden_features_desc),
                FeatureState.hiddenFeatures,
                rowShape(first = true),
            ) {
                FeatureState.setHiddenFeatures(it)
            }
            ToggleRow(
                Symbol.PERSON,
                stringResource(R.string.feature_health_assist),
                stringResource(R.string.feature_health_assist_desc),
                FeatureState.healthAssist,
                rowShape(),
            ) {
                FeatureState.setHealthAssist(it)
            }
            ToggleRow(
                Symbol.HEART,
                stringResource(R.string.feature_perimenopause),
                stringResource(R.string.feature_perimenopause_desc),
                FeatureState.perimenopause,
                rowShape(),
            ) {
                FeatureState.setPerimenopause(it)
            }
            ToggleRow(
                Symbol.HEART,
                stringResource(R.string.feature_health_monitor_compat),
                stringResource(
                    if (FeatureState.healthMonitorCompat &&
                        ModuleStatus.state != ModuleStatus.STATE_UNKNOWN &&
                        (!ModuleStatus.monitorScoped || !ModuleStatus.watchManagerScoped)
                    ) {
                        R.string.health_monitor_scope_missing
                    } else {
                        R.string.feature_health_monitor_compat_desc
                    }
                ),
                FeatureState.healthMonitorCompat,
                rowShape(last = true),
            ) {
                FeatureState.setHealthMonitorCompat(it)
            }
        }

        Section(R.string.section_general) {
            LauncherIconToggle()
        }

        Appearance(onRecreate)
    }
}

@Composable
private fun ModulePanel(target: TargetInfo?, onDetails: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val state = ModuleStatus.state
    val activated = state == ModuleStatus.STATE_ACTIVATED
    val connecting = state == ModuleStatus.STATE_UNKNOWN
    val container = when {
        activated -> c.primaryContainer
        connecting -> c.surfaceContainerHighest
        else -> c.errorContainer
    }
    val ink = when {
        activated -> c.onPrimaryContainer
        connecting -> c.onSurface
        else -> c.onErrorContainer
    }
    val status = when {
        activated -> stringResource(R.string.status_activated)
        connecting -> stringResource(R.string.loading_framework)
        else -> stringResource(R.string.status_not_activated)
    }
    Surface(
        onClick = onDetails,
        shape = RoundedCornerShape(30.dp),
        color = container,
        contentColor = ink,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(top = 20.dp, bottom = 4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    Modifier.size(9.dp).background(
                        ink.copy(alpha = if (connecting) .55f else 1f),
                        CircleShape,
                    ),
                )
                Text(status, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                target?.let {
                    stringResource(
                        R.string.target_version_format,
                        it.label,
                        it.versionName,
                        it.versionCode,
                    )
                } ?: stringResource(R.string.target_not_installed),
                modifier = Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (activated && !ModulePrefs.isAvailable) {
                Text(
                    stringResource(R.string.framework_preferences_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            HorizontalDivider(Modifier.padding(top = 15.dp), color = ink.copy(alpha = .16f))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.module_details),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Glyph(Symbol.NEXT, ink, Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun RegionPicker() {
    var open by rememberSaveable { mutableStateOf(false) }
    val current = FeatureFlags.countryOf(FeatureState.country)
    NavigationRow(
        Symbol.GLOBE,
        stringResource(R.string.region_label),
        rowShape(last = true),
        value = stringResource(if (current.resId != 0) current.resId else R.string.region_kr),
    ) {
        open = true
    }
    if (open) {
        ChoiceDialog(
            title = stringResource(R.string.region_label),
            choices = FeatureFlags.COUNTRIES.map {
                it.code to stringResource(if (it.resId != 0) it.resId else R.string.region_kr)
            },
            selected = FeatureState.country,
            onSelect = {
                open = false
                FeatureState.setCountry(it)
            },
            onDismiss = { open = false },
            scrollable = true,
        )
    }
}

@Composable
private fun LauncherIconToggle() {
    val context = LocalContext.current
    var hidden by remember { mutableStateOf(LauncherIcon.isHidden(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hidden = LauncherIcon.isHidden(context)
    }
    val available = hidden != null
    ToggleRow(
        Symbol.VISIBILITY,
        stringResource(R.string.hide_launcher_icon),
        stringResource(
            if (available) R.string.hide_launcher_icon_desc else R.string.launcher_icon_error
        ),
        checked = hidden == true,
        shape = rowShape(first = true, last = true),
        enabled = available,
    ) { hide ->
        val changed = LauncherIcon.setHidden(context, hide)
        hidden = LauncherIcon.isHidden(context)
        if (!changed || hidden != hide) {
            Toast.makeText(context, R.string.launcher_icon_error, Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun Appearance(onRecreate: () -> Unit) {
    var dialog by remember { mutableStateOf<AppearanceDialog?>(null) }
    val themeLabel = stringResource(
        when (SettingsPrefs.darkMode) {
            SettingsPrefs.DARK_LIGHT -> R.string.dark_light
            SettingsPrefs.DARK_DARK -> R.string.dark_dark
            else -> R.string.dark_system
        },
    )
    val languageLabel = stringResource(
        when (SettingsPrefs.language) {
            SettingsPrefs.LANG_ZH -> R.string.lang_zh
            SettingsPrefs.LANG_EN -> R.string.lang_en
            else -> R.string.lang_system
        },
    )
    Section(R.string.section_appearance) {
        NavigationRow(
            Symbol.THEME,
            stringResource(R.string.theme),
            rowShape(first = true),
            value = themeLabel,
        ) {
            dialog = AppearanceDialog.THEME
        }
        NavigationRow(
            Symbol.LANGUAGE,
            stringResource(R.string.label_language),
            rowShape(last = true),
            value = languageLabel,
        ) {
            dialog = AppearanceDialog.LANGUAGE
        }
    }

    when (dialog) {
        AppearanceDialog.THEME -> ChoiceDialog(
            title = stringResource(R.string.theme),
            choices = listOf(
                SettingsPrefs.DARK_SYSTEM to stringResource(R.string.dark_system),
                SettingsPrefs.DARK_LIGHT to stringResource(R.string.dark_light),
                SettingsPrefs.DARK_DARK to stringResource(R.string.dark_dark),
            ),
            selected = SettingsPrefs.darkMode,
            onSelect = {
                dialog = null
                SettingsPrefs.setDarkMode(it)
            },
            onDismiss = { dialog = null },
        )
        AppearanceDialog.LANGUAGE -> ChoiceDialog(
            title = stringResource(R.string.label_language),
            choices = listOf(
                SettingsPrefs.LANG_SYSTEM to stringResource(R.string.lang_system),
                SettingsPrefs.LANG_ZH to stringResource(R.string.lang_zh),
                SettingsPrefs.LANG_EN to stringResource(R.string.lang_en),
            ),
            selected = SettingsPrefs.language,
            onSelect = {
                dialog = null
                if (SettingsPrefs.language != it) {
                    SettingsPrefs.setLanguage(it)
                    onRecreate()
                }
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@Composable
internal fun <T> ChoiceDialog(
    title: String,
    choices: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    scrollable: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            val content: @Composable () -> Unit = {
                Column(Modifier.selectableGroup()) {
                    choices.forEach { (value, label) ->
                        Row(
                            Modifier.fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .selectable(
                                    selected == value,
                                    role = Role.RadioButton,
                                    onClick = { onSelect(value) },
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected == value, onClick = null)
                            Spacer(Modifier.width(16.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            if (scrollable) {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    content()
                }
            } else {
                content()
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
