# Habillage verre : Hey Stream dans le style de HeyWatchlist

Document de conception, 7 décembre 2026. Branche `feat/habillage-verre`, partie
de `main` (0.10.0, `993e26c`). Rien n'est encore codé.

Maquettes de référence : `2026-12-07-habillage-verre-maquettes.html` (même
dossier, à ouvrir dans un navigateur). Voie retenue : les cadres « B ». Les
cadres « Aujourd'hui » y sont redessinés d'après `docs/DESIGN.md`, ce ne sont
pas des captures de l'app.

## Intention

Le propriétaire veut voir Hey Stream (ce dépôt) porter l'identité visuelle de
son autre app, HeyWatchlist (dépôt `Shweepsi/hey-torrent-native`, branche
`main`, `docs/DESIGN.md`) : le **verre dépoli** posé sur des fonds riches. Il
le veut sur une branche à part, **sans aucune contrainte de performance pour
cette branche**.

C'est un essai grandeur nature : on juge le rendu sur ses appareils. La fusion
dans `main` serait une autre décision, avec des mesures sur la Mi Box.
(Cette lecture de l'intention est la mienne ; il ne l'a pas formulée.)

## Buts

- Tous les écrans de l'app Android gardent leur organisation et leur contenu
  (`docs/SPEC_V1.md`) et prennent l'apparence de HeyWatchlist : jetons de
  couleur, formes, verre flouté, boutons en pastille, fonds riches.
- Le verre floute réellement ce qu'il y a derrière lui, y compris sur la
  Mi Box S (Android 11).
- La télécommande reste le premier moyen de pilotage : le focus se voit au
  premier coup d'œil, dans le langage du verre.

## Hors périmètre

- Repenser les écrans (onglets, carrousel, rangées : voie C écartée).
- Toute fonctionnalité ou donnée nouvelle ; tout changement du cœur Rust.
- Le thème clair, les apps Apple, `dvr-web/`, `site/`.
- Tenir 60 i/s sur la Mi Box, le budget mémoire et la taille de l'APK de
  `docs/MATERIEL.md` : levés pour cette branche.

## À ne surtout pas faire

- Casser la lecture : aperçu et plein écran restent **le même lecteur**, jamais
  deux flux ouverts, même un instant.
- Casser la navigation à la télécommande : ordre du focus, focus initial de
  chaque écran, tout à deux clics.
- Rendre un texte illisible sur une affiche claire (contraste AA : 4,5:1 pour
  le texte courant, 3:1 pour le gros texte).
- Ajouter une requête réseau « pour décorer » : aucun appel au panneau du
  fournisseur, aucun téléchargement d'image qui n'aurait pas eu lieu sans
  l'habillage.
- Écrire un texte en dur, journaliser un identifiant ou une URL de flux,
  appeler le panneau de référence depuis la CI ou un script (`CLAUDE.md`).

## Contraintes

- **Pas de compilation locale.** Ni JDK ni SDK Android sur la machine de
  développement, et les compilations lourdes y sont interdites. L'app se
  compile et se teste sur GitHub Actions (workflow `android`, lancé sur chaque
  pull request : tests, lint, APK en artefact). Ne jamais écrire qu'on a
  compilé ou exécuté ce qui ne l'a pas été.
- **Android 11 minimum** (`minSdk = 30`), cible 32 et 64 bits : inchangés.
- **La vidéo ne peut pas être floutée.** Le lecteur dessine dans un
  `SurfaceView` (`player/VideoSurface.kt`), que le flou ne capture pas. On ne
  change pas de type de surface.
- **Les fenêtres modales sont d'autres fenêtres** (`Dialog(` dans
  `ParentalPin.kt`, `SettingsDialogs.kt`, `UpdateUi.kt`) : le flou ne traverse
  pas une fenêtre.
- **Licence.** Ce dépôt est en GPL-3.0. Le code repris de HeyWatchlist
  (même propriétaire, dépôt sans fichier de licence) y entre sous GPL-3.0.
- Règles du dépôt : version montée et entrée en tête de `CHANGELOG.md`,
  commits signés (`git commit -s`), textes dans les ressources, français et
  anglais.

## Voies envisagées

