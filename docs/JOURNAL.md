# Journal de bord

Suivi de ce qui a été fait, de ce qui marche, et de ce qui reste à faire.

## 2026-12-03 — Première version

### Fait
- Projet Android Kotlin, `minSdk 29` (Android 10 / LineageOS 17), `targetSdk 34`.
- Navigateur basé sur le WebView système :
  - barre d'adresse (URL ou recherche DuckDuckGo), retour, avancer, recharger, progression ;
  - **onglets multiples** avec sélecteur et compteur ;
  - menu (⋮) : nouvel onglet, fermer l'onglet, recharger, à propos ;
  - « À propos » affiche la version du WebView système (utile sur LineageOS) ;
  - téléchargements via `DownloadManager` ;
  - liens `mailto:`, `tel:`, etc. ouverts dans une application externe ;
  - durcissement : fichiers et multi-fenêtres désactivés, contenu mixte bloqué, cookies tiers refusés ;
  - mode sombre algorithmique si le WebView le permet.
- Logo : vague blanche et point sur fond violet `#6A1B9A` (icône adaptative).
- CI GitHub Actions :
  - build de l'APK release à chaque push sur `main`, mise à jour de la pré-release `dev` ;
  - release automatique sur chaque tag `vX.Y.Z` ;
  - signature stable si les secrets sont définis ;
  - logs de build committés dans `logs/` ;
  - tests instrumentés sur **émulateur Android 10 (API 29)**, avec capture d'écran et logcat archivés.

### Problèmes rencontrés (et solutions)
- **`actions/checkout` échoue** : le dépôt utilise le format d'objets SHA-256, que le client git des runners ne lit pas. Solution : téléchargement de l'archive du commit via l'API REST (`tarball`).
- **Push refusé après un run de la CI** : la CI committe les logs sur `main`. Il faut faire `git pull --rebase` avant de pousser.
- **`setup-android` échoue** sur le paquet `tools` obsolète. Solution : utiliser le SDK préinstallé du runner et installer seulement `platforms;android-34` et `build-tools;34.0.0`.
- **`gh` hors d'un dépôt git** : il faut définir `GH_REPO` explicitement.
- **Commit des logs** : on ne committe que le log du run courant, sinon l'API renvoie une erreur `422` sur les fichiers déjà présents.

### Limites connues
- Un seul WebView par onglet, pas de bloqueur de pubs, pas de mode privé.
- Les onglets sont restaurés par URL uniquement : l'historique de chaque onglet est perdu après une rotation de l'écran.
- L'APK n'a été vérifié que par la CI, pas encore sur un vrai appareil.

### Prochaines étapes (ordre suggéré)
1. Vérifier les captures d'écran de l'émulateur Android 10 et corriger ce qui cloche visuellement.
2. Historique et favoris (Room), suggestions dans la barre d'adresse.
3. Bloqueur de pubs et de traqueurs (vérifier les licences des listes).
4. Mode privé et effacement des données.
5. Vérifier les licences des projets open source de référence (Fenix, Focus, Bromite) avant de réutiliser quoi que ce soit.
6. Ajouter un fichier `LICENSE` avant toute distribution large.
7. Évaluer GeckoView comme moteur alternatif, si le WebView de LineageOS pose problème.
