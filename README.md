<p align="center">
  <img src="design/icon/kalos-icon.svg" width="112" alt="Icône de Kalos">
</p>

<h1 align="center">Kalos</h1>

<p align="center"><b>L'assiette et les séances, pesées au même endroit.</b><br>
Calories et macros · séances et programmes · sans compte ni cloud</p>

<p align="center">
  <img src="design/screenshots/aujourdhui.webp" width="200" alt="Aujourd'hui : jauge des calories, règles des macros et de l'eau, premier repas">
  <img src="design/screenshots/historique.webp" width="200" alt="Sport : volume hebdomadaire et historique des séances">
  <img src="design/screenshots/calendrier.webp" width="200" alt="Calendrier : calories du jour et séances du mois, fréquence d'entraînement">
  <img src="design/screenshots/bilan.webp" width="200" alt="Bilan sur 7 jours : calories dans la cible, protéines, poids">
</p>

---

Application Android de nutrition et d'entraînement, entièrement hors ligne : aucune inscription, aucun
serveur, aucune publicité, aucune statistique d'usage. Vos données restent sur le téléphone et
s'exportent en un fichier.

**Installer** : [télécharger Kalos.apk](https://github.com/SlashXIV/kalos-app/releases/latest/download/Kalos.apk)
(Android 8 ou plus récent). Chaque nouvelle version s'installe par-dessus la précédente, sans perte de données.

## Ce qu'elle fait

- **Journal alimentaire** : calories, protéines, glucides, lipides et eau du jour ; 289 aliments fournis,
  aliments personnalisés, repas favoris, scan de codes-barres.
- **Séances** : 161 exercices, séances modèles, saisie des séries (répétitions, charge ou durée),
  minuteur de repos qui prévient téléphone en poche, records et 1RM estimé.
- **Programmes** : une séance par jour de la semaine, rappel le jour même ou la veille.
- **Calendrier, bilan, poids** : ce qui a été mangé et fait, sur 7 ou 30 jours.
- **Profil** : besoins estimés (Mifflin-St Jeor) et macros calculées, ou réglées à la main.
- **Préférences alimentaires** : sans porc, sans alcool, végétarien, végan.
- **Accessibilité** : TalkBack, police jusqu'à 200 %, réduction des animations.

### Vie privée

Une seule requête peut sortir de l'application : après le scan d'un produit inconnu, Kalos interroge
[Open Food Facts](https://fr.openfoodfacts.org). Partent le code-barres, la version de Kalos et l'adresse
IP du téléphone. Elle se coupe dans Paramètres › Chercher en ligne les produits scannés. Les données de
l'application sont exclues de la sauvegarde du téléphone dans le nuage ; la copie directe vers un nouveau
téléphone les emporte.

## Construire

Il faut le SDK Android 37 et un JDK 17 ou plus récent (celui d'Android Studio convient).

```bash
./gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

Seul le lanceur Windows (`gradlew.bat`) est versionné. L'APK d'essai arrive dans
`app/build/outputs/apk/debug/` et s'installe à côté de la vraie application (`com.kalos.app.debug`).

**Tests instrumentés**, sur un émulateur, sans tâche Gradle qui touche un appareil :

```bash
./gradlew.bat assembleDebug assembleDebugAndroidTest
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w com.kalos.app.debug.test/androidx.test.runner.AndroidJUnitRunner
```

**Publication** : `assembleRelease` signe avec la clé décrite dans `keystore.properties`, à la racine et
hors du dépôt. Sans ce fichier, l'APK est signé avec la clé d'essai et ne peut pas remplacer une version
publiée. La version se change à un seul endroit, `appVersion` dans `app/build.gradle.kts`.

## Architecture

```
Écran Compose  →  ViewModel  →  interface de repository  →  Room, préférences, fichiers JSON
```

| Dossier (`app/src/main/java/com/kalos/app/`) | Rôle |
|---|---|
| `core/database/` | Room : entités, DAO, migrations (schéma 18, exporté dans `app/schemas/`) |
| `core/domain/` | modèles Kotlin, interfaces de repository, calculs (métabolisme, dépense, macros, 1RM) |
| `core/data/` | repositories, réglages, données fournies au premier lancement, Open Food Facts |
| `core/export/` | sauvegarde et restauration en JSON |
| `core/notification/` | rappels (WorkManager) et fin du repos (alarme exacte) |
| `core/ui/` | identité « la graduation » : palettes, polices, composants, animations, vibrations |
| `feature/` | un dossier par écran : composables et ViewModel |
| `navigation/`, `di/` | routes, modules Hilt |

| Sujet | Bibliothèque |
|---|---|
| Interface | Jetpack Compose, Material 3 habillé, graphiques maison |
| Injection | Hilt |
| Base de données | Room |
| Tâches et rappels | WorkManager |
| Caméra et codes-barres | CameraX, zxing-cpp (lecture sur le téléphone, aucun composant Google) |
| JSON | kotlinx.serialization |

Polices embarquées : Big Shoulders Display, Hanken Grotesk, Martian Mono (licence OFL, dans
`app/src/main/assets/licenses/`).

## Documentation

- [`docs/FEATURES.md`](docs/FEATURES.md) : ce qui existe
- [`docs/CHANGELOG.md`](docs/CHANGELOG.md) : ce qui a changé, version par version
- [`docs/ROADMAP.md`](docs/ROADMAP.md) : ce qui est prévu, et les décisions prises
- [`docs/TECHNICAL_AUDIT.md`](docs/TECHNICAL_AUDIT.md) : défauts trouvés et corrigés
