# Résumé du travail et suite

## Fait
- Navigateur Android Kotlin basé sur le WebView système, `minSdk 29` (Android 10 / LineageOS 17).
- Barre d'adresse, retour, avancer, recharger, progression, onglets multiples, menu, « À propos » avec la version du WebView.
- Téléchargements, liens externes, durcissement du WebView, mode sombre si supporté.
- Logo : vague blanche sur fond violet.
- CI : build APK, pré-release `dev` sur `main`, release sur tag `vX.Y.Z`, logs committés dans `logs/`, tests sur émulateur Android 10 avec capture d'écran.
- Documentation dans `docs/` (journal, architecture, CI).

## En cours
- Le dernier push (`de1a671`) corrige le test du compteur d'onglets. Son résultat CI n'est pas encore vérifié.
- Le premier run des tests sur émulateur a échoué à cause d'un test qui ouvrait un dialogue. C'est corrigé.

## À faire
1. Vérifier le run CI de `de1a671` (job `android10-test`) et regarder la capture dans les artefacts.
2. Historique et favoris (Room), suggestions dans la barre d'adresse.
3. Bloqueur de pubs et de traqueurs, avec vérification des licences des listes.
4. Mode privé et effacement des données.
5. Vérifier les licences de Fenix, Focus et Bromite avant de réutiliser du code.
6. Ajouter un fichier `LICENSE`.
7. Tester l'APK sur un vrai appareil ou LineageOS 17.
8. Éventuellement, GeckoView comme moteur alternatif si le WebView pose problème.

## Points d'attention
- Le dépôt est en SHA-256 : `actions/checkout` ne marche pas, le workflow passe par l'archive de l'API.
- La CI committe les logs sur `main` : faire `git pull --rebase` avant chaque push.
- Sans les secrets de signature, il faut désinstaller l'ancienne version avant chaque mise à jour.
