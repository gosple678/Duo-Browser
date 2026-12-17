package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.browser.TrackerBlocker
import com.example.browser.UrlUtils
import com.example.data.SearchEngine
import com.example.ui.theme.ProfileGradients
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
    fun `profile gradients has 20 distinct palettes`() {
        assertEquals(20, ProfileGradients.all.size)
        assertEquals(20, ProfileGradients.all.map { it.label }.distinct().size)
        assertEquals(ProfileGradients.all[0], ProfileGradients.byIndex(20))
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
}
