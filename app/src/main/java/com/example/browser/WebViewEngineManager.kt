package com.example.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import androidx.webkit.ProfileStore
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.webkit.WebViewRenderProcess
import androidx.webkit.WebViewRenderProcessClient
import androidx.webkit.WebViewStartUpConfig
import com.example.data.ProfileEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import org.json.JSONTokener
import java.util.concurrent.Executors

data class ReaderArticle(
    val title: String,
    val byline: String,
    val url: String,
    val paragraphs: List<String>,
)

object ReaderParser {
    fun parse(rawEvalResult: String?, pageUrl: String): ReaderArticle? {
        if (rawEvalResult.isNullOrBlank() || rawEvalResult == "null") return null
        return runCatching {
            val token = JSONTokener(rawEvalResult).nextValue()
            val obj = when (token) {
                is JSONObject -> token
                is String -> JSONObject(token)
                else -> return null
            }
            val title = obj.optString("title", "").trim()
            val byline = obj.optString("byline", "").trim()
            val arr = obj.optJSONArray("paragraphs")
            val paragraphs = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val text = arr.optString(i, "").trim()
                        if (text.isNotEmpty()) add(text)
                    }
                }
            }
            if (title.isBlank() && paragraphs.isEmpty()) return null
            ReaderArticle(
                title = title.ifBlank { UrlUtils.extractHost(pageUrl) },
                byline = byline.ifBlank { UrlUtils.extractHost(pageUrl) },
                url = pageUrl,
                paragraphs = paragraphs,
            )
        }.getOrNull()
    }
}

data class TabRuntimeState(
    val tabId: Long,
    val profileId: Long,
    val url: String = "",
    val title: String = "New Tab",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val favicon: Bitmap? = null,
    val blockedCount: Int = 0,
    val findCurrent: Int = 0,
    val findTotal: Int = 0,
)

private data class PoolKey(val tabId: Long, val profileId: Long)

private data class ProfileSettingsSnapshot(
    val javaScriptEnabled: Boolean,
    val cookiesEnabled: Boolean,
    val thirdPartyCookiesEnabled: Boolean,
    val blockPopups: Boolean,
    val desktopMode: Boolean,
    val forceDarkWeb: Boolean,
    val textZoom: Int,
) {
    companion object {
        fun from(profile: ProfileEntity) = ProfileSettingsSnapshot(
            javaScriptEnabled = profile.javaScriptEnabled,
            cookiesEnabled = profile.cookiesEnabled,
            thirdPartyCookiesEnabled = profile.thirdPartyCookiesEnabled,
            blockPopups = profile.blockPopups,
            desktopMode = profile.desktopMode,
            forceDarkWeb = profile.forceDarkWeb,
            textZoom = profile.textZoom,
        )
    }
}

