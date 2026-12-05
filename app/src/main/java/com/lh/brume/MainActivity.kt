package com.lh.brume

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.text.Html
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Filter
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.google.android.material.button.MaterialButton
import java.io.ByteArrayInputStream
import java.net.URLEncoder

class MainActivity : AppCompatActivity() {

    private val tabs = TabStore<BrumeTab>()

    /** Onglet actuellement attaché à l'écran. */
    private var shownTab: BrumeTab? = null

    /** Compteur d'utilisation, pour savoir quels onglets cachés libérer en premier. */
    private var useCounter = 0L

    /** Vrai dès qu'un onglet privé a été ouvert : les données sont alors effacées à la fermeture. */
    private var privateUsed = false

    /** Demande de permission en attente de la réponse de l'utilisateur. */
    private var pendingPermission: PermissionRequest? = null

    private val db: BrumeDb by lazy { BrumeDb(applicationContext) }

    /** Liste de blocage, lue depuis les assets à la première requête. */
    private val blocklist: Blocklist by lazy {
        assets.open("blocklist.txt").bufferedReader().useLines { Blocklist.parse(it) }
    }

    private val suggestionAdapter: SuggestionAdapter by lazy { SuggestionAdapter(this) }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        pendingPermission?.let { grantAllowedResources(it) }
        pendingPermission = null
    }

    private lateinit var webContainer: FrameLayout
    private lateinit var urlBar: AutoCompleteTextView
    private lateinit var progress: ProgressBar
    private lateinit var btnBack: ImageButton
    private lateinit var btnForward: ImageButton
    private lateinit var btnReload: ImageButton
    private lateinit var btnTabs: TextView
    private lateinit var btnMenu: ImageButton
    private lateinit var overview: View
    private lateinit var btnOverviewClose: ImageButton
    private lateinit var btnCloseAll: MaterialButton
    private lateinit var btnNewTabOverview: MaterialButton
    private lateinit var tabGrid: RecyclerView
    private lateinit var gridAdapter: TabGridAdapter

    private val isOverviewOpen: Boolean
        get() = overview.visibility == View.VISIBLE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        configureControls()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val webView = shownTab?.webView
                when {
                    isOverviewOpen -> hideOverview()
                    webView != null && webView.canGoBack() -> webView.goBack()
                    else -> {
                        // Laisse le système gérer le retour (fermer l'activité)
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        })

        val savedUrls = savedInstanceState?.getStringArrayList(KEY_URLS)
        if (!savedUrls.isNullOrEmpty()) {
            // Restauration paresseuse : onglets créés sans WebView, seul l'onglet affiché est chargé
            savedUrls.forEach { saved -> tabs.add(BrumeTab(saved.ifEmpty { null })) }
            val index = savedInstanceState?.getInt(KEY_CURRENT, 0) ?: 0
            tabs.all.getOrNull(index)?.let { showTab(it) }
        } else {
            openTab(intent.dataString ?: HOME_PAGE)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.dataString?.let { navigate(it) }
    }

    override fun onPause() {
        super.onPause()
        shownTab?.webView?.onPause()
        // Les timers JS sont globaux au WebView : on les suspend quand l'app n'est plus visible
        shownTab?.webView?.pauseTimers()
    }

    override fun onResume() {
        super.onResume()
        shownTab?.webView?.resumeTimers()
        shownTab?.webView?.onResume()
    }

    /**
     * Pression mémoire : on libère les onglets cachés ; ils seront rechargés
     * depuis leur historique à l'affichage.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            tabs.all.filter { it !== shownTab }.forEach { discardTab(it) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(KEY_URLS, ArrayList(tabs.all.map { it.url.orEmpty() }))
        outState.putInt(KEY_CURRENT, tabs.currentIndex.coerceAtLeast(0))
    }

    override fun onDestroy() {
        tabs.all.forEach { releaseWebView(it) }
        tabs.clear()
        shownTab = null
        // Mode privé : cookies et stockage des sites sont effacés à la fermeture de l'app
        if (privateUsed && isFinishing) clearCookiesAndStorage()
        db.close()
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
        overview = findViewById(R.id.tabOverview)
        btnOverviewClose = findViewById(R.id.btnOverviewClose)
        btnCloseAll = findViewById(R.id.btnCloseAll)
        btnNewTabOverview = findViewById(R.id.btnNewTabOverview)
        tabGrid = findViewById(R.id.tabGrid)
    }

    private fun configureControls() {
        btnBack.setOnClickListener { shownTab?.webView?.takeIf { it.canGoBack() }?.goBack() }
        btnForward.setOnClickListener { shownTab?.webView?.takeIf { it.canGoForward() }?.goForward() }
        btnReload.setOnClickListener { shownTab?.webView?.reload() }
        btnTabs.setOnClickListener { showOverview() }
        btnMenu.setOnClickListener { showMenu() }

        btnOverviewClose.setOnClickListener { hideOverview() }
        btnNewTabOverview.setOnClickListener {
            openTab(null)
            hideOverview()
        }
        btnCloseAll.setOnClickListener { confirmCloseAll() }

        gridAdapter = TabGridAdapter(
            onSelect = { position ->
                tabs.all.getOrNull(position)?.let {
                    showTab(it)
                    hideOverview()
                }
            },
            onClose = { position -> tabs.all.getOrNull(position)?.let { closeTab(it) } }
        )
        tabGrid.layoutManager = GridLayoutManager(this, 2)
        tabGrid.adapter = gridAdapter

        // Suggestions tirées de l'historique, affichées pendant la saisie
        urlBar.threshold = 1
        urlBar.setAdapter(suggestionAdapter)
        urlBar.addTextChangedListener { text ->
            if (urlBar.hasFocus()) updateSuggestions(text?.toString().orEmpty())
        }
        urlBar.setOnItemClickListener { _, _, position, _ ->
            navigate(suggestionAdapter.getItem(position) ?: return@setOnItemClickListener)
            urlBar.clearFocus()
        }

        urlBar.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                navigate(urlBar.text.toString())
                urlBar.clearFocus()
                true
            } else {
                false
            }
        }
    }

    private fun updateSuggestions(query: String) {
        suggestionAdapter.setItems(if (query.length < 2) emptyList() else db.suggestions(query))
    }

    // ---------------------------------------------------------------- Onglets

    /** Crée un onglet et l'affiche. url = null crée un onglet vide. */
    private fun openTab(url: String?, isPrivate: Boolean = false): BrumeTab {
        val tab = BrumeTab(url?.let { normalize(it) })
        tab.isPrivate = isPrivate
        if (isPrivate) privateUsed = true
        tabs.add(tab)
        showTab(tab)
        return tab
    }

    /**
     * Affiche un onglet. L'onglet précédent est photographié et mis en pause ;
     * le WebView de celui-ci est créé si besoin, puis le nombre de WebView vivants est limité.
     */
    private fun showTab(tab: BrumeTab) {
        tabs.select(tab)
        tab.lastUsed = ++useCounter

        val previous = shownTab
        if (previous === tab) {
            refreshUi()
            return
        }
        previous?.webView?.let {
            captureThumbnail(previous)
            it.onPause()
        }

        val webView = ensureWebView(tab)
        webContainer.removeAllViews()
        webContainer.addView(
            webView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        webView.onResume()
        shownTab = tab
        progress.visibility = View.GONE

        limitLiveWebViews()
        refreshUi()
    }

    /**
     * Retourne le WebView de l'onglet en le créant si nécessaire.
     * Si un état a été sauvegardé, l'historique est restauré ; sinon l'URL est chargée.
     */
    private fun ensureWebView(tab: BrumeTab): WebView {
        tab.webView?.let { return it }

        val webView = WebView(this)
        configureWebView(webView, tab)
        tab.webView = webView

        val state = tab.savedState
        tab.savedState = null
        val restored = state != null && webView.restoreState(state) != null
        if (!restored) webView.loadUrl(tab.url ?: BLANK)
        return webView
    }

    /** Garde au plus MAX_HIDDEN_WEBVIEWS WebView cachés en mémoire. */
    private fun limitLiveWebViews() {
        val hiddenLive = tabs.all
            .filter { it.webView != null && it !== shownTab }
            .sortedBy { it.lastUsed }
        val excess = hiddenLive.size - MAX_HIDDEN_WEBVIEWS
        if (excess > 0) {
            hiddenLive.take(excess).forEach { discardTab(it) }
        }
    }

    /** Libère le WebView d'un onglet caché en gardant son historique et son aperçu. */
    private fun discardTab(tab: BrumeTab) {
        val webView = tab.webView ?: return
        webView.url?.takeUnless { it == BLANK }?.let { tab.url = it }
        tab.savedState = Bundle().also { webView.saveState(it) }
        releaseWebView(tab)
    }

    /** Détruit le WebView d'un onglet (sans sauvegarder l'historique). */
    private fun releaseWebView(tab: BrumeTab) {
        val webView = tab.webView ?: return
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.destroy()
        tab.webView = null
    }

    /** Ferme un onglet. S'il n'en reste aucun, on ouvre un onglet vide. */
    private fun closeTab(tab: BrumeTab) {
        val wasShown = tab === shownTab
        tabs.remove(tab)
        releaseWebView(tab)
        tab.savedState = null
        tab.thumbnail?.recycle()
        tab.thumbnail = null
        if (wasShown) shownTab = null

        when {
            tabs.size == 0 -> openTab(null)
            wasShown -> tabs.current?.let { showTab(it) }
        }
        refreshUi()
        renderOverview()
    }

    private fun confirmCloseAll() {
        AlertDialog.Builder(this)
            .setMessage(R.string.confirm_close_all)
            .setPositiveButton(R.string.confirm_yes) { _, _ -> closeAllTabs() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun closeAllTabs() {
        val all = tabs.all
        tabs.clear()
        shownTab = null
        all.forEach { tab ->
            releaseWebView(tab)
            tab.savedState = null
            tab.thumbnail?.recycle()
            tab.thumbnail = null
        }
        openTab(null)
        renderOverview()
    }

    // ---------------------------------------------------------------- Vue d'ensemble

    private fun showOverview() {
        shownTab?.let { captureThumbnail(it) }
        renderOverview()
        overview.visibility = View.VISIBLE
    }

    private fun hideOverview() {
        overview.visibility = View.GONE
    }

    private fun renderOverview() {
        gridAdapter.submit(tabs.all, tabs.currentIndex)
    }

    /** Photographie l'onglet (version réduite) pour la vue d'ensemble. */
    private fun captureThumbnail(tab: BrumeTab) {
        val webView = tab.webView ?: return
        val width = webView.width
        val height = webView.height
        if (width <= 0 || height <= 0 || webView.parent == null) return
        val scale = THUMB_WIDTH.toFloat() / width
        val bitmap = try {
            Bitmap.createBitmap(THUMB_WIDTH, (height * scale).toInt().coerceAtLeast(1), Bitmap.Config.RGB_565)
        } catch (e: OutOfMemoryError) {
            return
        }
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        canvas.scale(scale, scale)
        webView.draw(canvas)
        tab.thumbnail?.recycle()
        tab.thumbnail = bitmap
    }

    // ---------------------------------------------------------------- Interface

    /** Met à jour la barre d'adresse, le compteur et les boutons pour l'onglet affiché. */
    private fun refreshUi() {
        val tab = shownTab ?: return
        if (!urlBar.hasFocus()) urlBar.setText(tab.url.orEmpty())
        btnTabs.text = tabs.size.toString()
        val webView = tab.webView
        btnBack.isEnabled = webView?.canGoBack() == true
        btnForward.isEnabled = webView?.canGoForward() == true
    }

    private fun navigate(input: String) {
        val tab = shownTab ?: return
        val target = normalize(input)
        tab.url = target
        ensureWebView(tab).loadUrl(target)
    }

    private fun showMenu() {
        val popup = PopupMenu(this, btnMenu)
        popup.menuInflater.inflate(R.menu.main_menu, popup.menu)
        val isFavorite = shownTab?.url?.let { db.isFavorite(it) } == true
        popup.menu.findItem(R.id.menu_favorite)
            .setTitle(if (isFavorite) R.string.menu_favorite_remove else R.string.menu_favorite_add)

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.menu_new_tab -> openTab(null)
                R.id.menu_new_private_tab -> openTab(null, isPrivate = true)
                R.id.menu_close_tab -> shownTab?.let { closeTab(it) }
                R.id.menu_reload -> shownTab?.webView?.reload()
                R.id.menu_favorite -> toggleFavorite()
                R.id.menu_favorites -> showEntries(R.string.menu_favorites, db.favorites(), R.string.favorites_empty)
                R.id.menu_history -> showEntries(R.string.menu_history, db.history(), R.string.history_empty)
                R.id.menu_clear_data -> confirmClearData()
                R.id.menu_about -> showAbout()
            }
            true
        }
        popup.show()
    }

    private fun toggleFavorite() {
        val tab = shownTab ?: return
        val url = tab.url ?: return
        val nowFavorite = db.toggleFavorite(url, tab.title)
        Toast.makeText(
            this,
            if (nowFavorite) R.string.favorite_added else R.string.favorite_removed,
            Toast.LENGTH_SHORT
        ).show()
    }

    /** Liste (favoris ou historique) ; choisir une entrée l'ouvre dans l'onglet affiché. */
    private fun showEntries(titleRes: Int, entries: List<BrumeDb.Entry>, emptyRes: Int) {
        if (entries.isEmpty()) {
            Toast.makeText(this, emptyRes, Toast.LENGTH_SHORT).show()
            return
        }
        val labels = entries.map { it.title.ifBlank { it.url } }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(titleRes)
            .setItems(labels) { _, which -> navigate(entries[which].url) }
            .show()
    }

    private fun confirmClearData() {
        AlertDialog.Builder(this)
            .setMessage(R.string.confirm_clear_data)
            .setPositiveButton(R.string.confirm_yes) { _, _ -> clearBrowsingData() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** Efface historique, cookies, stockage des sites et cache. Les onglets ouverts restent. */
    private fun clearBrowsingData() {
        clearCookiesAndStorage()
        shownTab?.webView?.clearCache(true)
        tabs.all.forEach { it.savedState = null }
        db.clearHistory()
        Toast.makeText(this, R.string.data_cleared, Toast.LENGTH_SHORT).show()
    }

    private fun clearCookiesAndStorage() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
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

    // ---------------------------------------------------------------- Permissions des sites

    /** Demande de caméra ou de micro d'un site : confirmation de l'utilisateur, puis permission Android. */
    private fun askSitePermission(request: PermissionRequest) {
        val site = request.origin.host ?: request.origin.toString()
        val labels = request.resources.joinToString(", ") { resource ->
            when (resource) {
                PermissionRequest.RESOURCE_VIDEO_CAPTURE -> getString(R.string.perm_camera)
                PermissionRequest.RESOURCE_AUDIO_CAPTURE -> getString(R.string.perm_microphone)
                else -> resource
            }
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.perm_title, site))
            .setMessage(getString(R.string.perm_message, labels))
            .setPositiveButton(R.string.allow) { _, _ -> requestAndroidPermissions(request) }
            .setNegativeButton(R.string.deny) { _, _ -> request.deny() }
            .setOnCancelListener { request.deny() }
            .show()
    }

    private fun requestAndroidPermissions(request: PermissionRequest) {
        pendingPermission?.deny()
        pendingPermission = request
        val missing = request.resources
            .mapNotNull { androidPermissionFor(it) }
            .distinct()
            .filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) {
            grantAllowedResources(request)
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    /** Accorde les ressources dont la permission Android est accordée ; refuse le reste. */
    private fun grantAllowedResources(request: PermissionRequest) {
        val allowed = request.resources.filter { resource ->
            val permission = androidPermissionFor(resource)
            permission == null || checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        }
        if (allowed.isEmpty()) request.deny() else request.grant(allowed.toTypedArray())
        if (pendingPermission === request) pendingPermission = null
    }

    private fun androidPermissionFor(resource: String): String? = when (resource) {
        PermissionRequest.RESOURCE_VIDEO_CAPTURE -> Manifest.permission.CAMERA
        PermissionRequest.RESOURCE_AUDIO_CAPTURE -> Manifest.permission.RECORD_AUDIO
        else -> null
    }

    // ---------------------------------------------------------------- WebView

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
                if (tab !== shownTab) return
                progress.progress = newProgress
                progress.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                tab.title = title.orEmpty()
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                // Seul l'onglet affiché peut demander une permission, en la faisant confirmer
                if (tab !== shownTab) request.deny() else askSitePermission(request)
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            startDownload(url, userAgent, contentDisposition, mimeType)
        }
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

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val uri = request.url
            val scheme = uri.scheme
            if (scheme == "http" || scheme == "https" || scheme == "about") return false
            // mailto:, tel:, intent: ... passent par une application externe
            openExternal(uri)
            return true
        }

        /** Bloqueur : les ressources (scripts, images, pixels) venant d'un domaine listé sont vidées. */
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
            if (!request.isForMainFrame && blocklist.isBlocked(request.url.host)) {
                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
            }
            return null
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            tab.url = url.takeUnless { it == BLANK }
            if (tab === shownTab) refreshUi()
        }

        override fun onPageFinished(view: WebView, url: String) {
            tab.url = url.takeUnless { it == BLANK }
            if (!tab.isPrivate && tab.url != null) db.recordVisit(url, view.title.orEmpty())
            if (tab === shownTab) refreshUi()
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

    /** Liste déroulante des suggestions. Le filtrage est déjà fait par la base : pas de filtre Android. */
    private class SuggestionAdapter(context: Context) :
        ArrayAdapter<String>(context, android.R.layout.simple_dropdown_item_1line) {

        private val items = mutableListOf<String>()

        fun setItems(newItems: List<String>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size

        override fun getItem(position: Int): String = items[position]

        override fun getFilter(): Filter = object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults =
                FilterResults().apply {
                    values = items
                    count = items.size
                }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                notifyDataSetChanged()
            }
        }
    }

    companion object {
        private const val HOME_PAGE = "https://duckduckgo.com/"
        private const val SEARCH_URL = "https://duckduckgo.com/?q="
        private const val BLANK = "about:blank"
        private const val KEY_URLS = "tab_urls"
        private const val KEY_CURRENT = "tab_current"
        private const val THUMB_WIDTH = 240

        /** Nombre maximal de WebView cachés gardés en mémoire (en plus de l'onglet affiché). */
        private const val MAX_HIDDEN_WEBVIEWS = 2

        private const val USER_AGENT_FIREFOX_ANDROID =
            "Mozilla/5.0 (Android 10; Mobile; rv:133.0) Gecko/133.0 Firefox/133.0"
    }
}
