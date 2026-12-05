# Brume Browser — reprise du projet

> Document de passation destiné à Claude. Le propriétaire du dépôt lui confie la suite du développement après les changements décrits ci-dessous.

## État actuel

- Dépôt : https://github.com/Lh29007/Brume-browser
- Branche principale : `main`
- Application Android : Kotlin + WebView
- Identifiant : `com.lh.brume`
- `minSdk = 29` (Android 10), `targetSdk = 34`
- Version préparée : `0.10-beta`
- Nom de publication prévu : **Brume 0.10 — Initial Release Beta**
- Le projet vise à rester léger et fluide, y compris sur des téléphones modestes. Éviter les dépendances lourdes et les réécritures inutiles.

## Travail déjà effectué

### Navigateur
- User-Agent Firefox Android défini par défaut dans la configuration du WebView :
  `Mozilla/5.0 (Android 10; Mobile; rv:133.0) Gecko/133.0 Firefox/133.0`
- Suppression du sélecteur de profils User-Agent et des chaînes de ressources qui lui étaient liées.
- Fonctions déjà présentes : navigation WebView, onglets, barre d'adresse, retour/avance, rechargement, téléchargements et ouverture des liens externes.
- Paramètres de sécurité WebView de base conservés.

### Version et publication
- Version par défaut Gradle passée à `0.10-beta`.
- Workflow GitHub Actions ajusté pour utiliser `0.10-beta` et publier l'APK sous le nom `brume-0.10-beta.apk`.
- Publication de développement prévue sous le titre **Brume 0.10 — Initial Release Beta**, avec notes de bêta.
- La publication `dev` est une préversion, pas une release stable taguée `v0.10`.

### CI et tests
- Le workflow contient un build Android et des tests instrumentés sur émulateur Android 10.
- Deux tests instrumentés existants vérifient l'affichage des contrôles principaux et la présence d'un seul onglet au démarrage.
- Le script `scripts/android10-test.sh` réinstalle l'APK avant la capture, car le runner d'instrumentation peut désinstaller l'application cible.
- Dernière exécution connue au moment de cette passation : [GitHub Actions run 47171309850](https://github.com/Lh29007/Brume-browser/actions/runs/47171309850). Vérifier son résultat avant de considérer la bêta comme validée.

## Prochaines priorités demandées

### 1. Refaire le système d'onglets, dans l'esprit de Chrome Android
L'interface actuelle doit évoluer vers un vrai système d'onglets moderne et intuitif, inspiré des usages de Chrome sans copier son apparence à l'identique.

Objectifs :
- Un bouton d'aperçu des onglets avec compteur.
- Une vue d'ensemble des onglets sous forme de cartes, avec aperçu/titre du site.
- Ouvrir un nouvel onglet depuis cette vue.
- Basculer entre les onglets, fermer un onglet individuellement et fermer tous les onglets.
- Garder l'onglet actif clairement identifiable.
- Préserver l'état de navigation de chaque WebView lors des changements d'onglet, autant que possible.
- Gérer proprement le cas où le dernier onglet est fermé : revenir à un nouvel onglet vide plutôt que laisser l'application dans un état cassé.
- Prévoir les états vides, les titres longs et les nombreux onglets.
- Ne pas introduire de groupes d'onglets ou de fonctions complexes tant que le socle n'est pas fiable.

### 2. Moderniser l'interface graphique
Rafraîchir l'ensemble du GUI pour lui donner une apparence plus récente et cohérente :
- Style Android moderne, propre et lisible, avec une hiérarchie visuelle claire.
- Barre d'adresse plus soignée, boutons cohérents, menus mieux organisés.
- Vue d'onglets en cartes avec coins arrondis et espacements réguliers.
- États pressés/focus, icônes et retours visuels homogènes.
- Palette et thème cohérents, y compris en mode sombre si cela peut être ajouté proprement.
- Accessibilité : tailles tactiles confortables, contrastes suffisants et libellés accessibles.

Préférer une modernisation progressive avec les composants natifs déjà adaptés au projet. Évaluer Material Components / Material 3 si utile, mais éviter une migration complète vers Compose ou l'ajout de grosses dépendances sans raison solide. La priorité est une interface moderne qui reste rapide sur du matériel d'entrée de gamme.

## Consignes de développement

1. Commencer par lire le code et les tests existants avant de modifier l'architecture.
2. Vérifier la structure exacte de `MainActivity.kt`, la gestion actuelle des WebView et le cycle de vie Android.
3. Conserver Kotlin, WebView et la compatibilité Android 10+.
4. Éviter les fuites mémoire : détacher/détruire correctement les WebView fermées et gérer leur cycle de vie.
5. Ne pas casser les téléchargements, les liens externes, le bouton retour, ni la navigation existante.
6. Ajouter ou adapter des tests pour les opérations d'onglets et les éléments GUI importants.
7. Lancer les tests Gradle et le workflow Android 10 avant de déclarer le travail terminé.
8. Faire des commits clairs et expliquer les changements ainsi que les éventuelles limites.

## Critères d'acceptation

- L'utilisateur peut ouvrir, afficher, sélectionner et fermer plusieurs onglets sans perdre les autres.
- Le bouton de fermeture du dernier onglet laisse Brume dans un état utilisable.
- La vue d'onglets est claire, proche des conventions de navigation mobile modernes.
- L'interface générale paraît plus actuelle sans devenir lourde.
- L'application compile et les tests Android 10 passent.
- Le User-Agent Firefox Android reste celui utilisé par défaut.

## Note de passation

Les modifications de User-Agent et de version bêta sont déjà poussées sur `main`. La prochaine tâche de Claude est donc de prendre en charge la refonte du système d'onglets façon Chrome Android et la modernisation du GUI, en commençant par un audit du code existant.
