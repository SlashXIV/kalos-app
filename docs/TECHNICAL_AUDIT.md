# Technical Audit — Kalos

> Date initial : 28 May 2026
> Version auditée : 3.6.0
> Sprint critique appliqué dans v3.7.0 — items marqués `[FIXED v3.7.0]` ci-dessous
> Périmètre : code Kotlin (app/src/main), schéma DB, export/import, navigation, documentation `docs/`
> Méthode : lecture directe + exploration ciblée par agents, vérification croisée des claims contre le code

---

## Résumé exécutif

Kalos est dans un état **fonctionnel et globalement sain** pour une app solo offline-first à ce niveau de maturité (60 jours, 3.6.0). L'architecture MVVM + Repository + UseCase est correctement appliquée, la réactivité (StateFlow + combine) est cohérente, et les flux principaux (onboarding, journal, séance active) sont solides.

Les vrais risques se concentrent sur **trois zones** :

1. **Robustesse de la persistance** — combo `fallbackToDestructiveMigration()` + `exportSchema = false` + absence de tests de migration. Une migration ratée wipe les données utilisateur sans alerte.
2. **Atomicité des opérations multi-étapes** — `finish()` séance, `saveSetEdit`, et `BackupImporter.import()` enchaînent plusieurs writes Room sans transaction. Un crash en cours laisse la DB partiellement modifiée.
3. **Absence quasi-totale de gestion d'erreurs au niveau ViewModel** — un seul fichier sur tout `feature/` contient un `try/catch` ou `runCatching`. Toutes les opérations DB côté UI sont aveugles : si Room throw, la coroutine meurt en silence et l'UI reste figée sur un spinner ou affiche un faux succès.

Aucun de ces points n'est bloquant pour l'usage actuel, mais ils méritent une vague de durcissement avant la prochaine itération produit majeure.

**Verdict global** : code bien tenu, dette technique très contenue, deux ou trois patterns à corriger systématiquement, et un travail spécifique de robustesse sur backup + migrations.

---

## Audit de la 4.4.0 — 24 December 2026

Périmètre : bugs, comparaison avec les règles communes de l'atelier (`ANDROID.md`, `DESIGN.md`), animations. L'audit lui-même n'a rien changé dans `app/` ; les corrections suivent, lot par lot (`docs/ROADMAP.md`).

**Méthode.** Lecture complète du code, puis exécution : parcours joués sur l'émulateur `Xiaomi_15T_Pro` (installation neuve, base d'essai, deux ans de données, vraie sauvegarde), 27 écrans en clair, sombre et police 200 %, animations filmées au ralenti (×5). Chaque constat High ou Medium de séance, sauvegarde et nutrition a ensuite été relu par un second regard chargé de le réfuter ; les rappels et les écrans sont confirmés par l'exécution seule. Référence de départ : 61 tests JVM et 23 tests instrumentés verts, lint sans erreur.

**Preuves.** 42 tests JVM et 10 tests instrumentés échouent sur la 4.4.0, un ou plusieurs par bug. Ils sont gardés hors du dépôt et entreront avec la correction de chaque lot. « Reproduit » = joué à l'écran, avec la base relue ; « test » = test qui échoue ; « lu » = jamais reproduit.

**Priorités.** High = donnée enregistrée perdue ou faussée, plantage, chiffre faux ou action principale bloquée. Une saisie non enregistrée perdue est Medium.

### En bref

- **Solide** : écritures en base d'un bloc, import annulé proprement côté base, migrations 13 à 18, totaux identiques entre journal, calendrier, bilan et historique, chronomètre calculé sur l'horloge, règles R8, palettes et contrastes.
- **Fragile** : les éditeurs qui écrasent des données liées, les champs vides remplacés par des valeurs inventées, les rappels, la feuille de quantité.
- Une vraie sauvegarde importée ne porte aucune trace de ces pertes, sauf des répétitions fantômes sans effet sur le volume (A37).

### High

#### A24 — Lancer une séance efface celle en cours — Done v4.4.2
- **Ce que je vis** : je lance « Jambes » alors que « Full body » est en cours, mes séries de « Full body » disparaissent sans un mot.
- **Cause** : l'app ne garde qu'un brouillon. `ActiveWorkoutViewModel.kt:149` le vide dès que la séance ouverte est différente ; les deux boutons « Démarrer » (`WorkoutScreen.kt:166`, `NutritionScreen.kt:306`) y mènent directement.
- **Preuve** : reproduit, brouillon relu avant et après ; test.
- **Correction** : demander avant : reprendre l'autre séance, ou l'abandonner. Attention : « reprendre » doit d'abord rétablir l'identifiant de la séance du brouillon. Test : `startingAnotherWorkoutAsksBeforeErasingTheDraft`. Effort petit.

#### A25 — Coincé sur le récapitulatif — Done v4.4.2
- **Ce que je vis** : je lance la séance depuis Aujourd'hui, je termine, et plus rien ne me fait sortir du récapitulatif : ni la flèche, ni « Retour aux séances », ni le retour du téléphone.
- **Cause** : ces boutons reviennent à l'onglet Sport (`ActiveWorkoutScreen.kt:163`, `WorkoutSummaryScreen.kt:87`). Depuis Aujourd'hui, Sport n'est pas dans la pile des écrans : la demande est ignorée. Le retour système rouvre la séance, qui renvoie aussitôt au récapitulatif.
- **Preuve** : reproduit 2 fois sur 2 ; seul un arrêt forcé libère. La séance est bien enregistrée, une seule fois. Depuis Sport, tout va bien.
- **Correction** : retirer l'écran de séance de la pile (`popUpTo(ActiveWorkout) { inclusive = true }`), puis un simple retour. Le libellé du bouton devient « Fermer ». Test : `WorkoutSummaryNavigationTest`. Effort petit.

#### A26 — « Passer » efface les séries déjà validées — Done v4.4.2
- **Ce que je vis** : je valide une série à 70 kg, je touche « Passer » par erreur, puis « Annuler » : ma série est perdue, l'app remet celles du modèle.
- **Cause** : `ActiveWorkoutViewModel.kt:300` remplace les séries par une liste vide, sans confirmation.
- **Preuve** : reproduit, brouillon relu ; test.
- **Correction** : garder les séries et ne changer que le statut. Ne pas s'arrêter là : `WorkoutRepositoryImpl.completeWorkout` ignore les exercices passés, donc un exercice qui a des séries validées ne doit pas être enregistré comme passé. « Annuler » doit aussi rendre le statut d'origine (ajouté, remplacé). Test : `undoingASkipGivesTheValidatedSetsBack`. Effort petit.

#### A27 — Modifier une séance lui fait perdre des jours de programme — Done v4.4.2
- **Ce que je vis** : ma séance est prévue lundi, mercredi et vendredi ; je change seulement son nom, il ne reste que lundi. Autre cas : je la place le mardi, et la séance qui occupait ce mardi disparaît du programme.
- **Cause** : l'éditeur ne lit que le premier jour (`WorkoutBuilderViewModel.kt:68`), puis relie toujours. `ProgramRepositoryImpl.kt:97-98` supprime alors tous les jours de la séance et l'occupant du jour choisi. Toucher à nouveau le même programme efface aussi le jour, donc le lien (`:81`).
- **Preuve** : reproduit, table des liens relue avant et après ; 3 tests JVM et 1 instrumenté.
- **Correction** : ne toucher aux liens que si le programme ou le jour a changé, ne retirer que le jour d'origine, prévenir si le jour est pris, retirer le lien de l'ancien programme quand on en change. Effort moyen.

#### A28 — Modifier le programme actif le désactive — Done v4.4.2
- **Ce que je vis** : je renomme mon programme, et la séance du jour, les jours planifiés et les rappels s'arrêtent.
- **Cause** : `ProgramEditorViewModel.kt:88` reconstruit le programme sans dire qu'il est actif ; la valeur par défaut « inactif » est enregistrée. Même oubli pour la date de création.
- **Preuve** : reproduit (`isActive` passe de 1 à 0, la carte disparaît d'Aujourd'hui) ; tests.
- **Correction** : reprendre `isActive` et `createdAt` du programme existant à l'enregistrement. Test : `editingTheActiveProgramKeepsItActiveAndItsCreationDate`. Effort petit.

#### A29 — Exporter par-dessus une ancienne sauvegarde la détruit — Done v4.4.1
- **Ce que je vis** : j'exporte en remplaçant un fichier existant, et ce fichier ne peut plus jamais être restauré.
- **Cause** : `BackupExporter.kt:27` ouvre le fichier sans demander de le vider. Depuis Android 10, si le nouveau contenu est plus court, la fin de l'ancien reste collée derrière.
- **Preuve** : reproduit avec le sélecteur de fichiers (4 866 647 octets avant et après, JSON invalide, import refusé) ; test sur le stockage partagé.
- **Correction** : ouvrir en mode `"wt"` (écrire en vidant), puis relire le fichier avant d'annoncer la réussite. Test : `exportOverALongerFileStaysReadable`. Effort petit.

#### A30 — Un scan depuis un repas favori fait planter l'historique — Done v4.4.3
- **Ce que je vis** : dans l'éditeur de repas favori, je scanne un produit déjà connu ; il n'arrive pas dans le favori, et l'historique nutritionnel plante ensuite à chaque ouverture.
- **Cause** : le scan ouvre la feuille de quantité, qui enregistre un repas avec une date vide (`FoodSearchScreen.kt:255`). L'historique essaie de lire cette date (`NutritionHistoryViewModel.kt:34, 49`). A9 n'avait corrigé que l'aperçu.
- **Preuve** : reproduit (plantage `DateTimeParseException`, encore présent après relance) ; 2 tests.
- **Correction** : depuis un favori, le scan renvoie l'aliment choisi ; `addToMeal` refuse une date vide ; les repas sans date déjà en base sont ignorés par l'historique et retirés à l'import. Effort petit.

