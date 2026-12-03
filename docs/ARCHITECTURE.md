# Architecture

## Vue d'ensemble

Brume est une activité unique (`MainActivity`) qui affiche une barre d'outils et un conteneur où le WebView de l'onglet actif est attaché.

```
MainActivity
├── barre d'outils : retour, avancer, recharger, barre d'adresse, onglets (compteur), menu
├── ProgressBar (progression de la page active)
└── FrameLayout webContainer
        └── WebView de l'onglet actif (un WebView par onglet)
```

## Fichiers principaux

| Fichier | Rôle |
|---|---|
| `app/src/main/java/com/lh/brume/MainActivity.kt` | Interface, configuration des WebView, téléchargements, dialogues (onglets, menu, à propos) |
| `app/src/main/java/com/lh/brume/TabManager.kt` | Liste des onglets (`BrumeTab`) et onglet affiché dans le conteneur |
| `app/src/main/res/layout/activity_main.xml` | Mise en page de l'écran principal |
| `app/src/main/AndroidManifest.xml` | Activité lanceur, intent-filter `http`/`https` (Brume peut être navigateur par défaut) |
| `app/src/androidTest/.../MainActivityTest.kt` | Tests instrumentés exécutés sur émulateur API 29 |
| `.github/workflows/build.yml` | CI : build, releases, logs, tests Android 10 |

## Points techniques

- **Moteur de rendu** : le WebView système (Chromium sur Android). Pas de moteur embarqué pour l'instant.
- **Onglets** : chaque onglet est un `WebView` distinct. Quand un onglet est fermé, son `WebView` est détruit explicitement pour libérer la mémoire.
- **Restauration** : à la rotation ou à la recréation de l'activité, on sauvegarde les URL de chaque onglet et l'onglet actif, puis on recharge les pages. L'historique interne de chaque onglet n'est pas conservé.
- **Sécurité** : `allowFileAccess` et `allowContentAccess` désactivés, `MIXED_CONTENT_NEVER_ALLOW`, cookies tiers refusés, pas de fenêtres multiples. Les schémas autres que `http`, `https` et `about` sont passés à une application externe.
- **Thème sombre** : `WebSettingsCompat.setAlgorithmicDarkeningAllowed` si le WebView le supporte.
- **Version** : `BuildConfig.VERSION_NAME` vient de `BRUME_VERSION_NAME` (tag ou `0.1.0-dev.<run>`).

## Ce qui n'est pas encore là

- Historique, favoris, suggestions.
- Bloqueur de pubs et de traqueurs.
- Mode privé.
- Moteur alternatif (GeckoView).
