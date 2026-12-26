package com.fresko.app.ui.library

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fresko.app.R
import com.fresko.app.challenge.ChallengeActivity
import com.fresko.app.ui.components.Cover
import com.fresko.app.ui.components.EarlyAccessIcon
import com.fresko.app.ui.components.Placeholder
import com.fresko.app.ui.components.daysSince
import com.fresko.app.ui.components.relativeTime
import com.fresko.app.ui.components.shortChapter
import com.fresko.app.ui.settings.BACKUP_MIME_TYPES
import com.fresko.core.model.WorkInfo
import com.fresko.core.model.WorkKey
import com.fresko.feature.checker.ChapterNotifier
import com.fresko.feature.checker.ManualCheck
import kotlinx.coroutines.delay

@Composable
fun LibraryScreen(viewModel: LibraryViewModel, onOpenSettings: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val challenge = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            Toast.makeText(context, "Vérification réussie.", Toast.LENGTH_SHORT).show()
            viewModel.onChallengeSolved()
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.restore(uri) { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }
    // Revérifié à chaque retour sur l'écran (l'utilisateur a pu changer le réglage entre-temps).
    var notificationsOff by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        notificationsOff = !ChapterNotifier.notificationsAllowed(context)
        onPauseOrDispose { }
    }
    LibraryContent(
        state = state.copy(notificationsOff = notificationsOff),
        actions = LibraryActions(
            onCancelCheck = viewModel::cancelCheck,
            onOpenNotificationSettings = {
                runCatching {
                    context.startActivity(
                        Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }
            },
            onQueryChange = viewModel::onQueryChange,
            onClearQuery = viewModel::clearQuery,
            onRefresh = viewModel::checkNow,
            onTrack = viewModel::track,
            onUntrack = viewModel::untrack,
            onUntrackAll = viewModel::untrackAll,
            onStartLink = viewModel::startLinking,
            onCancelLink = viewModel::cancelLinking,
            onLink = viewModel::link,
            onToggleEarly = viewModel::setNotifyEarlyAccess,
            onMarkRead = viewModel::markRead,
            onMarkUnread = viewModel::markUnread,
            onOpenSettings = onOpenSettings,
            onRestoreBackup = { restore.launch(BACKUP_MIME_TYPES) },
            onSolveChallenge = { url -> challenge.launch(ChallengeActivity.intent(context, url)) },
        ),
    )
}