#### A31 — « Nombre de ml » compte des portions — Done v4.4.3
- **Ce que je vis** : je tape 5 pour 5 ml d'huile, l'app enregistre 50 g et 442 kcal.
- **Cause** : tout aliment qui n'est pas en grammes est compté en unités entières (`FoodSearchScreen.kt:296`, `FoodSearchViewModel.kt:160, 223`). « 5 » veut donc dire 5 portions. Les 34 aliments en ml du catalogue sont concernés ; le petit « × 10 g » à droite du champ ne suffit pas.
- **Preuve** : reproduit, base relue ; test.
- **Correction** : traiter les ml comme les grammes, avec « ml » affiché. Le mode « unités » n'a alors plus d'usage et part. Limite à part : 1 ml compté comme 1 g (environ 9 % d'écart pour l'huile). Effort petit.

#### A32 — Un champ de profil vide enregistre une valeur inventée — Done v4.4.3
- **Ce que je vis** : j'efface mon âge et j'enregistre ; l'app me donne 25 ans, sans rien dire, et recalcule mes objectifs avec. Pareil pour 175 cm, 75 kg et 70 kg.
- **Cause** : `EditProfileViewModel.kt:72-75` remplace un champ illisible par une valeur par défaut, et le bouton reste actif. De plus, le tout premier enregistrement écrase des objectifs déjà réglés à la main.
- **Preuve** : reproduit (`age = 25` en base) ; 2 tests.
- **Correction** : refuser avec un message, comme `EditGoals` le fait depuis la 4.1.0, avec des bornes raisonnables. Effort petit.

#### A33 — Un aliment perso peut être enregistré sans nom et à 0 kcal — Done v4.4.3
- **Ce que je vis** : j'oublie les calories, l'aliment est enregistré à 0 kcal, et mes journées sont sous-comptées.
- **Cause** : la vérification existe (`CustomFoodViewModel.kt:124`) mais aucun bouton ne l'utilise (`CustomFoodScreen.kt:179`). C'était le constat B3 de mai. Un produit scanné sans valeurs arrive aussi pré-rempli à « 0 ».
- **Preuve** : reproduit (`name = ''`, 0 kcal) ; 2 tests.
- **Correction** : exiger le nom et les calories, message sous le champ, laisser vide ce qui est inconnu. L'eau reste possible en tapant 0. Effort petit.

#### A34 — Au matin, l'app est restée sur la veille — Done v4.4.3
- **Ce que je vis** : j'ouvre l'app au réveil, elle affiche « Hier », et mon petit-déjeuner part dans la journée d'hier si je ne le remarque pas.
- **Cause** : l'attente de minuit (`NutritionViewModel.kt:74`) n'avance pas quand le téléphone dort, et rien ne relit la date au retour. A16 n'était corrigé qu'à moitié.
- **Preuve** : test, avec un changement de jour simulé. Non rejoué sur un téléphone endormi une nuit.
- **Correction** : relire la date au retour dans l'app, seulement si l'écran était sur « Aujourd'hui ». Effort petit.

#### A35 — Une séance est datée du jour où je touche « Terminer » — Done v4.4.2
- **Ce que je vis** : j'oublie « Terminer » le lundi soir et je le fais le mardi : la séance est rangée au mardi, qui s'affiche « Séance faite ».
- **Cause** : `ActiveWorkoutViewModel.kt:524` prend la date du moment.
- **Preuve** : reproduit (début le 23 à 12 h 10, fin le 24 à 0 h 20, date enregistrée le 24) ; 2 tests.
- **Correction** : dater du début réel. Piège : à la reprise, l'heure de début est décalée pour ne pas compter la pause (`:165`) ; il faut garder le vrai début dans un champ à part du brouillon. Effort petit.

#### A36 — Corriger les répétitions change la charge — Done v4.4.2
- **Ce que je vis** : je corrige 8 en 9 répétitions, et mes 61,25 kg deviennent 61,3 kg.
- **Cause** : la fenêtre pré-remplit la charge arrondie à une décimale (`EditWorkoutSetDialog.kt:149`) et la réenregistre. L'écran de séance montre d'ailleurs « 61.25 » dans le champ et « 61,3 » juste au-dessus.
- **Preuve** : reproduit, même sans rien changer (61,25 devient 61,2999 en base) ; test.
- **Correction** : ne jamais arrondir une valeur modifiable, un seul format pour lire et pour saisir. Règle aussi « 82.5 » et « 250.0 » dans les formulaires. Effort petit.

#### A37 — Des répétitions fantômes faussent le volume — Done v4.4.2
- **Ce que je vis** : une marche lestée de 2 min 10 à 40 kg ajoute 320 kg de volume, et la fois suivante l'app me rappelle « 8×40 ».
- **Cause** : les répétitions du modèle sont pré-remplies même pour un exercice en durée (`ActiveWorkoutViewModel.kt:235, 419`), puis enregistrées sans être visibles (`:504`). La copie de l'historique écrit de même « 3 × 10 @ 0 kg » pour du gainage.
- **Preuve** : reproduit ; 3 tests. Un seul exercice du catalogue (durée + poids) fausse le volume ; les 23 exercices en durée portent des répétitions fantômes sans effet.
- **Correction** : enregistrer 0 répétition hors du mode répétitions × charge, afficher la durée dans la copie. Les anciennes séances ne sont pas recalculées. Effort petit.

#### A38 — Un nombre de séries négatif fait planter la séance — Done v4.4.2
- **Ce que je vis** : je tape « -1 » séries dans l'éditeur ; ensuite, « Démarrer » ferme l'app, à chaque fois.
- **Cause** : le champ n'est pas contrôlé, et `ActiveWorkoutViewModel.kt:233` demande une liste de −1 élément. 0 et 999 sont acceptés aussi.
- **Preuve** : reproduit (`IllegalArgumentException`). La touche « − » est bien présente sur le pavé numérique.
- **Correction** : borner de 1 à 20 à la saisie, et protéger la lecture pour les séances déjà enregistrées. Effort petit.

#### A39 — Les boutons de la feuille de quantité disparaissent — Done v4.4.3
- **Ce que je vis** : pendant que je tape une quantité, « Annuler » et « Ajouter » deviennent deux barres sans texte. Avec une police à peine agrandie (115 %), ils disparaissent sous le clavier. À 200 %, ils sont hors de l'écran même clavier fermé : impossible d'ajouter un aliment.
- **Cause** : le contenu de la feuille (`FoodSearchScreen.kt`, `FoodDetailSheet`) ne défile pas ; quand la place manque, les derniers éléments sont écrasés.
- **Preuve** : reproduit au format du téléphone de l'auteur (1280 × 2772, 520 dpi), à 100, 115 et 200 %.
- **Correction** : faire défiler le contenu et garder les deux boutons fixes en bas de la feuille, au-dessus du clavier. Effort petit.

### Medium

