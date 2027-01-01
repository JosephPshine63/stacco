package dev.detoxz.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap

/** Le app controllate, con i nomi e i testi che cambiano dall'una all'altra. */
enum class AppChoice(
    val target: BlockerConfig.Target,
    val appName: Int,
    val videos: Int,
    val linksOnly: Int,
    val friendsDetail: Int,
    val question: Int,
) {
    YOUTUBE(
        BlockerConfig.youtube,
        R.string.youtube,
        R.string.shorts,
        R.string.hero_block_links_detail,
        R.string.friends_detail,
        R.string.pause_question_shorts,
    ),
    INSTAGRAM(
        BlockerConfig.instagram,
        R.string.instagram,
        R.string.reels,
        R.string.hero_block_chat_detail,
        R.string.friends_chat_detail,
        R.string.pause_question_reels,
    ),
}

data class HomeState(
    val app: AppChoice = AppChoice.YOUTUBE,
    val serviceOn: Boolean = false,
    val mode: ShortsMode = ShortsMode.BLOCK,
    val limit: Int = 3,
    val seenToday: Int = 0,
    val blockSection: Boolean = false,
    val allowLinks: Boolean = true,
    val linkExtra: Int = 2,
    val pause: Boolean = true,
    val pauseSeconds: Int = 5,
) {
    val remaining: Int get() = (limit - seenToday).coerceAtLeast(0)
}