/** Actions de l'écran (séparées du ViewModel pour garder l'écran sans état). */
class LibraryActions(
    val onQueryChange: (String) -> Unit = {},
    val onClearQuery: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onTrack: (WorkInfo) -> Unit = {},
    /** Ne plus suivre une source de l'œuvre. */
    val onUntrack: (WorkKey) -> Unit = {},
    /** Ne plus suivre l'œuvre sur aucune source. */
    val onUntrackAll: (WorkKey) -> Unit = {},
    /** Ajouter une source à l'œuvre : ouvre la recherche sur son titre. */
    val onStartLink: (WorkKey) -> Unit = {},
    val onCancelLink: () -> Unit = {},
    /** Rattache un résultat de recherche à l'œuvre en cours de complément. */
    val onLink: (WorkInfo) -> Unit = {},
    val onToggleEarly: (WorkKey, Boolean) -> Unit = { _, _ -> },
    val onMarkRead: (WorkKey) -> Unit = {},
    val onMarkUnread: (WorkKey) -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onRestoreBackup: () -> Unit = {},
    val onSolveChallenge: (url: String) -> Unit = {},
    /** Annule un check manuel qui attend le réseau. */
    val onCancelCheck: () -> Unit = {},
    val onOpenNotificationSettings: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryContent(state: LibraryUiState, actions: LibraryActions, initialSelection: WorkKey? = null) {
    val context = LocalContext.current
    val open: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { Toast.makeText(context, "Aucune application pour ouvrir ce lien.", Toast.LENGTH_LONG).show() }
    }
    var selectedKey by remember { mutableStateOf(initialSelection) }
    // Retour pendant l'ajout d'une source : on l'annule (au lieu de quitter l'app).
    BackHandler(enabled = state.linking != null) { actions.onCancelLink() }
    // Retour pendant une recherche : on efface la recherche (au lieu de quitter l'app).
    BackHandler(enabled = state.linking == null && state.query.isNotEmpty()) { actions.onClearQuery() }
    val selected = state.tracked.firstOrNull { it.contains(selectedKey) }

    // Check manuel en file : au-delà de 2 s, c'est qu'il attend le réseau → on arrête le
    // spinner et on l'explique (avant, il tournait indéfiniment hors connexion).
    var waitingLong by remember { mutableStateOf(false) }
    LaunchedEffect(state.manualCheck) {
        waitingLong = false
        if (state.manualCheck == ManualCheck.WAITING) {
            delay(2_000)
            waitingLong = true
        }
    }
    val refreshing = state.manualCheck == ManualCheck.RUNNING ||
        (state.manualCheck == ManualCheck.WAITING && !waitingLong)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = actions.onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                item(key = "header") { Header(state, actions.onOpenSettings) }
                state.linking?.let { target ->
                    item(key = "linking") {
                        Notice(
                            "Ajouter une source",
                            target.entity.title,
                            action = "Annuler", onAction = actions.onCancelLink,
                        )
                    }
                }
                for ((host, url) in state.pendingChallenges) {
                    item(key = "challenge:$host") {
                        Notice(
                            "Vérification anti-robot", host,
                            action = "Ouvrir", onAction = { actions.onSolveChallenge(url) },
                        )
                    }
                }
                if (state.manualCheck == ManualCheck.WAITING && waitingLong) {
                    item(key = "waiting") {
                        Notice("Pas de connexion", action = "Annuler", onAction = actions.onCancelCheck)
                    }
                }
                if (state.notificationsOff && state.tracked.isNotEmpty()) {
                    item(key = "notifoff") {
                        Notice("Notifications désactivées", action = "Activer", onAction = actions.onOpenNotificationSettings)
                    }
                }
                if (!state.isSearching) {
                    for (err in state.sourceErrors) {
                        item(key = "srcerr:" + err.source.id.value) {
                            Notice("${err.source.name} : échec de la vérification", err.message, error = true)
                        }
                    }
                    if (state.worksInError > 0) {
                        val pl = if (state.worksInError > 1) "s" else ""
                        item(key = "workerr") { Notice("${state.worksInError} œuvre$pl non vérifiée$pl", error = true) }
                    }
                }
                item(key = "search") {
                    SearchField(
                        query = state.query,
                        onChange = actions.onQueryChange,
                        onClear = actions.onClearQuery,
                    )
                }
                if (state.isSearching) {
                    searchResults(
                        state, actions,
                        onSelect = { selectedKey = it },
                        onLink = { info ->
                            val target = state.linking?.key
                            actions.onLink(info)
                            selectedKey = target // la fiche se rouvre avec la nouvelle source
                        },
                    )
                } else if (state.tracked.isEmpty()) {
                    item(key = "empty") { EmptyState(state.enabledSources.isNotEmpty(), actions.onRestoreBackup) }
                } else {
                    val toRead = state.toRead
                    val upToDate = state.upToDate
                    if (toRead.isNotEmpty()) {
                        item(key = "title_toread") {
                            SectionTitle("À lire", toRead.size, Modifier.animateItem())
                        }
                        items(toRead, key = { "t:" + itemKey(it) }) { item ->
                            TrackedRow(item, onClick = { selectedKey = item.key }, modifier = Modifier.animateItem())
                        }
                    }
                    if (upToDate.isNotEmpty()) {
                        item(key = "title_uptodate") {
                            SectionTitle("À jour", upToDate.size, Modifier.animateItem())
                        }
                        items(upToDate, key = { "t:" + itemKey(it) }) { item ->
                            TrackedRow(item, onClick = { selectedKey = item.key }, modifier = Modifier.animateItem())
                        }
                    }
                }
                if (!state.isSearching && state.hiddenCount > 0) {
                    item(key = "hidden") {
                        val s = if (state.hiddenCount > 1) "s" else ""
                        Hint("${state.hiddenCount} œuvre$s masquée$s (source désactivée)")
                    }
                }
            }
        }
    }

    if (selected != null && state.linking == null) {
        WorkSheet(
            item = selected,
            onDismiss = { selectedKey = null },
            onOpen = open,
            onToggleEarly = actions.onToggleEarly,
            onMarkRead = { actions.onMarkRead(selected.key) },
            onMarkUnread = { actions.onMarkUnread(selected.key) },
            onRemoveSource = actions.onUntrack,
            onSearchAgain = { title ->
                selectedKey = null
                actions.onQueryChange(title)
            },
            onAddSource = {
                actions.onStartLink(selected.key)
                selectedKey = null
            },
            onUntrack = {
                actions.onUntrackAll(selected.key)
                selectedKey = null
            },
        )
    }
}

/** Clé de liste stable d'une œuvre (groupe ou source unique). */
private fun itemKey(item: TrackedItem): String =
    item.entity.groupId ?: (item.entity.sourceId + ":" + item.entity.workKey)

