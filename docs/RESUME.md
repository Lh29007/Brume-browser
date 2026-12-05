# Résumé du travail et suite

Ce fichier suit l'avancement. La passation du propriétaire reste dans `resume.md` à la racine.

## Fait
- Navigateur Android Kotlin sur le WebView système, `minSdk 29` (Android 10 / LineageOS 17), User-Agent Firefox Android par défaut.
- **Onglets façon Chrome Android** (passation, priorité 1) :
  - vue d'ensemble en grille de cartes avec aperçu, titre et contour sur l'onglet actif ;
  - nouvel onglet, fermer un onglet, « Tout fermer » avec confirmation ;
  - dernier onglet fermé : onglet vide ;
  - onglets cachés mis en pause, reprise à l'affichage ;
  - logique séparée dans `TabStore` (testée en JVM).
- **Interface Material 3** (priorité 2) : thème clair/sombre, barre d'adresse arrondie, menu `PopupMenu`, logo vague blanche sur violet.
- CI : build et tests unitaires, pré-release `dev`, releases sur tag, logs dans `logs/`, tests instrumentés sur émulateur Android 10 avec capture d'écran et logcat.
- Dernier run vérifié : **build et android10-test verts**, capture dans l'artefact `android10-results-23`.

## À faire
1. Vérifier la capture d'écran de la vue d'ensemble et ajuster le rendu si besoin.
2. Historique et favoris (Room), suggestions dans la barre d'adresse.
3. Bloqueur de pubs et de traqueurs, avec vérification des licences des listes.
4. Mode privé et effacement des données.
5. Vérifier les licences de Fenix, Focus et Bromite avant de réutiliser du code.
6. Ajouter un fichier `LICENSE`.
7. Tester sur un vrai appareil ou LineageOS 17.
8. Éventuellement, GeckoView comme moteur alternatif si le WebView pose problème.

## Points d'attention
- Le dépôt est en SHA-256 : `actions/checkout` ne marche pas, le workflow passe par l'archive de l'API.
- La CI committe les logs sur `main` : faire `git pull --rebase` avant chaque push.
- Les secrets de signature (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) sont à saisir dans les paramètres du dépôt par le propriétaire. Sans eux, il faut désinstaller l'ancienne version avant chaque mise à jour.
- Material ajoute du poids à l'APK. Le minify R8 est désactivé pour l'instant : à activer si la taille devient gênante.
- Un échec isolé de résolution Maven est arrivé sur le job émulateur ; un simple relance a suffi.
