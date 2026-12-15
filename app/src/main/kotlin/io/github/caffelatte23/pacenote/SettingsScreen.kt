package io.github.caffelatte23.pacenote

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
import android.provider.Settings.EXTRA_APP_PACKAGE
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.caffelatte23.pacenote.core.LateTolerance
import io.github.caffelatte23.pacenote.core.WeekStart
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.LocalSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal typealias SaveSetting = (String, String) -> Unit

@Composable
internal fun PreferencePage(
    title: Int,
    onBack: () -> Unit,
    content: @Composable (SaveSetting) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val repository = (LocalContext.current.applicationContext as PacenoteApplication).container.repository
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(
                rememberScrollState(),
            ).padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.clickable(role = Role.Button, onClick = onBack).heightIn(min = 48.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Label(stringResource(R.string.settings_back), color = colors.accentStrong)
        }
        Label(stringResource(title), size = 24)
        if (failed) Label(stringResource(R.string.settings_error), color = colors.lateFg)
        content { key, value ->
            scope.launch {
                failed =
                    try {
                        repository.settings.save(key, value)
                        false
                    } catch (_: android.database.sqlite.SQLiteException) {
                        true
                    }
            }
        }
    }
}

@Composable
internal fun SettingsScreen(
    onBack: () -> Unit,
    onTheme: () -> Unit,
) {
    val settings = LocalSettings.current
    val colors = LocalPacenoteColors.current
    PreferencePage(R.string.settings, onBack) { save ->
        Section(R.string.settings_appearance) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onTheme).heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Label(stringResource(R.string.theme_picker), Modifier.weight(1f), size = 15)
                Spacer(Modifier.size(14.dp).background(settings.theme.palette.ringWeek, CircleShape))
                Label(stringResource(settings.theme.title), color = colors.muted)
                Label(stringResource(R.string.summary_right), Modifier.clearAndSetSemantics {}, color = colors.muted)
            }
            Divider()
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Label(stringResource(R.string.settings_week), Modifier.weight(1f), size = 15)
                Choices(
                    listOf(R.string.settings_mon, R.string.settings_sun),
                    settings.weekStart.ordinal,
                    Modifier.weight(1f),
                ) {
                    save("week_start", if (it == WeekStart.MONDAY.ordinal) "mon" else "sun")
                }
            }
            Divider()
            Description(
                R.string.settings_tolerance,
                stringResource(R.string.settings_threshold, settings.tolerance.threshold),
            )
            Choices(
                listOf(R.string.settings_strict, R.string.settings_normal, R.string.settings_loose),
                settings.tolerance.ordinal,
            ) {
                save("late_tolerance", LateTolerance.entries[it].name.lowercase())
            }
        }
        Notifications(save)
        Backup()
        val context = LocalContext.current
        val version =
            remember(context) {
                context.packageManager
                    .getPackageInfo(
                        context.packageName,
                        android.content.pm.PackageManager.PackageInfoFlags
                            .of(0),
                    ).versionName
                    .orEmpty()
            }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ManageLabel(stringResource(R.string.settings_version, version), 12.sp, color = colors.muted)
        }
    }
}

@Composable
private fun Section(
    title: Int,
    content: @Composable () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(stringResource(title), Modifier.padding(start = 4.dp, top = 6.dp), size = 13, color = colors.muted)
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    colors.surface,
                    RoundedCornerShape(24.dp),
                ).padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun Divider() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(LocalPacenoteColors.current.track))
}

@Composable
private fun Description(
    title: Int,
    note: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Label(stringResource(title), size = 15)
        ManageLabel(note, 12.sp, color = LocalPacenoteColors.current.muted)
    }
}

@Composable
private fun Choices(
    labels: List<Int>,
    selected: Int,
    modifier: Modifier = Modifier,
    choose: (Int) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Row(modifier.selectableGroup().background(colors.track, RoundedCornerShape(24.dp)).padding(3.dp)) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(
                        1f,
                    ).background(
                        selectionColor(active, colors.surface, colors.track),
                        RoundedCornerShape(22.dp),
                    ).selectable(active, role = Role.RadioButton) {
                        choose(index)
                    }.heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                ManageLabel(
                    stringResource(label),
                    13.sp,
                    color = selectionColor(active, colors.accentStrong, colors.secondaryOnTrack),
                    bold = active,
                )
            }
        }
    }
}

