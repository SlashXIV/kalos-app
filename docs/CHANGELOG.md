# Changelog

---

## v4.9.0 — 24 December 2026

### Changed — montée de la stack

- **Versions de référence de l'atelier** : Gradle 9.8.1, AGP 9.4.1 (Kotlin intégré), Kotlin 2.4.21, KSP 2.3.12, Compose BOM 2026.09.00, Room 2.8.5, Hilt 2.60.1, Navigation 2.10.2, Lifecycle 2.11.0, WorkManager 2.12.0, CameraX 1.7.0, zxing-cpp 3.2.2.
- **Android 17** : compilation et cible SDK 37 ; Android 8 reste le minimum.
- L'APK passe de 9,9 à 7,1 Mo. Schéma de base et migrations inchangés.
- Textes lus par `LocalResources` : ils suivent un changement de configuration en cours de route.

### Fixed — dialogues

- La carte se centre elle-même dans la place disponible : avec la nouvelle version de Compose, Android la décalait de la hauteur de la barre d'état.

---

## v4.8.1 — 24 December 2026

### Fixed — décompte du repos

- Le dernier chiffre ne s'efface plus un instant à chaque seconde : il roule sans jamais cesser d'être lisible.

---

## v4.8.0 — 24 December 2026

### Changed — lecteur de codes-barres

- **ML Kit remplacé par zxing-cpp** (Apache 2.0) : l'app n'embarque plus aucun composant Google.
- **Codes penchés** : chaque image de la caméra est regardée droite, puis inclinée. Un paquet présenté de travers se lit aussi.
- Un code n'est accepté que lu deux fois à l'identique : une image trompeuse n'ouvre plus la fiche d'un autre produit.
- L'image analysée est deux fois plus fine : un code se lit de plus loin.
- **L'APK passe de 25 à 10 Mo.**

---

## v4.7.0 — 24 December 2026

### Added — trois mouvements

- **Le curseur coulisse** : la graduation glisse cran par cran jusqu'à l'onglet touché, en bas, dans Sport et entre les exercices d'une séance. La règle se devine pendant le trajet.
- **Jour suivant** : le titre et les repas se décalent dans le sens du temps, et les chiffres avancent avec l'aiguille d'un jour à l'autre. En feuilletant vite, chaque date s'écrit tout de suite.
- **Remise à zéro** : à la fin du repos, les graduations se rallument d'un balayage et le bandeau annonce la série suivante, au lieu de disparaître. « Passer » le ferme sans cérémonie.

### Changed — passage d'un écran à l'autre

- L'ancien écran s'efface, puis le nouveau apparaît : ils ne se superposent plus.
- L'ambiance Sobre et « Supprimer les animations » s'appliquent désormais à la navigation, aux onglets et au bandeau de repos, qui les ignoraient.

### Fixed — objectif atteint

- Le vert de l'objectif attend que l'aiguille soit posée, même quand Android ralentit ou accélère les animations.

---

## v4.6.0 — 24 December 2026

### Changed — dialogues et pression

- **Dialogues de Kalos** : titre d'affiche souligné d'une graduation, vrais boutons à la place des liens, rouge quand l'action efface. Ils passent l'un sous l'autre quand la place manque (grande police, libellés longs).
- **Clavier ouvert, un grand dialogue rétrécit** et garde ses boutons à l'écran ; ils passaient derrière le clavier.
- **Plus de carré gris ni de cercle sous le doigt** : un voile discret, aux coins arrondis, marque la pression partout de la même façon.
- Les menus ont un filet : en sombre, ils se confondaient avec la carte du dessous.

---

## v4.5.0 — 24 December 2026

### Added — réglage

- **« Chercher en ligne les produits scannés »** (Paramètres, Données) : coupé, Kalos n'interroge plus Open Food Facts et un code-barres inconnu ouvre une fiche à remplir. Le texte dit ce qui part. Le choix suit la sauvegarde.

### Changed — vie privée

- **Plus de statistiques vers Google** : le lecteur de codes-barres (ML Kit) embarquait un envoi de statistiques d'usage. Les composants qui le font sont retirés de l'app ; la lecture, faite sur le téléphone, ne change pas.
- **Rien dans la sauvegarde Google** : les données de Kalos n'y sont plus copiées. Le transfert direct vers un nouveau téléphone reste possible.

### Changed — construction

- Les versions d'essai portent un autre identifiant (« Kalos essai ») : elles s'installent à côté de l'app et ne peuvent plus la remplacer.
- La version s'écrit à un seul endroit ; README réécrit et remis à jour.

---

## v4.4.5 — 24 December 2026

### Added — saisie protégée

- **Quitter un éditeur demande avant d'abandonner la saisie**, par la flèche comme par le geste : séance, programme, repas favori, aliment, profil, objectifs. Rien n'est demandé si rien n'a changé.
- **La saisie survit à la fermeture de l'app par Android** (appel, autre app gourmande) et à la rotation. L'activité libre la garde aussi.
- Un enregistrement impossible (téléphone plein) affiche un message et laisse la saisie à l'écran, au lieu de fermer l'app.

### Fixed — grande police

- À 200 %, plus de mot coupé ni de charge rognée : en séance, les champs passent sous le numéro de la série ; les mesures passent sous leur libellé quand la place manque.

### Fixed — écrans et données

- **Calendrier, historique du poids et jours de repas ne s'arrêtent plus au soixantième jour** : d'anciennes séances faites s'affichaient « planifiées ».
- **Premier lancement** : Aujourd'hui dit que l'objectif de 2 000 kcal est une valeur de départ et mène au profil. Le Bilan utilise le même.
- Un programme supprimé ne revient plus au lancement suivant ; le nombre de jours par semaine suit les séances réellement prévues.
- Repas favoris : la liste défile. Caméra refusée deux fois : le bouton ouvre les réglages du téléphone.
- Eau : une saisie illisible ou démesurée est refusée avec les bornes, au lieu de fermer la fenêtre sans rien dire.
- « nestle » trouve « Nestlé » ; taille affichée au demi-centimètre ; l'écart de poids dit depuis quand ; la ligne « Dernière fois » se lit en entier.
- Les écrans n'annoncent plus « aucun repas » ou « aucune séance » le temps de lire la base.
- Textes : vouvoiement partout, espaces insécables, plus d'emoji dans les notifications, « Moins caloriques d'abord » à la place de « Volume eating ». TalkBack nomme la quantité d'eau et lit les noms de repas et d'exercices comme des titres.

### Removed — code mort

- Deux écrans jamais ouverts, une trentaine de fonctions sans appelant, un filtre de matériel sans bouton et la bibliothèque Coil, inutilisée.

---

## v4.4.4 — 24 December 2026

### Fixed — rappels

- **Les rappels intelligents partent aussi app fermée** : Android réveillait l'app pour les envoyer, et l'app les annulait en les reprogrammant à son lancement.
- **Le rappel de séance part à l'heure choisie**, et suit chaque changement d'heure. Il pouvait arriver des heures trop tôt, puis ne plus tenir compte du réglage. Même chaîne quotidienne que les rappels intelligents ; l'ancienne tâche est retirée au premier lancement.
- L'attente est calculée à la milliseconde : un rappel ne peut plus partir une minute trop tôt, puis une seconde fois.
- **L'autorisation de notification est demandée** en activant un rappel. Un refus s'affiche dans Notifications et sur la fiche du programme, avec un bouton vers les réglages du téléphone.
- Le rappel d'un programme inactif l'indique : il partira quand le programme sera activé.

### Added — fin du repos en poche

- **Téléphone verrouillé ou dans une autre app, la fin du repos s'annonce à l'heure** par une notification qui vibre (sauf si les vibrations de Kalos sont coupées). Elle disparaît au retour sur la séance, et la vibration ne se rejoue plus en retard.
- L'écran reste allumé pendant une séance.
- Nouvelles permissions : alarme exacte et vibration, accordées d'office par Android. L'autorisation de notification est demandée au premier repos.

---

## v4.4.3 — 24 December 2026

### Fixed — journal et quantités

- **Les millilitres sont des millilitres** : 5 ml d'huile comptaient cinq portions, soit 50 g et 442 kcal. Les 34 aliments liquides du catalogue se saisissent et s'affichent en ml, partout. 1 ml compte toujours pour 1 g.
- **Boutons de la feuille de quantité toujours visibles** : clavier ouvert, police agrandie, jusqu'à 200 %. Seul le détail défile.
- **Le matin, le journal suit le jour** au retour dans l'app, au lieu de rester sur la veille. Un autre jour en cours de lecture reste affiché.
- **« Objectif du jour atteint » ne se déclenche plus à tort** en revenant d'hier à aujourd'hui.
- Depuis l'historique, reculer d'un jour puis ajouter un aliment ramène au jour affiché.
- **Scanner depuis un repas favori** ajoute le produit au favori. Avant, un repas sans date était enregistré et l'historique plantait à chaque ouverture ; un tel repas est ignoré, et retiré à l'import.
- La recherche ne charge plus sans fin après une lettre tapée puis effacée.
- Un jour vidé de ses aliments quitte l'historique et n'abaisse plus la moyenne.

### Changed — retirer un aliment

- La croix retire une seule portion, la dernière ajoutée, et propose « Annuler » pendant quelques secondes. Elle effaçait toutes les portions d'un coup, sans retour.

### Fixed — filtres alimentaires

- **Tout le catalogue est contrôlé par des tests**. « Sans porc » masque la quiche lorraine ; « Sans alcool » masque le bœuf bourguignon et garde la levure de bière ; « Végétarien » masque le sandwich au jambon, le hamburger, le kebab et le collagène ; « Végan » masque la whey, le miel, les pâtisseries au beurre et autres produits animaux.
- Un aliment personnalisé n'apparaît sous « Végétarien » ou « Végan » que si sa case est cochée. Les filtres valent aussi pour les récents.

### Fixed — profil, objectifs et aliments personnalisés

- **Un champ vide n'invente plus de valeur** : l'âge, la taille et les poids demandent une valeur plausible, au lieu d'enregistrer 25 ans, 175 cm ou 75 kg et de recalculer les objectifs avec.
- **Un aliment sans nom ou sans calories est refusé**, avec un message sous le champ. Un produit scanné sans valeurs arrive avec des champs vides, plus avec des zéros.
- **Vos macros réglées à la main ne sont plus écrasées** quand l'objectif de forme change : l'app demande. Des objectifs calculés puis enregistrés tels quels continuent de suivre le profil.
- L'écran des objectifs prévient quand les macros dépassent la cible de calories. Le calcul n'a pas changé.

---

## v4.4.2 — 24 December 2026

### Fixed — séance en cours

