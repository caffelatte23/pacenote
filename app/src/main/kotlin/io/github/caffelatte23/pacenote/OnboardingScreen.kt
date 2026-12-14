package io.github.caffelatte23.pacenote

import android.Manifest
import android.database.sqlite.SQLiteException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import kotlinx.coroutines.launch

private enum class Step { WELCOME, CHOOSE, NOTICE }

@Composable
internal fun OnboardingScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val context = LocalContext.current
    val settings = (context.applicationContext as PacenoteApplication).container.repository.settings
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableStateOf(Step.WELCOME) }
    var picked by rememberSaveable { mutableStateOf(listOf(Example.RUN, Example.READ)) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    fun finish() {
        if (saving) return
        saving = true
        scope.launch {
            try {
                val examples = Example.entries.filter { it in picked }.map { it.input(resources.getString(it.title)) }
                settings.completeOnboarding(examples)
                onDone()
            } catch (_: SQLiteException) {
                saving = false
                failed = true
            }
        }
    }
    val back = {
        if (!saving) {
            failed = false
            if (editing) editing = false else step = Step.entries[step.ordinal - 1]
        }
    }
    BackHandler(step != Step.WELCOME, back)
    if (editing) {
        EditScreen(null, onClose = back, modifier = modifier, onSaveComplete = {
            picked = emptyList()
            editing = false
            step = Step.NOTICE
        })
    } else {
        Column(modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
            StepHeader(step, back)
            key(step) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (step) {
                        Step.WELCOME -> Welcome()
                        Step.CHOOSE -> Examples(picked, { picked = picked.toggle(it) }, { editing = true })
                        Step.NOTICE -> Notice()
                    }
                }
            }
            if (failed) Label(stringResource(R.string.edit_failed))
            StepActions(step, picked.size, saving, { step = it }, { finish() })
        }
    }
}

@Composable
private fun StepActions(
    step: Step,
    count: Int,
    saving: Boolean,
    onNext: (Step) -> Unit,
    onFinish: () -> Unit,
) {
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onFinish() }
    Column {
        when (step) {
            Step.WELCOME -> {
                Action(stringResource(R.string.intro_start)) { onNext(Step.CHOOSE) }
            }

            Step.CHOOSE -> {
                val label =
                    if (count == 0) {
                        stringResource(R.string.intro_none)
                    } else {
                        stringResource(R.string.intro_next, count)
                    }
                Action(label, enabled = count > 0) { onNext(Step.NOTICE) }
            }

            Step.NOTICE -> {
                Action(stringResource(R.string.intro_allow), enabled = !saving) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                Action(stringResource(R.string.intro_later), primary = false, enabled = !saving, onClick = onFinish)
            }
        }
    }
}

@Composable
private fun StepHeader(
    step: Step,
    back: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val description = stringResource(R.string.intro_step, step.ordinal + 1)
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        if (step != Step.WELCOME) {
            Box(
                Modifier
                    .align(
                        Alignment.CenterStart,
                    ).clickable(role = Role.Button, onClick = back)
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Label(stringResource(R.string.detail_back))
            }
        }
        Row(
            Modifier.semantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Step.entries.forEach { current ->
                val width = if (current == step) 22.dp else 8.dp
                val color = if (current == step) colors.accentStrong else colors.track
                Spacer(Modifier.size(width, 8.dp).background(color, CircleShape))
            }
        }
    }
}

@Composable
private fun Action(
    text: String,
    enabled: Boolean = true,
    primary: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val background =
        if (!primary) {
            colors.bg
        } else if (enabled) {
            colors.accentStrong
        } else {
            colors.track
        }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(background)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp),
        contentAlignment = Alignment.Center,
    ) {
        val foreground = colors.extras?.accentOn ?: colors.surface
        Label(text, size = 16, color = if (enabled && primary) foreground else colors.ink)
    }
}

@Composable
private fun Welcome() {
    val colors = LocalPacenoteColors.current
    Column(Modifier.padding(horizontal = 8.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(28.dp)) {
        Label(stringResource(R.string.app_name), size = 15, color = colors.accentStrong)
        Label(stringResource(R.string.intro_title), size = 32)
        Label(stringResource(R.string.intro_body), size = 15)
        Column(
            Modifier.background(colors.surface, RoundedCornerShape(24.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Initial(Example.RUN)
                Label(stringResource(R.string.example_run), Modifier.weight(1f), size = 15)
                Label(stringResource(R.string.now_count, 1, 2), size = 17)
            }
            PreviewBar()
            Label(stringResource(R.string.intro_hint), size = 12, color = colors.muted)
        }
    }
}

private const val MARKER = 0.57f
private const val EXPECTED = 1.14

@Composable
private fun PreviewBar() {
    val colors = LocalPacenoteColors.current
    val description = stringResource(R.string.now_pace, 2, 1, EXPECTED)
    Box(
        Modifier.fillMaxWidth().semantics { contentDescription = description },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Spacer(Modifier.weight(1f).height(10.dp).background(colors.okFg, CircleShape))
            Spacer(Modifier.weight(1f).height(10.dp).background(colors.track, CircleShape))
        }
        Box(Modifier.fillMaxWidth(MARKER), contentAlignment = Alignment.CenterEnd) {
            Spacer(Modifier.width(3.dp).height(18.dp).background(colors.ink, CircleShape))
        }
    }
}

@Composable
private fun Initial(example: Example) {
    val colors = LocalPacenoteColors.current
    Box(
        Modifier.size(40.dp).background(colors.pairs[example.ordinal].soft, CircleShape).clearAndSetSemantics {
        },
        contentAlignment = Alignment.Center,
    ) {
        Label(stringResource(example.title).take(1), size = 15)
    }
}

@Composable
private fun Examples(
    picked: List<Example>,
    toggle: (Example) -> Unit,
    create: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Label(stringResource(R.string.intro_choose), size = 26)
        Label(stringResource(R.string.intro_edit), color = colors.muted)
        Example.entries.forEach { example ->
            val on = example in picked
            val shape = RoundedCornerShape(20.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.surface)
                    .then(if (on) Modifier.border(2.dp, colors.accentStrong, shape) else Modifier)
                    .toggleable(on, role = Role.Checkbox) {
                        toggle(example)
                    }.heightIn(min = 64.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Initial(example)
                Column(Modifier.weight(1f)) {
                    Label(stringResource(example.title), size = 16)
                    Label(example.frequency(), size = 12, color = colors.muted)
                }
                Box(
                    Modifier
                        .size(26.dp)
                        .clearAndSetSemantics {
                        }.then(
                            if (on) {
                                Modifier.background(
                                    colors.accentStrong,
                                    CircleShape,
                                )
                            } else {
                                Modifier.border(2.dp, colors.track, CircleShape)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (on) {
                        Label(
                            stringResource(R.string.intro_checked),
                            color =
                                colors.extras?.accentOn ?: colors.surface,
                        )
                    }
                }
            }
        }
        Action(stringResource(R.string.intro_custom), primary = false, onClick = create)
    }
}

@Composable
private fun Notice() {
    val colors = LocalPacenoteColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Label(stringResource(R.string.intro_notice), Modifier.padding(top = 28.dp), size = 26)
        Label(stringResource(R.string.intro_permission), Modifier.padding(vertical = 18.dp))
        Column(Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(20.dp)).padding(18.dp)) {
            Label(stringResource(R.string.intro_time), size = 12, color = colors.muted)
            Label(stringResource(R.string.intro_sample))
            Label(stringResource(R.string.intro_days), size = 12, color = colors.muted)
        }
    }
}

private fun List<Example>.toggle(item: Example) = if (item in this) this - item else this + item