| Voie | Idée | Ce qu'elle coûte |
|---|---|---|
| A. Habillage seul | Même organisation ; thème, verre et halos colorés derrière tout | La plus courte, mais le verre sur un fond presque uni se voit peu |
| **B. Habillage et fonds riches** | A, plus les fonds qui font vivre le verre : mur d'affiches, affiche floutée en ambiance | Davantage d'écrans touchés ; la grille change de teinte quand le focus bouge |
| C. Refonte | Écrans repensés à la HeyWatchlist : onglets, carrousel, rangées, grande image en tête de fiche | Contredit `SPEC_V1.md` ; plusieurs fois plus gros |

Écartée d'emblée : reprendre les jetons sans le verre, puisque la contrainte de
performance a été levée précisément pour l'avoir.

**Le propriétaire a choisi B** le 7 décembre 2026, sur maquettes.

## Décisions

### Prises par le propriétaire

1. Appliquer le design system de HeyWatchlist à `hey-stream-native`, sur une
   branche séparée.
2. Aucune restriction de performance pour cette branche.
3. Voie B.

### Mes choix (à corriger s'ils ne conviennent pas)

1. **Tous les écrans** sont habillés, pas seulement les quatre maquettés.
2. **Toujours sombre**, comme aujourd'hui. Seuls les jetons sombres de
   HeyWatchlist sont repris.
3. **Couleurs de HeyWatchlist partout.** Le bleu `#1F6BFF` et le rouge
   `#FF2E3B` ne restent que dans le logo, inchangé.
4. **Focus en verre lumineux** (voir plus bas), tel que maquetté.
5. **Favori** : cœur au trait en couleur de texte, plein en `primary` une fois
   favori (le rouge disparaît avec le reste).
6. **Police et icônes inchangées** : Inter embarquée, icônes Lucide, tailles de
   texte actuelles (`Type.kt`). HeyWatchlist utilise la police du système ;
   Inter en est proche et déjà là.
7. **Material 3 reste** là où il ne se voit pas (`Text`, `Icon`,
   `LocalContentColor`, `MaterialTheme`). Seul l'effet d'appui change.
8. **Mur d'affiches** : seulement des images déjà sur l'appareil, sinon un mur
   stylisé (voir « Fonds »).
9. **Version 0.11.0.**
10. **Fenêtres modales** : verre opaque de repli, sans flou.
11. **Aucune affiche adulte sur le mur de l'accueil**, même une fois le code
    parental saisi (voir « Fonds »).
12. **Fournisseur sans date d'ajout** (`latest` vide) : le mur reste stylisé,
    sans autre source.
13. **Le flou sous Android 11 est prouvé en premier** (voir « Ordre imposé »).

## Conception

### Jetons

Valeurs sombres de HeyWatchlist
(`android/app/src/main/java/app/heywatchlist/ui/theme/HeyTheme.kt`).

| Jeton | Valeur | Rôle |
|---|---|---|
| `background` | `#0C0C0F` | Fond de l'app |
| `text` | `#F5F5F8` | Texte |
| `textSecondary` | `#F5F5F8` à 72 % | Texte secondaire |
| `primary` | `#4F9CF7` | Accent des textes, icônes, liens, barres de progression |
| `primaryFill` → `primaryFillEnd` | `#2E74DB` → `#2462C8` | Aplat du bouton principal, texte blanc |
| `glassFill` | blanc à 9 % | Teinte du verre, posée sur le flou |
| `glassFillFallback` | `#1B1B22` à 88 % | Verre sans flou |
| `glassBorder` | blanc à 20 % | Filet de 1 dp |
| `glassHighlight` | blanc à 42 % | Reflet du haut du filet |
| `chromeFill` | `#101015` à 68 % | Surfaces posées sur une image ou une vidéo |
| `selected` (ex-`surface2`) | blanc à 16 % | Élément sélectionné, puces, champs |
| `separator` | blanc à 14 % | Séparateurs |
| `accent` | `#7C5CFF` | Second halo du fond |
| `error` | `#FF8A80` | Alertes (abonnement expiré, erreur) |
| `success`, `warning` | `#5FD49A`, `#F2B65A` | États, si un écran en a besoin |
| `focusEdge` | `#8EC1FF` | Liseré du focus |

