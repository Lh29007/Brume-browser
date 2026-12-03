# Brume

Navigateur web Android minimal, construit sur le WebView système (Chromium).
Cible : **Android 10 (API 29) et plus**, dont LineageOS 17.x.

## Fonctionnalités actuelles (v0.1)

- Barre d'adresse : URL directe ou recherche (DuckDuckGo)
- Retour, avancer, recharger, barre de progression
- Téléchargements via `DownloadManager` (dossier Téléchargements)
- Liens `mailto:`, `tel:`, etc. ouverts dans l'application appropriée
- Durcissement : accès fichiers et multi-fenêtres désactivés, contenu mixte bloqué, cookies tiers refusés
- Mode sombre algorithmique si le WebView système le supporte
- Brume peut être choisi comme navigateur par défaut

## Limites connues

- Un seul onglet.
- Pas de bloqueur de publicités ni de traqueurs pour l'instant.
- Pas de mode privé ni d'effacement des données à la fermeture.

## Compiler

Prérequis : JDK 17, Android SDK (API 34), Gradle 8.9.

```bash
gradle assembleDebug
```

Le dépôt n'inclut pas de wrapper Gradle : la CI utilise Gradle 8.9 installé.

## Releases et logs (CI)

- Chaque push sur `main` met à jour la pré-release **dev** avec `brume-dev.apk`.
- Chaque tag `vX.Y.Z` crée une release avec `brume-X.Y.Z.apk`.
- Les logs de build sont committés dans [`logs/`](logs/) après chaque build sur `main`, et archivés comme artefact GitHub Actions.

Secrets optionnels pour une signature stable : `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Sans eux, l'APK est signé avec la clé debug.

## Licence

Code écrit à partir de zéro, sur les bibliothèques AndroidX (Apache-2.0).
Aucun code d'un autre navigateur n'est copié à ce stade. Le fichier `LICENSE` reste à ajouter avant toute distribution large.
