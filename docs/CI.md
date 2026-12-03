# Intégration continue

Le workflow `.github/workflows/build.yml` contient deux jobs.

## Job `build`

Déclenché par : push sur `main`, tag `v*`, pull request, ou lancement manuel.

1. Télécharge l'archive du commit via l'API (`actions/checkout` ne fonctionne pas sur ce dépôt, voir JOURNAL.md).
2. Installe les composants Android API 34 dans le SDK du runner.
3. Restaure la clé de signature depuis `KEYSTORE_BASE64` si elle existe.
4. Lance `gradle assembleRelease`. Le log est écrit dans `logs/build-run<N>-<sha>-<date>.log`.
5. Publie :
   - sur `main` : la pré-release **dev** avec `brume-dev.apk` ;
   - sur un tag `vX.Y.Z` : une release avec `brume-X.Y.Z.apk` et des notes générées.
6. Archive `logs/` comme artefact.
7. Sur `main` : committe le log du run dans `logs/` avec `[skip ci]`.

## Job `android10-test`

Lance les tests sur un émulateur **Android 10 (API 29), google_apis, x86_64**.

1. Active KVM pour accélérer l'émulateur.
2. Lance `connectedDebugAndroidTest` (tests dans `app/src/androidTest`).
3. Démarre `MainActivity`, attend 15 s, prend une capture d'écran.
4. Sauvegarde le logcat.
5. Archive `screenshots/`, `logs/` et `app/build/reports/androidTests/` dans un artefact `android10-results-<run>`.

## Récupérer les résultats à distance

Avec la CLI `gh` :

```bash
gh run list --limit 5
gh run download <id-du-run> --dir ./resultats
```

Les captures sont dans `screenshots/`, les logs dans `logs/` (et dans l'artefact).

## Secrets

| Nom | Rôle |
|---|---|
| `KEYSTORE_BASE64` | Clé de signature encodée en base64 |
| `KEYSTORE_PASSWORD` | Mot de passe du keystore |
| `KEY_ALIAS` | Alias de la clé (`brume`) |
| `KEY_PASSWORD` | Mot de passe de la clé |

Sans ces secrets, l'APK est signé avec la clé debug, et il faut désinstaller l'ancienne version avant chaque mise à jour.
