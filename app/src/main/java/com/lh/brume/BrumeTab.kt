package com.lh.brume

import android.graphics.Bitmap
import android.webkit.WebView

/**
 * Un onglet : son WebView, son titre, son adresse (null = onglet vide)
 * et un aperçu pour la vue d'ensemble.
 */
class BrumeTab(val webView: WebView) {
    var title: String = ""
    var url: String? = null
    var thumbnail: Bitmap? = null
}
