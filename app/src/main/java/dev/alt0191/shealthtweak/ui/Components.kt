package dev.alt0191.shealthtweak.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.alt0191.shealthtweak.R

internal fun Modifier.label(value: String): Modifier =
    semantics { contentDescription = value }

internal fun rowShape(first: Boolean = false, last: Boolean = false): RoundedCornerShape {
    val top = if (first) 26.dp else 5.dp
    val bottom = if (last) 26.dp else 5.dp
    return RoundedCornerShape(top, top, bottom, bottom)
}

@Composable
internal fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 22.dp)) {
        Text(
            stringResource(title),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 16.dp, bottom = 9.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), content = content)
    }
}

@Composable
internal fun PageHeader(
    @StringRes title: Int,
    back: () -> Unit,
    action: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = back) {
            Glyph(
                Symbol.BACK,
                LocalContentColor.current,
                Modifier.label(stringResource(R.string.back)),
            )
        }
        Text(
            stringResource(title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        action()
    }
}

@Composable
internal fun ToggleRow(
    icon: Symbol,
    title: String,
    description: String,
    checked: Boolean,
    shape: RoundedCornerShape,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Surface(shape = shape, color = c.surfaceContainerLowest) {
        Row(
            Modifier.fillMaxWidth()
                .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(icon, if (checked) c.primary else c.onSurfaceVariant)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                )
            }
            Switch(checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

@Composable
internal fun NavigationRow(
    icon: Symbol,
    title: String,
    shape: RoundedCornerShape,
    detail: String? = null,
    value: String? = null,
    external: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = c.surfaceContainerLowest,
    ) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Glyph(icon, if (enabled) c.primary else c.onSurfaceVariant.copy(alpha = .45f), Modifier.size(23.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) c.onSurface else c.onSurfaceVariant,
                )
                detail?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                }
            }
            if (value != null) {
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) c.primary else c.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 142.dp),
                )
            }
            Glyph(
                if (external) Symbol.EXTERNAL else Symbol.NEXT,
                c.onSurfaceVariant,
                Modifier.size(18.dp),
            )
        }
    }
}
