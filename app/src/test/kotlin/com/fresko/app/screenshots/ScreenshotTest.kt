package com.fresko.app.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.fresko.app.ui.library.LibraryActions
import com.fresko.app.ui.library.LibraryContent
import com.fresko.app.ui.library.LibraryUiState
import com.fresko.app.ui.library.SearchResultItem
import com.fresko.app.ui.library.SourceCheckError
import com.fresko.app.ui.library.SourceSearch
import com.fresko.app.ui.library.SourceUi
import com.fresko.app.ui.library.TrackedItem
import com.fresko.app.ui.settings.SettingsContent
import com.fresko.app.ui.settings.SettingsUiState
import com.fresko.app.ui.settings.SourceSetting
import com.fresko.app.ui.theme.FreskoTheme
import com.fresko.core.data.db.WorkEntity
import com.fresko.core.model.ChapterInfo
import com.fresko.core.model.SourceId
import com.fresko.core.model.WorkInfo
import com.fresko.core.model.WorkKey
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Génère des captures des écrans avec des données d'exemple (titres réels relevés
 * le 2026-10-15). Sans couvertures par défaut (pas de réseau) : on voit le repli. Pour juger le
 * rendu réel : -Pcovers=<dossier d'images locales>, réparties entre les œuvres.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val now = System.currentTimeMillis()
    private val asura = SourceUi(SourceId("asura"), "Asura Scans", hasEarlyAccess = true)
    private val demonic = SourceUi(SourceId("demonic"), "Demonic Scans", hasEarlyAccess = false)
    private val nato = SourceUi(SourceId("natomanga"), "SaiyanManga", hasEarlyAccess = false)

    private val covers = System.getProperty("fresko.covers.dir")
        ?.let { File(it).listFiles()?.filter { f -> f.extension == "jpg" }?.sorted() }.orEmpty()

    private val coverOrder = mutableListOf<String>()

    private fun cover(key: String): String? {
        if (covers.isEmpty()) return null
        if (key !in coverOrder) coverOrder += key
        return "file://" + covers[coverOrder.indexOf(key) % covers.size].path
    }

    private fun work(src: SourceUi, key: String, title: String, ch: Double, agoMin: Long, early: Boolean = false, notifyEarly: Boolean = true, read: Boolean = false) =
        TrackedItem(
            WorkEntity(
                sourceId = src.id.value, workKey = key, title = title, url = "https://x/$key", coverUrl = cover(key),
                tracked = true, trackedAt = now - 20 * 24 * 3600_000L,
                chapterNumber = ch, chapterLabel = "Chapitre ${ch.toInt()}", chapterUrl = "https://x/$key/$ch",
                chapterPublishedAt = now - agoMin * 60_000, chapterEarlyAccess = early, notifyEarlyAccess = notifyEarly,
                readChapterUrl = if (read) "https://x/$key/$ch" else null,
            ),
            src,
        )

    private val tracked = listOf(
        work(asura, "solo", "Solo Max-Level Newbie", 281.0, 38, early = true),
        work(nato, "taming", "The Taming", 39.0, 70),
        work(demonic, "demon", "The Demon King Overrun by Heroes", 52.0, 95, read = true),
        work(asura, "sword", "Sword of the Undying", 30.0, 300, notifyEarly = false, read = true),
        work(demonic, "max", "Max Level Player", 158.0, 26 * 60, read = true),
        work(asura, "raising", "Raising Villains the Right Way", 56.0, 45 * 24 * 60, read = true),
    )

    private fun shot(
        name: String,
        dark: Boolean,
        multipleRoots: Boolean = false,
        interact: () -> Unit = {},
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        RuntimeEnvironment.setQualifiers(if (dark) "+night" else "+notnight")
        compose.activity.recreate()
        compose.setContent { FreskoTheme { content() } }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        // Images chargées sur d'autres fils : on leur laisse le temps d'arriver.
        if (covers.isNotEmpty()) repeat(15) {
            Thread.sleep(100)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            compose.mainClock.advanceTimeBy(100)
        }
        interact()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        // Toutes les fenêtres (activité + éventuelle feuille modale), dessinées l'une sur l'autre.
        val views = windowRootViews().ifEmpty { listOf(compose.activity.window.decorView) }
        val base = views.first()
        val bitmap = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val target = if (multipleRoots) views else views.take(1)
        for (v in target) {
            val loc = IntArray(2).also { v.getLocationOnScreen(it) }
            canvas.save()
            canvas.translate(loc[0].toFloat(), loc[1].toFloat())
            v.draw(canvas)
            canvas.restore()
        }
        val dir = File(System.getProperty("fresko.screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "$name-${if (dark) "dark" else "light"}.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun windowRootViews(): List<View> = runCatching {
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val instance = wmg.getMethod("getInstance").invoke(null)
        val field = wmg.getDeclaredField("mViews").apply { isAccessible = true }
        (field.get(instance) as List<View>).filter { it.isAttachedToWindow && it.width > 0 }
    }.getOrDefault(emptyList())

    @Test fun libraryDark() = shot("1-library", dark = true) {
        LibraryContent(LibraryUiState(tracked = tracked, enabledSources = listOf(asura, demonic, nato), lastCheck = now - 4 * 60_000), LibraryActions())
    }

    @Test fun libraryLight() = shot("1-library", dark = false) {
        LibraryContent(LibraryUiState(tracked = tracked, enabledSources = listOf(asura, demonic, nato), lastCheck = now - 4 * 60_000), LibraryActions())
    }

    /** Erreurs de check : source entière en échec + œuvre non récupérée par la requête dédiée. */
    private val errorState = LibraryUiState(
        tracked = tracked.mapIndexed { i, t ->
            if (i == 1) TrackedItem(t.entity.copy(
                checkError = "Œuvre introuvable sur le site (code 400) : elle a peut-être été retirée ou renommée.",
                checkErrorAt = now - 3 * 60_000,
            ), t.source) else t
        },
        enabledSources = listOf(asura, demonic, nato),
        lastCheck = now - 4 * 60_000,
        sourceErrors = listOf(SourceCheckError(demonic, "Le site ne répond pas (délai dépassé).", now - 2 * 60_000)),
    )

    @Test fun errorsLight() = shot("7-errors", dark = false) { LibraryContent(errorState, LibraryActions()) }

    @Test fun errorSheetDark() = shot("8-error-sheet", dark = true, multipleRoots = true) {
        LibraryContent(errorState, LibraryActions(), initialSelection = errorState.tracked[1].entity.key)
    }

    /** Même œuvre sur deux sources : Asura en avance (283), NatoManga au 282. */
    private val group = TrackedItem(
        listOf(
            com.fresko.app.ui.library.Member(
                work(asura, "solo", "Solo Max-Level Newbie", 283.0, 12).entity.copy(groupId = "g", readChapterNumber = 282.0), asura,
            ),
            com.fresko.app.ui.library.Member(
                work(nato, "solo-nato", "Solo Max-Level Newbie", 282.0, 3 * 24 * 60, read = true).entity.copy(groupId = "g", readChapterNumber = 282.0), nato,
            ),
        )
    )
    private val groupState = LibraryUiState(
        tracked = listOf(group) + tracked.drop(1),
        enabledSources = listOf(asura, demonic, nato),
        lastCheck = now - 4 * 60_000,
    )

    @Test fun groupLight() = shot("9-group", dark = false) { LibraryContent(groupState, LibraryActions()) }

    @Test fun groupSheetLight() = shot("10-group-sheet", dark = false, multipleRoots = true) {
        LibraryContent(groupState, LibraryActions(), initialSelection = group.key)
    }

    @Test fun confirmUntrackLight() = shot(
        "12-confirm-untrack", dark = false, multipleRoots = true,
        interact = {
            compose.onNode(androidx.compose.ui.test.hasText("Ne plus suivre"), useUnmergedTree = true)
                .performScrollTo().performClick()
        },
    ) {
        LibraryContent(groupState, LibraryActions(), initialSelection = group.key)
    }

    @Test fun linkingDark() = shot("11-linking", dark = true) {
        LibraryContent(
            LibraryUiState(
                tracked = tracked,
                query = "The Taming",
                linking = tracked[1],
                enabledSources = listOf(asura, demonic, nato),
                search = listOf(
                    SourceSearch(
                        asura, loading = false, failed = false,
                        results = listOf(SearchResultItem(info(asura, "taming", "The Taming", 40.0, 30), tracked = false)),
                    ),
                    SourceSearch(demonic, loading = false, failed = false, results = emptyList()),
                ),
            ),
            LibraryActions(),
        )
    }

    @Test fun emptyDark() = shot("2-empty", dark = true) {
        LibraryContent(LibraryUiState(enabledSources = listOf(asura, demonic, nato)), LibraryActions())
    }

    private fun info(src: SourceUi, key: String, title: String, ch: Double?, agoMin: Long = 60, early: Boolean = false) = WorkInfo(
        WorkKey(src.id, key), title, "https://x/$key", cover(key),
        ch?.let { ChapterInfo(it, "Chapitre ${it.toInt()}", "https://x", now - agoMin * 60_000, early) },
    )

    private val searchState = LibraryUiState(
        tracked = tracked,
        query = "solo",
        matchingTracked = tracked.take(1),
        enabledSources = listOf(asura, demonic, nato),
        search = listOf(
            SourceSearch(
                asura, loading = false, failed = false,
                results = listOf(
                    SearchResultItem(info(asura, "solo", "Solo Max-Level Newbie", 281.0, 38, early = true), tracked = true),
                    SearchResultItem(info(asura, "solosword", "Solo Swordmaster", 74.0, 3 * 60), tracked = false),
                    SearchResultItem(info(asura, "emperor", "Emperor of Solo Play", 19.0, 2 * 24 * 60), tracked = false),
                ),
            ),
            SourceSearch(demonic, loading = true, failed = false, results = emptyList()),
        ),
    )

    @Test fun searchDark() = shot("3-search", dark = true) { LibraryContent(searchState, LibraryActions()) }

    @Test fun searchLight() = shot("3-search", dark = false) { LibraryContent(searchState, LibraryActions()) }

    @Test fun sheetDark() = shot("4-sheet", dark = true, multipleRoots = true) {
        LibraryContent(
            LibraryUiState(tracked = tracked, enabledSources = listOf(asura, demonic, nato), lastCheck = now),
            LibraryActions(),
            initialSelection = tracked[0].entity.key,
        )
    }

    private val settingsState = SettingsUiState(
        sources = listOf(
            SourceSetting(asura.id, asura.name, true, 3),
            SourceSetting(demonic.id, demonic.name, false, 2),
            SourceSetting(nato.id, nato.name, true, 1, host = "www.saiyanmanga.com"),
        ),
        intervalMinutes = 10,
        wifiOnly = true,
        backup = com.fresko.app.ui.settings.BackupUi(folder = "Documents/Fresko", lastBackupAt = now - 2 * 60_000),
    )

    @Test fun settingsDark() = shot("5-settings", dark = true) { SettingsContent(settingsState) }

    @Test fun settingsLight() = shot("5-settings", dark = false) { SettingsContent(settingsState) }

    @Config(qualifiers = "w400dp-h1900dp-xhdpi")
    @Test fun settingsFullDark() = shot("6-settings-full", dark = true) {
        SettingsContent(settingsState.copy(backup = settingsState.backup.copy(message = "6 œuvres exportées.")))
    }

    /** Un seul chapitre à lire : présentation pleine largeur. */
    @Test fun onlyUnreadLight() = shot("15-only-unread", dark = false) {
        LibraryContent(
            LibraryUiState(tracked = tracked.drop(1), enabledSources = listOf(asura, demonic, nato), lastCheck = now - 4 * 60_000),
            LibraryActions(),
        )
    }

    /** Petit écran, texte agrandi : rien ne doit se couper ni se chevaucher. */
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    @Test fun smallLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        shot("16-small", dark = false) {
            LibraryContent(LibraryUiState(tracked = tracked, enabledSources = listOf(asura, demonic, nato), lastCheck = now), LibraryActions())
        }
    }

    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    @Test fun smallLargeTextSettings() {
        RuntimeEnvironment.setFontScale(1.3f)
        shot("16-small-settings", dark = false) { SettingsContent(settingsState) }
    }

    @Test fun emptyLight() = shot("2-empty", dark = false) {
        LibraryContent(LibraryUiState(enabledSources = listOf(asura, demonic, nato)), LibraryActions())
    }

    /** Bandeaux : check manuel en attente de réseau (après 2 s), notifications coupées. */
    @Test fun bannersLight() = shot(
        "13-banners", dark = false,
        interact = { compose.mainClock.advanceTimeBy(2_500) },
    ) {
        LibraryContent(
            LibraryUiState(
                tracked = tracked, enabledSources = listOf(asura, demonic, nato), lastCheck = now - 4 * 60_000,
                manualCheck = com.fresko.feature.checker.ManualCheck.WAITING, notificationsOff = true,
            ),
            LibraryActions(),
        )
    }

    @Test fun noSourceSearchLight() = shot("14-no-source", dark = false) {
        LibraryContent(LibraryUiState(tracked = tracked, query = "solo"), LibraryActions())
    }
}
