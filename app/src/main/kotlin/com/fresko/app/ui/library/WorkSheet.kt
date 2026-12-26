package com.fresko.app.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fresko.app.ui.components.CoverWithChapter
import com.fresko.app.ui.components.MainButton
import com.fresko.app.ui.components.relativeTime
import com.fresko.app.ui.components.shortChapter
import com.fresko.core.data.db.WorkEntity
import com.fresko.core.model.WorkKey
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Fiche d'une œuvre suivie : dernier chapitre, sources (une ou plusieurs), réglage accès
 * anticipé par source, actions. Lu / non lu et « Ne plus suivre » portent sur toute l'œuvre.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkSheet(
    item: TrackedItem,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
    onToggleEarly: (WorkKey, Boolean) -> Unit,
    onMarkRead: () -> Unit,
    onMarkUnread: () -> Unit,
    onRemoveSource: (WorkKey) -> Unit,
    onAddSource: () -> Unit,
    onUntrack: () -> Unit,
    /** Œuvre introuvable (renommée, retirée…) : relancer une recherche sur son titre. */
    onSearchAgain: (String) -> Unit = {},
) {
    val e = item.entity
    // Suppression demandée, en attente de confirmation.
    var confirm by remember { mutableStateOf<PendingRemoval?>(null) }
    confirm?.let { pending ->
        ConfirmRemovalDialog(
            pending = pending,
            title = e.title,
            onConfirm = {
                confirm = null
                when (pending) {
                    is PendingRemoval.All -> onUntrack()
                    is PendingRemoval.OneSource -> onRemoveSource(pending.member.entity.key)
                }
            },
            onDismiss = { confirm = null },
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        contentWindowInsets = { WindowInsets.systemBars.only(WindowInsetsSides.Top) },
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f))
        },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            SheetTop(item, onRead = {
                onOpen(e.chapterUrl ?: e.url)
                if (item.isUnread) onMarkRead()
            })
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (item.members.any { it.entity.chapterUrl != null }) {
                            FilledTonalButton(
                                onClick = if (item.isUnread) onMarkRead else onMarkUnread,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f),
                            ) { Text(if (item.isUnread) "Marquer lu" else "Marquer non lu", maxLines = 1) }
                        }
                        FilledTonalButton(
                            onClick = { onOpen(e.url) },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f),
                        ) { Text("Page de l'œuvre", maxLines = 1) }
                    }

                    for (failed in item.inError) {
                        val f = failed.entity
                        Column {
                            Text(
                                "Échec de la vérification" + (if (item.isGroup) " (${failed.source.name})" else "") +
                                    (f.checkErrorAt?.let { " · " + relativeTime(it) } ?: ""),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                f.checkError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { onSearchAgain(f.title) }, contentPadding = PaddingValues(0.dp)) {
                                Text("Rechercher à nouveau")
                            }
                        }
                    }

                    Sources(item, onOpen, onToggleEarly, { confirm = PendingRemoval.OneSource(it) }, onAddSource)

                    TextButton(
                        onClick = { confirm = PendingRemoval.All(item.members.size) },
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Ne plus suivre") }
                }
            }
        }
    }
}

/** Haut de la fiche, sur le bloc bleu : couverture, titre et lecture. */
@Composable
private fun SheetTop(item: TrackedItem, onRead: () -> Unit) {
    val e = item.entity
    val muted = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverWithChapter(
                item.cover.entity.coverUrl, e.title, item.cover.source.id,
                chapter = if (e.chapterUrl != null) shortChapter(e.chapterNumber, e.chapterLabel) else null,
                unread = item.isUnread,
                early = e.chapterEarlyAccess,
                modifier = Modifier.width(132.dp).aspectRatio(0.7f),
            )
            Column(Modifier.weight(1f).padding(start = 18.dp)) {
                Text(e.title, style = MaterialTheme.typography.headlineMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (e.chapterUrl == null) "Pas encore vérifiée"
                    else e.chapterPublishedAt?.let { "Sorti " + relativeTime(it) } ?: item.source.name,
                    style = MaterialTheme.typography.bodyMedium,
                )
                item.members.mapNotNull { it.entity.trackedAt }.minOrNull()?.let {
                    Text(
                        "Suivie depuis le " + DateFormat.getDateInstance(DateFormat.LONG, Locale.FRANCE).format(Date(it)),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        MainButton(
            if (e.chapterUrl != null) "Lire le " + shortChapter(e.chapterNumber, e.chapterLabel).lowercase()
            else "Ouvrir l'œuvre",
            onClick = onRead,
        )
    }
}

/** « Ch. 281 · il y a 3 j ». */
private fun chapterLine(e: WorkEntity): String =
    if (e.chapterUrl == null) "Pas encore vérifiée"
    else shortChapter(e.chapterNumber, e.chapterLabel) + (e.chapterPublishedAt?.let { " · " + relativeTime(it) } ?: "")

/** Sources de l'œuvre : dernier chapitre de chacune, accès anticipé, retrait ; ajout d'une source. */
@Composable
private fun Sources(
    item: TrackedItem,
    onOpen: (String) -> Unit,
    onToggleEarly: (WorkKey, Boolean) -> Unit,
    onRemoveSource: (Member) -> Unit,
    onAddSource: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text("Sources", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 6.dp))
        for (m in item.members) {
            val me = m.entity
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(m.source.name, style = MaterialTheme.typography.titleMedium)
                    if (item.isGroup) {
                        Text(
                            chapterLine(me),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (me.title != item.entity.title) {
                            Text(
                                me.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (item.isGroup) {
                    TextButton(onClick = { onOpen(me.chapterUrl ?: me.url) }) { Text("Ouvrir") }
                    IconButton(onClick = { onRemoveSource(m) }) {
                        Icon(
                            Icons.Filled.Close, contentDescription = "Retirer ${m.source.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (m.source.hasEarlyAccess) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Alertes en accès anticipé", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = me.notifyEarlyAccess, onCheckedChange = { onToggleEarly(me.key, it) })
                }
            }
        }
        TextButton(onClick = onAddSource, contentPadding = PaddingValues(0.dp)) { Text("Ajouter une source") }
    }
}

/** Suppression à confirmer : toute l'œuvre, ou une seule de ses sources. */
private sealed interface PendingRemoval {
    data class All(val sourceCount: Int) : PendingRemoval
    data class OneSource(val member: Member) : PendingRemoval
}

@Composable
private fun ConfirmRemovalDialog(
    pending: PendingRemoval,
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (heading, text, action) = when (pending) {
        is PendingRemoval.All -> Triple(
            "Ne plus suivre « $title » ?",
            if (pending.sourceCount > 1) "Elle sera retirée de ses ${pending.sourceCount} sources." else null,
            "Ne plus suivre",
        )
        is PendingRemoval.OneSource -> Triple(
            "Retirer ${pending.member.source.name} ?",
            "Les autres sources restent suivies.",
            "Retirer",
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(heading, style = MaterialTheme.typography.titleLarge) },
        text = text?.let { { Text(it) } },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(action) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}
