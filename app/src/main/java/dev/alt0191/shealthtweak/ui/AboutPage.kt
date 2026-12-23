package dev.alt0191.shealthtweak.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.alt0191.shealthtweak.BuildConfig
import dev.alt0191.shealthtweak.R

private const val AUTHOR = "alt-0191"
private const val PROFILE = "https://github.com/$AUTHOR"
private const val REPOSITORY = "shealth-tweak"

@Composable
internal fun AboutPage(back: () -> Unit, reset: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        PageHeader(R.string.about, back)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 28.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painterResource(R.drawable.ic_launcher_preview),
                    contentDescription = null,
                    modifier = Modifier.size(84.dp).clip(CircleShape),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "v${BuildConfig.VERSION_NAME}  ·  ${Build.MODEL}  ·  Android ${Build.VERSION.RELEASE}",
                    color = c.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Section(R.string.project) {
                NavigationRow(
                    Symbol.PERSON,
                    stringResource(R.string.author),
                    rowShape(first = true),
                    value = AUTHOR,
                    external = true,
                ) {
                    open(PROFILE)
                }
                NavigationRow(
                    Symbol.CODE,
                    stringResource(R.string.source_code),
                    rowShape(last = true),
                    detail = "$AUTHOR/$REPOSITORY",
                    external = true,
                ) {
                    open("$PROFILE/$REPOSITORY")
                }
            }

            Section(R.string.help) {
                Surface(shape = rowShape(first = true), color = c.surfaceContainerLowest) {
                    SelectionContainer {
                        Column(
                            Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                stringResource(R.string.help_setup),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.onSurfaceVariant,
                            )
                            Text(
                                stringResource(R.string.help_restart),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.onSurfaceVariant,
                            )
                            Text(
                                stringResource(R.string.help_launcher_icon),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.onSurfaceVariant,
                            )
                        }
                    }
                }
                NavigationRow(
                    Symbol.RESTORE,
                    stringResource(R.string.restore_default),
                    rowShape(last = true),
                ) {
                    confirmReset = true
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.restore_default)) },
            text = { Text(stringResource(R.string.reset_help)) },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReset = false
                        reset()
                    },
                ) {
                    Text(stringResource(R.string.restore))
                }
            },
        )
    }
}