| # | Ce que je vis | Cause | Preuve | Correction la plus petite | Effort |
|---|---|---|---|---|---|
| A40 — Done v4.4.4 | App fermée, le rappel intelligent ne part jamais | Android réveille l'app pour le rappel ; `KalosApp.kt:26` replanifie aussitôt en `REPLACE` et supprime la tâche venue s'exécuter | reproduit 2 fois sur 2 (« Didn't find WorkSpec ») | politique `KEEP` au lancement ; calculer en millisecondes, sinon le rappel part une minute trop tôt puis une seconde fois | petit |
| A41 — Done v4.4.4 | Rappel de séance réglé à 8 h, reçu à 5 h ; changer l'heure ne sert plus à rien ensuite | `ReminderScheduler.kt:47` met à jour une tâche périodique : le nouveau délai s'ajoute à l'ancienne date, puis est ignoré après le premier envoi | reproduit, échéance relue dans WorkManager | passer sur la même chaîne quotidienne que les rappels intelligents | petit |
| A42 — Done v4.4.4 | Sur une installation neuve, aucun rappel ne s'affiche, et l'app ne le dit pas | la permission de notification (Android 13+) n'est jamais demandée ; on peut aussi activer le rappel d'un programme inactif, qui ne partira jamais | reproduit | demander à l'activation, signaler le refus avec un lien vers les réglages | petit |
| A43 — Done v4.4.1 | Après un import, le rappel de mon programme s'éteint | le réglage vise l'ancien numéro du programme, que l'import renumérote | reproduit | reporter les réglages sur les nouveaux numéros à l'import | petit |
| A44 — Done v4.4.4 | Téléphone en poche, la fin du repos ne vibre pas ; elle vibre quand je rouvre l'app | le décompte vit dans l'écran (`ActiveWorkoutViewModel.launchRestLoop`), la vibration aussi (`ActiveWorkoutScreen.kt:134`) ; rien ne garde l'écran allumé | reproduit 2 fois | alarme exacte et notification à la fin du repos, écran gardé allumé pendant une séance | moyen |
| A45 — Done v4.4.5 | Un retour par erreur, ou Android qui ferme l'app, efface ce que je tapais | aucun éditeur ne prévient ni ne garde la saisie : séance, programme, repas favori, aliment, profil, objectifs. La rotation, elle, n'efface que la modification d'un aliment perso (`CustomFoodScreen.kt:40`) | reproduit sur les six | une demande « Abandonner les modifications ? » commune, saisie gardée par `SavedStateHandle` | moyen |
| A46 — Done v4.4.3 | En revenant d'hier à aujourd'hui, l'app annonce « Objectif du jour atteint » à 0 kcal | pendant un instant, la nouvelle date est associée aux repas de l'ancienne (`NutritionViewModel.kt:86`) ; le moment du jour est consommé pour rien | reproduit ; test | émettre la date et ses repas ensemble | petit |
| A47 — Done v4.4.2 | Une heure de yoga marque ma séance « Jambes » comme faite, et le bouton Démarrer disparaît | `NutritionViewModel.kt:64` regarde s'il y a une activité, quelle qu'elle soit | reproduit ; test | comparer l'identifiant de la séance prévue | petit |
| A48 — Done v4.4.2 | « 82,,5 » est enregistré 0 kg sans message ; pour 1 min 30, le clavier n'a pas de « : » et « 130 » donne 2 min 10 | `ActiveWorkoutViewModel.kt:505-506` remplace l'illisible par 0 ; le champ durée ouvre un pavé sans deux-points | reproduit ; 2 tests | refuser de valider une série illisible ; saisir la durée en minutes et secondes | petit |
| A49 — Done v4.4.3 | « Sans porc » laisse passer la quiche lorraine ; « Végétarien » le sandwich au jambon, le kebab ; « Végan » la whey, le miel, la pizza ; « Sans alcool » cache la levure de bière | `DietaryFilter.kt:42` ne regarde que la catégorie ; cocher « végétarien » ou « végan » sur un aliment perso ne change rien | reproduit ; 4 tests | liste de noms du catalogue dans la règle, tests sur tout le catalogue, filtre appliqué aussi aux Récents | petit |
| A50 — Done v4.4.5 | À 200 %, des mots sont coupés : « Calo-ries-par-jour » (Bilan), « OBJECT-IF » (Profil), « LU-N » (programme), « kilogramme-s » (Poids), charge lue « 51.25 » au lieu de 61.25 (séance) | largeurs fixes, et une ligne de mesure commune (`MeasureRow.kt`) qui serre le libellé au lieu de passer la valeur dessous | captures | corriger `MeasureRow` d'abord (règle quatre écrans), puis les largeurs fixes | moyen |
| A51 — Done v4.4.5 | Au-delà de 60 jours d'entraînement, d'anciennes séances faites s'affichent « planifiées » dans le calendrier | `WorkoutLogDao.kt:18`, `LIMIT 60` ; même limite pour les jours de repas (`MealEntryDao.getLoggedDates`) | test | retirer la limite | petit |
| A52 — Done v4.4.3 | Depuis l'historique, je recule d'un jour, j'ajoute un aliment, et je reviens sur le mauvais jour | `NutritionScreen.kt:114` remet la date de départ à chaque retour | reproduit | lire la date une seule fois, dans le ViewModel | petit |
| A53 — Done v4.4.3 | Je tape une lettre et je l'efface vite : la recherche charge sans fin | `FoodSearchViewModel.kt:97` ignore la recherche identique, alors que l'écran attend un résultat | reproduit ; test | retirer cette ligne | petit |
| A54 — Done v4.4.5 | Installation neuve : 2 000 kcal affichés sans les avoir choisis, le Bilan dit « 0 jour dans la cible », rien ne mène au profil | `InsightsViewModel.kt:143` prend 0 quand aucun objectif n'existe, les autres écrans 2 000 | reproduit ; test | même objectif par défaut partout, et une invitation à remplir le profil sur Aujourd'hui | petit |
| A55 — Done v4.4.3 | « Calculer depuis mon profil » fige mes objectifs ; changer d'objectif de forme écrase mes macros réglées à la main | l'écran marque toujours le résultat « personnalisé » (`EditGoalsViewModel.save`) ; contredit la règle écrite au CHANGELOG (3.11.0) | 3 tests | marquer « personnalisé » seulement si les valeurs diffèrent du calcul ; demander avant d'écraser (décidé le 24/12/2026) | petit |
| A56 — Done v4.4.1 | Après restauration : objectif d'eau affiché périmé, apparence, rappels, aliments récents et exercices favoris absents ; un import raté change quand même les filtres et l'eau | réglages écrits pendant la transaction (`BackupImporter.kt:203`), objectif lu une seule fois (`NutritionViewModel.kt:84`), champs jamais exportés, version du format jamais écrite | 4 tests ; aller-retour comparé champ par champ | écrire les réglages après la transaction ; ajouter les champs manquants, facultatifs ; écrire `exportVersion` | moyen |
| A57 — Done v4.4.5 | Impasses : au-delà de 8 repas favoris, les derniers sont inaccessibles ; caméra refusée deux fois, le bouton ne fait plus rien | liste sans défilement (`NutritionScreen.kt:136`) ; Android ne redemande plus (`BarcodeScannerScreen.kt:126`) | reproduit | liste défilante ; ouvrir les réglages de l'app | petit |
| A58 — Done v4.4.3 | Profil lourd en sèche agressive : 1 464 kcal visées, mais 1 920 kcal de protéines et lipides, et « reste : −456 kcal » | `CalculateMacroGoalsUseCase.kt:24` met les glucides à 0 sans ajuster le reste | calcul refait | prévenir à l'écran, sans changer le calcul (décidé le 24/12/2026) | petit |
| A59 — Done v4.8.0 | L'app promet « hors ligne, sans cloud » mais embarque l'envoi de statistiques de Google | ML Kit apporte `datatransport` et des composants Firebase dans le manifeste ; l'envoi est tenté (journal : « Transport backend 'cct' is not registered » une fois les composants retirés). ML Kit pèse 21 Mo sur les 25 de l'APK | manifeste fusionné et APK | décision du 23/12/2026 : zxing-cpp 2.3.0 (Apache 2.0, aligné 16 Ko), lecture comparée sur de vrais emballages avant retrait. Envoi coupé en v4.5.0. Comparaison sur 430 photos (ArTe-Lab, une image par code, 640 px) : ML Kit lit 213/215 photos nettes et 206/215 floues, zxing-cpp 191 et 83. En montrant aussi chaque image inclinée (22°, 45°, 67°), zxing-cpp en lit 206 à 209 nettes et 101 à 108 floues, trois fois plus vite que ML Kit : retenu en v4.8.0. Reste en retrait sur une image floue, cas d'un appareil sans mise au point automatique | moyen |
| A60 — Done v4.5.0 | Mes données peuvent partir dans la sauvegarde Google du téléphone | `allowBackup="true"` sans règle | manifeste | décision du 23/12/2026 : comme Popote, rien dans le nuage, copie directe entre téléphones gardée | petit |
| A61 — Done v4.5.0 | La recherche OpenFoodFacts ne peut pas être coupée | aucun réglage. Partent : code-barres, version de Kalos, adresse IP, après un scan inconnu | lu | un interrupteur dans Paramètres, avec une phrase qui dit ce qui part | petit |
| A62 — Done v4.5.0 | Un build d'essai peut remplacer la vraie app et ses données | le debug porte le même identifiant que la version publiée (incident du 25/10) | lu | `applicationIdSuffix = ".debug"`, déjà en place dans Dromos et Brut. Ne protège pas du module `:baselineprofile` | petit |
| A77 — Done v4.4.2 | Taper une charge l'ajoute à l'ancienne : 5 sur 61,25 donne 61,255 | le toucher qui ouvre le champ place aussi le curseur, juste après la sélection (`KalosNumberField.kt`, et deux copies du même code) | reproduit sur trois champs, le 24/12/2026, pendant le lot 2 ; test `KalosNumberFieldTest` | ignorer ce premier déplacement ; un seul champ commun | petit |

### Low

| # | Constat |
|---|---|
| A63 — Done v4.4.5 | Écrans vides affichés 2 à 5 images avant les données (« Aucun repas », « 0 séance ») : filmé sur quatre écrans, dix concernés d'après le code ; faux titre « Séance libre » à l'ouverture d'un récapitulatif |
| A64 — Done v4.4.5 | Enregistrement de séance échoué : chronomètre figé (Done v4.4.2). Constructeur, éditeur de programme, activité libre : plantage si la base échoue (disque plein) |
| A65 — Done v4.4.2 | « Terminer » dans les 0,4 s qui suivent une sauvegarde automatique laisse une séance fantôme à reprendre ; une saisie suivie d'un retour immédiat n'est pas gardée |
| A66 — Done v4.4.5 | Tous les programmes supprimés : « Full Body » revient au lancement suivant |
| A67 — Done v4.4.5 | Programme rempli depuis l'éditeur de séance : « 0 j/sem. · 1 séance liée » |
| A68 — Done v4.4.5 | Eau : « 0,5 » ferme la fenêtre sans rien dire, 99 999 ml accepté. Résumé copié tronqué quand l'écran arrondit (1 757 contre 1 758) |
| A69 — Done v4.4.3 | Jour vidé de ses aliments : reste à 0 kcal dans l'historique et abaisse sa moyenne |
| A70 — Done v4.4.5 | « Nestlé » introuvable par la marque (accents) ; taille 178,5 cm affichée 178 |
| A71 — Done v4.4.5 | Messages d'import en anglais technique (Done v4.4.1) ; activité libre : saisie perdue au changement de thème |
| A72 — Done v4.4.5 | « −0,9 kg » sans dire depuis quand ; ligne « Dernière fois » coupée sans indice qu'elle défile ; interrupteurs mal alignés dans Notifications (laissés tels quels : la flèche de détail prend la place) ; puce « Volume eating » en anglais |
| A73 — Done v4.4.5 | Textes : 7 en « tu » contre une vingtaine en « vous », 41 espaces à rendre insécables, 4 emoji dans les notifications |
| A74 — Done v4.4.5 | TalkBack : quantité et objectif d'eau sans nom, titres de repas et d'exercices non déclarés, erreur de poids signalée par la seule couleur |
| A75 — Done v4.4.5 | Code mort, environ 250 lignes : `WaterViewModel` (supprimé en v4.4.1), `DailyNutritionSummary`, une trentaine de fonctions de DAO et de repository, deux routes jamais ouvertes (`Programs`, `WorkoutHistory`), filtre d'équipement sans bouton, dépendance Coil. Gardés : Espresso (lanceur de tests) et la section « Favoris », invisible tant qu'elle est vide. Section « Favoris » de la recherche : aucun écran ne permet d'y mettre un aliment. Retirer Espresso demande de garder le lanceur de tests |
| A76 — Done v4.5.0 | Docs : README (onboarding, Vico, Google Fonts, trois programmes, nombres d'entités et d'aliments), `FEATURES.md` en 4.2.0, commentaires « no Google Play Services » |

### Soupçons, non tranchés

- Interruption d'un moment au toucher : pourrait ne plus marcher après le premier (`Moments.kt:31`). Filmé deux fois, course de l'aiguille trop courte pour conclure.
- Durée de séance gonflée si l'app reste ouverte des heures, ou trop courte si Android la ferme pendant une vraie course.
- Aliment supprimé pendant qu'il figure dans un favori en cours d'édition.
- Historique Sport avec deux ans de données : saccadé sur émulateur, à mesurer sur téléphone.

### Écartés, vérifiés

Écran blanc et doublons au double appui (trois essais par bouton) ; plantage ou renvoi vers l'onglet en ouvrant par une notification ; aliment déjà mangé modifié ; séance modèle supprimée (le journal reste) ; valeurs inconnues dans une sauvegarde ; cases « contient du porc / de l'alcool » ; rappels après redémarrage ; règles R8.

### Grille de l'atelier

Verdicts : conforme, écart assumé, à aligner, pas rentable.

| Règle | Kalos aujourd'hui | Verdict | Ce que j'y gagne | Effort et risque |
|---|---|---|---|---|
| **ANDROID** §1 Français, aucune mention d'outil | app et commits oui, README en anglais | à aligner | vitrine juste | petit |
| §1 Aucun service Google | zxing-cpp depuis la v4.8.0 (A59) | conforme | promesse tenue, APK de 25,2 à 9,9 Mo | moyen, qualité de lecture |
| §1 Hors ligne, requête désactivable | OpenFoodFacts sans réglage (A61), sauvegarde système (A60) | à aligner | données chez moi | petit |
| §1 Couleurs fixes, secrets hors dépôt | `Theme.kt`, `.gitignore` | conforme | – | – |
| §2 Versions de référence | Gradle 8.9, AGP 8.6.1, Kotlin 2.0.21, SDK 35 | à aligner, session à part | sécurité, zxing-cpp 3.x | gros, élevé |
| §2 Modules, build-logic | un module | écart assumé (journal des décisions) | – | – |
| §2 Suffixe `.debug` | absent (A62) | à aligner | plus d'accident sur la vraie app | petit |
| §2 R8 | actif depuis 4.1.0 | conforme | – | – |
| §2 `generateLocaleConfig`, `applicationId` commun | absents | pas rentable (français seul ; changer l'identifiant ferait perdre les données) | – | – |
| §3 Une seule variable de version | deux lignes dans `app/build.gradle.kts` | à aligner, **avec la formule ×1000** : celle de l'atelier donnerait un code plus petit que 44000 et bloquerait les mises à jour jusqu'à la 5.0.0 | pas d'oubli | petit |
| §3 Signature | sans clé, la release prend celle de debug | à aligner | jamais d'APK mal signé publié | petit |
| §3 CI, tags annotés | absents | pas rentable | – | – |
| §4 Textes en dur contrôlés | test JVM ; libellés du domaine non couverts | écart assumé, à compléter | une seule voix (A73) | petit |
| §4 Énumérations par nom, migrations testées | 13 à 18 | conforme | – | – |
| §4 DataStore | SharedPreferences | pas rentable | – | – |
| §5 Tests | 1 ViewModel testé sur 31, aucun aller-retour de sauvegarde | à aligner par les corrections | les bugs ne reviennent pas | compris dans les lots |
| §5 Contrôles visuels | `ui.py check` propre sur presque tous les écrans | conforme, à rendre systématique | – | petit |
| §8 Documentation | `docs/` publié, en partie faux (A76) | à aligner | – | petit |
| **DESIGN** §3 Sans Material | 64 fichiers | à aligner en partie (décision du 23/12/2026) | voir ci-dessous | moyen |
| §3 Polices, styles, couleurs de sens, rayons | `core/ui/theme/` | conforme | – | – |
| §3 bis Costume, dégradés, cartes imbriquées | ticket de pesée validé sur la planche | conforme | – | – |
| §3 bis Petites capitales au-dessus d'un titre | en-tête commun (`ScreenHeader`) | écart assumé (planche validée) | – | – |
| §3 bis « Annuler » plutôt que confirmer | suppression du journal immédiate, toutes les portions d'un coup | Done v4.4.3 : « Annuler » et une portion à la fois (acceptée telle quelle en juin) | une erreur se rattrape | petit |
| §4 Palettes testées | `PaletteContrastTest` | conforme | – | – |
| §5 Courbes et durées | `Weigh` propre à Kalos et écrit ; `Enter`, 420 et 480 ms jamais justifiés | pas rentable, à écrire au journal | – | – |
| §5 Transition d'écran, Ambiance | la navigation ignore Sobre ; pas de signature | à aligner | Sobre tenu | petit à moyen |
| §6 Moments | quatre, joués au bon moment (sauf A46) | conforme | – | – |
| §7 Logo | source SVG, version monochrome | conforme | – | – |
| §8 Police 200 % | A39, A50 | à aligner | l'app reste utilisable | moyen |
| §8 TalkBack | mesures en une phrase ; manques en A74 | à aligner | – | petit |
| §8 bis Quatre états | A63 | à aligner | l'écran ne ment plus | petit |
| §9 Performance | mesurée en 4.0.0 | conforme | – | – |

**Material qui se voit** (ondulation, dialogues et filet des menus : Done v4.6.0), du plus gênant au moins : dialogues (21, dans 15 fichiers), ondulation grise carrée autour des boutons ronds et des onglets, bouton flottant de Sport, menus, interrupteurs, champs à bord. À remplacer : l'ondulation et les dialogues, une seule brique chacun, inspirées de Topo. Le reste peut rester : formes, polices et couleurs sont déjà celles de Kalos.

**À remonter dans l'atelier** : l'interruption d'un moment en une seule brique (`InterruptibleMotion`, une fois le soupçon levé) ; le plancher de `FitText` corrigé de l'échelle de police ; la détection des textes en dur dans les ViewModels et les workers. Pour le niveau de mouvement relu en direct, la version de Brut est meilleure que celle de Kalos.

### Animations

| Animation | Durée | Expressive / Sobre / sans animation | Verdict au ralenti |
|---|---|---|---|
| Navigation, onglets compris (Done v4.7.0) | 200 ms en dur (`KalosNavGraph.kt:108`) | identique / identique / directe | les deux écrans se superposent en glissant, aussi en Sobre ; le même geste pour un onglet et pour une fiche |
| Aiguille du cadran, règles | 620 ms | oui / 200 ms / directe | juste : le chiffre final se lit tout de suite, l'aiguille suit |
| Objectif atteint (Done v4.7.0) | 620 + 700 ms | oui / directe / directe | réussi ; l'attente ne suit pas l'échelle du système, le vert part trop tôt au ralenti (`NutritionScreen.kt:354`) |
| Tampon de série | 380 ms | oui / directe / directe | réussi, gâché par le carré gris de l'ondulation |
| Repos : barre et chiffres (Partial v4.7.0 : Sobre respecté) | ressort, 300 ms | la barre ignore Sobre | la barre redimensionne la liste ; le dernier chiffre s'efface un instant chaque seconde |
| Récapitulatif | 900 ms et plus | oui / directe / directe | réussi ; faux titre « Séance libre » au passage (A63) |
| Soulignement des onglets (Done v4.7.0) | 200 ms | fondu en bas, saut dans Sport, glissement en séance | trois comportements pour un même signe |
| Palette, luminosité | 480 ms | identique / identique / directe | sain |
| Appui sur bouton | ressort | oui / non / non | sain |
| Entrée en cascade (`riseIn`) | – | jamais jouée | code mort ; à supprimer plutôt qu'à brancher |

**Ce qui manque** : changement de jour (tout est remplacé d'un coup), ligne d'aliment ajoutée ou retirée, série ajoutée ou retirée, montée et descente dans le constructeur. **Ne rien ajouter** : recherche, filtres, catalogue, graphiques, réglages, scanner.

**Propositions**, à valider sur une planche avant tout code :

| # | Ce qu'on voit | Ce que ça dit | Sobre | Coût |
|---|---|---|---|---|
| M1 — Done v4.7.0 | **Le curseur coulisse** : la graduation glisse cran par cran jusqu'à l'onglet choisi, le contenu fond sans se superposer | je me déplace sur une même règle | fondu court | petit |
| M2 — Done v4.7.0 | **Jour suivant** : le contenu se décale dans le sens du temps, l'aiguille va d'un jour à l'autre | hier et demain sont sur la même échelle | fondu court | moyen, après A46 |
| M3 | **Ligne imprimée** : l'aliment ajouté s'écrit sur le ticket pendant que l'aiguille avance ; retiré, il s'efface et l'aiguille recule | voilà ce qui a fait bouger l'aiguille | direct | moyen |
| M4 — Done v4.7.0 | **Remise à zéro** : à la fin du repos, les graduations se rallument d'un balayage | l'instrument est prêt | vibration seule | petit |
| M5 | **Mesure agrandie** : le total d'un jour de l'historique grandit jusqu'au centre du cadran | la même mesure, vue de près | fondu court | moyen à gros |

Recommandation : M1 et M2 ensemble comme transition signature (elles règlent aussi la navigation qui ignore Sobre), M4 en complément. M5 seulement si les deux premières plaisent.

### Non vérifié

- Envoi réseau réel de ML Kit (sans objet, il part) ; lecture de vrais codes-barres.
- Téléphone endormi une nuit entière (A34), comportement de la surcouche Xiaomi pour les rappels et le repos.
- Migrations 7 à 12 : schémas jamais exportés.
- TalkBack à l'oreille : seul l'arbre d'accessibilité a été lu.
- Fluidité : le rendu de l'émulateur ne permet pas de conclure.

---

## Audit global — 25 October 2026 (v4.0.1)

Audit d'architecture et de modélisation (nourriture, musculation, activités) mené par lecture du code et exploration ciblée ; constats critiques relus dans le code, corrigés avec tests en v4.0.2. Les items antérieurs encore ouverts (M5, M9, B1 à B4) restent valables.

**Correction de statut** : C1 est marqué FIXED mais aucun test de migration n'existe (`MigrationTestHelper` jamais utilisé, seuls les schémas 13 à 17 sont versionnés). H6 n'avait corrigé que les logs et les repas : `WorkoutTemplateDao`, `ProgramDao` et `MealTemplateDao` gardaient `REPLACE` (corrigé en v4.0.2, A1).

### Critique

| # | Constat | Statut |
|---|---|---|
| A1 | `REPLACE` sur `workout_template` : modifier une séance supprimait ses liens de programme (CASCADE) | Done v4.0.2 (`@Upsert`, test instrumenté) |
| A2 | Poids « 82,5 » enregistré à 0 kg en séance ; même défaut en quantité d'aliment et profil | Done v4.0.2 (`parseDecimal`) |
| A3 | Export sans les aliments perso archivés : restauration impossible | Done v4.0.2 |
| A4 | Ids d'exercices de seed dépendants de l'historique d'installation : restauration sur un autre téléphone mal remappée | Done v4.0.2 (`exerciseSeedIds`) |
| A5 | Brouillon de séance sans mode de suivi : exercices chronométrés repris en reps × poids | Done v4.0.2 |
| A6 | Écritures multi-étapes hors transaction (templates, programmes, repas, eau) | Done v4.0.2 |
| A21 | Rappels intelligents : `enqueueNext(REPLACE)` appelé par le worker annule le worker en cours, seuls les premiers rappels partent | Done v4.1.1 (APPEND_OR_REPLACE depuis le worker, vérifié sur téléphone) |
| A7 | Aucun test de migration | Done v4.0.2 (13→17 ; 7 à 12 sans schéma exporté, non testables) |

### Recommandé

| # | Constat | Statut |
|---|---|---|
| A8 | Courbe de progression : 20 plus anciennes séances | Done v4.0.2 |
| A9 | Navigation `FoodSearch.pick()` avec date vide | Done v4.0.2 |
| A10 | Brouillon de séance écrit chaque seconde (debounce sur l'état entier, minuteurs compris) | Done v4.1.0 (clé de sauvegarde sans minuteurs + battement de 30 s, testée ; vérifié sur émulateur) |
| A11 | Séance active : état complet et ViewModel passés aux enfants, `itemsIndexed` des séries sans clé ; recherche d'aliments sans clés | Done v4.1.0 (contenu séparé des minuteurs ; clés de la recherche d'aliments). Les séries restent sans clé : pas d'identifiant stable, l'état local se resynchronise déjà |
| A12 | Pas d'unicité `meal_entry(date, mealType)` ; index manquants `workout_log(date)`, `workout_log_exercise(exerciseId)`, `body_weight(date)` | Done v4.1.0 (migration 17→18 testée, doublons fusionnés, aussi à la restauration) |
| A13 | `level` / `type` d'exercice stockés en libellés français ; enums texte sans repli | Done v4.1.0 (codes BEGINNER/STRENGTH…, migration de données, puces du catalogue alignées) |
| A14 | Règles métier recopiées : zone 0,9–1,05 (5 endroits), objectifs par défaut (4), eau (4), volume (3), séance du jour (2) | Done v4.1.0 (NutritionGoal, completedVolumeKg, TrainingProgram.workoutOn) |
| A15 | `DailySummaryRow` (projection Room) exposée par le domaine | Done v4.1.0 (DailyTotals) |
| A16 | « Aujourd'hui » figé à la création des ViewModels (Nutrition, Calendrier, Bilan) | Done v4.1.0 (todayFlow) |
| A17 | OpenFoodFacts : pas de repli kJ (0 kcal), `sugarPer100g` jamais mappé (remis à 0 à l'édition), User-Agent figé `Kalos/3.14` | Done v4.1.0 (repli kJ, portion, User-Agent, code-barres validé). `sugarPer100g` : colonne morte, aucune source ne la renseigne |
| A18 | Filtres alimentaires non appliqués depuis v3.18.0 | Done v4.1.0 (rebranchés sur la recherche, règle testée) |
| A19 | Aucun test de ViewModel ni de repository ; dispatchers en dur | Done (25/10/2026, après v4.3.5) : premier test de ViewModel de bout en bout (`NutritionHistoryViewModelTest` : repository simulé, `Dispatchers.setMain`), modèle à suivre ; la logique des ViewModels reste extraite en fonctions pures testées (brouillon, fenêtre d'historique, volumes). Dispatchers : seuls `ExportViewModel` et `ImportViewModel` fixent `Dispatchers.IO`, pour lire et écrire un fichier, usage légitime ; les injecter n'apporterait rien tant qu'aucun test ne les remplace |
| A20 | N+1 dans `buildLog`, `getTemplates`, `buildProgram` ; lectures secondaires dans `Flow.map` non réactives | Done v4.3.4 (historique groupé en v4.1.0 ; séances et programmes construits à partir d'une requête par table, réémis quand une séance ou ses exercices changent : la liste des programmes n'affichait plus un nom ou un nombre d'exercices périmé ; test instrumenté) |
| A22 | Recette release avec une vraie sauvegarde (25/10/2026) : historique nutritionnel vide après une pause de plus de 30 jours (« Aucun historique » alors que 201 repas existent), moyenne calorique du calendrier à 0 sans aucun jour enregistré | Done v4.3.1 (fenêtre ouverte sur les derniers repas, testée ; « Aucun repas enregistré sur la période ») |
| A23 | Pages de 16 Ko : `libimage_processing_util_jni.so` de CameraX 1.3.4 alignée sur 4 Ko (arm64 et x86_64) ; sur un appareil à pages de 16 Ko, Android affiche un avertissement au lancement et lance l'app en mode de compatibilité. Les bibliothèques ML Kit et AndroidX graphics sont déjà alignées | Done v4.3.2 (CameraX 1.4.2 : les huit bibliothèques 64 bits alignées sur 16 Ko ; plus d'avertissement au lancement sur l'émulateur à pages de 16 Ko, viseur vérifié ; décodage à confirmer sur téléphone) |

### Optionnel

Livrés en v4.1.0 : activités typées avec dépense estimée (affichée seulement), R8 et réduction des ressources (APK 37 → 25 Mo, recette release sur émulateur), ViewModels sortis des fichiers d'écran, `datastore-preferences` retiré, seeder transactionnel, routes de navigation déclarées une fois, textes des ViewModels et workers dans les ressources (garde-fou étendu). Le programme seed « Full Body — 3 jours » reste volontairement sans séances (elles sont à créer par l'utilisateur, décision v3.9.0). Décisions produit du 25/10/2026 : e1RM et records par répétitions faits (v4.4.0), un seul programme actif garanti à l'import (v4.4.0) ; RPE, livres et programmes datés écartés (raisons dans ROADMAP) ; profil de référence (baseline profile, fait en v4.3.5). Tables de liaison tags/muscles : non nécessaires tant qu'aucun filtre multi-critères ne les demande.

Constat d'origine — Activités de premier ordre (`kind`, `activityType`, `distanceM`, `energyKcal` sur `workout_log`, dépense MET ; décision sur le budget calorique), e1RM et PR par répétitions, saisie RPE, programmes datés (`startDate`, unicité `isActive`), navigation typée, R8 et baseline profile, ViewModels sortis des fichiers Screen, `datastore-preferences` inutilisé, seeder transactionnel (programmes de seed insérés sans séances).

---

## Revue technique — 3 July 2026 (v3.17.0)

Revue transverse (notifications, export/import, performance) menée par exploration ciblée. Vue produit correspondante dans `docs/ROADMAP.md` (section « Revue générale — 3 July 2026 »).

### Notifications

- **[High] Tap sans effet** — `NotificationHelper` construit les notifications (`postWorkoutReminder`, `postSmartReminder`) sans `setContentIntent`. Taper la notification n'ouvre pas l'app. Fix : `PendingIntent.getActivity(...)` vers `MainActivity` (flags `FLAG_IMMUTABLE`), idéalement avec extra de destination pour deep-link.
- **[High] Heure de déclenchement non fiable** — `IntelligentReminderScheduler.schedule()` utilise bien l'heure choisie via `setInitialDelay(minutesUntilNextTarget())`, mais un `PeriodicWorkRequest` n'est pas précis à l'horloge et dérive après le 1er run (Doze/batching). `IntelligentReminderWorker` ne se replanifie pas et ne vérifie pas l'heure. Fix : `OneTimeWorkRequest` auto-replanifié en fin de `doWork()` pour l'heure cible du lendemain. Corrige aussi le faux positif « aucun repas loggé » déclenché en matinée.
- **[Low] Échec de permission silencieux** — `POST_NOTIFICATIONS` refusé → retour silencieux, aucun log. Ajouter un log.
- **[Low] Pas de replanification post-reboot explicite** — WorkManager replanifie seul, mais un `schedule()` au lancement de l'app serait un filet de sécurité.

### Performance

- **[High] N+1 sur le chargement des séances** — CORRIGÉ (lot perf) : `exerciseDao.getByIds(ids)` en batch + map, via l'aide `WorkoutRepositoryImpl.exercisesByIdFor`, appliquée à `buildLog`, `getTemplates` et `getTemplate`. Une requête au lieu de N par séance/template.
- **[Medium] Table d'aliments entière chargée dans le combine nutrition** — `NutritionViewModel` combine `foodRepository.getAll()` uniquement pour les suggestions (calculées seulement pour aujourd'hui). Résolu automatiquement si les suggestions sont retirées ; sinon isoler dans un flow conditionnel `isToday`.
- **[Medium] Historiques sans pagination** — `WorkoutHistory` charge toutes les séances ; fenêtres nutrition/sport figées à 60 j (`LIMIT 60` dans les DAO). Rendre la fenêtre configurable + chargement paresseux.
- **[Low-Medium] Index manquant sur `meal_entry.date`** — CORRIGÉ v3.22.0 : `indices = [Index("date")]` sur `MealEntryEntity` + migration 16 -> 17 (`index_meal_entry_date`).
- **[Low] Parsing `LocalDate.parse` en boucle** — `CalendarViewModel` / `InsightsViewModel` reparsent les dates dans des comptages hebdo. Parser une fois en amont.

### Export / Import — VÉRIFIÉ SAIN

- Couverture complète (repas favoris v3.16 + `food.barcode` v3.14 inclus), ordre de purge FK correct (`clearMealTemplates` avant `clearCustomFoods`), remap `foodIdMap` sur `meal_template_item`, import atomique avec validation des orphelins avant purge, rétro-compatibilité des vieux backups (defaults + `coerceInputValues`). Aucun risque de perte de données.
- Notes mineures : les aliments archivés sont volontairement exclus du backup (à documenter) ; penser à bumper `exportVersion` (actuellement figé à 1, rejet strict) à la prochaine évolution du schéma JSON.

---

## Points positifs (à conserver tels quels)

| Sujet | Qualité |
|---|---|
| Séparation des couches | Stricte. Entity / DAO / Repository / UseCase / VM / Screen. Pas de fuite cross-couche. |
| Réactivité Compose | `collectAsStateWithLifecycle()` partout, `StateFlow.stateIn(SharingStarted.WhileSubscribed(5000))` standardisé. |
| Hilt | Modules clean (`DatabaseModule`, `RepositoryModule`, `UseCaseModule`), pas de @Inject lateinit hors Application. |
| Mappers Entity ↔ Domain | Centralisés dans `core/data/mapper/`, pas de leak d'entity dans les ViewModels. |
| Snapshot vs dynamique nutrition | Décision produit cohérente : macros snapshotées dans `MealEntryItem`, nom résolu via FK → l'historique reste numériquement fidèle même si une fiche est modifiée. |
| Backup ID remapping | Les ID auto-incrémentés sont correctement remappés à l'import via `foodIdMap` / `templateIdMap`. L'ordre d'insertion respecte les FK. |
| Seed différentiel exercices (v3.2.0) | Pattern propre : phase backfill `seedId` + phase insert. Les exercices custom ne sont jamais touchés. |
| Auto-save draft séance active | Debounce 400 ms + `ignoreUnknownKeys` à la désérialisation = tolérance aux ajouts de champs. |
| Décisions FK | CASCADE pour les enfants strictement composites (sets→exercise→log), RESTRICT pour FoodEntity → bonne intention produit (ne pas perdre l'historique nutritionnel si une fiche disparaît). |

---

## Findings critiques (à corriger en priorité)

### C1. `fallbackToDestructiveMigration()` + `exportSchema = false` `[FIXED v3.7.0]`

**Fichier** : `core/database/KalosDatabase.kt:31`, `di/DatabaseModule.kt:24`

`Room.databaseBuilder(...).fallbackToDestructiveMigration()` : si Room ne trouve pas de migration pour une transition de versions (par exemple un downgrade en debug, ou une migration qui throw), la DB est **wipée intégralement sans confirmation utilisateur**. Combiné à `exportSchema = false`, on n'a aucun moyen de tester en CI qu'une migration produit bien le schéma attendu.

**Impact concret** : un utilisateur qui installe une build récente puis revient à une plus ancienne (ou un bug de migration en prod) perd toutes ses données. Aucune trace, aucun warning.

**Recommandation** :
- Retirer `fallbackToDestructiveMigration()`. Une migration manquante doit échouer bruyamment, pas wiper.
- Mettre `exportSchema = true`, ajouter `app/schemas/` à git, et écrire au moins un `MigrationTestHelper` Android-test pour les transitions récentes.
- Si on veut garder un filet de sécurité, utiliser `fallbackToDestructiveMigrationOnDowngrade()` qui ne déclenche que sur downgrade.

**Effort** : 3 h pour la config + 4 h pour un premier test de migration paramétré v11→v12→v13.

---

### C2. Aucune transaction sur les opérations multi-writes `[FIXED — b v3.7.0, a+c v3.8.0]`

Trois zones enchaînent plusieurs writes sans `@Transaction` ni `database.withTransaction { }` :

**a) `ActiveWorkoutViewModel.finish()` (lignes 419-471)**
- Crée le log (`startLog`)
- Pour chaque exercice complété, appelle `upsertSet` N fois
- Termine avec `finishLog(logId, durationSecs, totalVolume)`

Si l'appli est tuée pendant la boucle des sets, le log existe en base mais incomplet ; au prochain démarrage il apparaît dans l'historique avec un sous-ensemble de sets et un volume = 0.

**b) `BackupImporter.import()` (lignes 60-224)**
- Vide TOUT (`clearMealEntries`, `clearWorkoutLogs`, etc.) **en premier**
- Puis ré-insère sur ~150 lignes de coroutines suspendues

Si l'import échoue à la ligne 130 (par ex. un `foodId` orphelin viole la FK RESTRICT), **toutes les données précédentes ont déjà été supprimées** et seule une partie est restaurée. Pas de rollback, pas de warning, l'utilisateur se retrouve avec une app à moitié vide.

**c) `WorkoutSummaryViewModel.saveSetEdit` + `WorkoutLogDetailViewModel.saveSetEdit`** (les deux écrans)
- `upsertSet(...)`
- `getLog(...)` (lecture)
- `finishLog(logId, duration, newVolume)`

Si un autre thread modifie un set entre la lecture et le `finishLog`, le volume écrit est obsolète.

**Impact concret** : data partielle, état incohérent, et dans le cas (b) **risque de perte totale** des données utilisateur si le format d'import a un défaut.

**Recommandation** :
- Ajouter `database.withTransaction { ... }` dans `BackupImporter.import()` (priorité #1 absolue).
- Encapsuler `finish()` dans une `@Transaction suspend fun completeWorkout(...)` au niveau du DAO ou repository.
- Idem pour `saveSetEdit`.

**Effort** : 4 h (incluant tests manuels d'import partiel pour vérifier le rollback).

---

### C3. Aucun `try/catch` dans les ViewModels `[FIXED v3.7.0 sur les 4 VMs critiques]`

`grep -r "runCatching\|try {\|catch (" app/src/main/java/com/kalos/app/feature/` ne renvoie qu'**un seul fichier** : `ActiveWorkoutViewModel.kt` (pour la désérialisation du draft). Tous les autres VMs lancent leurs `viewModelScope.launch { repo.foo(); _state.update { ... } }` à nu.

Exemples flagrants :
- `CustomFoodViewModel.doSave()` : `foodRepository.save(...)` peut throw (FK constraint, DB lock). Le `_state.update { it.copy(savedSuccessfully = true) }` à la ligne 144 s'exécute **après** une éventuelle exception → si Room throw, le composable LaunchedEffect ne déclenche pas la navigation et l'utilisateur reste bloqué sur un spinner sans message.
- `FoodSearchViewModel.addToMeal()` : aucune trace si `getOrCreateMealEntry` ou `addItemToMeal` échoue, mais `addedSuccessfully = true` est posé en sortie.
- `ExportViewModel` / `ImportViewModel` : pas vérifiés en détail mais probablement même pattern, le seul `Result<Unit>` retourné par `BackupImporter.import()` est tributaire des `runCatching` internes.

**Impact concret** : faux succès silencieux, UI figée, et impossibilité de remonter un crash analytique.

**Recommandation** :
- Introduire un pattern unique `viewModelScope.launch { runCatching { ... }.onSuccess { ... }.onFailure { _state.update { it.copy(error = ...) } } }`.
- Au minimum sur tous les save/delete/import/export.
- Afficher l'erreur dans un snackbar via un `errorMessage: String?` dans chaque UiState.

**Effort** : 6-8 h pour passer sur tous les ViewModels critiques (Custom food, Profile, Export, Import, Workout finish, Edit set ×2).

---

### C4. Import orphelins → crash + DB déjà purgée `[FIXED v3.7.0]`

**Fichier** : `core/export/BackupImporter.kt:129` et `:178` et `:215`

```kotlin
val resolvedFoodId = foodIdMap[item.foodId] ?: item.foodId
```

Si un `foodId` référencé par un meal item est absent du backup (cas réaliste : aliment supprimé avant l'export), le code retombe sur l'ID original. Si cet ID ne correspond plus à aucun aliment seed/custom dans l'install cible → `SQLiteConstraintException` (FK RESTRICT) → exception. Comme noté en C2, la purge ayant déjà eu lieu, **toutes les données précédentes sont perdues**.

Même problème sur `templateId` et `resolvedTemplateId`.

**Recommandation** :
1. Avant la purge, valider que tous les `foodId` / `templateId` référencés dans le backup existent (en seed ou dans le backup lui-même). Échouer **avant** d'avoir touché à quoi que ce soit.
2. Pour les orphelins acceptables (aliment seed supprimé entre deux builds), logger et sauter l'item plutôt que de crasher.

**Effort** : 3 h pour la phase de validation + 1 h de test.

---

## Findings hautes (à programmer dans les 2-3 prochaines releases)

### H1. Duplication massive entre `WorkoutSummaryViewModel` et `WorkoutLogDetailViewModel` `[FIXED v3.8.0]`

**Fichiers** : `feature/workout/active/WorkoutSummaryScreen.kt:46-89` et `feature/workout/history/WorkoutLogDetailScreen.kt:56-115`

Les deux écrans portent désormais la même feature "édition de série" avec :
- `SummaryPendingEdit` ↔ `PendingSetEdit` (data classes quasi identiques)
- `saveSetEdit()` quasi identique (recharge + recalcul volume + finishLog)
- `SummaryEditSetDialog` ↔ `EditSetDialog` (~50 lignes dupliquées chacune)
- Extensions `Float.toWeightInput()` dupliquées (signatures privées identiques dans les deux fichiers)

Le ViewModel `WorkoutLogDetailViewModel` calcule en plus les `maxWeights` par exercice (lignes 64-80) avec un pattern N+1 (`getMaxWeight(exerciseId)` pour chaque exercice).

**Impact** :
- Tout bug fix doit être appliqué dans deux fichiers (haut risque d'oubli).
- Le N+1 sur maxWeights devient sensible sur des logs avec 15-20 exercices.

**Recommandation** :
- Extraire un composable partagé `EditableSetRow(set, onEdit)` et un dialog partagé dans `core/ui/component/` ou un fichier sibling.
- Extraire `saveSetEdit` dans `WorkoutRepository.editSet(logId, exerciseId, set)` (et le rendre transactionnel — cf. C2).
- Remplacer le N+1 par une requête Room unique `getMaxWeightsForExercises(ids: List<Long>): Map<Long, Float?>`.

**Effort** : 3-4 h.

---

### H2. `lastUsedAt` non backupé `[FIXED v3.7.0]`

**Fichier** : `core/export/KalosBackup.kt` (FoodBackup) + `BackupImporter.kt:105-118`

`FoodEntity.lastUsedAt` n'est pas dans `FoodBackup`. À l'import, le champ reste à `0` (default). Conséquence : après restauration, la section "Récents" du `FoodSearchScreen` est vide jusqu'à ce que l'utilisateur reconsomme chaque aliment.

**Impact** : Dégradation visible de l'UX après restauration. Pas une perte définitive mais frustrante.

**Recommandation** : Ajouter `lastUsedAt: Long = 0L` à `FoodBackup`, mapper côté export et import. Pas de migration backup nécessaire grâce au default.

**Effort** : 20 min.

---

### H3. `UserProfileEntity.onboardingCompleted` forcé à `true` à l'import `[FIXED v3.7.0]`

**Fichier** : `BackupImporter.kt:80`

Pas de gros impact (un user qui restaure un backup a évidemment passé l'onboarding), mais c'est une perte de fidélité. Plus important : aucun champ n'est explicitement documenté comme "volontairement non backupé", et la liste s'allonge silencieusement à chaque release.

**Recommandation** : Soit ajouter le champ au backup, soit documenter dans `KalosBackup.kt` les champs explicitement omis avec leur raison.

**Effort** : 15 min.

---

### H4. `PRODUCT_AUDIT.md` est obsolète `[FIXED v3.7.0 — supprimé]`

**Fichier** : `docs/PRODUCT_AUDIT.md`

Le doc est figé à v3.2.0. Tous les "gaps identifiés" sont marqués Done. Le doc n'apporte plus de valeur informative à part la section "UX notes" et "Technical notes".

**Recommandation** : Soit supprimer ce fichier (`CHANGELOG.md` + `FEATURES.md` couvrent déjà tout), soit le réécrire comme audit produit (ergonomie, friction, parcours utilisateur) en complément du présent audit technique. Décision produit, pas technique.

**Effort** : 30 min (suppression) ou 2 h (réécriture).

---

### H5. `ActiveWorkoutStore.load()` catch silencieux `[FIXED v3.8.0]`

**Fichier** : `feature/workout/active/ActiveWorkoutStore.kt` (vu via agent, lignes ~56-59)

```kotlin
} catch (_: Exception) { null }
```

Toute exception de désérialisation du draft (par exemple suite à un nouveau champ requis sans default) renvoie `null`. Le ViewModel reprend une séance vierge → l'utilisateur perd sa session en cours sans alerte.

**Impact** : rare en pratique tant que les data classes ont des defaults, mais frustrant quand ça arrive.

**Recommandation** : Logger l'exception. Tagger les data classes du draft pour qu'elles tolèrent les champs absents (defaults), et ajouter `coerceInputValues = true` au `Json { }` du Store comme du Importer.

**Effort** : 30 min.

---

### H6. `@Insert(REPLACE)` sur tables avec enfants CASCADE `[FIXED v3.8.0]`

**Fichiers** : `WorkoutLogDao.kt:24, 40` ; `MealEntryDao.kt:17`

```kotlin
@Insert(onConflict = OnConflictStrategy.REPLACE)
suspend fun insertLog(log: WorkoutLogEntity): Long
```

En pratique l'appel est toujours fait avec `id = 0` donc le risque est théorique. **Mais** : si un jour quelqu'un passe un ID existant (par erreur ou par optimisation), l'INSERT REPLACE DELETE + INSERT, déclenchant la CASCADE → tous les sets/exercises du log sont supprimés silencieusement. Le bug est non-detectable côté code (pas de typage qui empêche).

**Recommandation** : Sur les parents avec CASCADE descendant, remplacer `REPLACE` par `ABORT` (échec bruyant) ou `IGNORE`. Garder `REPLACE` uniquement sur les feuilles sans enfants (`WorkoutLogSetEntity.upsertSet` est légitime — pas d'enfant à cascader).

**Effort** : 1 h pour auditer tous les `REPLACE` et choisir la stratégie.

---

## Findings moyennes (cleanup / robustesse)

### M1. `MealRepositoryImpl.getMealsForDate` : N+1 query sur les foods `[FIXED v3.8.1]`

**Fichier** : `core/data/repository/MealRepositoryImpl.kt:23-30` (lu via agent)

Chaque item de chaque entry fait un `foodDao.getById(item.foodId)` séquentiel. Sur une journée chargée (20 items), ça fait 20 requêtes synchrones avant de pouvoir afficher le journal.

**Recommandation** : Ajouter `FoodDao.getByIds(ids: List<Long>): List<FoodEntity>`, puis bâtir une `Map<Long, FoodEntity>` une seule fois par émission.

**Effort** : 45 min.

---

### M2. `WorkoutLogDetailViewModel` : N+1 sur `maxWeight` `[FIXED v3.8.0]`

**Fichier** : `feature/workout/history/WorkoutLogDetailScreen.kt:68-70`

Boucle `forEach { le -> getMaxWeight(le.exercise.id) }` → 1 + N requêtes par chargement.

**Recommandation** : Voir H1, à fusionner avec la déduplication des deux écrans.

**Effort** : inclus dans H1.

---

### M3. `BackupImporter` : pas de `coerceInputValues` `[FIXED v3.7.0]`

**Fichier** : `core/export/BackupImporter.kt:27`

```kotlin
private val json = Json { ignoreUnknownKeys = true }
```

`ignoreUnknownKeys` masque les **champs ajoutés** dans le backup mais inconnus du code. Il ne couvre pas le cas inverse : un backup ancien ne contient pas un champ rendu requis dans le code → exception.

Tant que toutes les data classes `*Backup` ont des defaults pour les nouveaux champs (c'est le cas aujourd'hui, mais fragile), ça tient. `coerceInputValues = true` aide pour les `null` envoyés sur des non-null.

**Recommandation** : Ajouter `coerceInputValues = true`. Documenter dans `KalosBackup.kt` la règle "**tout nouveau champ DOIT avoir un default**".

**Effort** : 15 min + doc.

---

### M4. `FoodRepositoryImpl.archiveOrDelete` non transactionnel `[FIXED v3.8.1]`

**Fichier** : `core/data/repository/FoodRepositoryImpl.kt:24-30`

```kotlin
if (dao.countUsage(id) == 0) dao.delete(...) else dao.setArchived(id, true)
```

Entre `countUsage` et `delete`, une autre coroutine peut insérer un `meal_entry_item` référençant cet aliment → la FK RESTRICT throw au moment du delete → crash similaire à celui qu'on vient de fixer.

En pratique très improbable (un seul user, un seul thread UI), mais c'est un footgun.

**Recommandation** : Wrapper dans `database.withTransaction { }`. Ou simplifier : toujours archiver, jamais delete (les aliments custom sont rarement nombreux, et l'archive est définitive vu qu'on n'a pas d'écran "restaurer un aliment archivé").

**Effort** : 30 min.

---

### M5. `MealEntryDao.insertEntry` REPLACE peut écraser ses propres items

**Fichier** : `core/database/dao/MealEntryDao.kt:17`

```kotlin
@Insert(onConflict = OnConflictStrategy.REPLACE)
suspend fun insertEntry(entry: MealEntryEntity): Long
```

Le `MealEntryEntity` n'a pas de contrainte unique sur `(date, mealType)` (à vérifier sur le schema). Donc en théorie pas de conflit. Mais si un jour quelqu'un ajoute cette contrainte unique sans changer le DAO, l'insertion de "Déjeuner 2026-05-28" supprimerait l'entry précédente + ses items via CASCADE.

**Recommandation** : Aujourd'hui ce n'est pas un bug, mais à noter si la contrainte unique est introduite plus tard. Aligner avec H6.

**Effort** : 0 h (vigilance).

---

### M6. `WorkoutLogDetailScreen` et `WorkoutSummaryScreen` redéfinissent `toWeightInput()` `[FIXED v3.8.0]`

**Fichiers** : `WorkoutLogDetailScreen.kt` et `WorkoutSummaryScreen.kt`

Deux extensions privées identiques `Float.toWeightInput()`. Banal mais sera vite un pattern si on duplique des dialogs.

**Recommandation** : Extraire dans `core/ui/util/Formatters.kt` (ou existant) à la prochaine session de refactor.

**Effort** : 5 min.

---

### M7. `seedIfEmpty()` exécuté à chaque démarrage

**Fichier** : `KalosApp.kt:21`, `DatabaseSeeder.kt:34-38`

```kotlin
scope.launch { seeder.seedIfEmpty() }
```

À chaque cold start, l'app lit `seed_exercises.json` (~150 entrées) et lance la phase différentielle. Sur un device modeste, c'est ~50-100ms d'IO+décodage à chaque ouverture, même quand il n'y a rien à faire.

La phase 1 (backfill seedId) itère **systématiquement** sur tous les seeds même quand `seed_exercises_version` est déjà à jour. Vérifier que le `return` ligne 42 short-circuit bien — ✅ c'est le cas. Donc tant que la version cache est à jour, on évite le travail. OK.

**Recommandation** : Aucune action. Le mécanisme `seed_exercises_version` est suffisant. À surveiller si on ajoute un `seed_foods_version`.

**Effort** : 0.

---

### M8. `LaunchedEffect(addedSuccessfully)` sans reset `[FIXED v3.8.1]`

**Fichier** : `feature/nutrition/search/FoodSearchScreen.kt` (vu via agent)

```kotlin
LaunchedEffect(state.addedSuccessfully) {
    if (state.addedSuccessfully) navController.popBackStack()
}
```

Le flag n'est jamais remis à `false` côté VM. Si l'écran est réutilisé (cas exotique mais possible avec deep links), le pop se redéclenche.

**Recommandation** : Soit reset après pop dans le VM, soit utiliser un `SharedFlow<Unit>` à la place du booléen (one-shot event).

**Effort** : 20 min.

---

### M9. `NutritionHistoryViewModel` borne fixe à 60 jours

**Fichier** : `feature/nutrition/history/NutritionHistoryViewModel.kt:21-24`

Fenêtre glissante hardcodée à 60 jours. Un utilisateur qui ouvre l'app après 80 jours d'absence ne voit que les 60 derniers — pas de pagination ni de message "données antérieures non chargées".

**Impact** : limité, mais peu propre. À comparer avec `WorkoutLogDao.getAll()` qui retourne tout sans limite (`ORDER BY startedAt DESC` sans LIMIT) → asymétrie potentiellement gênante côté perf si quelqu'un cumule des années de logs.

**Recommandation** : pas urgent. Décider produit : fenêtre fixe vs pagination. Si fenêtre, la rendre configurable et homogène entre nutrition et sport.

**Effort** : selon la décision, 1-3 h.

---

## Findings basses (notes)

### B1. `BackupExporter.json = Json { prettyPrint = true }`

Pretty print double la taille du JSON. À 1000 entrées de meal items, c'est ~200 KB → 400 KB. Non bloquant. Garder pour la lisibilité tant que personne ne se plaint de la taille.

### B2. Pas de validation de dates en string

**Plusieurs fichiers** : les dates sont stockées comme `String` ISO8601, comparées comme String dans les requêtes Room et dans le code (`state.date < LocalDate.now().toString()`). Fragile si une date est jamais malformée — mais aujourd'hui tout passe par `LocalDate.now().toString()` ou un picker qui produit du format propre. À surveiller si on ajoute un input texte de date.

### B3. `CustomFoodViewModel.isValid` jamais utilisé

**Fichier** : `feature/nutrition/custom/CustomFoodViewModel.kt:83-87`

Propriété définie mais le screen n'utilise pas pour gater le bouton "Enregistrer". Le bouton est seulement gated sur `isSaving`. Conséquence : `parseFloat() ?: 0f` fallback silencieux à 0 pour kcal/macros si l'utilisateur laisse un champ vide.

**Recommandation** : Brancher `enabled = isValid && !state.isSaving` sur le bouton.

**Effort** : 5 min.

### B4. `consolidate()` dans `NutritionScreen` non trié

**Fichier** : `feature/nutrition/NutritionScreen.kt:272-276` (vu via agent)

`groupBy { it.food.id }.values` retourne l'ordre d'insertion du LinkedHashMap, qui peut varier selon le tri amont. Suppression d'un item consolidé supprime **toutes** les instances de cet aliment dans le repas. Comportement actuel intentionnel (l'app affiche les doublons consolidés), mais à vérifier produit.

### B5. Refute d'un faux positif (agent nutrition)

L'agent nutrition signalait la logique `vegetarian/vegan` (`CustomFoodViewModel.onIsVeganChange / onIsVegetarianChange`) comme buguée. **Verdict après relecture** : la logique est correcte. Uncheck vegetarian ⇒ uncheck vegan ; check vegan ⇒ check vegetarian. Les deux autres branches sont des no-ops volontaires. Pas de correction à faire.

### B6. PLAN.md / gradle-wrapper.jar non gitignorés

`git status` montre `?? PLAN.md` et `?? gradle/wrapper/gradle-wrapper.jar` comme untracked. `gradle-wrapper.jar` devrait être committé (c'est le wrapper, fait partie du build) ; `PLAN.md` est un fichier de session à supprimer ou ignorer.

---

## Cohérence code ↔ documentation

| Document | État | Note |
|---|---|---|
| `CHANGELOG.md` | À jour (v3.5.0). Pas encore d'entrée pour v3.6.0 (clipboard export) ni pour le fix custom food d'aujourd'hui. | À mettre à jour avant la prochaine release. |
| `FEATURES.md` | À jour côté version (3.5.0) ; manque la mention du clipboard export 3.6.0 et la mention "Settings 3.6.0". | À mettre à jour. |
| `ROADMAP.md` | À jour ; section Deferred contient bien la note densité calorique. | OK. |
| `PRODUCT_AUDIT.md` | Obsolète (cf. H4). | À supprimer ou réécrire. |

---

## Roadmap de correction recommandée

### À faire maintenant (sprint immédiat, ~1 jour de travail)

1. **C2 partie b** : wrapper `BackupImporter.import()` dans une transaction. *(risque le plus élevé en blast radius)*
2. **C4** : validation des orphelins avant la purge dans l'import.
3. **C1 partie 1** : retirer `fallbackToDestructiveMigration()`, activer `exportSchema = true`, commit du dossier `app/schemas/`.
4. **H2** + **H3** : ajouter `lastUsedAt` et `onboardingCompleted` au backup (30 min, gain UX immédiat).
5. **M3** : `coerceInputValues = true` sur le `Json` de l'importer.
6. Mettre à jour `CHANGELOG.md` et `FEATURES.md` pour v3.6.0 et v3.6.1 (custom food fix).

### À faire la semaine suivante (~1 jour)

7. **C3** : pattern `runCatching` sur les ViewModels critiques (au minimum Custom food, Export, Import, finish séance, edit set).
8. **C2 partie a et c** : transactionner `finish()` et `saveSetEdit`.
9. **H1** : dédupliquer `WorkoutSummaryViewModel` et `WorkoutLogDetailViewModel` (extraire dialog + repository.editSet).
10. **H6** : auditer tous les `@Insert(REPLACE)`, choisir `ABORT` pour les parents avec CASCADE.

### À surveiller (pas urgent, à programmer quand on touche la zone)

11. **C1 partie 2** : premier test de migration paramétré (v11→v13).
12. **M1**, **M2** : éliminer les N+1 (foods, maxWeights).
13. **M4** : transaction sur `archiveOrDelete`.
14. **H4** : décision produit sur `PRODUCT_AUDIT.md` (supprimer ou réécrire).

### Backlog froid (qualité, pas blocant)

15. **M6**, **B3**, **B6** : nettoyages divers.
16. **M9** : décision produit pagination historique.
17. **B1** : taille du JSON export (réévaluer si quelqu'un se plaint).

---

## Ce qui est solide

- L'architecture globale et les conventions.
- La logique métier (BMR/TDEE/macros — Mifflin-St Jeor correctement implémenté, vu via `CalculateBmrUseCase` / `CalculateMacroGoalsUseCase`).
- La séparation snapshot/dynamique sur les macros nutritionnelles : décision produit cohérente et bien implémentée.
- Le seed différentiel exercices (v3.2.0) — c'est un pattern propre.
- Le rendu Compose (theming, dark mode, ElevatedCard, etc.) : pas de surprises.

## Ce qui est fragile

- Persistance : transactions absentes, exportSchema désactivé, fallback destructif actif.
- Gestion d'erreurs UI : quasi inexistante au niveau VM.
- Couplage clipboard / N+1 : pas d'index spécifiques pour les requêtes d'historique.
- Duplication entre les deux écrans qui éditent des sets.

## Correction immédiate vs attente

| À faire immédiatement | Peut attendre |
|---|---|
| C1, C2, C3, C4 — robustesse persistance & erreurs | M1, M2, M6, M9 — optimisations & cleanup |
| H1 — déduplication écrans édition de set | H4 — décision PRODUCT_AUDIT.md |
| H2, H3, M3 — qualité du backup | B1, B2, B3 — notes diverses |

---

## Refonte graphique « Graduation » — 13 October 2026 (v4.0.0)

Périmètre : couche d'interface uniquement. Aucun changement de calcul métier, de repository, de DAO ni de schéma Room (version 17 inchangée). Détail des jalons dans `docs/ROADMAP.md`.

**Ajouté**
- Système de thème maison dans `core/ui/theme/` : registre de palettes (`Palettes`, `KalosPalette`, neutres communs `Neutrals.kt`), `NutrientColors` hors Material, styles nommés par usage (`KalosType`), formes en jetons (`KalosShape`). Pas de couleurs dynamiques.
- Mouvement dans `core/ui/motion/` : jetons, `MotionLevel` (FULL / REDUCED / NONE, testé), haptique centralisée et désactivable.
- Préférences d'apparence (`ThemePreferenceStore`, SharedPreferences `kalos_theme`) : palette, luminosité, ambiance, vibrations ; migration testée des valeurs 3.x (`migrateLegacyTheme`).
- Tests JVM : `PaletteContrastTest` (WCAG + Machado 2009 / OKLab), `PalettesTest`, `MotionLevelTest`, `HardcodedUiTextTest` (remplace une tâche Gradle : Kalos n'a qu'un module).
- `app/lint-baseline.xml` : avertissements antérieurs figés (dont 90 mises à jour de dépendances, décision à part).

**Retiré**
- Onboarding jamais branché (5 fichiers + ViewModel), route `home` morte, dépendance Vico jamais importée, anneau et barres de macros remplacés.

**Dette connue après la refonte** (Low sauf mention)
- Graphiques de progression et de volume (Sport) seulement restylés : à refaire avec `MeSeriesChart` (Medium).
- Unités TalkBack au pluriel pour une quantité de 1 ; bouton Enregistrer sans indicateur de chargement (aliment perso, objectifs) ; mise en forme « Aujourd'hui / Hier » dupliquée à cinq endroits ; `formatElapsedSince` encore en dur.
- Le téléphone de test porte encore une version signée avec la clé de debug (installée avant la 3.26.1) : pour suivre les releases GitHub, export JSON → désinstallation → installation de `Kalos.apk` → import.

## Icône vectorielle et README — 13 October 2026 (v4.0.1)

- L'icône n'est plus un PNG : `design/icon/kalos-icon.svg` est la source, `ic_launcher_background` (fond + anneau des macros), `ic_launcher_foreground` (K + règle), `ic_launcher_monochrome` et `ic_splash_logo` en dérivent (couleurs dans `values/colors.xml`, préfixe `icon_`). Toute retouche se fait d'abord dans le SVG.
- Mipmaps PNG supprimés : avec minSdk 26, `mipmap-anydpi-v26` couvre toutes les versions.
- Captures du README : profil de démonstration injecté dans la base de l'émulateur (build debug, `run-as`) ; rien dans le code.