`HsColors.OnMedia`, `OnMediaText`, `MediaScrim` et `Video` (hors thème, sur une
image ou une vidéo) ne changent pas.

Formes : panneaux, tuiles et cartes **28 dp** ; boutons, puces, badges et
lignes de catégorie en **pastille** ; affiches et aperçu vidéo **16 dp** ;
lignes de chaîne **18 dp**. Un élément arrondi posé près du bord d'un parent
arrondi prend le rayon du parent moins la marge (`concentric` de HeyWatchlist).

### Verre et flou

- Composant `GlassSurface` repris de HeyWatchlist
  (`ui/components/GlassSurface.kt`) : flou de 24 dp de ce qui est derrière,
  teinte `glassFill`, grain de 4 %, filet de 1 dp qui s'éclaircit vers le haut
  (`glassHighlight` en haut, `glassBorder` à partir de 35 % de la hauteur).
- Bibliothèque **Haze**, version 1.7.1 (celle de HeyWatchlist, pour reprendre
  son code tel quel). La 2.x casse l'API et demande le SDK de compilation
  37.1 ; le dépôt est en 37.
- **Android 11** : Haze n'y floute pas par défaut. On active son flou
  expérimental (RenderScript), plus lent et parfois en retard d'une image.
  C'est accepté pour cette branche.
- Quand le flou est impossible (source absente, fenêtre modale, Haze qui se
  coupe), la surface prend `glassFillFallback` : jamais de plantage ni de
  texte illisible.
- Sur une vidéo (aperçu du Direct, lecteur), une surface prend `chromeFill`
  **sans flou**, avec le même filet.
- Sont en verre : tuiles de l'accueil, panneaux du Direct, des Films et des
  Séries, carte de la fiche, boutons secondaires, champs, puces, encarts des
  Réglages. Les lignes d'une liste ne sont pas du verre : elles sont
  transparentes dans leur panneau.

### Fonds

Chaque écran a un fond, qui est la source du flou.

| Écran | Fond |
|---|---|
| Partout par défaut | Halos : `primary` en haut à gauche, `accent` en bas à droite, sur `background` (`AuroraBackground` / `AppBackdrop` de HeyWatchlist) |
| Accueil | Mur d'affiches incliné (11 colonnes, −9°) qui dérive lentement, assombri au centre (40 %) et davantage en haut et en bas (86 %), pour le logo, l'heure et les boutons |
| Connexion | Mur stylisé (affiches dessinées, comme `CinemaBackdrop` de HeyWatchlist) : aucun catalogue n'est connu avant la connexion |
| Films, Séries | Ambiance : l'affiche visée par le focus, très agrandie et très floutée, assombrie de 60 à 82 %. Elle change en fondu de 300 ms une fois le focus posé depuis 300 ms. Au doigt (pas de focus) : halos |
| Fiche film, fiche série | Ambiance : l'affiche du titre, floutée une fois, assombrie de 42 à 70 % |
| Direct, Recherche, Réglages | Halos |
| Lecteur | La vidéo |