private fun LazyListScope.searchResults(
    state: LibraryUiState,
    actions: LibraryActions,
    onSelect: (WorkKey) -> Unit,
    onLink: (WorkInfo) -> Unit,
) {
    if (state.search.isEmpty()) {
        item(key = "nosource") {
            Hint(
                if (state.enabledSources.isEmpty()) "Aucune source activée."
                else "Toutes les sources sont déjà liées."
            )
        }
    }
    if (state.matchingTracked.isNotEmpty()) {
        item(key = "title_matching") { SectionTitle("Déjà suivies", state.matchingTracked.size) }
        items(state.matchingTracked, key = { "m:" + itemKey(it) }) { item ->
            TrackedRow(item, onClick = { onSelect(item.key) }, modifier = Modifier.animateItem())
        }
    }
    for (section in state.search) {
        val sid = section.source.id.value
        item(key = "src:$sid") {
            SectionTitle(section.source.name, section.results.size.takeIf { !section.loading && !section.failed }) {
                AnimatedVisibility(section.loading, enter = fadeIn(), exit = fadeOut()) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                }
            }
        }
        when {
            section.loading && section.results.isEmpty() -> items(3, key = { "ph:$sid:$it" }) { PlaceholderRow() }
            section.failed -> item(key = "fail:$sid") {
                Column {
                    Hint(section.error ?: "Recherche impossible.")
                    section.challengeUrl?.let { url ->
                        Button(
                            onClick = { actions.onSolveChallenge(url) },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) { Text("Faire la vérification") }
                    }
                }
            }
            section.results.isEmpty() -> item(key = "none:$sid") { Hint("Aucun résultat.") }
            else -> items(section.results, key = { "r:$sid:" + it.info.key.key }) { result ->
                SearchResultRow(
                    result,
                    linking = state.linking != null,
                    onTrack = { actions.onTrack(result.info) },
                    onLink = { onLink(result.info) },
                    onOpenTracked = { onSelect(result.info.key) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

/** Message sous l'en-tête (réseau, notifications, anti-robot, échec…), avec une action éventuelle. */
@Composable
private fun Notice(
    title: String,
    text: String? = null,
    error: Boolean = false,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(start = 14.dp, end = if (action != null) 4.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                if (text != null) {
                    Text(
                        text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (action != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun Header(state: LibraryUiState, onOpenSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Fresko", style = MaterialTheme.typography.headlineMedium)
            if (state.tracked.isNotEmpty() && state.lastCheck != null) {
                Text(
                    "Vérifié ${relativeTime(state.lastCheck)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "Réglages", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, onClear: () -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        placeholder = { Text("Rechercher une œuvre") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) { Icon(Icons.Filled.Close, contentDescription = "Effacer") }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun SectionTitle(
    title: String,
    count: Int?,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (count != null) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/** Œuvre suivie : plus grande et en gras quand un chapitre est à lire, compacte sinon. */
@Composable
private fun TrackedRow(item: TrackedItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val e = item.entity
    val unread = item.isUnread
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(
            item.cover.entity.coverUrl, e.title, item.cover.source.id,
            width = if (unread) 64.dp else 48.dp, height = if (unread) 90.dp else 68.dp,
        )
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                e.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    shortChapter(e.chapterNumber, e.chapterLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (unread) MaterialTheme.colorScheme.primary else muted,
                    fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
                if (e.chapterEarlyAccess) EarlyAccessIcon(Modifier.padding(start = 4.dp))
            }
            Text(
                // La source en tête d'abord.
                (listOf(item.lead) + (item.members - item.lead)).joinToString(", ") { it.source.name },
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.inError.isNotEmpty()) {
                Text(
                    "Échec de la vérification" +
                        if (item.isGroup) " (${item.inError.joinToString(", ") { it.source.name }})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        e.chapterPublishedAt?.let {
            Text(daysSince(it), style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1)
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchResultItem,
    linking: Boolean,
    onTrack: () -> Unit,
    onLink: () -> Unit,
    onOpenTracked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val info = result.info
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(info.coverUrl, info.title, info.key.sourceId, width = 48.dp, height = 68.dp)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(info.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal, maxLines = 2, overflow = TextOverflow.Ellipsis)
            info.latestChapter?.let { ch ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        shortChapter(ch.number, ch.label) + (ch.publishedAtMillis?.let { " · " + daysSince(it) } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (ch.isEarlyAccess) EarlyAccessIcon(Modifier.padding(start = 4.dp))
                }
            }
        }
        when {
            linking && result.inLinkedGroup -> TextButton(onClick = {}, enabled = false) { Text("Liée") }
            linking -> FilledTonalButton(onClick = onLink, shape = MaterialTheme.shapes.small) { Text("Lier") }
            result.tracked -> TextButton(
                onClick = onOpenTracked,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
            ) { Text("Suivie") }
            else -> FilledTonalButton(onClick = onTrack, shape = MaterialTheme.shapes.small) { Text("Suivre") }
        }
    }
}

@Composable
private fun PlaceholderRow() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Placeholder(Modifier.size(48.dp, 68.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Placeholder(Modifier.fillMaxWidth(0.8f).height(14.dp))
            Spacer(Modifier.height(8.dp))
            Placeholder(Modifier.fillMaxWidth(0.4f).height(10.dp))
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun EmptyState(hasSource: Boolean, onRestoreBackup: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.fresko_mascot),
            contentDescription = null,
            modifier = Modifier.size(160.dp),
        )
        Spacer(Modifier.height(20.dp))
        Text("Aucune œuvre suivie", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            if (hasSource) "Cherchez un titre pour commencer." else "Activez une source dans les réglages.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onRestoreBackup) { Text("Restaurer une sauvegarde") }
    }
}
