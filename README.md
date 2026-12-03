# Brume

Navigateur web Android minimal, construit sur le WebView système (Chromium).
Cible : **Android 10 (API 29) et plus**, dont LineageOS 17.x.

## Fonctionnalités actuelles

- Barre d'adresse : URL directe ou recherche (DuckDuckGo)
- Retour, avancer, recharger, barre de progression
- **Onglets multiples** avec sélecteur
- Menu : nouvel onglet, fermer l'onglet, recharger, à propos (version du WebView)
- Téléchargements dans le dossier Téléchargements
- Liens `mailto:`, `tel:`, etc. ouverts dans l'application appropriée
- Durcissement du WebView : accès fichiers et multi-fenêtres désactivés, contenu mixte bloqué, cookies tiers refusés
- Mode sombre si le WebView le permet
- Brume peut être choisi comme navigateur par défaut

## Documentation

- [Journal de bord](docs/JOURNAL.md) : ce qui est fait, les problèmes rencontrés, la suite
- [Architecture](docs/ARCHITECTURE.md) : structure du code et choix techniques
- [CI](docs/CI.md) : builds, releases, tests sur Android 10, secrets

## Compiler

Prérequis : JDK 17, Android SDK (API 34), Gradle 8.9.

```bash
gradle assembleDebug
```

Le dépôt n'inclut pas de wrapper Gradle : la CI utilise Gradle 8.9 installé.

## Releases et logs

- Chaque push sur `main` met à jour la pré-release **dev** (`brume-dev.apk`).
- Chaque tag `vX.Y.Z` crée une release (`brume-X.Y.Z.apk`).
- Les logs de build sont dans [`logs/`](logs/) ; les captures d'écran de l'émulateur Android 10 sont dans les artefacts de la CI.

## Licence

Code écrit à partir de zéro, sur les bibliothèques AndroidX (Apache-2.0).
Aucun code d'un autre navigateur n'est copié à ce stade. Le fichier `LICENSE` reste à ajouter avant toute distribution large.
