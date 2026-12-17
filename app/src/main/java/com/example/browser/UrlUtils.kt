package com.example.browser

import android.net.Uri
import android.util.Patterns
import com.example.data.SearchEngine

object UrlUtils {
    private val IP_REGEX = Regex("^(\\d{1,3}\\.){3}\\d{1,3}(:\\d+)?(/.*)?$")
    private val LOCALHOST_REGEX = Regex("^localhost(:\\d+)?(/.*)?$", RegexOption.IGNORE_CASE)

    fun resolveInputToUrl(rawInput: String, searchEngine: SearchEngine): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        val lower = trimmed.lowercase()
        if (lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("about:") ||
            lower.startsWith("file://") ||
            lower.startsWith("data:")
        ) {
            return trimmed
        }

        if (!trimmed.contains(' ')) {
            if (LOCALHOST_REGEX.matches(trimmed) || IP_REGEX.matches(trimmed)) {
                return "http://$trimmed"
            }
            if (trimmed.contains('.') && Patterns.WEB_URL.matcher("https://$trimmed").matches()) {
                return "https://$trimmed"
            }
        }

        return searchEngine.buildSearchUrl(trimmed)
    }

    fun extractHost(url: String): String {
        if (url.isBlank() || url == "about:blank") return ""
        return runCatching {
            val host = Uri.parse(url).host
            host?.removePrefix("www.") ?: url
        }.getOrDefault(url)
    }

    fun isHttps(url: String): Boolean = url.startsWith("https://", ignoreCase = true)
}
