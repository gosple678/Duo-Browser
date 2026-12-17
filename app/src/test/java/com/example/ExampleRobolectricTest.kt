package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.browser.TrackerBlocker
import com.example.browser.UrlUtils
import com.example.data.BrowserSettings
import com.example.data.ProfileEntity
import com.example.data.RefreshMode
import com.example.data.SearchEngine
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Work
import com.example.data.ToolbarStyle
import com.example.ui.ProfileIcons
import com.example.ui.theme.M3CleanPalette
import com.example.ui.theme.M3ColorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import com.example.browser.OmniboxSuggestionBuilder
import com.example.browser.ReaderParser
import com.example.browser.SuggestionType
import com.example.data.BackupJsonSerializer
import com.example.data.BookmarkEntity
import com.example.data.HistoryEntity
import com.example.data.PinSecurity
import com.example.data.TabEntity
import org.junit.Assert.assertNotNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name is Duo Browser`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Duo Browser", appName)
    }

    @Test
    fun `m3 color engine computes tonal gradients and accessible contrast`() {
        val argb = M3ColorEngine.toArgb(hue = 215f, chroma = 0.78f, tone = 52f)
        val roundTrip = M3ColorEngine.fromArgb(argb)
        assertTrue(kotlin.math.abs(roundTrip.hue - 215f) < 5f)
        assertTrue(kotlin.math.abs(roundTrip.tone - 52f) < 5f)

        val partner = M3ColorEngine.harmoniousPartnerArgb(argb)
        assertNotEquals(argb, partner)

        val lightBgContrast = M3ColorEngine.contrastForeground(
            M3ColorEngine.toArgb(180f, 0.5f, 88f),
            M3ColorEngine.toArgb(200f, 0.5f, 90f),
        )
        assertNotEquals(Color.White, lightBgContrast)

        val darkBgContrast = M3ColorEngine.contrastForeground(
            M3ColorEngine.toArgb(220f, 0.7f, 25f),
            M3ColorEngine.toArgb(260f, 0.7f, 30f),
        )
        assertEquals(Color.White, darkBgContrast)
    }

    @Test
    fun `profile entity resolves custom m3 gradient and defaults`() {
        val start = M3ColorEngine.toArgb(140f, 0.7f, 45f)
        val end = M3ColorEngine.toArgb(185f, 0.75f, 55f)
        val profile = ProfileEntity(
            name = "Work",
            webkitProfileKey = "duo_work",
            startColorArgb = start,
            endColorArgb = end,
            isLocked = true,
            isEphemeral = true,
        )
        val resolved = profile.resolveGradient()
        assertEquals(start, resolved.startArgb)
        assertEquals(end, resolved.endArgb)
        assertTrue(profile.isLocked)
        assertTrue(profile.isEphemeral)

        val defaults = BrowserSettings()
        assertEquals(ToolbarStyle.FLOAT_DOWN, defaults.toolbarStyle)
        assertEquals(RefreshMode.BUTTON_ONLY, defaults.refreshMode)
        assertTrue(defaults.autoHideToolbar)
        assertTrue(defaults.toolbarGesturesEnabled)
        assertTrue(defaults.quickDialsEnabled)

        assertEquals(4, ToolbarStyle.entries.size)
        assertEquals(listOf("Float Down", "Float Top", "Bottom", "Top"), ToolbarStyle.entries.map { it.label })
        assertTrue(ToolbarStyle.entries.none { it.label.contains("Quetta", ignoreCase = true) })
    }

    @Test
    fun `clean m3 palette and profile icons resolve properly`() {
        assertTrue(M3CleanPalette.curatedSwatches.size >= 12)
        assertTrue(M3CleanPalette.curatedPairs.size >= 6)
        val toned = M3ColorEngine.withTone(M3CleanPalette.curatedSwatches.first(), 62f)
        assertTrue(kotlin.math.abs(M3ColorEngine.fromArgb(toned).tone - 62f) < 5f)

        assertEquals(12, ProfileIcons.options.size)
        assertEquals(Icons.Rounded.Work, ProfileIcons.resolve("work"))
        assertEquals(Icons.Rounded.Person, ProfileIcons.resolve("nonexistent_key"))
    }

    @Test
    fun `url resolution detects domains and search queries`() {
        assertEquals("https://example.com", UrlUtils.resolveInputToUrl("example.com", SearchEngine.GOOGLE))
        assertEquals("http://localhost:8080", UrlUtils.resolveInputToUrl("localhost:8080", SearchEngine.GOOGLE))
        assertEquals(
            "https://duckduckgo.com/?q=kotlin+compose",
            UrlUtils.resolveInputToUrl("kotlin compose", SearchEngine.DUCKDUCKGO),
        )
        assertEquals("example.com", UrlUtils.extractHost("https://www.example.com/path"))
    }

    @Test
    fun `tracker blocker blocks third party trackers but allows first party`() {
        assertTrue(
            TrackerBlocker.isBlocked(
                Uri.parse("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"),
                "https://news.ycombinator.com/",
            ),
        )
        assertFalse(
            TrackerBlocker.isBlocked(
                Uri.parse("https://example.com/app.js"),
                "https://example.com/",
            ),
        )
    }

    @Test
    fun `pin security hashes and verifies 4-digit pin`() {
        val hash = PinSecurity.hashPin("4829")
        assertTrue(hash.isNotBlank())
        assertTrue(PinSecurity.verifyPin("4829", hash))
        assertFalse(PinSecurity.verifyPin("0000", hash))
    }

    @Test
    fun `backup json serializer round-trips profiles and bookmarks`() {
        val profiles = listOf(
            ProfileEntity(id = 1L, name = "Main", iconKey = "person", webkitProfileKey = "k1", isLocked = true),
            ProfileEntity(id = 2L, name = "Vault", iconKey = "shield", webkitProfileKey = "k2", isEphemeral = true),
        )
        val bookmarks = listOf(
            BookmarkEntity(id = 10L, profileId = 2L, title = "Kotlin", url = "https://kotlinlang.org"),
        )
        val json = BackupJsonSerializer.exportToJson(profiles, bookmarks)
        val imported = BackupJsonSerializer.importFromJson(json)
        assertEquals(2, imported.profiles.size)
        assertEquals("Vault", imported.profiles[1].name)
        assertEquals("shield", imported.profiles[1].iconKey)
        assertTrue(imported.profiles[0].isLocked)
        assertTrue(imported.profiles[1].isEphemeral)
        assertEquals(1, imported.bookmarks.size)
        assertEquals("https://kotlinlang.org", imported.bookmarks[0].url)
    }

    @Test
    fun `reader parser extracts title, byline, and paragraphs from WebView JSON`() {
        val raw = "\"{\\\"title\\\":\\\"Duo Browser\\\",\\\"byline\\\":\\\"example.com\\\",\\\"paragraphs\\\":[\\\"First paragraph of article.\\\",\\\"Second paragraph of article.\\\"]}\""
        val article = ReaderParser.parse(raw, "https://example.com/post")
        assertNotNull(article)
        assertEquals("Duo Browser", article!!.title)
        assertEquals(2, article.paragraphs.size)
    }

    @Test
    fun `omnibox suggestion builder ranks open tabs, bookmarks, and history`() {
        val tabs = listOf(
            TabEntity(id = 1L, profileId = 1L, title = "Active", url = "https://active.test"),
            TabEntity(id = 2L, profileId = 1L, title = "Kotlin Docs", url = "https://kotlinlang.org"),
        )
        val bookmarks = listOf(
            BookmarkEntity(id = 3L, profileId = 2L, title = "Kotlin Blog", url = "https://blog.jetbrains.com/kotlin"),
        )
        val history = listOf(
            HistoryEntity(id = 4L, profileId = 1L, title = "Kotlin Playground", url = "https://play.kotlinlang.org"),
        )
        val suggestions = OmniboxSuggestionBuilder.build(
            query = "kotlin",
            tabs = tabs,
            bookmarks = bookmarks,
            history = history,
            activeTabId = 1L,
        )
        assertEquals(3, suggestions.size)
        assertEquals(SuggestionType.TAB, suggestions[0].type)
        assertEquals(SuggestionType.BOOKMARK, suggestions[1].type)
        assertEquals(SuggestionType.HISTORY, suggestions[2].type)
    }
}
