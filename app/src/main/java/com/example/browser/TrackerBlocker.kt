package com.example.browser

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

object TrackerBlocker {
    private val blockedDomains: Set<String> = hashSetOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "googletagservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "connect.facebook.net",
        "analytics.twitter.com",
        "ads-twitter.com",
        "scorecardresearch.com",
        "quantserve.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "criteo.net",
        "adnxs.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "adsrvr.org",
        "hotjar.com",
        "mixpanel.com",
        "amplitude.com",
        "segment.io",
        "segment.com",
        "newrelic.com",
        "nr-data.net",
        "chartbeat.com",
        "omtrdc.net",
        "demdex.net",
        "krxd.net",
        "bluekai.com",
        "branch.io",
        "adjust.com",
        "appsflyer.com",
        "amazon-adsystem.com",
        "moatads.com",
        "serving-sys.com",
        "mathtag.com",
        "sharethrough.com",
        "triplelift.com",
        "indexww.com",
        "3lift.com",
        "liadm.com",
        "rlcdn.com",
        "tapad.com",
    )

    fun isBlocked(requestUri: Uri?, pageUrl: String?): Boolean {
        val host = requestUri?.host?.lowercase() ?: return false
        val pageHost = pageUrl?.let { runCatching { Uri.parse(it).host?.lowercase() }.getOrNull() }
        // Never block first-party navigation/host directly
        if (pageHost != null && (host == pageHost || host.endsWith(".$pageHost"))) {
            return false
        }
        var current = host
        while (current.contains('.')) {
            if (blockedDomains.contains(current)) return true
            val dotIndex = current.indexOf('.')
            current = current.substring(dotIndex + 1)
        }
        return false
    }

    fun emptyResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        ByteArrayInputStream(ByteArray(0)),
    )
}
