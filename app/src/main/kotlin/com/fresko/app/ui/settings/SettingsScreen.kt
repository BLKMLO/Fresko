package com.fresko.app.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fresko.app.BuildConfig
import com.fresko.app.ui.components.MainButton
import com.fresko.app.ui.components.relativeTime
import com.fresko.core.model.SourceId
import com.fresko.feature.checker.ManualCheck
import java.util.Date

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(viewModel::chooseBackupFolder)
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportTo)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importFrom)
    }
    SettingsContent(
        state = state,
        onBack = onBack,
        onToggleSource = { id, enabled -> viewModel.setSourceEnabled(id, enabled) },
        onInterval = { viewModel.setInterval(it) },
        onWifiOnly = { viewModel.setWifiOnly(it) },
        onCheckNow = viewModel::checkNow,
        backupActions = BackupActions(
            onChooseFolder = { pickFolder.launch(null) },
            onStopAuto = viewModel::stopAutoBackup,
            onExport = { export.launch(exportFileName()) },
            onImport = { import.launch(BACKUP_MIME_TYPES) },
        ),
    )
}

/** Actions de la section « Sauvegarde » (lanceurs du sélecteur de fichiers Android). */
class BackupActions(
    val onChooseFolder: () -> Unit = {},
    val onStopAuto: () -> Unit = {},
    val onExport: () -> Unit = {},
    val onImport: () -> Unit = {},
)

/** Types acceptés à l'import : certains gestionnaires de fichiers étiquettent mal le JSON. */
val BACKUP_MIME_TYPES = arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")

private fun exportFileName(): String =
    "fresko-sauvegarde-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.FRANCE).format(Date()) + ".json"

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onBack: () -> Unit = {},
    onToggleSource: (SourceId, Boolean) -> Unit = { _, _ -> },
    onInterval: (Int) -> Unit = {},
    onWifiOnly: (Boolean) -> Unit = {},
    onCheckNow: () -> Unit = {},
    backupActions: BackupActions = BackupActions(),
) {
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = 20.dp)) {
                    Row(
                        Modifier.padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                        }
                        Text("Réglages", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 4.dp))
                    }
                    MainButton(
                        when (state.manualCheck) {
                            ManualCheck.RUNNING -> "Vérification en cours…"
                            ManualCheck.WAITING -> "En attente de connexion…"
                            ManualCheck.IDLE -> "Vérifier maintenant"
                        },
                        onClick = onCheckNow,
                        enabled = state.manualCheck == ManualCheck.IDLE,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SectionLabel("Fréquence")
            IntervalPicker(state.intervalMinutes, onInterval)
            SettingRow("Wi-Fi uniquement", onClick = { onWifiOnly(!state.wifiOnly) }) {
                Switch(checked = state.wifiOnly, onCheckedChange = onWifiOnly)
            }
            SettingRow("Optimisation de la batterie", onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
            })

            SectionLabel("Sources")
            for (s in state.sources) {
                val works = "${s.trackedCount} œuvre${if (s.trackedCount > 1) "s" else ""}"
                SettingRow(
                    s.name,
                    if (s.host != null) "$works · ${s.host.removePrefix("www.")}" else works,
                    error = s.error.takeIf { s.enabled },
                    onClick = { onToggleSource(s.id, !s.enabled) },
                ) { Switch(checked = s.enabled, onCheckedChange = { onToggleSource(s.id, it) }) }
            }

            val backup = state.backup
            SectionLabel("Sauvegarde")
            SettingRow(
                "Sauvegarde automatique",
                backup.folder?.let { it + (backup.lastBackupAt?.let { t -> " · " + relativeTime(t) } ?: "") },
                error = backup.error,
                enabled = !backup.busy,
                onClick = backupActions.onChooseFolder,
            ) {
                Switch(
                    checked = backup.folder != null,
                    enabled = !backup.busy,
                    onCheckedChange = { if (it) backupActions.onChooseFolder() else backupActions.onStopAuto() },
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for ((label, action) in listOf("Exporter" to backupActions.onExport, "Restaurer" to backupActions.onImport)) {
                    FilledTonalButton(
                        onClick = action,
                        enabled = !backup.busy,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(label) }
                }
            }
            backup.message?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            Text(
                "Fresko ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 6.dp),
    )
}

/** Ligne de réglage : libellé, valeur courte éventuelle, commande à droite. */
@Composable
private fun SettingRow(
    title: String,
    value: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (value != null) {
                Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (error != null) {
                Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        trailing()
    }
}

/** Toutes les fréquences d'un coup d'œil ; la valeur choisie en jaune, comme un chapitre à lire. */
@Composable
private fun IntervalPicker(current: Int, onInterval: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (minutes in SettingsViewModel.INTERVALS) {
            val selected = minutes == current
            val (value, unit) = if (minutes < 60) minutes to "min" else minutes / 60 to "h"
            Column(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (selected) colors.tertiaryContainer else colors.surfaceContainer)
                    .selectable(selected, role = Role.RadioButton) { onInterval(minutes) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val ink = if (selected) colors.onTertiaryContainer else colors.onSurface
                Text("$value", style = MaterialTheme.typography.titleLarge, color = ink)
                Text(unit, style = MaterialTheme.typography.bodySmall, color = ink)
            }
        }
    }
}