@Composable
internal fun PreferenceSwitch(
    title: Int,
    note: Int,
    enabled: Boolean,
    change: (Boolean) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Row(
        Modifier.fillMaxWidth().toggleable(enabled, role = Role.Switch, onValueChange = change).heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Description(title, stringResource(note), Modifier.weight(1f))
        Box(
            Modifier
                .size(
                    52.dp,
                    32.dp,
                ).background(if (enabled) colors.accentStrong else colors.muted, CircleShape)
                .padding(3.dp),
            contentAlignment = if (enabled) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Spacer(Modifier.size(26.dp).background(colors.surface, CircleShape))
        }
    }
}

@Composable
private fun Notifications(save: SaveSetting) {
    val context = LocalContext.current
    var blocked by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        blocked = !requireNotNull(context.getSystemService(NotificationManager::class.java)).remindersEnabled()
        onPauseOrDispose {}
    }
    val requestPermission = rememberNotificationRequest()
    val settings = LocalSettings.current
    val colors = LocalPacenoteColors.current
    var expanded by remember(settings.notifications) { mutableStateOf(false) }
    Section(R.string.settings_notifications) {
        PreferenceSwitch(R.string.settings_notify, R.string.settings_notify_note, settings.notifications) {
            save("notifications_enabled", it.toString())
            if (it) requestPermission()
        }
        if (settings.notifications && blocked) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) {
                        val intent = Intent(ACTION_APP_NOTIFICATION_SETTINGS)
                        context.startActivity(intent.putExtra(EXTRA_APP_PACKAGE, context.packageName))
                    }.heightIn(min = 48.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Label(stringResource(R.string.notifications_blocked))
            }
        }
        Divider()
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, enabled = settings.notifications) {
                    expanded = !expanded
                }.heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Description(R.string.settings_time, stringResource(R.string.settings_time_note), Modifier.weight(1f))
            Label(
                settings.morning.toString(),
                Modifier.background(colors.track, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
                size = 16,
                color = if (settings.notifications) colors.ink else colors.secondaryOnTrack,
            )
        }
        if (expanded) TimePicker(settings.morning) { save("morning_time", it.toString()) }
    }
}

@Composable
private fun Backup() {
    val context = LocalContext.current
    val backup = (context.applicationContext as PacenoteApplication).container.repository.backup
    val resolver = context.contentResolver
    val scope = rememberCoroutineScope()
    var pending by rememberSaveable { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }

    fun transfer(
        success: Int,
        failure: Int,
        action: suspend () -> Unit,
    ) {
        busy = true
        message = null
        scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { action() } }
            ensureActive()
            message = if (result.isSuccess) success else failure
            busy = false
        }
    }

    val export =
        rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
            if (uri != null) {
                transfer(R.string.backup_saved, R.string.backup_export_error) {
                    val json = backup.exportJson()
                    checkNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(json) }
                }
            }
        }
    val open = rememberLauncherForActivityResult(OpenDocument()) { pending = it }
    Section(R.string.settings_data) {
        Description(R.string.settings_backup, stringResource(R.string.settings_backup_note))
        Divider()
        RoutineAction(R.string.settings_export, enabled = !busy) { export.launch("pacenote.json") }
        Divider()
        RoutineAction(R.string.settings_import, enabled = !busy) { open.launch(arrayOf("application/json")) }
        message?.let { Label(stringResource(it)) }
    }
    pending?.let { uri ->
        RestoreConfirmation({ pending = null }) {
            pending = null
            transfer(R.string.backup_restored, R.string.backup_import_error) {
                backup.restore(checkNotNull(resolver.openInputStream(uri)).bufferedReader().use { it.readText() })
            }
        }
    }
}

@Composable
private fun RestoreConfirmation(
    dismiss: () -> Unit,
    restore: () -> Unit,
) {
    val colors = LocalPacenoteColors.current
    Dialog(dismiss) {
        Column(
            Modifier
                .background(
                    colors.surface,
                    RoundedCornerShape(24.dp),
                ).verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Label(stringResource(R.string.backup_warning), size = 16)
            Row {
                RoutineAction(R.string.dismiss_action, Modifier.weight(1f), action = dismiss)
                RoutineAction(R.string.backup_replace, Modifier.weight(1f), highlighted = true, action = restore)
            }
        }
    }
}