class WebViewEngineManager(
    private val appContext: Context,
) {
    @Volatile
    private var cachedMultiProfile: Boolean? = null

    val supportsMultiProfile: Boolean
        get() = cachedMultiProfile ?: runCatching {
            WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
        }.getOrDefault(false).also { cachedMultiProfile = it }

    private val pool = LinkedHashMap<PoolKey, WebView>()
    private val appliedSnapshots = mutableMapOf<PoolKey, ProfileSettingsSnapshot>()
    private val profileByTab = mutableMapOf<Long, ProfileEntity>()
    private val defaultUserAgent: String by lazy {
        runCatching { WebSettings.getDefaultUserAgent(appContext) }.getOrDefault("")
    }

    private val _runtimeStates = MutableStateFlow<Map<Long, TabRuntimeState>>(emptyMap())
    val runtimeStates: StateFlow<Map<Long, TabRuntimeState>> = _runtimeStates.asStateFlow()

    private val _fullscreenView = MutableStateFlow<Pair<View, WebChromeClient.CustomViewCallback>?>(null)
    val fullscreenView: StateFlow<Pair<View, WebChromeClient.CustomViewCallback>?> = _fullscreenView.asStateFlow()

    private val _isScrollHidden = MutableStateFlow(false)
    val isScrollHidden: StateFlow<Boolean> = _isScrollHidden.asStateFlow()

    private val _isActiveAtTop = MutableStateFlow(true)
    val isActiveAtTop: StateFlow<Boolean> = _isActiveAtTop.asStateFlow()

    var onTabPageUpdate: ((tabId: Long, url: String, title: String, recordHistory: Boolean) -> Unit)? = null
    var onFileChooserRequested: ((ValueCallback<Array<Uri>>, Array<String>) -> Unit)? = null
    var onPopupBlocked: ((String) -> Unit)? = null
    var onDownloadStarted: ((String) -> Unit)? = null
    var onDownloadRecorded: ((profileId: Long, fileName: String, url: String, mimeType: String, downloadManagerId: Long) -> Unit)? = null

    fun warmUpAsync(onComplete: (Boolean) -> Unit) {
        runCatching {
            val config = WebViewStartUpConfig.Builder(Executors.newSingleThreadExecutor()).build()
            WebViewCompat.startUpWebView(
                appContext,
                config,
                WebViewCompat.WebViewStartUpCallback {
                    onComplete(supportsMultiProfile)
                },
            )
        }.onFailure {
            onComplete(supportsMultiProfile)
        }
    }

    fun resetScrollChrome() {
        _isScrollHidden.value = false
    }

    fun setScrollChromeHidden(hidden: Boolean) {
        _isScrollHidden.value = hidden
    }

    fun getOrCreateWebView(
        context: Context,
        tabId: Long,
        profile: ProfileEntity,
        initialUrl: String,
    ): WebView {
        val key = PoolKey(tabId, profile.id)
        profileByTab[tabId] = profile

        // Clean up any stale WebView if tab was reassigned to another profile
        val staleKeys = pool.keys.filter { it.tabId == tabId && it.profileId != profile.id }
        staleKeys.forEach { staleKey ->
            appliedSnapshots.remove(staleKey)
            pool.remove(staleKey)?.let { staleWebView ->
                (staleWebView.parent as? ViewGroup)?.removeView(staleWebView)
                staleWebView.stopLoading()
                staleWebView.destroy()
            }
        }

        val existing = pool[key]
        if (existing != null) {
            applyProfileSettingsIfChanged(key, existing, profile)
            _isActiveAtTop.value = existing.scrollY <= 0
            if (initialUrl.isNotBlank() && existing.url.isNullOrBlank()) {
                existing.loadUrl(initialUrl)
            }
            return existing
        }

        val webView = createConfiguredWebView(context, tabId, profile, key)
        pool[key] = webView
        _isActiveAtTop.value = true
        if (initialUrl.isNotBlank()) {
            webView.loadUrl(initialUrl)
        }
        return webView
    }

    fun updateProfileSettingsForAll(profile: ProfileEntity) {
        profileByTab.entries
            .filter { it.value.id == profile.id }
            .forEach { entry ->
                profileByTab[entry.key] = profile
                val key = PoolKey(entry.key, profile.id)
                pool[key]?.let { wv ->
                    applyProfileSettingsIfChanged(key, wv, profile)
                }
            }
    }

    fun loadUrl(tabId: Long, profile: ProfileEntity, url: String) {
        val key = PoolKey(tabId, profile.id)
        val wv = pool[key]
        _isScrollHidden.value = false
        if (wv != null) {
            applyProfileSettingsIfChanged(key, wv, profile)
            if (url.isBlank()) {
                wv.loadUrl("about:blank")
            } else {
                wv.loadUrl(url)
            }
        }
        updateRuntime(tabId, profile.id) {
            it.copy(url = url, isLoading = url.isNotBlank(), blockedCount = 0)
        }
    }

    fun goBack(tabId: Long, profileId: Long) {
        _isScrollHidden.value = false
        pool[PoolKey(tabId, profileId)]?.let { wv ->
            if (wv.canGoBack()) wv.goBack()
        }
    }

    fun goForward(tabId: Long, profileId: Long) {
        _isScrollHidden.value = false
        pool[PoolKey(tabId, profileId)]?.let { wv ->
            if (wv.canGoForward()) wv.goForward()
        }
    }

    fun reload(tabId: Long, profileId: Long) {
        _isScrollHidden.value = false
        pool[PoolKey(tabId, profileId)]?.reload()
    }

    fun stopLoading(tabId: Long, profileId: Long) {
        pool[PoolKey(tabId, profileId)]?.stopLoading()
    }

    fun findInPage(tabId: Long, profileId: Long, query: String) {
        val wv = pool[PoolKey(tabId, profileId)] ?: return
        if (query.isEmpty()) {
            wv.clearMatches()
            updateRuntime(tabId, profileId) { it.copy(findCurrent = 0, findTotal = 0) }
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(tabId: Long, profileId: Long, forward: Boolean) {
        pool[PoolKey(tabId, profileId)]?.findNext(forward)
    }

    fun clearFind(tabId: Long, profileId: Long) {
        pool[PoolKey(tabId, profileId)]?.clearMatches()
        updateRuntime(tabId, profileId) { it.copy(findCurrent = 0, findTotal = 0) }
    }

    fun extractReaderArticle(
        tabId: Long,
        profileId: Long,
        onResult: (ReaderArticle?) -> Unit,
    ) {
        val wv = pool[PoolKey(tabId, profileId)]
        if (wv == null || wv.url.isNullOrBlank() || wv.url == "about:blank") {
            onResult(null)
            return
        }
        val pageUrl = wv.url.orEmpty()
        wv.evaluateJavascript(READER_EXTRACTION_JS) { raw ->
            onResult(ReaderParser.parse(raw, pageUrl))
        }
    }

    fun destroyTabWebViews(tabId: Long) {
        profileByTab.remove(tabId)
        val keys = pool.keys.filter { it.tabId == tabId }
        keys.forEach { key ->
            appliedSnapshots.remove(key)
            pool.remove(key)?.let { wv ->
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.destroy()
            }
        }
        _runtimeStates.update { it - tabId }
    }

    fun clearCookiesForProfile(profile: ProfileEntity) {
        runCatching {
            val cookieManager = if (supportsMultiProfile) {
                ProfileStore.getInstance().getOrCreateProfile(profile.webkitProfileKey).cookieManager
            } else {
                CookieManager.getInstance()
            }
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
        }
    }

    fun clearCacheForProfile(profile: ProfileEntity) {
        pool.entries
            .filter { it.key.profileId == profile.id }
            .forEach { it.value.clearCache(true) }
    }

    fun clearAllDataForProfile(profile: ProfileEntity) {
        clearCookiesForProfile(profile)
        clearCacheForProfile(profile)
        runCatching {
            if (supportsMultiProfile) {
                val p = ProfileStore.getInstance().getOrCreateProfile(profile.webkitProfileKey)
                p.webStorage.deleteAllData()
                p.geolocationPermissions.clearAll()
            }
        }
        pool.entries
            .filter { it.key.profileId == profile.id }
            .forEach { (_, wv) ->
                wv.clearFormData()
                wv.clearHistory()
            }
    }

    fun deleteProfileStorage(profile: ProfileEntity) {
        clearAllDataForProfile(profile)
        if (supportsMultiProfile) {
            runCatching {
                ProfileStore.getInstance().deleteProfile(profile.webkitProfileKey)
            }
        }
    }

    fun onPauseAll() {
        pool.values.forEach { it.onPause() }
    }

    fun onResumeAll() {
        pool.values.forEach { it.onResume() }
    }

    fun destroyAll() {
        pool.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        pool.clear()
        appliedSnapshots.clear()
        profileByTab.clear()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(
        context: Context,
        tabId: Long,
        profile: ProfileEntity,
        key: PoolKey,
    ): WebView {
        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            isHorizontalScrollBarEnabled = false
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            settings.apply {
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                setSupportZoom(true)
                setSupportMultipleWindows(true)
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
        }

        if (supportsMultiProfile) {
            runCatching {
                ProfileStore.getInstance().getOrCreateProfile(profile.webkitProfileKey)
                WebViewCompat.setProfile(webView, profile.webkitProfileKey)
            }
        }

        applyProfileSettingsIfChanged(key, webView, profile)

        webView.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
            _isActiveAtTop.value = scrollY <= 0
            val delta = scrollY - oldScrollY
            if (scrollY <= 8) {
                if (_isScrollHidden.value) _isScrollHidden.value = false
            } else if (delta > 16) {
                if (!_isScrollHidden.value) _isScrollHidden.value = true
            } else if (delta < -14) {
                if (_isScrollHidden.value) _isScrollHidden.value = false
            }
        }

        webView.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            updateRuntime(tabId, profile.id) {
                it.copy(
                    findCurrent = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0,
                    findTotal = numberOfMatches,
                )
            }
        }

        webView.setDownloadListener(
            DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                val activeProfile = profileByTab[tabId] ?: profile
                handleDownload(activeProfile.id, url, userAgent, contentDisposition, mimeType)
            },
        )

        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_VIEW_RENDERER_CLIENT_BASIC_USAGE)) {
                WebViewCompat.setWebViewRenderProcessClient(
                    webView,
                    object : WebViewRenderProcessClient() {
                        override fun onRenderProcessUnresponsive(view: WebView, renderer: WebViewRenderProcess?) {}
                        override fun onRenderProcessResponsive(view: WebView, renderer: WebViewRenderProcess?) {}
                    },
                )
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
            ): WebResourceResponse? {
                val activeProfile = profileByTab[tabId] ?: profile
                if (activeProfile.trackerBlockEnabled && request != null) {
                    val pageUrl = _runtimeStates.value[tabId]?.url
                    if (TrackerBlocker.isBlocked(request.url, pageUrl)) {
                        updateRuntime(tabId, activeProfile.id) {
                            it.copy(blockedCount = it.blockedCount + 1)
                        }
                        return TrackerBlocker.emptyResponse()
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                if (scheme == "http" || scheme == "https" || scheme == "about" || scheme == "data" || scheme == "blob") {
                    return false
                }
                runCatching {
                    val intent = if (scheme == "intent") {
                        Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                    } else {
                        Intent(Intent.ACTION_VIEW, uri)
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    appContext.startActivity(intent)
                }
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val resolvedUrl = url.orEmpty()
                if (resolvedUrl == "about:blank") return
                _isScrollHidden.value = false
                val activeProfile = profileByTab[tabId] ?: profile
                updateRuntime(tabId, activeProfile.id) {
                    it.copy(
                        url = resolvedUrl,
                        isLoading = true,
                        progress = 12,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false,
                    )
                }
                onTabPageUpdate?.invoke(tabId, resolvedUrl, view?.title.orEmpty(), false)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val resolvedUrl = url.orEmpty()
                if (resolvedUrl == "about:blank") return
                val activeProfile = profileByTab[tabId] ?: profile
                val title = view?.title.orEmpty().ifBlank { UrlUtils.extractHost(resolvedUrl) }
                updateRuntime(tabId, activeProfile.id) {
                    it.copy(
                        url = resolvedUrl,
                        title = title,
                        isLoading = false,
                        progress = 100,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false,
                    )
                }
                onTabPageUpdate?.invoke(tabId, resolvedUrl, title, true)
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
            ): Boolean {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val activeProfile = profileByTab[tabId] ?: profile
                    val deadKey = PoolKey(tabId, activeProfile.id)
                    appliedSnapshots.remove(deadKey)
                    pool.remove(deadKey)
                    (view?.parent as? ViewGroup)?.removeView(view)
                    runCatching { view?.destroy() }
                    updateRuntime(tabId, activeProfile.id) {
                        it.copy(isLoading = false, progress = 0)
                    }
                    return true
                }
                return super.onRenderProcessGone(view, detail)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                val activeProfile = profileByTab[tabId] ?: profile
                val prev = _runtimeStates.value[tabId]
                if (prev != null && prev.progress == newProgress && prev.isLoading == (newProgress < 100)) {
                    return
                }
                updateRuntime(tabId, activeProfile.id) {
                    it.copy(
                        progress = newProgress,
                        isLoading = newProgress < 100,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false,
                    )
                }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                val clean = title.orEmpty()
                if (clean.isBlank() || clean == "about:blank") return
                val activeProfile = profileByTab[tabId] ?: profile
                updateRuntime(tabId, activeProfile.id) { it.copy(title = clean) }
                onTabPageUpdate?.invoke(tabId, view?.url.orEmpty(), clean, false)
            }

            override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                val activeProfile = profileByTab[tabId] ?: profile
                updateRuntime(tabId, activeProfile.id) { it.copy(favicon = icon) }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                val activeProfile = profileByTab[tabId] ?: profile
                if (activeProfile.blockPopups && !isUserGesture) {
                    return false
                }
                val href = view?.hitTestResult?.extra
                if (!href.isNullOrBlank()) {
                    view.loadUrl(href)
                    onPopupBlocked?.invoke(href)
                }
                return false
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                if (filePathCallback == null) return false
                val acceptTypes = fileChooserParams?.acceptTypes?.filter { it.isNotBlank() }?.toTypedArray()
                    ?: arrayOf("*/*")
                onFileChooserRequested?.invoke(filePathCallback, acceptTypes)
                return true
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    _fullscreenView.value = view to callback
                }
            }

            override fun onHideCustomView() {
                _fullscreenView.value = null
            }
        }

        return webView
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun applyProfileSettingsIfChanged(
        key: PoolKey,
        webView: WebView,
        profile: ProfileEntity,
    ) {
        val snapshot = ProfileSettingsSnapshot.from(profile)
        if (appliedSnapshots[key] == snapshot) return
        appliedSnapshots[key] = snapshot

        webView.settings.apply {
            javaScriptEnabled = snapshot.javaScriptEnabled
            textZoom = snapshot.textZoom.coerceIn(50, 200)
            javaScriptCanOpenWindowsAutomatically = !snapshot.blockPopups
            userAgentString = if (snapshot.desktopMode) {
                DESKTOP_USER_AGENT
            } else {
                defaultUserAgent.ifBlank { null }
            }
        }

        runCatching {
            val cookieManager = if (supportsMultiProfile) {
                ProfileStore.getInstance().getOrCreateProfile(profile.webkitProfileKey).cookieManager
            } else {
                CookieManager.getInstance()
            }
            cookieManager.setAcceptCookie(snapshot.cookiesEnabled)
            cookieManager.setAcceptThirdPartyCookies(
                webView,
                snapshot.cookiesEnabled && snapshot.thirdPartyCookiesEnabled,
            )
        }

        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, snapshot.forceDarkWeb)
            } else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                val mode = if (snapshot.forceDarkWeb) {
                    WebSettingsCompat.FORCE_DARK_ON
                } else {
                    WebSettingsCompat.FORCE_DARK_OFF
                }
                WebSettingsCompat.setForceDark(webView.settings, mode)
            }
        }
    }

    private fun handleDownload(
        profileId: Long,
        url: String?,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
    ) {
        if (url.isNullOrBlank()) return
        runCatching {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val request = DownloadManager.Request(url.toUri()).apply {
                setMimeType(mimeType)
                if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                setTitle(fileName)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val dmId = dm.enqueue(request)
            onDownloadRecorded?.invoke(profileId, fileName, url, mimeType.orEmpty(), dmId)
            onDownloadStarted?.invoke(fileName)
        }.onFailure {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(intent)
            }
        }
    }

    private fun updateRuntime(
        tabId: Long,
        profileId: Long,
        transform: (TabRuntimeState) -> TabRuntimeState,
    ) {
        _runtimeStates.update { current ->
            val prev = current[tabId] ?: TabRuntimeState(tabId = tabId, profileId = profileId)
            current + (tabId to transform(prev.copy(profileId = profileId)))
        }
    }

    companion object {
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        private const val READER_EXTRACTION_JS = """
            (function() {
              try {
                var root = document.querySelector('article') || document.querySelector('main') || document.querySelector('[role="main"]') || document.body;
                var titleEl = document.querySelector('h1');
                var title = (titleEl && titleEl.innerText) ? titleEl.innerText.trim() : document.title;
                var metaAuthor = document.querySelector('meta[name="author"]');
                var byline = (metaAuthor && metaAuthor.content) ? metaAuthor.content.trim() : location.hostname;
                var nodes = root ? root.querySelectorAll('h2, h3, p, blockquote, li') : [];
                var paragraphs = [];
                for (var i = 0; i < nodes.length; i++) {
                  var n = nodes[i];
                  if (n.closest && n.closest('nav, footer, header, aside')) continue;
                  var t = (n.innerText || '').replace(/\s+/g, ' ').trim();
                  var isHeading = (n.tagName === 'H2' || n.tagName === 'H3');
                  if ((isHeading && t.length >= 4) || t.length >= 28) {
                    if (paragraphs.indexOf(t) === -1) {
                      paragraphs.push(t);
                    }
                  }
                  if (paragraphs.length >= 160) break;
                }
                return JSON.stringify({ title: title || '', byline: byline || '', paragraphs: paragraphs });
              } catch (e) {
                return null;
              }
            })();
        """
    }
}
