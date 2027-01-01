package dev.detoxz.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class FocusState(
    val serviceOn: Boolean = false,
    val apps: Set<String> = emptySet(),
    val steps: Int = 2,
    /** Ora di fine, o null se il Focus non è in corso. */
    val until: String? = null,
)

/** Scelta delle app e della durata. A Focus avviato si può solo terminarlo, dopo un'attesa. */
@Composable
fun FocusScreen(
    state: FocusState,
    onBack: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onAppChange: (String, Boolean) -> Unit,
    onStepsChange: (Int) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val installed by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.Default) { installedApps(context) }
    }
    // Le app già scelte stanno in cima; toccandole l'ordine non cambia sotto le dita.
    val chosenFirst = remember { state.apps }
    var search by rememberSaveable { mutableStateOf("") }
    val visible = installed.orEmpty()
        .filter { it.name.contains(search.trim(), ignoreCase = true) }
        .sortedByDescending { it.packageName in chosenFirst }
    val running = state.until != null

    Scaffold(
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                when {
                    state.until != null -> StopButton(onStop)
                    !state.serviceOn -> Button(onOpenAccessibility, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.status_enable))
                    }
                    else -> Button(onStart, Modifier.fillMaxWidth(), enabled = state.apps.isNotEmpty()) {
                        Text(stringResource(R.string.focus_start))
                    }
                }
            }
        },
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.focus_title),
                            modifier = Modifier.weight(1f).semantics { heading() },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TextButton(onBack) { Text(stringResource(R.string.focus_close)) }
                    }
                    Text(
                        if (state.until != null) {
                            stringResource(R.string.focus_until, state.until)
                        } else {
                            stringResource(R.string.focus_detail)
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (running && !state.serviceOn) {
                        Text(stringResource(R.string.focus_service_off), color = MaterialTheme.colorScheme.error)
                        Button(onOpenAccessibility, Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.status_enable))
                        }
                    }
                    if (!running) {
                        val minutes = state.steps * FocusSession.STEP_MINUTES
                        Panel(Modifier.padding(top = 20.dp)) {
                            Stepper(
                                value = state.steps,
                                range = FocusSession.STEPS,
                                label = pluralStringResource(R.plurals.focus_minutes, minutes, minutes),
                                less = R.string.focus_less,
                                more = R.string.focus_more,
                                onChange = onStepsChange,
                            )
                        }
                    }
                    Text(
                        pluralStringResource(R.plurals.focus_apps, state.apps.size, state.apps.size),
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        label = { Text(stringResource(R.string.focus_search)) },
                        singleLine = true,
                    )
                }
            }
            items(visible, key = { it.packageName }) { app ->
                AppRow(app, app.packageName in state.apps, enabled = !running) { onAppChange(app.packageName, it) }
            }
        }
    }
}

@Composable
private fun AppRow(app: InstalledApp, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val packages = LocalContext.current.packageManager
        val icon by produceState<ImageBitmap?>(null, app.packageName) {
            value = withContext(Dispatchers.Default) {
                runCatching { packages.getApplicationIcon(app.packageName).toBitmap(ICON_PX, ICON_PX).asImageBitmap() }
                    .getOrNull()
            }
        }
        Box(Modifier.size(36.dp)) { icon?.let { Image(it, contentDescription = null, Modifier.fillMaxSize()) } }
        Text(app.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
    }
}

/** Terminare prima richiede di aspettare: il tempo di ripensarci. */
@Composable
private fun StopButton(onStop: () -> Unit) {
    var asked by remember { mutableStateOf(false) }
    var left by remember { mutableIntStateOf(STOP_WAIT_SECONDS) }
    LaunchedEffect(asked) {
        while (asked && left > 0) {
            delay(1000)
            left--
        }
    }
    OutlinedButton(
        onClick = { if (asked) onStop() else asked = true },
        modifier = Modifier.fillMaxWidth(),
        enabled = !asked || left == 0,
    ) {
        Text(
            when {
                !asked -> stringResource(R.string.focus_stop)
                left > 0 -> pluralStringResource(R.plurals.focus_stop_wait, left, left)
                else -> stringResource(R.string.focus_stop_now)
            },
        )
    }
}

private const val ICON_PX = 108
private const val STOP_WAIT_SECONDS = 10
