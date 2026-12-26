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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fresko.app.R
import com.fresko.app.challenge.ChallengeActivity
import com.fresko.app.ui.components.Cover
import com.fresko.app.ui.components.CoverWithChapter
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

    val columns = ((LocalConfiguration.current.screenWidthDp - 32) / 120).coerceAtLeast(3)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
        ) {
            // Reste bleu sous la barre d'état pendant le défilement (icônes système blanches).
            Spacer(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer)
                    .windowInsetsTopHeight(WindowInsets.statusBars),
            )
            PullToRefreshBox(isRefreshing = refreshing, onRefresh = actions.onRefresh, modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = 32.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                    ),
                ) {
                    item(key = "top") {
                        TopBlock(state, actions, waitingLong, onSelect = { selectedKey = it })
                    }
                    if (state.isSearching) {
                        searchResults(
                            state, actions, columns,
                            onSelect = { selectedKey = it },
                            onLink = { info ->
                                val target = state.linking?.key
                                actions.onLink(info)
                                selectedKey = target // la fiche se rouvre avec la nouvelle source
                            },
                        )
                    } else {
                        val upToDate = state.upToDate
                        if (upToDate.isNotEmpty()) {
                            item(key = "title_uptodate") { SectionTitle("À jour", upToDate.size) }
                            shelf("t", upToDate, columns, onSelect = { selectedKey = it })
                        }
                        if (state.hiddenCount > 0) {
                            item(key = "hidden") {
                                val s = if (state.hiddenCount > 1) "s" else ""
                                Hint("${state.hiddenCount} œuvre$s masquée$s (source désactivée)")
                            }
                        }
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
    columns: Int,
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
        shelf("m", state.matchingTracked, columns, onSelect)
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

/** Rangées de couvertures. */
private fun LazyListScope.shelf(
    prefix: String,
    works: List<TrackedItem>,
    columns: Int,
    onSelect: (WorkKey) -> Unit,
) {
    items(works.chunked(columns), key = { row -> "$prefix:" + itemKey(row.first()) }) { row ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            for (item in row) {
                Column(Modifier.weight(1f).clickable { onSelect(item.key) }) {
                    WorkCover(item, Modifier.fillMaxWidth().aspectRatio(0.7f))
                    Text(
                        item.entity.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    WorkDetail(item, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.error)
                }
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun WorkCover(item: TrackedItem, modifier: Modifier) {
    val e = item.entity
    CoverWithChapter(
        item.cover.entity.coverUrl, e.title, item.cover.source.id,
        chapter = if (e.chapterUrl != null) shortChapter(e.chapterNumber, e.chapterLabel) else null,
        unread = item.isUnread,
        early = e.chapterEarlyAccess,
        modifier = modifier,
    )
}

/**
 * Jours depuis le dernier chapitre, ou échec de la vérification (cause dans la fiche) ; puis les
 * sites si [withSources] (source en tête d'abord).
 */
@Composable
private fun WorkDetail(item: TrackedItem, color: Color, errorColor: Color, withSources: Boolean = false) {
    val failed = item.inError.isNotEmpty()
    val text = listOfNotNull(
        if (failed) "Non vérifiée" else item.entity.chapterPublishedAt?.let { daysSince(it) },
        (listOf(item.lead) + (item.members - item.lead)).joinToString(", ") { it.source.name }.takeIf { withSources },
    ).joinToString(" · ")
    if (text.isEmpty()) return
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (failed) errorColor else color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Bloc bleu : titre, messages, recherche et chapitres à lire. */
@Composable
private fun TopBlock(
    state: LibraryUiState,
    actions: LibraryActions,
    waitingLong: Boolean,
    onSelect: (WorkKey) -> Unit,
) {
    // Rien à montrer dessous : le bleu occupe tout l'écran.
    val empty = state.tracked.isEmpty() && state.hiddenCount == 0 && !state.isSearching
    val minHeight = if (empty) LocalConfiguration.current.screenHeightDp.dp else 0.dp
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth().heightIn(min = minHeight)) {
        Column(Modifier.padding(bottom = 20.dp)) {
            Header(state, actions.onOpenSettings)
            Notices(state, actions, waitingLong)
            SearchField(state.query, onChange = actions.onQueryChange, onClear = actions.onClearQuery)
            if (!state.isSearching) {
                val toRead = state.toRead
                when {
                    state.tracked.isEmpty() -> EmptyState(state.enabledSources.isNotEmpty(), actions.onRestoreBackup)
                    toRead.size == 1 -> OnlyUnread(toRead.single(), onSelect)
                    toRead.isNotEmpty() -> UnreadShelf(toRead, onSelect)
                }
            }
        }
    }
}

@Composable
private fun UnreadShelf(works: List<TrackedItem>, onSelect: (WorkKey) -> Unit) {
    SectionTitle("À lire", works.size)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(works, key = { itemKey(it) }) { item ->
            Column(Modifier.width(152.dp).animateItem().clickable { onSelect(item.key) }) {
                WorkCover(item, Modifier.fillMaxWidth().aspectRatio(0.7f))
                Text(
                    item.entity.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 10.dp),
                )
                WorkDetail(item, onBlockMuted(), MaterialTheme.colorScheme.tertiaryContainer, withSources = true)
            }
        }
    }
}

/** Un seul chapitre à lire : il prend toute la largeur. */
@Composable
private fun OnlyUnread(item: TrackedItem, onSelect: (WorkKey) -> Unit) {
    SectionTitle("À lire", 1)
    Row(
        Modifier.fillMaxWidth().clickable { onSelect(item.key) }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WorkCover(item, Modifier.width(152.dp).aspectRatio(0.7f))
        Column(Modifier.weight(1f).padding(start = 18.dp)) {
            Text(
                item.entity.title,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            WorkDetail(item, onBlockMuted(), MaterialTheme.colorScheme.tertiaryContainer, withSources = true)
        }
    }
}

/** Texte secondaire sur le bloc bleu. */
@Composable
private fun onBlockMuted(): Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)

@Composable
private fun Notices(state: LibraryUiState, actions: LibraryActions, waitingLong: Boolean) {
    state.linking?.let {
        Notice("Ajouter une source", it.entity.title, action = "Annuler", onAction = actions.onCancelLink)
    }
    for ((host, url) in state.pendingChallenges) {
        Notice("Vérification anti-robot", host, action = "Ouvrir", onAction = { actions.onSolveChallenge(url) })
    }
    if (state.manualCheck == ManualCheck.WAITING && waitingLong) {
        Notice("Pas de connexion", action = "Annuler", onAction = actions.onCancelCheck)
    }
    if (state.notificationsOff && state.tracked.isNotEmpty()) {
        Notice("Notifications désactivées", action = "Activer", onAction = actions.onOpenNotificationSettings)
    }
    if (!state.isSearching) {
        for (err in state.sourceErrors) {
            Notice("${err.source.name} : échec de la vérification", err.message, error = true)
        }
        if (state.worksInError > 0) {
            val pl = if (state.worksInError > 1) "s" else ""
            Notice("${state.worksInError} œuvre$pl non vérifiée$pl", error = true)
        }
    }
}

/** Message dans le bloc bleu (réseau, notifications, anti-robot, échec…), avec une action éventuelle. */
@Composable
private fun Notice(
    title: String,
    text: String? = null,
    error: Boolean = false,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val yellow = MaterialTheme.colorScheme.tertiaryContainer
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.22f), MaterialTheme.shapes.small)
            .heightIn(min = 48.dp)
            .padding(start = 14.dp, end = if (action != null) 4.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (error) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = yellow, modifier = Modifier.padding(end = 12.dp).size(20.dp))
        }
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (text != null) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    color = onBlockMuted(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (action != null) {
            TextButton(onClick = onAction, colors = ButtonDefaults.textButtonColors(contentColor = yellow)) { Text(action) }
        }
    }
}

@Composable
private fun Header(state: LibraryUiState, onOpenSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Fresko", style = MaterialTheme.typography.displaySmall)
            if (state.tracked.isNotEmpty() && state.lastCheck != null) {
                Text(
                    "Vérifié ${relativeTime(state.lastCheck)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = onBlockMuted(),
                )
            }
        }
        IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, contentDescription = "Réglages") }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, onClear: () -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val white = MaterialTheme.colorScheme.onPrimaryContainer
    val field = white.copy(alpha = 0.16f)
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        placeholder = { Text("Rechercher une œuvre", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
            focusedContainerColor = field,
            unfocusedContainerColor = field,
            focusedTextColor = white,
            unfocusedTextColor = white,
            cursorColor = MaterialTheme.colorScheme.tertiaryContainer,
            focusedPlaceholderColor = onBlockMuted(),
            unfocusedPlaceholderColor = onBlockMuted(),
            focusedLeadingIconColor = white,
            unfocusedLeadingIconColor = white,
            focusedTrailingIconColor = white,
            unfocusedTrailingIconColor = white,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun SectionTitle(title: String, count: Int?, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (count != null) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = LocalContentColor.current.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        trailing()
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
        Cover(info.coverUrl, info.title, info.key.sourceId, Modifier.size(60.dp, 86.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(info.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                    if (ch.isEarlyAccess) {
                        EarlyAccessIcon(Modifier.padding(start = 4.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        when {
            linking && result.inLinkedGroup -> TextButton(onClick = {}, enabled = false) { Text("Liée") }
            linking -> Button(onClick = onLink, shape = MaterialTheme.shapes.small) { Text("Lier") }
            result.tracked -> TextButton(
                onClick = onOpenTracked,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
            ) { Text("Suivie") }
            else -> Button(onClick = onTrack, shape = MaterialTheme.shapes.small) { Text("Suivre") }
        }
    }
}

@Composable
private fun PlaceholderRow() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Placeholder(Modifier.size(60.dp, 86.dp))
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
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun EmptyState(hasSource: Boolean, onRestoreBackup: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp).padding(top = 40.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.fresko_mascot),
            contentDescription = null,
            modifier = Modifier.size(220.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            if (hasSource) "Cherchez un titre" else "Activez une source dans les réglages",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        TextButton(
            onClick = onRestoreBackup,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) { Text("Restaurer une sauvegarde") }
    }
}