**Mur d'affiches de l'accueil.** Les titres viennent du catalogue local
(`latest` du cœur, déjà exposé : derniers films et séries). Leurs images sont
lues **dans le cache seulement**, sans réseau. Une case dont l'image n'est pas
en cache est une affiche stylisée ; au premier lancement, tout le mur l'est.
Si `latest` ne renvoie rien (fournisseur sans date d'ajout), tout le mur est
stylisé : pas d'autre source.

Le mur ne montre **jamais un titre adulte**. `latest` exclut les catégories
adultes tant qu'elles sont verrouillées, et elles le sont à chaque lancement
(le déverrouillage ne vaut que pour la session). La liste du mur est donc lue
**une seule fois par lancement, verrou parental en place**
(`isParentalUnlocked()` faux), puis gardée telle quelle ; elle n'est jamais
relue une fois le code saisi. Si le verrou est déjà levé au moment de la lire,
le mur est stylisé. Aucun changement du cœur.

**Ambiance.** L'image floutée n'est pas du verre : c'est l'affiche déjà
chargée, réduite puis floutée une fois, par un moyen qui marche sous
Android 11. Aucune image n'est téléchargée pour elle.

### Focus de la télécommande

Remplace le contour bleu actuel (`HsSurface.kt`). Mêmes agrandissements
qu'aujourd'hui (×1,05 ; aucun pour une ligne pleine largeur), mêmes durées.

| Élément visé | Apparence |
|---|---|
| Surface en verre (tuile, ligne, bouton secondaire) | Verre éclairci (blanc à 20 %), liseré intérieur de 2 dp `focusEdge`, reflet blanc en haut, halo `primary` à 60 % (≈ 30 dp de flou) autour, ombre douce dessous |
| Affiche | Contour de 2 dp `focusEdge` à 2 dp de l'image, halo `primary`, titre en demi-gras |
| Bouton principal | Aplat plus clair (`#3D86EA` → `#2A6AD4`), liseré `#DBEAFF`, halo plus fort |

L'élément **sélectionné** (catégorie ouverte, chaîne en aperçu, saison) : fond
`selected`, filet de 1 dp blanc à 18 %, texte blanc demi-gras.

### Composants

| Aujourd'hui | Devient |
|---|---|
| `HsColors`, `Theme.kt` | Jetons ci-dessus ; `HsDimens.radius` remplacé par les formes |
| `HsSurface` | Même interface ; focus et sélection ci-dessus ; un paramètre dit si la surface est en verre |
| `HsButton` `Primary` | Pastille `primaryFill` en dégradé, texte blanc, reflet sur la moitié haute, halo coloré dessous. **Un seul par écran** |
| `HsButton` `Secondary`, `Surface` | Pastille de verre neutre |
| `HsButton` `Ghost` | Inchangé (sans fond) |
| `HsIconButton` | Rond de verre |
| `PosterCard` | Coins de 16 dp, filet intérieur de 1 dp `glassBorder` sur l'image, focus ci-dessus |
| `ProgressRail` (hors image) | Barre `primary` sur rail `selected` |
| `LiveBadge`, `WatchedBadge` | Pastilles ; couleurs hors thème inchangées |
| `ChannelLogo` | Coins de 10 dp, fond `selected` |
| `HsTopBar`, `PanelBackHeader` | Sans fond plein : le fond de l'écran passe dessous |
| `MessageState`, `LoadingState` | Icône d'erreur en `error` ; le reste inchangé |
| Effet d'appui au doigt (`ripple`) | Voile de 8 % de la couleur du texte, 150 ms (`PressVeil` de HeyWatchlist) |
| Nouveaux | `GlassSurface`, fond à halos, mur d'affiches, ambiance |

### Écran par écran

L'organisation ne change nulle part. Les quatre premiers sont maquettés.

- **Accueil** : trois tuiles de verre sur le mur d'affiches ; « Rechercher » et
  « Réglages » en pastilles de verre ; la ligne d'abonnement dans une pastille
  sombre opaque (elle est posée sur des images), en `error` si elle demande
  l'attention.
- **Films, Séries** : colonne des catégories dans un panneau de verre ; en tête
  de grille, le nom de la catégorie en grand titre et le compte dessous ; le
  bas de la grille s'efface dans un fondu flouté.
- **Fiche film, fiche série** : affiche à gauche, contenu dans une carte de
  verre ; « Reprendre » ou « Lecture » est le bouton principal, les autres sont
  en verre ; saisons et épisodes dans la même carte ou une seconde, sous la
  première.
- **Direct** : trois panneaux de verre sur les halos ; l'aperçu garde sa place,
  coins de 16 dp ; programme en cours avec barre `primary`.
- **Lecteur** : bandeaux, commandes, choix des pistes et infos du flux sur
  `chromeFill` sans flou, formes et boutons du thème.
- **Connexion** : formulaire dans une carte de verre sur le mur stylisé ;
  champs en verre, champ actif cerclé de `primary`.
- **Recherche** : champ en pastille de verre, résultats comme les grilles.
- **Réglages** : volets et encarts en verre sur les halos.
- **Code parental, dialogues des Réglages, mise à jour** : carte en verre de
  repli, voile sombre derrière.

### Mouvement

- Focus : 130 à 150 ms, comme aujourd'hui.
- Changement d'écran : fondu actuel conservé.
- Mur d'affiches : dérive lente et continue. Ambiance : fondu de 300 ms.
- « Supprimer les animations » du système : le mur ne dérive plus, l'ambiance
  change sans fondu, le focus ne grossit plus.
- Aperçu vers plein écran : inchangé.

### Lisibilité

- Jamais de texte directement sur une image : sur le mur et sur une ambiance,
  le texte est sur du verre, sur un assombrissement ou dans une pastille
  opaque.
- Vérifier la fiche et la grille avec une affiche très claire.
- La couleur ne porte jamais seule une information.

## Ordre imposé

Le premier lot livre le verre flouté sur **un seul écran** (l'accueil), avec
le flou de Haze activé sous Android 11, et une pull request qui donne un APK.
Le propriétaire l'essaie sur la Mi Box avant que les autres écrans soient
habillés. Si le flou n'y est pas obtenu avec Haze, on s'arrête et on lui
demande : verre de repli sur la box, ou flou écrit à la main. Le reste de
l'ordre est libre.

## Documentation et version

- `docs/DESIGN.md` : une section en tête, « Habillage verre (branche
  d'essai) », qui renvoie à ce document et dit ce qu'elle remplace sur la
  branche.
- `docs/DECISIONS.md` : entrée du 7 décembre 2026 (choix du propriétaire,
  contrainte de performance levée pour la branche seulement).
- `docs/MATERIEL.md` : inchangé (il décrit `main`).
- Version **0.11.0** dans `Cargo.toml`, entrée en tête de `CHANGELOG.md`.
- Haze dans la liste des licences tierces si elle n'y entre pas d'elle-même.

## Vérification

1. Les tests existants restent verts (`./gradlew :app:testDebugUnitTest
   :app:lintDebug`), en particulier le focus, les touches et les interactions
   du Direct, des fiches et du lecteur.
2. Un test calcule le contraste des jetons (texte sur fond, sur verre de
   repli, sur `primaryFill`) et échoue sous AA.
3. La CI enregistre les captures Roborazzi des écrans (TV, tablette,
   téléphone) et les publie en artefact, pour comparer aux maquettes sans
   appareil. Aujourd'hui elle n'en produit aucune (les tests vérifient
   seulement que l'écran se compose) : une étape `recordRoborazziDebug` et un
   envoi d'artefact sont à ajouter à `.github/workflows/android.yml`. Elles ne montreront sans doute pas le flou (rendu Robolectric) :
   elles valident formes, couleurs et disposition.
4. Le flou réel se juge sur appareil, avec l'APK de la pull request : par le
   propriétaire, sur sa tablette (Android 15) et sa Mi Box (Android 11).
5. Une pull request est ouverte pour obtenir la CI et l'APK. Elle porte la
   mention « essai, ne pas fusionner sans décision ».

## Laissé au constructeur

- L'ordre des lots et leur découpage.
- Le moyen de dessiner le halo du focus et de flouter l'image d'ambiance sous
  Android 11.
- La façon d'activer le flou de Haze sous Android 11, à lire dans la
  documentation de la version retenue ; une autre version de Haze si la 1.7.1
  ne se compile pas avec les versions du dépôt (Compose, Kotlin), y compris en
  montant le SDK de compilation.
- Convertir une fenêtre modale en calque de l'écran pour lui donner du flou,
  si c'est simple.
- Les valeurs fines (opacités, rayons de flou, vitesse du mur) : partir des
  maquettes, ajuster à l'œil.
- L'adaptation tablette et téléphone, sur les mêmes principes.

## Références

- HeyWatchlist : `Shweepsi/hey-torrent-native`, branche `main` (la branche par
  défaut du dépôt est ancienne, ne pas s'y fier). `docs/DESIGN.md`, puis
  `android/app/src/main/java/app/heywatchlist/ui/theme/` et `ui/components/`
  (`GlassSurface`, `AuroraBackground`, `AppBackdrop`, `PosterWall`, `HeyButton`,
  `Motion`, `HeyPoster`).
- Hey Stream : `docs/DESIGN.md`, `docs/SPEC_V1.md`, `docs/MATERIEL.md`,
  `android/app/src/main/java/io/github/shweepsi/heystream/ui/`.
- Haze : `chrisbanes/haze`, documentation « Platforms » (Android 11 et
  antérieurs).
