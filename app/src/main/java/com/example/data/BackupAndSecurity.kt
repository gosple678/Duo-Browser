package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

object PinSecurity {
    private const val SALT = "duo_browser_pin_salt_v1:"

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((SALT + pin.trim()).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        return hashPin(pin) == storedHash
    }
}

data class BackupPayload(
    val profiles: List<ProfileEntity>,
    val bookmarks: List<BookmarkEntity>,
)

object BackupJsonSerializer {
    fun exportToJson(
        profiles: List<ProfileEntity>,
        bookmarks: List<BookmarkEntity>,
    ): String {
        val root = JSONObject()
        root.put("version", 1)

        val profilesArr = JSONArray()
        profiles.forEach { p ->
            profilesArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("iconKey", p.iconKey)
                    put("startColorArgb", p.startColorArgb)
                    put("endColorArgb", p.endColorArgb)
                    put("javaScriptEnabled", p.javaScriptEnabled)
                    put("cookiesEnabled", p.cookiesEnabled)
                    put("thirdPartyCookiesEnabled", p.thirdPartyCookiesEnabled)
                    put("blockPopups", p.blockPopups)
                    put("trackerBlockEnabled", p.trackerBlockEnabled)
                    put("desktopMode", p.desktopMode)
                    put("forceDarkWeb", p.forceDarkWeb)
                    put("textZoom", p.textZoom)
                    put("isLocked", p.isLocked)
                    put("isEphemeral", p.isEphemeral)
                },
            )
        }
        root.put("profiles", profilesArr)

        val bookmarksArr = JSONArray()
        bookmarks.forEach { b ->
            bookmarksArr.put(
                JSONObject().apply {
                    put("profileId", b.profileId)
                    put("title", b.title)
                    put("url", b.url)
                },
            )
        }
        root.put("bookmarks", bookmarksArr)
        return root.toString(2)
    }

    fun importFromJson(rawJson: String): BackupPayload {
        val root = JSONObject(rawJson)
        val profilesArr = root.optJSONArray("profiles") ?: JSONArray()
        val profiles = mutableListOf<ProfileEntity>()
        for (i in 0 until profilesArr.length()) {
            val obj = profilesArr.optJSONObject(i) ?: continue
            val key = "duo_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            profiles.add(
                ProfileEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.optString("name", "Profile").take(20).ifBlank { "Profile" },
                    webkitProfileKey = key,
                    iconKey = obj.optString("iconKey", "person").ifBlank { "person" },
                    startColorArgb = obj.optInt("startColorArgb", com.example.ui.theme.ProfileGradients.DEFAULT_START_ARGB),
                    endColorArgb = obj.optInt("endColorArgb", com.example.ui.theme.ProfileGradients.DEFAULT_END_ARGB),
                    javaScriptEnabled = obj.optBoolean("javaScriptEnabled", true),
                    cookiesEnabled = obj.optBoolean("cookiesEnabled", true),
                    thirdPartyCookiesEnabled = obj.optBoolean("thirdPartyCookiesEnabled", false),
                    blockPopups = obj.optBoolean("blockPopups", true),
                    trackerBlockEnabled = obj.optBoolean("trackerBlockEnabled", true),
                    desktopMode = obj.optBoolean("desktopMode", false),
                    forceDarkWeb = obj.optBoolean("forceDarkWeb", false),
                    textZoom = obj.optInt("textZoom", 100).coerceIn(50, 200),
                    isLocked = obj.optBoolean("isLocked", false),
                    isEphemeral = obj.optBoolean("isEphemeral", false),
                ),
            )
        }

        val bookmarksArr = root.optJSONArray("bookmarks") ?: JSONArray()
        val bookmarks = mutableListOf<BookmarkEntity>()
        for (i in 0 until bookmarksArr.length()) {
            val obj = bookmarksArr.optJSONObject(i) ?: continue
            val url = obj.optString("url", "").trim()
            if (url.isBlank()) continue
            bookmarks.add(
                BookmarkEntity(
                    profileId = obj.optLong("profileId", 0L),
                    title = obj.optString("title", url).ifBlank { url },
                    url = url,
                ),
            )
        }
        return BackupPayload(profiles = profiles, bookmarks = bookmarks)
    }
}
