package com.lh.brume

import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout

/** Un onglet = un WebView et son titre. */
class BrumeTab(val webView: WebView) {
    var title: String = ""
}

/** Gère la liste des onglets et celui affiché dans le conteneur. */
class TabManager(private val container: FrameLayout) {

    val tabs = mutableListOf<BrumeTab>()

    var current: BrumeTab? = null
        private set

    fun newTab(webView: WebView): BrumeTab {
        val tab = BrumeTab(webView)
        tabs.add(tab)
        select(tab)
        return tab
    }

    fun select(tab: BrumeTab) {
        if (tab !in tabs) return
        current = tab
        container.removeAllViews()
        container.addView(
            tab.webView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
    }

    /** Retire l'onglet de la liste. L'appelant doit détruire son WebView. */
    fun close(tab: BrumeTab) {
        val index = tabs.indexOf(tab)
        if (index < 0) return
        tabs.removeAt(index)
        if (current == tab) {
            current = null
            container.removeAllViews()
            tabs.getOrNull(index.coerceAtMost(tabs.lastIndex))?.let { select(it) }
        }
    }
}
