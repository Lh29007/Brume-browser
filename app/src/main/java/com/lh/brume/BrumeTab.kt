package com.lh.brume

import android.graphics.Bitmap
import android.os.Bundle
import android.webkit.WebView

/**
 * Un onglet.
 *
 * Le WebView est créé à la demande (chargement paresseux) et peut être libéré quand l'onglet
 * est caché. Dans ce cas, l'historique est gardé dans [savedState] et l'aperçu dans [thumbnail],
 * si bien que l'onglet reste affiché dans la vue d'ensemble et retrouve sa navigation.
 *
 * url = null : onglet vide.
 */
class BrumeTab(url: String?) {
    var url: String? = url
    var title: String = ""
    var thumbnail: Bitmap? = null

    /** WebView vivant, ou null si l'onglet est libéré (ou pas encore ouvert). */
    var webView: WebView? = null

    /** État de navigation sauvegardé à la libération du WebView. */
    var savedState: Bundle? = null

    /** Ordre d'utilisation, pour libérer en premier les onglets les moins utilisés. */
    var lastUsed: Long = 0L

    /** Onglet privé : aucune visite n'est enregistrée dans l'historique. */
    var isPrivate: Boolean = false
}
