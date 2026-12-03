package com.lh.brume

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.text.Html
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import java.net.URLEncoder

class MainActivity : AppCompatActivity() {

    private lateinit var tabs: TabManager
    private lateinit var webContainer: FrameLayout
    private lateinit var urlBar: EditText
    private lateinit var progress: ProgressBar
    private lateinit var btnBack: ImageButton
    private lateinit var btnForward: ImageButton
    private lateinit var btnReload: ImageButton
    private lateinit var btnTabs: TextView
    private lateinit var btnMenu: ImageButton

    private val currentWebView: WebView?
        get() = tabs.current?.webView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        tabs = TabManager(webContainer)
        configureControls()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val wv = currentWebView
                if (wv != null && wv.canGoBack()) {
                    wv.goBack()
                } else {
                    // Laisse le système gérer le retour (fermer l'activité)
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })

        // Restauration : on recharge les URL des onglets (l'historique de chaque onglet n'est pas conservé)
        val savedUrls = savedInstanceState?.getStringArrayList(KEY_URLS).orEmpty()
        if (savedUrls.isNotEmpty()) {
            savedUrls.forEach { openTab(it) }
            val index = savedInstanceState?.getInt(KEY_CURRENT, 0) ?: 0
            tabs.tabs.getOrNull(index)?.let { tabs.select(it) }
        } else {
            openTab(intent.dataString ?: HOME_PAGE)
        }
        refreshUi()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.dataString?.let {
            currentWebView?.loadUrl(normalize(it))
            refreshUi()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val urls = tabs.tabs.map { it.webView.url ?: HOME_PAGE }
        outState.putStringArrayList(KEY_URLS, ArrayList(urls))
        outState.putInt(KEY_CURRENT, tabs.tabs.indexOf(tabs.current).coerceAtLeast(0))
    }

    override fun onDestroy() {
        tabs.tabs.forEach { it.webView.destroy() }
        super.onDestroy()
    }

    private fun bindViews() {
        webContainer = findViewById(R.id.webContainer)
        urlBar = findViewById(R.id.urlBar)
        progress = findViewById(R.id.progress)
        btnBack = findViewById(R.id.btnBack)
        btnForward = findViewById(R.id.btnForward)
        btnReload = findViewById(R.id.btnReload)
        btnTabs = findViewById(R.id.btnTabs)
        btnMenu = findViewById(R.id.btnMenu)
    }

    private fun configureControls() {
        btnBack.setOnClickListener { currentWebView?.takeIf { it.canGoBack() }?.goBack() }
        btnForward.setOnClickListener { currentWebView?.takeIf { it.canGoForward() }?.goForward() }
        btnReload.setOnClickListener { currentWebView?.reload() }
        btnTabs.setOnClickListener { showTabSwitcher() }
        btnMenu.setOnClickListener { showMenu() }

        urlBar.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                currentWebView?.loadUrl(normalize(urlBar.text.toString()))
                urlBar.clearFocus()
                true
            } else {
                false
            }
        }
    }

    /** Ouvre un onglet avec son WebView configuré et le rend actif. */
    private fun openTab(input: String?) {
        val webView = WebView(this)
        val tab = tabs.newTab(webView)
        configureWebView(webView, tab)
        webView.loadUrl(normalize(input.orEmpty()))
    }

    private fun closeCurrentTab() {
        val tab = tabs.current ?: return
        tabs.close(tab)
        tab.webView.destroy()
        if (tabs.tabs.isEmpty()) openTab(null)
        refreshUi()
    }

    /**
     * Durcissement léger du WebView système : JavaScript et DOM storage activés
     * (nécessaires à la plupart des sites), mais accès fichiers, multi-fenêtres et
     * contenu mixte désactivés, et cookies tiers refusés.
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(webView: WebView, tab: BrumeTab) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = USER_AGENT_FIREFOX_ANDROID
        }

        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)

        // Mode sombre algorithmique : disponible si le WebView système est assez récent
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, isNightMode())
        }

        webView.webViewClient = BrumeClient(tab)

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (tab !== tabs.current) return
                progress.progress = newProgress
                progress.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                tab.title = title.orEmpty()
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            startDownload(url, userAgent, contentDisposition, mimeType)
        }
    }

    /** Met à jour la barre d'adresse, les boutons et le compteur d'onglets pour l'onglet actif. */
    private fun refreshUi() {
        val tab = tabs.current ?: return
        if (!urlBar.hasFocus()) urlBar.setText(tab.webView.url.orEmpty())
        btnTabs.text = tabs.tabs.size.toString()
        btnBack.isEnabled = tab.webView.canGoBack()
        btnForward.isEnabled = tab.webView.canGoForward()
    }

    private fun showTabSwitcher() {
        val titles = tabs.tabs
            .map { it.title.ifBlank { getString(R.string.new_tab) } }
            .toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.tabs_title)
            .setItems(titles) { _, which ->
                tabs.select(tabs.tabs[which])
                refreshUi()
            }
            .setPositiveButton(R.string.menu_new_tab) { _, _ ->
                openTab(null)
                refreshUi()
            }
            .show()
    }

    private fun showMenu() {
        val items = arrayOf(
            getString(R.string.menu_new_tab),
            getString(R.string.menu_close_tab),
            getString(R.string.menu_reload),
            getString(R.string.menu_about)
        )
        AlertDialog.Builder(this)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> openTab(null)
                    1 -> closeCurrentTab()
                    2 -> currentWebView?.reload()
                    3 -> showAbout()
                }
                refreshUi()
            }
            .show()
    }

    private fun showAbout() {
        // Version du WebView système : utile pour savoir si le moteur est assez récent
        val pkg = WebView.getCurrentWebViewPackage()
        val webViewInfo = if (pkg == null) {
            getString(R.string.webview_unknown)
        } else {
            "${pkg.packageName} ${pkg.versionName}"
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.menu_about)
            .setMessage(getString(R.string.about_text, BuildConfig.VERSION_NAME, webViewInfo))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    /** Transforme la saisie en URL : adresse directe, ou recherche sinon. */
    private fun normalize(input: String): String {
        val text = input.trim()
        return when {
            text.isEmpty() -> HOME_PAGE
            text.startsWith("http://") || text.startsWith("https://") -> text
            !text.contains(' ') && text.contains('.') -> "https://$text"
            else -> SEARCH_URL + URLEncoder.encode(text, "UTF-8")
        }
    }

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun startDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = DownloadManager.Request(Uri.parse(url))
            .setMimeType(mimeType)
            .setTitle(fileName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        if (userAgent != null) {
            request.addRequestHeader("User-Agent", userAgent)
        }
        val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        Toast.makeText(this, getString(R.string.download_started, fileName), Toast.LENGTH_SHORT).show()
    }

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app_for_link, Toast.LENGTH_SHORT).show()
        }
    }

    private inner class BrumeClient(private val tab: BrumeTab) : WebViewClient() {

        private val isCurrent: Boolean
            get() = tab === tabs.current

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val uri = request.url
            val scheme = uri.scheme
            if (scheme == "http" || scheme == "https" || scheme == "about") return false
            // mailto:, tel:, intent: ... passent par une application externe
            openExternal(uri)
            return true
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            if (isCurrent) refreshUi()
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (isCurrent) refreshUi()
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) {
                val message = Html.escapeHtml("${error.errorCode} : ${error.description}")
                val html = "<html><body style=\"font-family:sans-serif;padding:16px\">" +
                    "<h2>${getString(R.string.page_not_found)}</h2><p>$message</p></body></html>"
                view.loadDataWithBaseURL(request.url.toString(), html, "text/html", "utf-8", null)
            }
        }
    }

    companion object {
        private const val HOME_PAGE = "https://duckduckgo.com/"
        private const val SEARCH_URL = "https://duckduckgo.com/?q="
        private const val KEY_URLS = "tab_urls"
        private const val KEY_CURRENT = "tab_current"
        private const val USER_AGENT_FIREFOX_ANDROID =
            "Mozilla/5.0 (Android 10; Mobile; rv:133.0) Gecko/133.0 Firefox/133.0"
    }
}