@Composable
fun HomeScreen(
    state: HomeState,
    focus: FocusState,
    onOpenFocus: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onAppChange: (AppChoice) -> Unit,
    onModeChange: (ShortsMode) -> Unit,
    onLimitChange: (Int) -> Unit,
    onSectionChange: (Boolean) -> Unit,
    onLinksChange: (Boolean) -> Unit,
    onLinkExtraChange: (Int) -> Unit,
    onPauseChange: (Boolean) -> Unit,
    onPauseSecondsChange: (Int) -> Unit,
) {
    Scaffold { insets ->
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(insets)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header(state.serviceOn, onOpenAccessibility)
            Panel { FocusRow(focus, onOpenFocus) }
            AppPicker(state.app, onAppChange)
            Hero(state, onOpenAccessibility)
            ModeList(state, onModeChange, onLimitChange)
            Panel {
                LinksRow(state, onLinksChange, onLinkExtraChange)
                RowDivider()
                SectionRow(state, onSectionChange)
            }
            Panel { PauseRow(state, onPauseChange, onPauseSecondsChange) }
            Text(
                stringResource(R.string.privacy),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun Header(serviceOn: Boolean, onManage: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.app_name),
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        if (serviceOn) {
            TextButton(onManage) {
                Text(stringResource(R.string.status_on), color = MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}

@Composable
private fun FocusRow(focus: FocusState, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndDetail(
            stringResource(R.string.focus_title),
            if (focus.until != null) {
                stringResource(R.string.focus_until, focus.until)
            } else {
                stringResource(R.string.focus_detail)
            },
            Modifier.weight(1f),
        )
        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.headlineSmall)
    }
}

/** Ogni app ha scelte e conteggio propri: tutto ciò che sta sotto riguarda quella selezionata. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppPicker(selected: AppChoice, onChange: (AppChoice) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        AppChoice.entries.forEachIndexed { i, app ->
            SegmentedButton(
                selected = app == selected,
                onClick = { onChange(app) },
                shape = SegmentedButtonDefaults.itemShape(i, AppChoice.entries.size),
                icon = { AppLogo(app.target.packageName) },
            ) { Text(stringResource(app.appName)) }
        }
    }
}

/** Icona presa dall'app installata. Se manca resta solo il nome. */
@Composable
private fun AppLogo(packageName: String) {
    val packages = LocalContext.current.packageManager
    val icon = remember(packageName) {
        runCatching { packages.getApplicationIcon(packageName).toBitmap(LOGO_PX, LOGO_PX).asImageBitmap() }
            .getOrNull()
    }
    if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(SegmentedButtonDefaults.IconSize))
}

/** Risponde a una sola domanda: cosa succede adesso se apro uno Short o un Reel? */
@Composable
private fun Hero(state: HomeState, onEnable: () -> Unit) {
    val videos = stringResource(state.app.videos)
    val limited = state.serviceOn && state.mode == ShortsMode.LIMIT
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(216.dp), contentAlignment = Alignment.Center) {
            Ring(state)
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (limited) {
                    Text(
                        "${state.remaining}",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        pluralStringResource(R.plurals.remaining, state.remaining),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        stringResource(
                            when {
                                !state.serviceOn -> R.string.hero_off
                                state.mode == ShortsMode.BLOCK -> R.string.hero_block
                                else -> R.string.hero_allow
                            },
                            videos,
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Text(
            when {
                !state.serviceOn -> stringResource(R.string.status_off_detail)
                state.mode == ShortsMode.BLOCK ->
                    if (state.allowLinks) {
                        stringResource(state.app.linksOnly)
                    } else {
                        stringResource(R.string.hero_block_detail, stringResource(state.app.appName))
                    }
                state.mode == ShortsMode.ALLOW -> stringResource(
                    if (state.blockSection) R.string.hero_allow_section_detail else R.string.hero_allow_detail,
                    videos,
                )
                state.remaining == 0 -> stringResource(R.string.hero_done_detail)
                else -> stringResource(R.string.seen_today, state.seenToday, state.limit)
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!state.serviceOn) {
            Button(onEnable, Modifier.fillMaxWidth()) { Text(stringResource(R.string.status_enable)) }
        }
    }
}

/** Con un limite l'anello ha un tratto per ogni Short e si svuota man mano che li guardi. */
@Composable
private fun Ring(state: HomeState) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val target = when {
        !state.serviceOn || state.mode == ShortsMode.ALLOW -> 0f
        state.mode == ShortsMode.BLOCK -> 1f
        else -> state.remaining.toFloat() / state.limit
    }
    val fill by animateFloatAsState(target, label = "anello")
    val segments =
        if (state.mode == ShortsMode.LIMIT && state.limit <= MAX_SEGMENTS) state.limit else 1

    Canvas(Modifier.fillMaxSize()) {
        val gap = if (segments > 1) SEGMENT_GAP else 0f
        val step = 360f / segments
        repeat(segments) { i ->
            val start = -90f + i * step + gap / 2
            val sweep = step - gap
            arc(track, start, sweep)
            val part = (fill * segments - i).coerceIn(0f, 1f)
            if (part > 0f) arc(accent, start, sweep * part)
        }
    }
}

internal fun DrawScope.arc(color: Color, start: Float, sweep: Float) {
    val width = 12.dp.toPx()
    drawArc(
        color = color,
        startAngle = start,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        style = Stroke(width, cap = StrokeCap.Round),
    )
}

@Composable
private fun ModeList(
    state: HomeState,
    onModeChange: (ShortsMode) -> Unit,
    onLimitChange: (Int) -> Unit,
) {
    Panel(Modifier.selectableGroup()) {
        ModeRow(state.mode, ShortsMode.BLOCK, R.string.mode_block, R.string.mode_block_detail, onModeChange)
        RowDivider()
        ModeRow(state.mode, ShortsMode.LIMIT, R.string.mode_limit, R.string.mode_limit_detail, onModeChange)
        AnimatedVisibility(state.mode == ShortsMode.LIMIT) { 
            Stepper(
                value = state.limit,
                range = BlockerSettings.LIMIT_RANGE,
                label = pluralStringResource(R.plurals.per_day, state.limit, state.limit),
                less = R.string.limit_less,
                more = R.string.limit_more,
                onChange = onLimitChange,
            )
        }
        RowDivider()
        ModeRow(state.mode, ShortsMode.ALLOW, R.string.mode_allow, R.string.mode_allow_detail, onModeChange)
    }
}

@Composable
private fun ModeRow(
    selected: ShortsMode,
    mode: ShortsMode,
    title: Int,
    detail: Int,
    onChange: (ShortsMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected == mode, role = Role.RadioButton) { onChange(mode) }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndDetail(stringResource(title), stringResource(detail), Modifier.weight(1f))
        RadioButton(selected == mode, onClick = null)
    }
}

/** Con "Blocca" la scheda è già chiusa: l'interruttore lo mostra e non si può cambiare. */
@Composable
private fun SectionRow(state: HomeState, onChange: (Boolean) -> Unit) {
    val included = state.mode == ShortsMode.BLOCK
    val videos = stringResource(state.app.videos)
    SwitchRow(
        title = stringResource(R.string.section_title, videos),
        detail = stringResource(if (included) R.string.section_included else R.string.section_detail, videos),
        checked = included || state.blockSection,
        enabled = !included,
        onChange = onChange,
    )
}

/** Con "Consenti" si vedono già tutti: l'interruttore lo mostra e non si può cambiare. */
@Composable
private fun LinksRow(state: HomeState, onChange: (Boolean) -> Unit, onExtraChange: (Int) -> Unit) {
    val included = state.mode == ShortsMode.ALLOW
    SwitchRow(
        title = stringResource(R.string.friends_title, stringResource(state.app.videos)),
        detail = stringResource(if (included) R.string.friends_included else state.app.friendsDetail),
        checked = included || state.allowLinks,
        enabled = !included,
        onChange = onChange,
    )
    AnimatedVisibility(!included && state.allowLinks) {
        Stepper(
            value = state.linkExtra,
            range = BlockerSettings.LINK_EXTRA_RANGE,
            label = if (state.linkExtra == 0) {
                stringResource(R.string.friends_extra_none)
            } else {
                pluralStringResource(R.plurals.friends_extra, state.linkExtra, state.linkExtra)
            },
            less = R.string.friends_less,
            more = R.string.friends_more,
            onChange = onExtraChange,
        )
    }
}

@Composable
private fun PauseRow(state: HomeState, onChange: (Boolean) -> Unit, onSecondsChange: (Int) -> Unit) {
    SwitchRow(
        title = stringResource(R.string.pause_title),
        detail = stringResource(R.string.pause_detail),
        checked = state.pause,
        enabled = true,
        onChange = onChange,
    )
    AnimatedVisibility(state.pause) {
        Stepper(
            value = state.pauseSeconds,
            range = BlockerSettings.PAUSE_RANGE,
            label = pluralStringResource(R.plurals.pause_seconds, state.pauseSeconds, state.pauseSeconds),
            less = R.string.pause_less,
            more = R.string.pause_more,
            onChange = onSecondsChange,
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    detail: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndDetail(title, detail, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun Stepper(
    value: Int,
    range: IntRange,
    label: String,
    less: Int,
    more: Int,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton("−", less, value > range.first) { onChange(value - 1) }
        Text(label, style = MaterialTheme.typography.titleLarge)
        StepButton("+", more, value < range.last) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(symbol: String, description: Int, enabled: Boolean, onClick: () -> Unit) {
    val label = stringResource(description)
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(52.dp).semantics { contentDescription = label },
    ) { Text(symbol, style = MaterialTheme.typography.headlineSmall) }
}

@Composable
private fun TitleAndDetail(title: String, detail: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            detail,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
internal fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) { Column(modifier) { content() } }
}

@Composable
private fun RowDivider() = HorizontalDivider(Modifier.padding(horizontal = 20.dp))

private const val LOGO_PX = 96
private const val MAX_SEGMENTS = 12
private const val SEGMENT_GAP = 12f