- **Lancer une autre séance n'efface plus celle en cours** : l'app demande s'il faut la reprendre ou en commencer une nouvelle. Le retour du téléphone, ou un appui à côté, laisse tout en place.
- **Récapitulatif sans issue** quand la séance était lancée depuis Aujourd'hui : « Fermer » ramène à l'écran d'où elle est partie.
- **« Passer » garde les séries validées** : elles sont enregistrées, et « Annuler » les rend telles quelles, avec le statut d'origine de l'exercice (ajouté, remplacé).
- **La séance est datée du jour où elle a commencé**, même terminée après minuit ou le lendemain. La durée ne compte toujours pas les longues pauses.
- **Les charges ne changent plus toutes seules** : 61,25 kg s'affiche et se corrige à 61,25, partout. Toucher un champ sélectionne vraiment sa valeur : taper 5 sur 61,25 donnait 61,255.
- **Charge illisible refusée** (« 82,,5 ») avec un message, au lieu d'être enregistrée à 0 kg.
- **Plus de répétitions fantômes** pour les exercices en durée : volume juste, rappel de la dernière fois et historique copié en minutes et secondes. Les séances passées ne sont pas recalculées.
- Un nombre de séries négatif ne fait plus planter la séance (1 à 20 séries par exercice).
- Après un enregistrement raté, le chronomètre continue. La dernière saisie est gardée si l'on quitte aussitôt, et « Terminer » ne laisse plus de séance fantôme à reprendre.

### Fixed — programmes

- **Modifier une séance ne lui fait plus perdre ses jours** : seul le jour affiché change, les autres sont rappelés dessous. L'app prévient quand le jour choisi est déjà pris, et demande un jour avant d'enregistrer.
- **Modifier le programme actif le laisse actif**, avec sa date de création.
- Une activité libre (yoga, course) ne marque plus la séance du jour comme faite.

### Changed — durée des séries

- La durée se tape comme sur un minuteur : 130 donne 1:30, 45 donne 0:45. Le clavier numérique n'a pas de « : ».

---

## v4.4.1 — 24 December 2026

### Fixed — sauvegarde

- **Exporter par-dessus une ancienne sauvegarde** donnait un fichier illisible quand le nouveau contenu était plus court : la fin de l'ancien restait collée derrière. Le fichier est vidé avant l'écriture, puis relu ; la réussite n'est annoncée que s'il est identique octet pour octet.
- **Un import qui échoue ne change plus rien** : l'objectif d'eau et les filtres alimentaires étaient modifiés même quand les données, elles, étaient remises en place. Les réglages ne sont écrits qu'une fois les données enregistrées.
- **Objectif d'eau à jour après une restauration**, sans relancer l'app.
- **Le rappel d'un programme survit à l'import** : il visait l'ancien numéro du programme. Un fichier d'avant la 4.4.1 reprend le rappel réglé sur ce téléphone.
- Un fichier qui n'est pas une sauvegarde est refusé avec une phrase en français.

### Added — sauvegarde complète

- La sauvegarde contient aussi l'apparence, les rappels, les aliments récents du catalogue et les exercices favoris, ainsi que la version du format. Les anciens fichiers restent lisibles : ce qu'ils ne contiennent pas garde sa valeur actuelle. Un fichier de la 4.4.1 reste lisible par la 4.4.0.
- Tests instrumentés de bout en bout : export puis import comparés champ par champ, export sur un fichier plus long, import en échec, ancien fichier, fichier abîmé.

---

## v4.4.0 — 25 October 2026

### Added — records par répétitions

- **Fiche exercice, carte « Records »** : le 1RM estimé (formule d'Epley, séries de 12 répétitions ou moins, arrondi au demi-kilo) et la meilleure charge pour chaque nombre de répétitions. Seuls les records utiles sont montrés : une charge battue ou égalée par une série plus longue disparaît (20 kg × 8 n'apprend rien après 24 kg × 10). Exercices en répétitions × charge seulement ; une phrase TalkBack par ligne. Calculé à partir des séries déjà enregistrées, sans changement de schéma ; règles testées (JVM).

### Fixed — programme actif

- Une sauvegarde qui marquait plusieurs programmes actifs les restaurait tels quels ; seul le premier reste actif, comme lorsqu'on en active un dans l'app. Test instrumenté.

---

## v4.3.5 — 25 October 2026

### Changed — démarrage plus rapide

