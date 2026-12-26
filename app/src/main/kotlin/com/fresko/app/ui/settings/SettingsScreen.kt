package com.fresko.app.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fresko.app.BuildConfig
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

@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                title = { Text("Réglages", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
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

            SectionLabel("Vérification")
            IntervalRow(state.intervalMinutes, onInterval)
            SettingRow("Wi-Fi uniquement", onClick = { onWifiOnly(!state.wifiOnly) }) {
                Switch(checked = state.wifiOnly, onCheckedChange = onWifiOnly)
            }
            SettingRow("Optimisation de la batterie", onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
            })
            SettingRow(
                when (state.manualCheck) {
                    ManualCheck.RUNNING -> "Vérification en cours…"
                    ManualCheck.WAITING -> "En attente de connexion…"
                    ManualCheck.IDLE -> "Vérifier maintenant"
                },
                enabled = state.manualCheck == ManualCheck.IDLE,
                onClick = onCheckNow,
            ) {
                if (state.manualCheck == ManualCheck.RUNNING) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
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
            SettingRow("Exporter", enabled = !backup.busy, onClick = backupActions.onExport)
            SettingRow("Restaurer", enabled = !backup.busy, onClick = backupActions.onImport)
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
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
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

@Composable
private fun IntervalRow(current: Int, onInterval: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingRow("Fréquence", onClick = { open = true }) {
        Box {
            Text(
                formatInterval(current),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                for (minutes in SettingsViewModel.INTERVALS) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                formatInterval(minutes),
                                color = if (minutes == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        onClick = {
                            open = false
                            onInterval(minutes)
                        },
                    )
                }
            }
        }
    }
}

private fun formatInterval(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    else -> "${minutes / 60} h"
}