- **Baseline profile** : le parcours de chaque ouverture (Aujourd'hui qui défile, onglets Sport et Calendrier) est précompilé à l'installation au lieu d'être interprété au premier lancement. Module `:baselineprofile` (générateur et mesure du démarrage à froid), `profileinstaller` dans l'app. Sur émulateur, démarrage à froid médian 1 116 → 1 018 ms (−9 %).
- La génération ne tourne jamais pendant `assembleRelease` : elle installe et désinstalle l'app sur tous les appareils branchés. Elle se lance à part, émulateur seul : `ANDROID_SERIAL=emulator-5554 ./gradlew :app:generateBaselineProfile`.

---

## v4.3.4 — 25 October 2026

### Fixed — programmes à jour

- La liste des programmes (onglet Programmes, calendrier, rappels, Aujourd'hui) n'écoutait que la table des programmes : renommer une séance ou changer ses exercices laissait l'ancien nom et l'ancien nombre d'exercices affichés. Séances et programmes se construisent désormais à partir d'une requête par table (au lieu d'une ou deux par élément) et se mettent à jour à chaque modification. Test instrumenté.

---

## v4.3.3 — 25 October 2026

Défauts relevés à la relecture de la refonte (Low).

### Fixed — lecture et retours

- **TalkBack accorde les unités** : « glucides 1 gramme », « 1 kilocalorie » (singulier sous 2, selon les règles de la langue du téléphone) dans les aliments, l'historique, les repas, les favoris et la répartition des macros.
- **Enregistrement visible** : le bouton des aliments personnalisés et des objectifs affiche « Enregistrement… » pendant la sauvegarde, comme le poids.

### Changed — textes centralisés

- « Aujourd'hui / Hier » : une seule fonction (`dayLabel`) au lieu de sept copies, chaque écran garde son format de date.
- « il y a 12 min » (séance en cours) passe dans les ressources : plus aucun texte d'interface dans le code.

---

## v4.3.2 — 25 October 2026

### Fixed — téléphones à pages mémoire de 16 Ko

- CameraX passe de 1.3.4 à 1.4.2 : sa bibliothèque native de traitement d'image était alignée sur 4 Ko, ce qui faisait afficher par Android un avertissement de compatibilité au lancement et tourner l'app en mode de compatibilité sur les appareils à pages de 16 Ko. Toutes les bibliothèques 64 bits sont désormais alignées sur 16 Ko. Scanner vérifié sur émulateur (viseur, autorisation caméra).

---

## v4.3.1 — 25 October 2026

Correctifs relevés en recette sur la build release, avec une vraie sauvegarde importée.

### Fixed — après une pause

- **Historique nutritionnel** : quand le dernier repas datait de plus de 30 jours (pause, ou sauvegarde restaurée), l'écran affichait « Aucun historique — Enregistrez vos repas » et il fallait toucher plusieurs fois « Charger plus » pour retrouver ses journées. La fenêtre s'ouvre désormais sur les 30 jours qui finissent au dernier repas.
- **Calendrier** : sans aucun repas sur les 7 derniers jours, la moyenne calorique affichait « 0 / 1 900 kcal », comme une journée à jeun ; elle laisse place à « Aucun repas enregistré sur la période ».

---

## v4.3.0 — 25 October 2026

Fin du jalon R1 de la refonte « Graduation » : les deux graphiques Sport qui n'étaient que restylés passent sur la brique commune `MeSeriesChart`, comme le bilan et le poids.

### Changed — graphiques Sport

- **Progression d'un exercice** (fiche exercice) : ligne de la charge maximale par séance, abscisse datée, repères min et max, dernière valeur étiquetée, première et dernière date sous l'axe. Curseur au doigt, aux flèches et réglable par TalkBack (« 19 août, 22 kilogrammes »).
- **Volume hebdomadaire** (historique) : barres sur huit semaines consécutives ; une semaine sans séance est une barre à zéro, elle n'est plus retirée de l'axe (les semaines restantes paraissaient contiguës). Repère au maximum, première et dernière semaine sous l'axe, lecture « Semaine du 24 août, 2 943 kilogrammes ».

### Fixed — étiquette de fin des courbes

- L'étiquette de la dernière valeur était barrée par le filet du curseur, et par la ligne quand la courbe finit en chute : elle se place à gauche du point, à sa hauteur quand la courbe descend (poids, progression).

---

## v4.2.0 — 25 October 2026

Jalon R2 de la refonte « Graduation » : les quatre moments de la planche validée le 13 octobre 2026. Déclenchés par un événement, jamais en boucle ; un toucher les fige sur leur état final ; en ambiance Sobre ou avec « Supprimer les animations », la valeur finale s'affiche directement.

### Added — moments

- **Aliment ajouté** : au retour sur Aujourd'hui, l'aiguille pèse l'ajout de l'ancienne valeur à la nouvelle (elle repartait de la nouvelle valeur), les graduations franchies passent à l'encre, vibration courte. Aucune annonce automatique.
- **Objectif du jour atteint** : quand les calories entrent dans la zone 90–105 %, une fois par jour, l'aiguille se pose puis un balayage allume les graduations en vert jusqu'à elle ; vibration de confirmation ; TalkBack lit « Objectif du jour atteint » par le nœud de statut. Les graduations restent allumées tant que la journée est dans la zone.
- **Série validée et repos** : coup de tampon et vibration courte à la validation, vibration de confirmation à la fin naturelle du repos (pas quand on le passe). TalkBack : « Série 3 validée. Repos, 90 secondes » au début, « Repos terminé » à la fin, rien entre les deux.
- **Séance terminée** : le titre monte lettre à lettre, le volume est compté, les règles des exercices se remplissent l'une après l'autre, une vibration de confirmation. Joué une seule fois (pas après une rotation).

---

## v4.1.1 — 25 October 2026

Correctif relevé pendant la recette sur téléphone.

### Fixed — rappels intelligents

- Le rappel quotidien se replanifiait en remplaçant sa propre tâche, ce qui l'annulait en cours d'exécution : seul le rappel « journal » partait, jamais ceux d'inactivité ni d'hydratation (depuis la v3.18.0). La replanification se fait désormais à la suite de la tâche en cours. Vérifié sur téléphone : les trois rappels partent et l'exécution du lendemain est planifiée.

---

## v4.1.0 — 25 October 2026

Suite de l'audit technique du 25 octobre 2026 : schéma 18, activités typées, filtres alimentaires rebranchés, séance active plus sobre, règles métier centralisées, release optimisée par R8. La refonte « Moments » passe en v4.2.0.

### Added — activités typées

- **Activité libre** : choix parmi 10 types (escalade, randonnée, natation, course, vélo, football, yoga, boxe, tennis, ski). La dépense est estimée (MET × poids du profil × durée), affichée dans la boîte et dans l'historique (« ≈ 788 kcal »), et n'est jamais ajoutée au budget du jour. Elle est figée à l'enregistrement et sauvegardée.

### Changed — données (schéma 18, migration testée)

- **Un seul créneau par repas et par jour** : les créneaux en double (possibles avant) sont fusionnés par la migration et à la restauration d'une ancienne sauvegarde.
- **Index** sur les dates de séance, l'exercice des séances passées et les pesées.
- **Niveau et type d'exercice** stockés en codes stables au lieu des libellés français (prérequis d'une traduction).
- **Filtres alimentaires** (sans porc, sans alcool, végétarien, végan) de nouveau appliqués aux résultats de recherche ; ils ne faisaient plus rien depuis la v3.18.0.
- **OpenFoodFacts** : un produit indiqué seulement en kJ n'arrive plus à 0 kcal, la portion est pré-remplie, le code-barres est validé.
- **Release optimisée par R8** : APK de 37 à 25 Mo.

### Fixed — justesse et sobriété

- La **note d'une activité libre** est enfin enregistrée.
- **Objectifs** : un champ vide ou invalide n'enregistre plus 2000 kcal par défaut, le bouton reste inactif.
- **Aujourd'hui, Calendrier et Bilan** suivent le changement de jour au lieu de garder la date d'ouverture.
- **Séance active** : le brouillon n'est plus écrit à chaque seconde, et le minuteur ne redessine plus la liste des séries.
- **Historique des séances** chargé en trois requêtes au lieu d'une par exercice et par séance.
- Les **messages d'erreur** sont en français correct au lieu du message technique de l'exception.

### Changed — code

- Seuils de la zone d'objectif, objectifs par défaut, eau, volume et séance du jour définis une seule fois et testés. Textes des notifications, du bilan et des erreurs dans les ressources ; le garde-fou des textes en dur couvre aussi les ViewModels et les workers. ViewModels sortis des fichiers d'écran. Dépendance `datastore-preferences` retirée. Seeder transactionnel. Routes de navigation déclarées une fois.
- Tests : 21 instrumentés (dont migration 17→18 et restauration), 48 JVM.

---

## v4.0.2 — 25 October 2026

Premier lot de l'audit technique du 25 octobre 2026 (`docs/TECHNICAL_AUDIT.md`) : corrections de pertes de données et de saisie, sans changement de schéma ni de calcul métier.

### Fixed — données préservées

- **Séances et programmes** : modifier une séance ne la retire plus des programmes qui l'utilisent. L'enregistrement remplaçait la ligne (suppression puis réinsertion), ce qui effaçait en cascade ses liens de programme ; il met désormais la ligne à jour (`@Upsert`). Même correction pour les programmes et les repas favoris.
- **Sauvegarde** : les aliments perso archivés sont exportés, une sauvegarde qui en contenait ne pouvait pas être restaurée. Les exercices sont retrouvés par leur identifiant de catalogue à la restauration sur un autre téléphone (leurs numéros dépendent de l'historique d'installation) ; un exercice introuvable donne un message clair au lieu d'une erreur de contrainte.
- **Écritures atomiques** : création de séance, programmes (enregistrement, activation, liaison d'une séance), ajout d'aliment à un repas, application d'un repas favori, eau et suppression groupée d'aliments passent en transaction.
- Un type de repas inconnu (sauvegarde modifiée à la main) est ignoré au lieu de faire planter l'écran du jour.

### Fixed — saisie et affichage

- **Virgule décimale** acceptée partout : « 82,5 » en séance enregistrait 0 kg ; « 12,5 » g dans la feuille de quantité n'ajoutait rien ; « 75,5 » kg dans le profil retombait sur 75 kg par défaut. Un seul analyseur partagé (`parseDecimal`).
- **Reprise d'une séance interrompue** : gainage et cardio gardent leur suivi en durée (le brouillon ne mémorisait pas le mode de suivi).
- **Courbe de progression d'un exercice** : affiche les 20 dernières séances, et non les 20 plus anciennes.
- Ajout d'un aliment depuis l'éditeur de repas favoris : la date vide retombe sur aujourd'hui.

### Added — tests

- **Tests de migration Room** (`MigrationTestHelper`) : chaque étape 13→17 validée contre son schéma exporté, et données utilisateur conservées jusqu'à la v17. Les versions 7 à 12 n'ont pas de schéma exporté et restent hors test.
- Tests instrumentés : séance modifiée toujours liée à son programme, progression (20 dernières séances), export des aliments archivés. Tests JVM : analyse décimale, brouillon de séance (mode de suivi, compatibilité des anciens brouillons). Fixture de `FoodDaoTest` corrigée (`nameNormalized` manquant, le test de recherche échouait).

---

## v4.0.1 — 13 October 2026

Icône redessinée dans la grammaire commune aux applis de l'auteur (Brut, Dromos, Topo) et README illustré. Aucun calcul métier ni schéma de données modifié.

### Changed — icône vectorielle « anneau des macros »

- **Source unique** `design/icon/kalos-icon.svg` : le K dessiné à la main (même hauteur que les lettres des applis sœurs), la règle graduée verte en trait d'accent, et autour un **anneau des macros** en trois arcs (protéines violet, glucides ambre, lipides rose, couleurs de l'appli).
- Icône adaptative entièrement vectorielle (fond avec l'anneau, premier plan K + règle) et **icône à thème** Android 13+ (monochrome) ; l'écran de lancement reprend l'icône complète.
- Retrait du PNG 512 px et des mipmaps PNG hérités, inutiles depuis Android 8 (minSdk 26).

### Added — README illustré

- En-tête centré avec l'icône, accroche et quatre captures (Aujourd'hui, historique Sport, calendrier, bilan) prises sur émulateur avec un profil de démonstration (`design/screenshots/`).

---

## v4.0.0 — 13 October 2026

Refonte graphique « Graduation » : Kalos quitte l'allure Material par défaut. Tout ce que l'appli compte se mesure (kcal, grammes, millilitres, kilos, secondes) ; son langage visuel devient celui de l'instrument de mesure : règles graduées, aiguille qui se pose, cadran à la place de l'anneau, repas en tickets de pesée. Planche validée avant le code. Aucun calcul métier ni schéma de données modifié.

### Added — système visuel maison

- **Polices embarquées** (licence OFL, hors-ligne) : Big Shoulders Display pour les titres, Hanken Grotesk pour le texte, Martian Mono pour les chiffres (chasse fixe : kcal, grammes et chronos ne « dansent » plus). Licences dans l'appli (`assets/licenses`).
- **Trois palettes** en clair et en sombre : Jade (par défaut), Encre, Océan. La luminosité (Système / Clair / Sombre) se choisit à part.
- **Couleurs des nutriments** identiques dans toutes les palettes et distinctes pour les daltoniens (protéines violet, glucides ambre, lipides rose, eau cyan) ; états « objectif atteint » et « au-dessus » toujours accompagnés d'un libellé.
- **Réglages « Ambiance »** (Expressive / Sobre) **et « Vibrations »** dans Apparence. Le réglage Android « Supprimer les animations » est toujours respecté, relu à chaque retour dans l'appli.
- **Briques maison** : cadran et règles graduées, tickets de pesée, en-têtes d'affiche, étiquettes d'instrument, boutons à pression, puces de valeur, barre de navigation soulignée d'une graduation, graphiques à curseur réglable au doigt, au clavier et avec TalkBack.
- **Icône et écran de lancement** : un K d'affiche posé sur une règle graduée.

### Changed — tous les écrans dans le nouveau langage

- **« Aujourd'hui »** remplace l'onglet Nutrition : cadran gradué du jour, règles des macros, eau, repas en tickets, séance du programme prévue aujourd'hui.
- Recherche d'aliment et feuille de quantité (règles « après ajout »), scanner (viseur gradué statique), aliments perso, repas favoris en tickets, historique.
- Sport : séances, programmes, historique, séance en cours (séries en tableau, validation en tampon, repos en cadran qui se vide), récapitulatif, catalogue, éditeurs.
- Calendrier (jauge des calories par jour, pastilles de séance faite ou planifiée), bilan et suivi du poids (graphiques refaits), profil, réglages, notifications.
- **Thèmes 3.x** : Pastel, Berry, Aurora, Aqua et Sunset sont retirés ; Monochrome devient Encre, Océan est redessiné. Le thème choisi est converti automatiquement au premier lancement (une palette retirée devient Jade en gardant sa luminosité).
- Tous les textes de l'interface passent dans `strings.xml`, en français soigné (apostrophes et guillemets typographiques, espaces insécables, pluriels).
- Accessibilité : chaque mesure est lue en une phrase par TalkBack (« Protéines, 82 sur 140 grammes »), titres en un seul nœud, états des interrupteurs et choix annoncés, cibles de 48 dp, textes qui se réduisent au lieu d'être rognés à la police système 200 % et sur écran étroit.

### Removed

- Écrans d'onboarding jamais branchés à la navigation (code mort) ; dépendance Vico jamais utilisée ; anciens composants (anneau de calories, barres de macros).

### Fixed

- Le titre de chaque écran ne descend plus de la hauteur d'une barre d'état ; le contenu ne passe plus sous l'heure en défilant.
- Le calendrier utilise l'objectif calorique par défaut tant qu'aucun n'est enregistré, comme l'écran Aujourd'hui.
- La version affichée dans les réglages est lue dans l'appli installée (elle affichait une version figée).
- `versionName` / `versionCode` alignés sur le CHANGELOG (4.0.0 / 40000).
- Lint : annotation `@OptIn` de CameraX dans le scanner, BOM littéral dans le chargement des données de démarrage.

### Tests

- Contrastes WCAG (texte 7:1, accents 4,5:1, graphiques 3:1) et daltonisme (protan, deutan, ΔE OKLab ≥ 8) de chaque palette en clair et en sombre ; registre des palettes ; migration des thèmes 3.x ; niveau de mouvement ; aucun texte d'interface codé en dur.
- `CalculateMacroGoalsUseCaseTest` vérifie le ratio de protéines propre à chaque objectif (il attendait encore 2 g/kg, antérieur à la transparence des macros ; le calcul n'est pas modifié).

---

## v3.26.2 — 6 July 2026

### Fixed — feuille de quantité qui ne se rouvrait plus

- Depuis la recherche d'aliment, après plusieurs ouvertures/fermetures, la feuille de saisie de quantité (bottom sheet) finissait par ne plus s'ouvrir — il fallait quitter l'écran et revenir. Cause : le `ModalBottomSheet` réutilisait un état hoisté qui restait bloqué sur « caché ». Corrigé en créant un état neuf à chaque ouverture (`rememberModalBottomSheetState` déplacé dans le bloc conditionnel).

---

## v3.26.1 — 4 July 2026

### Changed — build signé (release)

- Première release **signée avec une clé de release dédiée** (au lieu de la clé de debug). Config de signature dans `app/build.gradle.kts`, lisant `keystore.properties` (racine du dépôt, git-ignoré, jamais commité) ; repli sur la signature debug si le fichier est absent (clone/CI).
- R8/minification laissés désactivés pour cette première release afin de garantir un build fonctionnel ; règles proguard (sérialisation, enums) préparées pour un futur passage à R8.
- **Note d'installation** : la signature change par rapport aux versions précédentes (debug) → il faut **désinstaller l'ancienne version de Kalos** avant d'installer celle-ci. Les mises à jour ultérieures s'installeront normalement.

---

## v3.26.0 — 4 July 2026

### Added — trois thèmes de plus

Trois nouvelles palettes dans Paramètres > Apparence, toutes sombres :

- **Aqua** — turquoise et cyan sur fond quasi-noir, énergie aquatique.
- **Océan** — bleu marine profond avec accents sable et pêche (Ocean Breeze).
- **Sunset** — bleu crépuscule avec corail, bronze et lavande (Ocean Sunset).

La palette « Black & Gold » proposée n'a pas été retenue car trop proche de Monochrome (sombre + accent doré). Total : 9 thèmes.

---

## v3.25.1 — 4 July 2026

### Changed — écran Apparence dédié

- Le choix du thème quitte la liste des Paramètres pour un **écran « Apparence » dédié** (Paramètres > Apparence, qui rappelle le thème actif en sous-titre). Chaque thème y est présenté sur sa propre ligne avec un **aperçu de trois couleurs** (primaire, secondaire, surface) et un bouton radio. Plus lisible que la rangée de chips, et les Paramètres sont allégés.

---

## v3.25.0 — 4 July 2026

### Added — thèmes de couleur

En plus d'Émeraude (Système / Clair / Sombre), quatre palettes complètes au choix dans Paramètres > Apparence :

- **Pastel** (clair) — lavande, rose bonbon, bleus doux.
- **Berry** (sombre) — velours berry, blush, apricot.
- **Aurora** (sombre) — violets profonds vers le noir, lavande, neige.
- **Monochrome** (sombre) — gris graphite et ivoire avec accent doré.

Chaque thème est un jeu de couleurs Material 3 complet appliqué à toute l'app. Le sélecteur affiche une pastille de couleur par thème. La contrainte de contraste des barres système et le fond de démarrage suivent le thème choisi. Choix persisté, appliqué en direct. Les couleurs de macros (protéines/glucides/lipides) restent fixes (sémantiques).

---

## v3.24.1 — 4 July 2026

### Changed — bulle « séance en cours »

- On peut désormais **retirer une séance en cours à tout moment** : l'action de suppression est toujours proposée (avant, seulement pour une séance périmée >24h). Confirmation conservée.
- **Bulle allégée** : l'action de suppression est passée d'un bouton texte « Abandonner » à une **icône corbeille** (comme sur les cartes de séance). Ça libère de la largeur, évite le texte qui se chevauchait, et les lignes (« Séance en cours · … », « 6 exercices · il y a 13 h ») tiennent proprement sur une ligne. La carte reste entièrement cliquable pour reprendre.

---

## v3.24.0 — 4 July 2026

### Changed — saisie des valeurs (sélection au focus, partout)

Le comportement « sélectionne toute la valeur quand on tape dans le champ » (introduit sur les séries/répétitions en séance, pour éviter les fausses manips) est désormais **généralisé à tous les champs de saisie numérique** : quantités et portions d'aliments, grammages des repas favoris, poids corporel, objectifs caloriques/macros, âge/taille/poids (profil et onboarding), macros des aliments personnalisés, séries/répétitions du builder, durée d'une activité libre.

- Nouveau composant partagé `KalosNumberField` (API `String`, sélection au focus gérée en interne via `TextFieldValue`). Un clic sur une valeur existante la sélectionne en entier — plus de curseur qui se pose au milieu et de chiffres accolés par erreur.

---

## v3.23.0 — 4 July 2026

### Added — callisthénie / street workout & activités libres

Suite à l'audit « callisthénie + autres sports ».

- **Pack callisthénie (11 exercices)** : Rowing inversé (Australian pull-up), Handstand (ATR), Handstand push-up (HSPU), Front lever (+ variante groupée tuck), Back lever, Planche (lever), Planche groupée (tuck), Human flag (drapeau), Pompes diamant, Squat (poids du corps). Holds isométriques en mode durée ; le reste en répétitions. Ajoutés via le seed (aucune migration ; propagés aux installations existantes). « Planche (lever) » nommé pour le distinguer du gainage « Planche ».
- **Activité libre** : nouvel enregistrement léger pour les sports « sans détail » (escalade, randonnée, natation, foot…). Icône dédiée sur l'écran Sport → nom (avec suggestions rapides) + durée + date + note. Stocké comme une séance sans exercice, compté dans l'historique et le calendrier. La carte d'historique n'affiche plus « 0 exercice » pour ces entrées.

---

## v3.22.1 — 4 July 2026

### Fixed — polish de clôture de la revue

- **Fond de lancement** : plus de bref flash sombre entre le splash et l'interface quand le thème clair est actif. Le fond de fenêtre est aligné sur le thème résolu (préférence lue au démarrage ; le splash de marque reste inchangé).
- **Notifications** : log explicite lorsque la permission `POST_NOTIFICATIONS` est refusée (diagnostic plus clair d'une notification non affichée).

Clôture de la revue générale du 3-4 July 2026. Reste optionnel : pagination de l'historique des séances (voir `docs/ROADMAP.md`).

---

## v3.22.0 — 4 July 2026

### Performance — index base de données

Cinquième lot de la revue générale.

- **Index sur `meal_entry.date`** (migration 16 -> 17) : accélère toutes les requêtes par date (vue du jour, historique, résumés journaliers, détection du premier jour) au lieu d'un balayage de table. Gain croissant avec l'accumulation de données.

Périmètre volontairement restreint : le champ `variant` + regroupement des variantes dans le catalogue, envisagé pour ce lot, a été écarté (sur-ingénierie — un regroupement fiable exigerait un modèle parent/enfant curé sur ~150 exercices ; le nommage « Exercice (attache) » de la v3.19.0 + la recherche couvrent déjà l'usage). Voir `docs/ROADMAP.md`.

---

## v3.21.0 — 3 July 2026

### Changed — historique nutritionnel paginé

Quatrième lot de la revue générale.

- L'historique nutritionnel était figé à 60 jours : au-delà, les jours plus anciens n'étaient plus consultables. Il charge désormais 30 jours puis un bouton « Charger plus » élargit la fenêtre par tranches de 30 jours, jusqu'au premier jour enregistré (bouton masqué ensuite). Nouvelle requête `getEarliestMealDate` pour savoir quand il n'y a plus rien à charger.
- L'historique des séances reste sur le chargement complet (le graphe de volume dépend de l'ensemble) ; son N+1 a déjà été corrigé en v3.19.0.

---

## v3.20.0 — 3 July 2026

### Added — thème clair et choix du thème

Troisième lot de la revue générale. L'app n'était qu'en thème sombre.

- **Thème clair** complet, même identité de marque (vert émeraude, accents orange), adapté aux surfaces claires.
- **Sélecteur de thème** dans Paramètres > Apparence : Système / Clair / Sombre. « Système » suit le réglage de l'appareil.
- Préférence persistée (`ThemePreferenceStore`) et appliquée en direct sans redémarrage.
- Contraste des icônes de barre système (statut / navigation) aligné sur le thème résolu.
- Toute l'UI reposant déjà sur les tokens Material 3, le basculement s'applique à l'ensemble des écrans.

---

## v3.19.0 — 3 July 2026

### Added — variantes d'exercices

Deuxième lot de la revue générale. Distinction des variantes d'attache d'un même exercice, chacune avec sa propre progression/PR.

- Nouvelles variantes câble : **Extension triceps (barre)** (poussée à la barre droite/V, complément de la corde) et **Tirage poitrine prise serrée (supination)**.
- Convention de nommage « Exercice (attache) » homogénéisée sur la famille triceps (ex. « Extension triceps corde » -> « Extension triceps (corde) »).
- Nouvelle phase du seeder différentiel (Phase 5) : les renommages d'exercices du seed se propagent désormais aux installations existantes (par `seedId`, `nameNormalized` inclus pour la recherche). Les exercices personnalisés ne sont jamais touchés. `SEED_EXERCISES_VERSION` 4 -> 5.

### Performance

- **Fin du N+1 sur le chargement des séances/templates** : `WorkoutRepositoryImpl` résout les exercices en une requête groupée (`exerciseDao.getByIds`) au lieu d'une par exercice (`buildLog`, `getTemplates`, `getTemplate`). L'historique muscu ne déclenche plus des dizaines de requêtes à l'ouverture. Aucun changement de schéma.

---

## v3.18.0 — 3 July 2026

### Fixed — notifications

Premier lot de la revue générale du 3 July 2026 (voir `docs/TECHNICAL_AUDIT.md`).

- **Le tap ouvre enfin l'app** : les notifications embarquaient aucun `PendingIntent`. Elles ouvrent désormais l'app, avec deep-link vers l'écran pertinent (rappel nutrition -> Nutrition, rappel séance -> Séances, hydratation -> Nutrition).
- **Heure de rappel respectée** : le rappel intelligent passait par un `PeriodicWorkRequest` qui dérivait (Doze/batching) et tombait souvent en matinée quelle que soit l'heure choisie. Remplacé par un `OneTimeWorkRequest` auto-replanifié chaque jour à l'heure configurée. Effet de bord positif : la vérification « aucun repas enregistré aujourd'hui » se déclenche le soir (pertinent) et non le matin (faux positif systématique).
- **Robustesse** : replanification au lancement de l'app en filet de sécurité si la chaîne a été interrompue.

### Removed — suggestions nutrition

- Retrait de la carte « Suggestions » du journal nutritionnel (peu utilisée). Suppression de `SuggestFoodsUseCase` et `FoodTagger`.
- Bonus performance : le journal nutritionnel ne charge plus toute la table d'aliments à chaque changement de date (elle n'était combinée que pour alimenter les suggestions).

---

## v3.17.0 — 3 July 2026

### Added — bilan hebdomadaire

Écran de synthèse qui transforme les données déjà loguées en feedback, sur 7 ou 30 jours. Accessible depuis le Profil (« Bilan hebdomadaire »). Aucun changement de base de données (agrégation des données existantes).

- **Nutrition** : moyenne calories/j et protéines/j vs objectif (calories au-dessus de la cible en ambre), nombre de jours dans la cible calorique (90–105 % de l'objectif) et de jours protéines atteintes (≥ objectif), mini-graphe des calories/jour avec ligne d'objectif.
- **Poids** : variation sur la période + rythme en kg/semaine, avec un verdict par rapport à la direction de l'objectif du profil (en ligne / stagnation / direction opposée / stable). État vide propre si moins de deux pesées sur la période.
- **Entraînement** : séances de la semaine vs cible du programme actif, total sur la période, barres des séances/semaine sur 4 semaines.
- **À retenir** : phrase de synthèse qualitative choisie parmi plusieurs variantes selon la situation (nutrition/entraînement/poids) — stable pour un bilan donné, variée d'une période à l'autre — accompagnée des chiffres clés mis en avant en pastilles (jours dans la cible, protéines/j, séances, variation de poids). Règles simples, pas d'IA.
- Sélecteur de période 7 jours / 30 jours.

---

## v3.16.0 — 3 July 2026

### Added — repas favoris (meal templates)

Enregistrer un repas récurrent (ex. salade de thon) et le réappliquer en un tap. Livré en deux phases : données + sauvegarde (Phase A), puis interface (Phase B).

- **Base de données** : nouvelles tables `meal_template` et `meal_template_item` (migration 15 → 16, schema v16). L'aliment référencé par un favori est protégé de la suppression définitive (FK RESTRICT + archivage), comme pour l'historique.
- **Enregistrer comme favori** : depuis un repas déjà rempli, menu (⋮) → « Enregistrer comme favori », puis nommer. Les aliments en double sont fusionnés (grammages additionnés).
- **Appliquer un favori** : menu (⋮) d'un repas → « Ajouter un repas favori » → choix dans la liste. Les aliments sont **ajoutés** au repas (jamais de remplacement) sur la date affichée.
- **Gérer les favoris** : écran dédié (menu ⋮ de l'écran Nutrition → « Gérer les repas favoris ») listant chaque favori (kcal + aliments + grammages) avec suppression. Supprimer un favori n'affecte pas les repas déjà journalisés.
- **Détail et édition d'un favori** : taper un favori ouvre l'éditeur — renommer, ajuster le grammage de chaque aliment, retirer un aliment, en ajouter un via le sélecteur d'aliments (recherche/scan réutilisés en mode « choisir »). Bouton + pour créer un favori de zéro. Éditer un favori ne modifie jamais les repas déjà journalisés.
- **Sauvegarde / restauration** : les favoris sont inclus dans l'export/import JSON (remappage des IDs d'aliments personnalisés, ordre de purge FK-safe).

---

## v3.15.0 — 5 June 2026

### Added — indice de satiété / volume eating

Clôture de la piste "densité / volume eating" (`docs/ROADMAP.md`). Aide à repérer les aliments rassasiants pour peu de calories. Aucun changement de base de données (calcul depuis `kcalPer100g` + protéines + fibres).

- **Indice de satiété "rassasiant par calorie"** : règle transparente combinant densité énergétique (dominante) et macros rassasiantes (protéines + fibres), plutôt qu'un score opaque.
  - **Peu rassasiant** (ambre) : forte densité > 350 kcal/100 g (oléagineux, fromage, huiles) — dense par calorie même si nutritif
  - **Rassasiant** (vert) : faible densité < 150, ou densité modérée mais riche en protéines+fibres (≥ 12 g/100 g) — poulet, lentilles, légumes
  - **Modéré** sinon
- **Recherche / favoris / récents** : préfixe coloré "Rassasiant" / "Peu rassasiant" sur chaque aliment (les modérés restent neutres, pas de surcharge).
- **Feuille de portion** : indicateur "Rassasiant · 52 kcal/100 g" avec pastille colorée + les kcal/100 g bruts affichés, pour que le label ne trompe jamais seul.
- **Tri "Volume eating"** : chip dans la recherche/filtre qui classe les résultats du moins au plus dense — idéal pour trouver l'option la plus légère d'une catégorie.
- Jamais de rouge : signal positif (trouver du volume), pas culpabilisant — cohérent avec la logique vert→ambre du dépassement d'objectif.

Volets écartés (faible valeur) : comparaison vs moyenne de catégorie, densité moyenne journalière. Suggestions intelligentes à faible densité : possibles plus tard si l'usage le demande.

---

## v3.14.0 — 5 June 2026

### Added — scanner de code-barres alimentaire

Ajout d'un aliment par scan du code-barres. Implémenté en 3 phases (voir `docs/SCANNER_AUDIT.md`), livrées ensemble.

- **Écran de scan** : caméra (CameraX) + décodage ML Kit embarqué (modèle bundlé, pas de dépendance Google Play Services). Formats retail : EAN-13/8, UPC-A/E. Permission caméra demandée à l'usage, avec écran de repli si refusée.
- **Point d'entrée** : icône scan dans la barre de la recherche d'aliments.
- **Résolution en cascade, dégradable** :
  1. **Cache local** — code-barres déjà connu → ouvre directement la feuille de portion (instantané, offline).
  2. **OpenFoodFacts** — inconnu localement → interrogation en ligne ; si trouvé, ouvre "Nouvel aliment" **pré-rempli** (nom + macros) pour validation avant enregistrement (les données OFF sont communautaires).
  3. **Repli** — produit introuvable ou hors-ligne → création manuelle avec le code-barres pré-rempli.
- Tout produit enregistré est **mis en cache** avec son code-barres → un re-scan est instantané et offline.
- **Offline-first préservé** : le réseau n'est utilisé qu'en résolution opportuniste, jamais sur le chemin critique. Échec réseau → repli manuel silencieux.

### Migration / permissions / dépendances
- DB v14 → v15 : `ALTER TABLE food ADD COLUMN barcode TEXT` (nullable, migration triviale)
- Permissions ajoutées : `CAMERA` (feature optionnelle — l'app s'installe sur device sans caméra), `INTERNET` (première permission réseau de l'app, pour OpenFoodFacts uniquement)
- Dépendances : CameraX 1.3.4 + ML Kit barcode 17.3.0 (~+3-4 Mo d'APK, modèle bundlé). Résolution OpenFoodFacts via `HttpURLConnection` + kotlinx.serialization, sans lib réseau supplémentaire.
- `FoodBackup.barcode` ajouté (default null → compat backups existants)

---

## v3.13.0 — 4 June 2026

### Fixed — remplacement d'exercice débloqué
- Un exercice déjà remplacé (ou ajouté hors programme) ne proposait plus les boutons "Remplacer" / "Passer" — après un misclick sur le mauvais exercice de remplacement, il devenait impossible de le re-remplacer. Pire, après un kill de l'app, l'`originalTemplateExercise` (non persisté dans le draft) était perdu, faisant disparaître aussi "Annuler le remplacement" : l'exercice était totalement gelé.
- Les actions "Remplacer" et "Passer" sont désormais **toujours disponibles** quel que soit le statut de l'exercice (PLANNED / REPLACED / ADDED). La ligne de contexte ("Remplace : X" + "Annuler", ou "Hors programme") reste affichée au-dessus. Correctif purement UI — la logique de remplacement du ViewModel enchaînait déjà correctement les remplacements successifs.

### Added — historique récent en séance
- Sous le repère de charge (PR · Dernière séance), une ligne compacte affiche le détail des séries de la dernière séance pour l'exercice en cours : "Dernière fois : 10×6,8 · 10×11,3 · 9×15,8 · 7×15,8"
- Une seule ligne, texte atténué, défilement horizontal si longue — aide-mémoire minimaliste pour savoir où l'on en était sans quitter la séance
- Exercices à charge uniquement (comme le repère PR), masqué si pas d'historique
- Technique : `WorkoutLogDao.getLastSessionSets` (mêmes critères de "séance la plus récente" que le top-weight, donc cohérent), `ExerciseReference.lastSessionSets`. Aucune migration.

### Audit
- `docs/SCANNER_AUDIT.md` : audit préparatoire du scan de code-barres (tension offline-first vs feature réseau, options caméra/décodage/résolution, plan en 3 phases). Aucun code — décisions produit en attente.

---

## v3.12.0 — 4 June 2026

Clôture de la revue UX (lot cosmétique restant) + trois corrections de logique produit.

### Added — réordonnancement des exercices dans l'éditeur de séance
- Flèches haut/bas compactes sur chaque carte exercice (`WorkoutBuilderViewModel.moveExercise`) — fini le supprimer/re-ajouter pour réordonner
- L'ordre est persisté à l'enregistrement via `orderIndex` (mécanisme existant, aucun changement de schéma)

### Fixed — durée de séance honnête (idle gap exclu)
- `WorkoutDraft.lastSavedAt` : timestamp du dernier auto-save (cadence ~400 ms pendant l'activité)
- À la reprise d'un draft, l'écart d'inactivité (`now - lastSavedAt`) est exclu de la durée s'il dépasse 5 min — une séance interrompue 19 h n'est plus enregistrée comme une séance de 19 h. Les pauses courtes (repos entre séries, process death bref) restent comptées
- L'obsolescence (bannière + dialog de reprise) est désormais mesurée depuis la dernière activité et non depuis le début de séance — un draft repris puis re-abandonné vieillit correctement
- Drafts antérieurs (`lastSavedAt = 0`) : comportement inchangé (compat)

### Changed — programmes seedés vides retirés
- `seed_programs.json` : PPL et Upper/Lower retirés (coquilles sans séances liées, jamais activables) — seul Full Body 3 jours reste pour les nouveaux installs
- Suppression locale : tout programme **inactif** (seedé ou custom) peut désormais être supprimé depuis sa carte (icône poubelle grise + confirmation) — permet de nettoyer les coquilles héritées sur les installs existants

### Changed — lot cosmétique final de la revue UX
- Hydratation : "Autre" passe en outlined comme les boutons +250/+500/+750 (l'action la moins fréquente n'est plus la plus saillante)
- Stats de séance (résumé + détail historique) : `FlowRow` — sur petit écran, une stat passe à la ligne entière au lieu de couper "615 / kg"
- Carte "Poids corporel" du Profil : chevron trailing (cohérence avec les autres cartes navigantes)
- Avatar Profil : initiale du prénom au lieu de l'icône générique (fallback icône si nom vide)
- Paramètres : suppression du titre de section "Notifications" qui dupliquait le titre de l'item
- Pencil d'édition de série : 11 dp/45 % → 14 dp/60 % (découvrabilité)
- Historique Sport : l'icône copy isolée devient un bouton libellé "Copier l'historique"
- Header Nutrition : l'action copier passe dans un menu ⋮ avec libellé explicite "Copier le résumé du jour" ; l'icône historique (navigation fréquente) reste visible

---

## v3.11.0 — 4 June 2026

Vague 2 de la revue UX — les sujets structurants : états d'obsolescence, dépassement d'objectif, clarification produit.

### Added — gestion de l'obsolescence de la séance en cours (C2 complet)
- Au-delà de 24 h (`ActiveWorkoutStore.EXPIRY_MS`), la bannière passe en ton neutre (`surfaceVariant`) avec le titre "Séance interrompue" au lieu du vert engageant "Séance en cours"
- Nouvelle action "Abandonner" sur la bannière obsolète, avec dialog de confirmation (les séries saisies sont perdues) — `WorkoutViewModel.discardDraft()` → le `draftFlow` réactif retire la bannière instantanément
- Plus de drafts fantômes qui traînent indéfiniment avec une invitation à reprendre

### Added — dépassement d'objectif visible (I1)
- Nouveau token `ColorOverTarget` (orange ambré) : signal de pilotage, jamais rouge punitif
- Barres macros : la valeur consommée passe en orange quand elle dépasse l'objectif (ex. "162" orange dans "162 / 160 g")
- Anneau calories : au-delà de l'objectif, l'anneau passe en orange uni et le centre affiche "+99 kcal" en orange au lieu de "99 restants" en vert

### Changed — programmes sans séances liées (I5 complet)
- Bouton "Activer" désactivé quand un programme n'a aucune séance liée
- Caption explicative sur la carte : pointe vers le flux existant (éditeur de séance → "Rattacher à un programme")

### Added — clarification poids de référence vs dernière pesée (I4)
- Caption sous le TDEE : "Le poids ci-dessus est la référence du calcul — il peut différer de votre dernière pesée"
- Quand l'écart entre poids de référence et dernière pesée atteint 1 kg : bouton "Utiliser ma dernière pesée (X kg)" qui met à jour le poids de référence en un tap
- Le resync respecte la règle existante d'EditProfile : les objectifs nutritionnels ne sont recalculés que s'ils ne sont pas personnalisés (`isCustom == false`) — les macros réglées à la main ne sont jamais écrasées

---

## v3.10.1 — 4 June 2026

Vague de quick wins issue de la revue UX/UI complète (9 écrans). Aucun changement fonctionnel — uniquement qualité perçue, lisibilité et cohérence.

### Fixed
- Écran Programmes : le FAB ne recouvre plus le bouton "Activer" du dernier programme (`contentPadding bottom` 88dp)
- Titre du détail historique : "Séance d'hier" / "Séance d'aujourd'hui" au lieu de "Séance du hier" (élision française correcte)
- Durée écoulée : "il y a 19 h" au lieu de "il y a 19h35" (lisible comme une heure d'horloge) — helper partagé `formatElapsedSince`, appliqué à la bannière séance en cours et au dialog de reprise ; au-delà de 24 h : "il y a X j"
- Profil : séparateur décimal cohérent — "Poids" et "Objectif" suivent désormais la locale (87,0 → "87", 82.5 → "82,5") comme le reste de l'app

### Changed
- Nombres groupés via formatter localisé (`NumberFormat`, locale FR) : "23 673 kg" (volume hebdo), "2 921 kcal/j" (TDEE)
- Chip programmes : "Aucune séance liée" / "1 séance liée" / "N séances liées" au lieu du "N séances" ambigu
- Onglets Sport : onglets inactifs en gris (`onSurfaceVariant`), seul l'onglet actif est en vert — état de sélection enfin lisible
- Icônes destructives (croix du journal nutrition, poubelles de l'éditeur de séance) : grises au lieu de rouges — le rouge est réservé aux confirmations
- Barres macros : objectif inline "162 / 160 g" à droite de la barre, au lieu de "/160g" sur une ligne séparée en dessous (s'applique aussi à l'écran de résultat d'onboarding)
- Champs de saisie séance active : placeholder "0" au lieu de "kg" (redondant avec l'en-tête de colonne)

---

## v3.10.0 — 3 June 2026

### Added — repère de charge en séance
- Pendant une séance active, chaque exercice affiche un repère historique sous le groupe musculaire : **PR (record absolu) + top set de la dernière séance**. Aide-mémoire pour ne pas avoir à fouiller l'historique en plein effort.
- La mention "Dernière séance" est masquée quand elle égale le PR (évite la redondance).
- Affiché uniquement pour les exercices à charge (`REPS_WEIGHT`, `DURATION_WEIGHT`). Les exercices durée pure (cardio, planches) n'ont pas de repère.
- Masqué pour un exercice sans historique (première fois).
- Le repère se met à jour automatiquement si un exercice est ajouté ou remplacé en cours de séance.

### Technique
- `WorkoutLogDao.getLastSessionTopWeight(exerciseId)` : top set complété de la séance terminée la plus récente contenant l'exercice (requête dédiée — ne réutilise pas `getExerciseProgression` dont le `LIMIT 20 ASC` ne garantit pas la séance la plus récente au-delà de 20 séances).
- PR réutilise `getMaxWeight` (sans limite, donc correct).
- `WorkoutRepository.getExerciseReference` + modèle `ExerciseReference(prKg, lastSessionTopKg)`.
- `ActiveWorkoutViewModel` : `exerciseReferences: Map<Long, ExerciseReference>` chargé paresseusement via un collecteur réactif sur l'ensemble des ids d'exercices.
- Les chiffres proviennent des séances terminées uniquement — la séance en cours (draft) n'est pas encore persistée, donc aucune contamination.

---

## v3.9.1 — 3 June 2026

Petite vague UX — deux ajustements pour fluidifier l'usage quotidien.

### Empêcher les doublons d'exercice
- Workout Builder → Catalogue : les exercices déjà présents dans la séance sont **masqués** de la liste. Le mécanisme passe les `exercise.id` exclus via `savedStateHandle["excluded_exercise_ids"]` entre les deux écrans. Le catalogue standalone (depuis la TopAppBar de l'écran Sport) reste sans filtrage.
- Séance active → bottom sheet d'ajout/remplacement : les exercices déjà présents sont rendus **gris pâle avec "Déjà ajouté"**, tap désactivé. Couvre aussi le cas SKIPPED (un exercice passé ne peut pas être réajouté en doublon).

### Bannière "Séance en cours" sur l'écran Sport
- `ActiveWorkoutStore.draftFlow` réactif (`_version: MutableStateFlow` notifié à chaque `save()` / `clear()`).
- `WorkoutViewModel.uiState` combine désormais templates + draft → `DraftBannerState` (templateId, templateName, exerciseCount, startedAt).
- `WorkoutScreen` affiche une carte légère `primaryContainer` au-dessus des onglets : `Séance en cours · [Nom] · N exercices · il y a X min`. Tap (carte ou bouton) → reprise dans `ActiveWorkout`, le dialog "Séance en cours" existant prend le relais.
- Aucun popup automatique : carte non intrusive, présente uniquement si un draft est détecté.

---

## v3.9.0 — 3 June 2026

### Added (Bloc 1 — séance C Full Body + variantes câble manquantes)
- 5 nouveaux exercices seed :
  - `pec-deck-rear-delt-fly` — Pec deck arrière (deltoïde postérieur)
  - `cable-fly-poulie-haute` — Câble fly poulie haute
  - `cable-fly-poulie-basse` — Câble fly poulie basse
  - `oiseau-cable-poulie-haute` — Oiseau câble poulie haute (rear delt cable variant)
  - `leg-press-unilaterale` — Leg press unilatérale
- Programme seed `Full Body — 3 jours` : la 3e séance bascule de "Full Body A" répété à "Full Body C" (impact nouveaux installs uniquement)
- `SEED_EXERCISES_VERSION` 3 → 4 → la phase 2 du seeder différentiel ajoute automatiquement les 5 nouveaux exercices chez tous les utilisateurs existants

### Added (Bloc 2 — exercices time-based)
- Nouveau champ `Exercise.trackingMode` (`ExerciseTrackingMode` enum) : valeurs `REPS_WEIGHT` (défaut, musculation), `DURATION` (cardio + holds isométriques), `DURATION_WEIGHT` (gainage lesté / farmer's walk)
- `SetRow` (séance active) rend désormais des champs conditionnels selon le `trackingMode` de l'exercice :
  - `REPS_WEIGHT` → poids + reps (comportement actuel)
  - `DURATION` → champ unique `mm:ss`
  - `DURATION_WEIGHT` → poids + `mm:ss`
- `EditWorkoutSetDialog` (résumé + historique) adopte la même logique conditionnelle
- Le résumé de séance et le détail historique formattent l'affichage des séries en fonction du `trackingMode` : un set de marche rapide affiche maintenant `25:00` au lieu de `0 × 0.0 kg`
- Pré-existant : `WorkoutLogSetEntity.durationSecs` était déjà dans le schéma — la valeur n'était jamais consommée, c'est désormais le cas

### Migration DB
- v13 → v14 : `ALTER TABLE exercise ADD COLUMN trackingMode TEXT NOT NULL DEFAULT 'REPS_WEIGHT'`
- Phase 4 nouvelle dans `DatabaseSeeder.seedExercisesDifferential()` : aligne le `trackingMode` des rows seed sur les valeurs du JSON courant. Tourne à chaque bump de version. Exercices custom (`seedId IS NULL`) jamais touchés.

### Seed updates (trackingMode populé)
- `DURATION` : `course-a-pied`, `velo-elliptique`, `rameur`, `velo-stationnaire`, `corde-a-sauter`, `ski-erg`, `natation-crawl`, `jumping-jacks`, `marche-rapide`, `mountain-climber`, `sprint-100m`, `assault-bike`, `hiit-tabata`, `planche`, `planche-laterale`, `copenhagen-plank`
- `DURATION_WEIGHT` : `farmer-s-walk`

### Notes
- Le volume total continue d'être calculé sur `reps × weight` — les exercices cardio contribuent 0, comportement attendu (pas de régression)
- Les exercices `DURATION` n'affichent pas de PR pondéral (max weight) — la progression chart par exercice reste basée sur le poids
- Pour les utilisateurs existants : le programme Full Body 3-jours **ne sera pas modifié automatiquement** côté templates. Le template "Full Body C" doit être créé manuellement via Workout Builder
- Backup compatible : `LogSetBackup.durationSecs` existait déjà → aucun changement de format JSON

---

## v3.8.1 — 28 May 2026

Petite vague de nettoyage post-audit — 3 fixes ciblés sur les items moyens restants.

### Performance
- `MealRepositoryImpl.getMealsForDate` : fin du N+1 sur les `food`. Les items étaient résolus 1 par 1 via `foodDao.getById` (15 items = 15 requêtes synchrones par émission du Flow). Désormais un seul `foodDao.getByIds(distinct)` + `Map<Long, FoodEntity>` lookup. Les items sont également groupés par `mealEntryId` une seule fois au lieu de filtrer N fois
- `FoodDao.getByIds(ids)` : nouvelle requête `WHERE id IN (...)`

### Robustesse
- `FoodRepositoryImpl.archiveOrDelete` : encapsulé dans `database.withTransaction { }`. Sans transaction, une `addItemToMeal` concurrente entre `countUsage` et `delete` aurait pu déclencher une violation FK RESTRICT
- `FoodSearchViewModel.addToMeal` : pattern `runCatching` + champ `errorMessage` dans le state, surfacé via snackbar dans `FoodSearchScreen`. Plus de faux succès silencieux si l'écriture échoue

### Fixed
- `FoodSearchViewModel.addedSuccessfully` : flag réinitialisé via `onAddHandled()` après le `popBackStack`. Évite un re-déclenchement de la navigation si l'écran est réutilisé (deep link, back twice, etc.)

---

## v3.8.0 — 28 May 2026

### Changed (atomicité opérations workout)
- `WorkoutRepository.completeWorkout(log, durationSecs)` : nouvelle API transactionnelle pour terminer une séance — insère le log, ses exercices, ses sets, et met à jour `durationSecs` + `totalVolumeKg` dans une seule transaction Room. Rollback automatique en cas d'échec, plus de séances partielles dans l'historique
- `WorkoutRepository.editSet(logId, exerciseId, set)` : upsert d'une série + recalcul du volume total dans la même transaction. Remplace la séquence non-atomique `upsertSet + getLog + finishLog`
- `WorkoutLogDao.getMaxWeights(exerciseIds)` : nouvelle requête batch qui retourne `Map<exerciseId, maxWeight>` en une passe — élimine le N+1 sur `WorkoutLogDetailScreen` (un log avec 15 exercices générait 1+15 requêtes, désormais 1)

### Refactored (déduplication)
- `core/ui/component/EditWorkoutSetDialog.kt` : composable partagé extrait depuis `WorkoutSummaryScreen` et `WorkoutLogDetailScreen` — fin du dialog dupliqué, fin du `Float.toWeightInput()` dupliqué
- Bugfix dans l'un = bugfix partout

### Hardened (Insert REPLACE → ABORT sur parents avec CASCADE)
- `WorkoutLogDao.insertLog` et `insertLogExercise` : `OnConflictStrategy.REPLACE` → `ABORT`. Un appel avec un id non-nul (programming error) lèvera désormais une exception au lieu de CASCADE-supprimer silencieusement tous les enfants
- `MealEntryDao.insertEntry` et `insertItem` : idem
- `WorkoutLogDao.upsertSet` reste en REPLACE (intentionnel pour l'édition de série, pas d'enfants à cascader)

### Fixed (`ActiveWorkoutStore`)
- `load()` : l'exception de désérialisation est désormais loggée (`Log.w("ActiveWorkoutStore", ...)`) au lieu d'être silencieusement avalée — un draft corrompu sera visible dans les bug reports plutôt que perdu sans trace
- `Json { coerceInputValues = true }` ajouté pour tolérer les `null` envoyés sur des champs non-null avec default

---

## v3.7.0 — 28 May 2026

### Changed (robustesse persistance)
- Backup import désormais **atomique** : la séquence "purge + ré-insertion" est encapsulée dans `database.withTransaction { }` — toute exception en cours d'import rollback complètement, les données précédentes sont préservées
- Validation préalable des FK : `BackupImporter.validateReferences` vérifie tous les `foodId` (meal items) et `templateId` (program workouts) **avant** la purge ; en cas d'orphelin, l'import échoue sans toucher à la DB
- `BackupImporter.json` : ajout de `coerceInputValues = true` (tolère les `null` sur des champs non-null avec defaults)
- Migrations Room : retrait de `fallbackToDestructiveMigration()` au profit de `fallbackToDestructiveMigrationOnDowngrade()` — une migration manquante crashera désormais bruyamment au démarrage au lieu de wiper silencieusement les données utilisateur
- `@Database(exportSchema = true)` + KSP `room.schemaLocation = $projectDir/schemas` : les schémas Room sont désormais exportés sous `app/schemas/` (diffables en PR, requis pour MigrationTestHelper)

### Added (backup fidélité)
- `FoodBackup.lastUsedAt` : préserve l'ordre "Récents" après une restauration
- `ProfileBackup.onboardingCompleted` : préserve l'état réel (n'est plus forcé à `true`)
- Les deux champs ont des defaults pour préserver la compat des backups existants

### Fixed (gestion d'erreurs UI)
- `CustomFoodViewModel` : `save()` / `delete()` ne perdent plus silencieusement les erreurs DB — snackbar d'erreur dans `CustomFoodScreen`, l'utilisateur reste sur le formulaire
- `ActiveWorkoutViewModel.finish()` : le draft n'est plus effacé avant la confirmation du write ; si l'enregistrement échoue, le draft est conservé pour permettre le retry, snackbar d'erreur
- `WorkoutSummaryViewModel.saveSetEdit()` et `WorkoutLogDetailViewModel.saveSetEdit()` : pattern `runCatching` + snackbar d'erreur identique
- `errorMessage: String?` ajouté aux `UiState` des 4 ViewModels concernés, `onErrorShown()` pour le reset

### Removed
- `docs/PRODUCT_AUDIT.md` : doc obsolète (figé à v3.2.0, tous les items marqués Done) — remplacé par `docs/TECHNICAL_AUDIT.md` ; un nouvel audit produit sera créé le jour où il y a un besoin réel

---

## v3.6.1 — 27 May 2026

### Fixed
- Crash à l'édition d'un aliment custom déjà utilisé dans la journée : `FoodRepositoryImpl.save` utilisait `@Insert(REPLACE)` qui DELETE+INSERT, violant la FK RESTRICT depuis `meal_entry_item` → désormais `@Update` quand l'id existe, `REPLACE` réservé aux créations
- Édition d'un aliment custom : `isFavorite` et `lastUsedAt` étaient réinitialisés silencieusement à chaque save — désormais préservés via le state du `CustomFoodViewModel`

---

## v3.6.0 — 27 May 2026

### Added
- Historique nutritionnel : bouton de copie dans la TopAppBar — exporte les 14 derniers jours en TSV (Date, Kcal, Protéines, Glucides, Lipides) avec lignes Moyenne et Total, prêt à coller dans un tableur
- Historique sport (vue standalone) : bouton de copie dans la TopAppBar
- Historique sport (onglet) : icône de copie inline au-dessus du chart
- Format sport : résumé lisible humain des 10 dernières séances — date, nom, durée, volume total, puis meilleure série complétée par exercice

### Roadmap
- Note produit ajoutée dans les Deferred : densité calorique & aide au volume eating (signal de densité, tri, indice de satiété, comparaison volume / calories)

---

## v3.5.0 — 27 May 2026

### Added
- Édition d'une série depuis le résumé de séance (`WorkoutSummaryScreen`) : taper sur une série complétée ouvre une dialog de modification reps / poids ; sauvegarde via `upsertSet` + recalcul du volume total (`finishLog`)
- Édition d'une série depuis le détail d'une séance passée (`WorkoutLogDetailScreen`) : même comportement, idem recalcul volume
- Icône crayon discrète (11 dp, 45 % d'opacité) en trailing sur chaque ligne de série cliquable

### Fixed
- Saisie parasites dans les champs reps / poids de `SetRow` : focus sur un champ sélectionne désormais tout le texte (pattern `TextFieldValue` + `onFocusChanged`), ce qui évite le cas « 10 » → taper « 8 » → « 108 »
- Seed exercises : suppression de 2 exercices en double, ajout de 12 variantes manquantes

---

## v3.4.0 — 26 May 2026

### Fixed
- Export : `appVersion` prenait la valeur codée en dur `"1.7.0"` — remplacé par `PackageManager.getPackageInfo().versionName`
- Export : `FoodBackup` ne sauvegardait pas `sugarPer100g` → champ absent à l'import
- Export : `TrainingProgramBackup` ne sauvegardait pas `isCustom` → les programmes personnalisés perdaient leur statut à la restauration

---

## v3.3.0 — 26 May 2026

### Added
- Recherche d'exercices insensible aux accents : colonne `nameNormalized` sur `ExerciseEntity`, remplie via `normalizeForSearch()` (NFKD + strip diacritiques + lowercase + collapse espaces)
- Seeder v3 : backfill `nameNormalized` pour les installations existantes à la mise à jour
- DB version 13, `MIGRATION_12_13` : `ALTER TABLE exercise ADD COLUMN nameNormalized TEXT NOT NULL DEFAULT ''`
- Requêtes de filtre (`ExerciseDao`) portées sur `nameNormalized` ; query normalisée dans `ExerciseCatalogViewModel` et `ExercisePickerViewModel`

### Changed
- Suppression du debounce 300 ms sur la recherche d'exercices : la recherche SQLite locale (< 5 ms) n'en a pas besoin — la frappe est désormais immédiatement reflétée dans les résultats

---

## v3.2.0 — 25 May 2026

### Added
- Migration de seed différentielle pour les exercices : les utilisateurs existants reçoivent désormais les nouveaux exercices ajoutés en base à chaque mise à jour, sans écraser les exercices personnalisés
- Champ `seedId` (slug stable) sur chaque exercice seed dans `seed_exercises.json` et `ExerciseEntity`, avec index UNIQUE partiel (`WHERE seedId IS NOT NULL`) pour ne pas contraindre les exercices custom (`seedId = NULL`)
- `DatabaseSeeder.seedExercisesDifferential()` : phase 1 backfill (attribution du `seedId` aux lignes existantes par correspondance de nom), phase 2 insertion des nouveaux exercices absents de la DB ; version trackée dans `SharedPreferences "kalos_seed"` (`seed_exercises_version = 2`)
- DB version 12, `MIGRATION_11_12` : `ALTER TABLE exercise ADD COLUMN seedId TEXT DEFAULT NULL` + index UNIQUE partiel
- 143 exercices seed avec IDs stables (slugs normalisés, sans accents, sans espaces)

---

## v3.1.0 — 25 May 2026

### Added
- Remplacement d'exercice pendant la séance : bouton "Remplacer" par exercice, bottom sheet de sélection (suggestions par groupe musculaire + recherche), confirmation si des séries ont déjà été saisies
- Passage d'exercice : bouton "Passer" par exercice, l'exercice est logué avec `status = SKIPPED` dans l'historique (sans séries)
- Ajout d'exercice hors-programme : bouton `+` en dehors de la `ScrollableTabRow`, exercice inséré avec `status = ADDED`
- Annulation de remplacement : bouton "Annuler le remplacement" disponible tant que la séance est en mémoire (undo non disponible après kill applicatif)
- Badges de statut dans le détail de séance : "Passé" (gris), "Remplacé" (tertiaire, avec nom de l'exercice d'origine), "Hors programme" (vert), "Planifié" sans badge
- DB version 11, `MIGRATION_10_11` : `ALTER TABLE workout_log_exercise ADD COLUMN status TEXT NOT NULL DEFAULT 'PLANNED'` et `ADD COLUMN replacedExerciseName TEXT NOT NULL DEFAULT ''`
- `ExerciseStatus` enum : `PLANNED`, `SKIPPED`, `REPLACED`, `ADDED`

---

## v3.0.0 — 25 May 2026

### Added
- Écran "Mes aliments" : liste de tous les aliments personnalisés, recherche client-side, accès via icône dans la TopAppBar de la recherche d'aliments
- Suppression d'un aliment personnalisé : hard delete si l'aliment n'a jamais été utilisé dans l'historique, soft-delete (`isArchived = true`) s'il a déjà été référencé — les macros dénormalisées dans l'historique restent intactes
- Détection de doublon à la création : vérification par nom normalisé avant enregistrement, dialog d'avertissement avec option "Créer quand même"
- Badge "Perso" sur chaque `FoodListItem` quand `food.isCustom = true`
- Bouton corbeille dans la TopAppBar de `CustomFoodScreen` (mode édition uniquement), avec dialog de confirmation
- Correction : l'édition d'un aliment personnalisé passe désormais le `foodId` existant — évitait la création d'un doublon en base à chaque save
- DB version 10, `MIGRATION_9_10` : `ALTER TABLE food ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0`

---

## v2.9.1 — 23 May 2026

### Changed
- Descriptions explicatives ajoutées à chaque niveau d'activité (`ActivityLevel`) : exemples concrets sous le label dans l'onboarding (`GoalSetupScreen`) et dans la modification de profil (`EditProfileScreen`)
- Aucun changement sur les multiplicateurs TDEE ni sur les calculs

---

## v2.9.0 — 23 May 2026

### Added
- Filtres avancés dans la recherche d'aliments : chips horizontaux défilables sous la barre de recherche
- Chip "Perso" (toggle) : filtre sur les aliments personnalisés uniquement
- Chips de catégorie (single-select) : chargées dynamiquement depuis la DB via `SELECT DISTINCT category`
- Filtres combinables entre eux et avec la requête texte
- Filtre actif sans texte → affiche le catalogue filtré au lieu de Récents/Favoris

---

## v2.8.0 — 23 May 2026

### Added
- Programmes personnalisés : éditeur complet (`ProgramEditorScreen`) avec nom, description, durée en semaines, et assignation de séances par jour (Lun–Dim) via sélecteur bottom sheet
- FAB "+" sur l'écran Programmes (onglet Sport et écran standalone) pour créer un nouveau programme
- Icône crayon sur les cartes de programmes personnalisés pour accéder à l'édition
- Suppression d'un programme personnalisé depuis l'éditeur (bouton corbeille, confirmation requise)
- `isCustom` ajouté sur la table `training_program` (DB version 9, migration 8→9 non destructive)

---

## v2.7.0 — 23 May 2026

### Added
- Exercices favoris dans le catalogue : icône cœur en trailing sur chaque item (mode standalone uniquement), toggle persisté en base
- Chip "Favoris" en tête des filtres du catalogue, combinable avec les filtres muscle et type
- `isFavorite` column ajoutée sur la table `exercise` (DB version 8)

---

## v2.6.0 — 23 May 2026

### Added
- Volume trend chart dans `WorkoutHistoryScreen` : bar chart Canvas, agrégation hebdomadaire (somme des `totalVolumeKg` par semaine ISO), 8 dernières semaines
- Barres arrondies, 3 lignes de grille, labels de date (d MMM) sur première, dernière et semaine centrale
- Ligne récapitulative : volume total sur la période affichée
- Affiché uniquement si ≥ 2 semaines de données non nulles

---

## v2.5.0 — 23 May 2026

### Added
- Body weight card dans l'écran **Profil** : dernier poids enregistré, date (Aujourd'hui / Hier / d MMM), delta vs entrée précédente avec signe, tap vers Suivi du poids
- Carte absente si aucune pesée enregistrée

### Removed
- `HomeScreen` et `HomeViewModel` supprimés — écran jamais câblé dans la navigation, vestige du plan initial
- Section "Home" retirée de la documentation (les features décrites étaient portées par l'écran mort)

---

## v2.4.0 — 23 May 2026

### Added
- Exercise progression chart in `ExerciseDetailScreen`: Canvas line chart showing max weight per session over the last 20 sessions
- X-axis uses real dates (not session index) — first and last date labeled
- PR badge ("PR : X.X kg") displayed in the card header in green
- Chart appears only from 2 sessions; single session shows a placeholder message; 0 sessions hides the section

---

## v2.3.0 — 23 May 2026

### Added
- Nutrition history: tapping a day in the 60-day list opens the journal for that date
- Dates in the history list are now formatted (Aujourd'hui / Hier / Lundi 19 mai)
- When opened from history: back button in the top bar, history icon hidden
- Journal is editable for past days: add/remove food entries and water intake on any date
- Water goal modification remains today-only; smart suggestions remain today-only
- TopAppBar title shows the date whenever a past day is active (history navigation or arrow navigation from main tab)

---

## v2.2.0 — 23 May 2026

### Added
- Workout history list: cards are now tappable with formatted dates (Aujourd'hui / Hier / d MMM [yyyy])
- Session detail screen (`WorkoutLogDetailScreen`): oriented toward reading past performance
  - Header: session name, full date, duration, total volume, set count
  - Per-exercise cards: name, primary muscle group, completed sets (reps × weight), volume sub-total
  - Personal record: "PR : X.X kg" sourced from `getMaxWeight()` per exercise, displayed inline
- Route `workout/log/{logId}` wired in the navigation graph; distinct from the post-workout summary route

---

## v2.1.2 — 23 May 2026

### Added
- Body weight log (`Profile > Suivi du poids`): entry dialog, 30-day Canvas line chart, recent history list with per-entry delta. Last logged weight surfaced as a subtitle on the Profile navigation card.

### Fixed
- Hydration block in the daily journal now follows the selected date instead of always showing today's data. Viewing a past date displays the water intake logged that day. Quick-add buttons and the edit-goal icon are hidden when browsing history; the progress bar and total remain visible in read-only mode.
- `buildDailySummary` (copy to clipboard) now uses the date-scoped water value, consistent with the rest of the journal.
- Body weight log now enforces one entry per day: logging a second weight on the same day replaces the existing value instead of creating a duplicate row. Button label and dialog title switch to "Mettre à jour" when a today entry already exists.

### Changed
- `WaterRepository` is now injected into `NutritionViewModel` as the single source of truth for the selected date. `WaterViewModel` is no longer instantiated from `NutritionScreen`.

---

## v2.1.1 — 23 May 2026

### Added
- Notifications screen (`Settings > Notifications`) centralizing all reminder configuration
- Smart reminders moved from Settings to Notifications screen
- Per-program reminder toggles with a direct link to program detail
- Program reminder send time configurable from the Notifications screen
- "After adding" projected macro strip in the food detail sheet — shows projected daily totals vs goal before confirming, with color coding (normal / warning at > 90% / over target)

### Changed
- `secondary` color token remapped from orange (`#FB923C`) to green in `Color.kt` — eliminates all residual brown across the UI
- Slider inactive ticks: explicit `inactiveTrackColor` and `inactiveTickColor` set on both sliders in NotificationsScreen

### Fixed
- Filter chips in ExerciseCatalogScreen and ActiveWorkoutScreen now use `primaryContainer` for selected state consistently
- CalendarGrid cells memoized with `remember(month)` for performance
- Removed deprecated `distinctUntilChanged()` calls on StateFlow in NutritionViewModel

---

## v2.1.0 — 22 May 2026

### Added
- Smart reminders system (`IntelligentReminderScheduler` + `IntelligentReminderWorker` via WorkManager)
  - Nutrition reminder: triggers if no meal logged today
  - Activity reminder: triggers if inactive for a configurable number of days (2 / 3 / 5)
  - Hydration reminder: triggers if water intake < 50% of daily goal
  - Send time configurable via slider (6 h–22 h, default 20 h)
  - Master switch + per-type toggles
  - Dedicated notification channel `kalos_smart_reminders`

### Fixed
- Workout frequency bar chart: "Cette sem." label was vertically clipped — fixed by removing fixed container height and reserving a dedicated label area

---

## v2.0.0 — 22 May 2026

### Added
- Active workout draft auto-saved every 400 ms (debounced) to survive process death
- Resume dialog when an interrupted session is found, with elapsed time display and staleness warning if over 24 hours old
- Post-workout summary screen: duration, total volume, and per-exercise set detail
- Total volume (sum of reps × weight) calculated and persisted on WorkoutLog

---

## v1.9.2 — 22 May 2026

### Fixed
- Duplicate foods in a meal are now consolidated and displayed as a single grouped item
- Data import: fixed restore logic

---

## v1.9.0–v1.9.1

### Added
- Data export to JSON via file picker
- Data import / restore with confirmation dialog (destructive operation)
- Copy daily nutrition summary to clipboard

---

## v1.8.0

### Added
- Dietary tags on custom foods (pork, alcohol, vegetarian, vegan) with interdependency logic
- Dietary filters in Settings, applied to smart suggestions and food search results

---

## v1.7.0

### Added
- Training programs: 3 seeded programs (PPL 6-day, Upper/Lower 4-day, Full Body 3-day)
- Program activation and display on Home and Calendar
- Day-of and day-before reminder configuration per program

---

## v1.0.0–v1.6.1

### Added
- Onboarding flow with TDEE and macro calculation (Mifflin-St Jeor)
- Daily nutrition journal with 4 meal sections
- Food search with recent, favorites, and seeded database (~300 foods)
- Custom food creation with macros per 100 g
- Water intake tracking with quick-add buttons
- Smart food suggestions based on remaining macros
- Exercise catalog (~100 exercises) with muscle group and type filters
- Workout template builder
- Active workout tracker with rest timer
- Monthly calendar with nutrition and workout indicators
- Workout frequency and average calorie insights
- Profile setup with goal and activity level
- Editable profile and nutrition goals with auto-recalculation
- Material3 dark theme, green / orange palette, Nunito typeface
- French localization throughout
