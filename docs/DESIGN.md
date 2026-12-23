# Design — Hey Stream

Choix du propriétaire (2026-10-28). Maquettes de référence :
https://claude.ai/artifact/HA1iuddTLtgRvpm6cakDqY (privées).
Ne pas s'en écarter sans nouvelle décision. En cas de désaccord, `SPEC_V1.md`
décide du contenu des écrans, ce document de leur apparence.

## Habillage verre (branche d’essai)

Spec : `docs/superpowers/specs/2026-12-07-habillage-verre-design.md`. Sur la
branche `feat/habillage-verre`, cette section remplace « Couleurs », « Formes et
icônes » et « Focus et sélection » ci-dessous. Hors de cette branche, rien ne
change. Les règles de performance de `docs/MATERIEL.md` y sont levées.

### Jetons (`ui/theme/Colors.kt`)

Thème toujours sombre.

| Jeton | Valeur | Rôle |
|---|---|---|
| `background` | `#0C0C0F` | fond |
| `surface2` | blanc à 16 % | puces, champs, élément sélectionné (TV) |
| `separator` | blanc à 14 % | séparateurs |
| `text` | `#F5F5F8` | texte |
| `textSecondary` | `#F5F5F8` à 72 % | texte secondaire |
| `primary` | `#4F9CF7` | texte et icônes actifs, cœur des favoris |
| `primaryFill` / `primaryFillEnd` | `#2E74DB` / `#2462C8` | dégradé du bouton principal, interrupteur allumé |
| `onPrimary` | blanc | texte sur `primaryFill` |
| `glassFill` | blanc à 9 % | verre |
| `glassFillFallback` | `#1B1B22` à 88 % | verre sans flou |
| `glassBorder` | blanc à 20 % | bordure du verre |
| `glassHighlight` | blanc à 42 % | reflet du haut |
| `chromeFill` | `#101015` à 68 % | barres et bandeaux posés sur le contenu |
| `accent` | `#7C5CFF` | halos |
| `error` / `success` / `warning` | `#FF8A80` / `#5FD49A` / `#F2B65A` | états |
| `focusEdge` | `#8EC1FF` | liseré de focus |

Sur une image ou une vidéo, hors thème (`HsColors.OnMedia` `#F4F4F5`,
`OnMediaText` `#121214`, `MediaScrim` noir à 60 %, `Video` `#0B0B0D`) : badge
« EN DIRECT », barre de progression, coche « vu », fond du lecteur.

### Formes (`ui/theme/Shapes.kt`)

`Hs.shapes` : `card` 28 dp (panneaux, cartes), `row` 18 dp (lignes),
`poster` 16 dp (images), `logo` 10 dp (petites images), `pill` (puces, badges,
champs). `concentric(parentRadius, padding)` donne le rayon d’un élément
posé dans un autre.

### Verre et flou

- Haze (`LocalHazeState`) floute ce qui est derrière un panneau :
  `GlassSurface` et `Modifier.glass`. Sans `RenderEffect` (Android 11), le
  flou expérimental de Haze (RenderScript) est forcé : Android 11 a du flou.
- Repli opaque `glassFillFallback` là où il n’y a pas de source de flou :
  les fenêtres modales (`Dialog`), composées hors du fond et sans état Haze,
  ou si Haze coupe lui-même le flou.
- Avant Android 12L, Haze ne refait le flou que lorsque la source se
  redessine : le mur d’affiches ne défile pas, l’ambiance change sans fondu,
  et une image du mur chargée ou une nouvelle ambiance redessine la source
  (`LocalBackdropRedraw`). Ce flou est calculé hors du dessin, et Haze ne
  redemande pas d’image quand il est prêt : sur un écran immobile, le verre
  gardait l’ancien fond jusqu’au prochain mouvement (vu sur la Mi Box le
  2026-12-09). Après chaque changement du décor, l’app demande donc une image
  à 80 puis 200 ms, puis redessine une dernière fois la source à 450 ms
  (`settleBlur`).
- Avant Android 12L toujours, pour la fluidité (détail dans « Mesures sur la
  Mi Box ») : la source du flou a sa propre couche, le décor (fixe) est gardé
  en texture ; une surface focalisable en verre flouté s’agrandit au dessin,
  ne passe pas au premier plan, et son verre est un élément à part gardé en
  texture (`HsSurface`, `drawScaled`). Dès Android 12L : le voile, le liseré
  et le contenu sont seulement dans une couche à part.
- **Jamais de flou sur la vidéo ni dans les fenêtres modales** : sur la vidéo,
  `Modifier.chrome` (teinte `chromeFill` et bordure, sans flou).

### Fonds par écran

- **Halos** (`AppBackdrop`, par défaut) : deux halos de couleur sur le fond.
- **Mur d’affiches** (`PosterWall`, accueil et connexion) : affiches en
  défilement lent, voile par-dessus (`wallVeilAlpha` : à plat et sombre sur
  les bandes du haut et du bas, plus clair au centre). Le mur se remplit
  seul (2026-12-23) : l’accueil télécharge ses affiches absentes du cache (44
  au plus), deux à la fois, et les montre par lots de 11 ; en attendant, des
  affiches dessinées. Arrêt en quittant l’accueil ou après cinq échecs de
  suite (`prefetchPosters`). Les affiches sont lues une fois par compte ;
  si cette lecture ne trouve rien (première connexion, ou mise à jour depuis
  une version sans dates d’ajout), le mur est relu au rafraîchissement
  suivant du catalogue (`WallPosters.reloadIfEmpty`).
  Sur Android 11 et 12 (avant 12L), il ne défile pas.
- **Ambiance** (`AmbientBackdrop`, fiches film et série) : l’affiche de la
  fiche, floutée, derrière les panneaux ; halos si l’image manque. Les grilles
  des Films et Séries gardent les halos, fixes : jusqu’au 2026-12-09 leur
  fond suivait l’affiche focalisée, ce que le propriétaire a jugé inutile et
  coûteux (le flou du panneau était refait à chaque déplacement). Sur
  Android 11 et 12, elle change sans fondu. Une affiche sans couleur
  (blanche, grise, en noir et blanc) donnait un fond gris et plat : l’image
  s’efface alors en partie (jusqu’à 35 % d’opacité, `ambientOpacity`) et les
  halos gardent de la couleur à l’écran.

### Affiches d’une catégorie (2026-12-23)

Une seconde après l’ouverture d’une catégorie de films ou de séries, ses 300
premières affiches au plus (`PREFETCH_POSTERS`) sont téléchargées d’avance,
deux à la fois, vers le cache disque seulement (150 Mo, non décodées : rien en
mémoire). Changer de catégorie, ouvrir une fiche ou lancer une lecture
l’arrête. Au-delà de 300, les affiches se chargent en défilant, comme avant.

### Focus de la télécommande

Liseré clair `focusEdge` et léger halo, agrandissement ×1,05 des tuiles,
boutons et affiches (`FocusScale.DEFAULT` ; aucun pour les lignes pleine
largeur, `FocusScale.NONE` ; supprimé si les animations sont coupées dans le
système). `FocusStyle.Glass` par défaut, `Ring` pour les affiches (images),
`Primary` pour le bouton principal. Un seul bouton principal par écran.

### Lisibilité : deux décisions du plan

1. Sur le mur d’affiches, le verre prend la teinte `chromeFill` (plus sombre
   que sur la maquette) avec le flou.
2. L’image d’ambiance est plafonnée en luminance à **0,13**, pixel par pixel :
   la teinte reste, les zones claires s’assombrissent.

Contraste du texte ≥ 4,5:1 sur son fond ; indicateur d’état ≥ 3:1.

### Densité (2026-12-08)

Le propriétaire a trouvé l’habillage trop peu dense (trop de place perdue).
Mêmes écrans, organisés de la même façon, mais resserrés (`ui/theme/Dimens.kt`) :

- **Lignes** : catégorie 30 dp sur TV (34 avant ; tablette 48 et téléphone
  40 inchangés), chaîne 44 dp sur TV et téléphone (50 et 48 avant ; tablette
  48 inchangée).
- **Grille des Films et Séries** : **7 colonnes sur TV** et 6 au téléphone
  (6 et 5 avant), largeur minimale de 108 dp sur tablette (120 avant) ; écart
  vertical de 12 dp (TV, téléphone) et 14 dp (tablette), 24 avant ; 6 dp entre
  une affiche et son titre (8 ou 10 avant), titre toujours sur deux lignes.
  En-tête sur une ligne : nom de la catégorie en `title` et, à droite, le
  nombre de titres. Marge intérieure du panneau des catégories : 10 dp (16 avant).
- **Panneau des catégories des Films et Séries sur TV** (2026-12-09, après
  l’essai sur la Mi Box) : 244 dp au lieu de 180 (`vodCategoriesPanelWidth`),
  pour qu’un nom comme « |FR| ✪ CRIME THRILLER DRAME » ne soit plus coupé ;
  un nom plus long encore reste coupé, et défile au focus. Pour que les
  affiches y perdent peu : 16 dp entre le panneau et la grille (24 avant) et
  12 dp entre deux affiches (16 avant) ; une affiche fait environ 76 dp de
  large (81 avant). Le panneau du Direct reste à 180 dp : l’élargir prendrait
  la place de l’aperçu vidéo. Panneau des rubriques des Réglages : 230 dp sur
  TV (210 avant), « Catégories masquées » y tient sans défiler.
- **Fiche film** (TV, tablette) : affiche de 300 dp de large (2:3) ; la carte
  de verre a la hauteur de l’affiche (titre, infos et résumé en haut, reprise
  et boutons en bas) ; **résumé de 6 lignes au plus** (4 au téléphone). Écran
  trop bas : l’affiche se réduit, la carte suit. La fiche série ne change pas.
- **Plein écran au téléphone** (décidé par le propriétaire le 2026-12-08) :
  l’app entière masque la barre d’état et les boutons de navigation, qu’un
  glissement depuis le bord rappelle un moment (`MainActivity`, `isPhone()`).
  Environ 46 dp de hauteur et 60 dp de largeur gagnés ; en sortant du Direct
  plein écran ou du lecteur, les barres restent masquées. Tablette et TV
  inchangées.

### Logo en verre (2026-12-09)

Choix du propriétaire sur maquettes : un vrai logo à la façon de HeyWatchlist.
La section « Logo » plus bas décrit `main` (triangle blanc, ondes bleue et
rouge, Inter Bold).

- **Symbole** : le triangle de lecture du logo devient un objet en verre
  dépoli (blanc à 22 %) à filet bleu `#4F9CF7`, comme le signet de
  HeyWatchlist ; les deux ondes sont bleues, l’extérieure à 60 %. Plus de
  rouge.
- **Mot** « Hey Stream » en Plus Jakarta Sans ExtraBold, la police du studio
  (`BrandFont`, licence OFL dans « À propos »), dans l’app et sur la bannière.
- **Icône et bannière Android TV** : fond `#0C0C0F` à halo bleu en haut à
  gauche ; le symbole a la taille de l’ancienne icône (il remplit le cercle
  du lanceur sans être rogné). Icône thématique : le triangle en contour.
- Le fond de la fenêtre avant le premier écran passe aussi à `#0C0C0F`.
- Dessins générés par `scripts/brand_assets.py` (fontTools).

### Mesures sur la Mi Box (2026-12-09)

Mi Box S 2e génération, Android 11, 1080p. Images réellement présentées par
la fenêtre de l’app (`dumpsys SurfaceFlinger --latency`) ; les compteurs de
`gfxinfo` ne valent rien ici : ils comptent aussi les surfaces hors écran du
flou RenderScript. Accueil : 24 déplacements du focus entre les tuiles.
Grille : Films › ACTION, 30 appuis « bas » espacés. « Fluidité » : part des
images attendues réellement présentées pendant les animations (suites d’au
moins cinq images séparées de 67 ms au plus). Médianes de deux ou trois
passes.

| Version | Démarrage | Accueil | Grille | Mémoire (PSS) |
|---|---|---|---|---|
| 0.10.0, sans verre | 364 ms | 100 %, 60 images/s | 92 %, 55 images/s | 101 Mo |
| Verre, avant optimisation (`cdf3a0b`) | 386 ms | hachée : aucune suite de cinq images sans trou | 57 %, 34 images/s | 167 Mo |
| Verre, optimisé (`359c09a`) | 387 ms | 98 %, 59 images/s | 84 %, 51 images/s | 172 Mo |
| Verre, fond fixe des grilles (`5f53cb0`, mesuré le 2026-12-10) | non remesuré | 99 %, 59 images/s | 94 %, 57 images/s | 157 Mo |

Ce qui coûtait, trouvé avec une version d’essai à interrupteurs (un dessin
coupé à la fois), et ce qui a été fait, avant Android 12L seulement sauf
mention :

- **Flou refait à chaque image de l’animation du focus** (56 ms par image sur
  le fil principal). Haze 1.7.1 y relance le flou RenderScript à chaque dessin
  de son élément et à chaque changement de position, agrandissement de couche
  compris ; pire, un seul élément replacé fait refaire le flou de tout le
  verre de l’écran (six surfaces sur l’accueil). Sur une surface focalisable
  en verre flouté : l’agrandissement est appliqué au dessin, l’élément
  focalisé ne passe plus au premier plan (la fin de son halo passe sous le
  voisin dessiné après lui), et le verre est un élément à part, gardé en
  texture, dont le modificateur de mise en page est conservé d’une
  recomposition à l’autre.
- **Puce graphique saturée** (17 à 20 ms d’échange par image) : le décor, qui
  ne bouge pas, est gardé en texture, et la source du flou a sa propre couche.
- **Halo de focus** (toutes versions d’Android) : rendu une fois dans une
  petite image, puis étiré et teinté, au lieu d’un flou recalculé à chaque
  image de l’agrandissement.
- **Fondu du bas de la grille** (toutes versions) : seule la bande du fondu
  passe par une couche hors écran, pas toute la grille.
- **Rattrapage du flou** : trois temps (80, 200, 450 ms) au lieu d’une image à
  chaque rafraîchissement, qui faisait dessiner l’app en continu.

- **Fond des grilles qui suivait l’affiche focalisée** : à chaque affiche, le
  décor changeait et le flou du panneau des catégories était refait. Retiré
  à la demande du propriétaire (voir « Fonds par écran ») : la grille passe
  de 84 % à 94 %, au niveau de la 0.10.0.

Ce qui reste : 55 Mo de mémoire de plus qu’en 0.10.0, 20 ms de plus au
démarrage. Le Direct et le lecteur n’ont pas été mesurés.

Sur cette branche, la grille compte donc 7 colonnes sur TV et le résumé d’un
film 6 lignes au plus, et non « 6 colonnes sur TV » et « 4 lignes au plus »
comme dans les sections plus bas, qui décrivent `main`.

### Écarts connus

- Le bas de la grille s’efface vers le transparent (masque d’opacité), sans
  flou.
- Sur TV, l’aperçu du Direct est collé en haut de son panneau.
- Rien n’a été vu sur un appareil : seulement les captures de la CI, qui
  rendent bien le flou sur l’accueil mais ne remplacent pas un appareil.

## Principes

- **Moderne et sobre** (esprit Tesla, ChatGPT, Claude) : gris, blanc, noir.
  La couleur ne sert qu'à l'identité et au focus.
- **Télécommande d'abord** : tout se fait avec haut / bas / gauche / droite / OK
  / Retour, tout à deux clics. Une seule mise en page, en paysage partout,
  téléphone compris ; le tactile (Xiaomi Pad 7) suit la même organisation.
- **Léger** : rien qui empêche 60 i/s sur la Mi Box S (voir `MATERIEL.md`) :
  pas de flou, pas d'ombres portées, pas de dégradés animés.
- **Pas d'apparence Smarters** : on reprend l'organisation (tuiles, 3
  panneaux), jamais ses couleurs, icônes, textes ou logo (`DECISIONS.md`).
- **N'afficher que ce que le cœur fournit** : aucune donnée inventée, aucune
  requête réseau pour décorer une liste.

## Logo

**Piste C** (2026-10-29, affinage de la piste A) : **triangle lecture + deux
ondes**. Dessins de l'app générés par `scripts/brand_assets.py`.

- Triangle blanc `#F4F4F5`, coins arrondis, sans dégradé.
- Onde intérieure bleu électrique, onde extérieure rouge vif, traits épais
  et arrondis.
- Mot « Hey Stream » en Inter Bold, approche −0,02 em, à droite du symbole.
- Le symbole seul sert d'icône d'app (fond `#121214`).

## Couleurs

| Rôle | Sombre | Clair |
|---|---|---|
| Fond | `#121214` | `#FAFAFA` |
| Surface (tuiles, panneaux) | `#1C1C1F` | `#FFFFFF` |
| Surface 2 (puces, champs) | `#2A2A2E` | `#E9E9EC` |
| Séparateurs | `#26262A` | `#E4E4E7` |
| Texte | `#F4F4F5` | `#18181B` |
| Texte secondaire | `#A1A1AA` | `#52525B` |
| Bleu électrique | `#1F6BFF` | `#1F6BFF` |
| Rouge vif | `#FF2E3B` | `#FF2E3B` |

- **Bleu et rouge viennent du logo** et ne servent d'accents qu'ici
  (décidé le 2026-10-29) : **bleu** pour le contour de focus, le champ actif
  et la sélection de texte ; **rouge** pour les alertes (icône d'erreur,
  abonnement expiré ou expirant sous 7 jours) et le cœur des favoris (trait
  rouge, jamais plein). Nulle part ailleurs.
- Contraste du texte ≥ 4,5:1 sur son fond ; tout indicateur d'état (focus,
  sélection) ≥ 3:1 avec ce qui l'entoure.
- **Sur une image ou une vidéo** (badge « EN DIRECT », barre de progression
  d'une affiche), les couleurs ne suivent pas le thème : badge fond `#F4F4F5`
  et texte `#121214` ; barre `#F4F4F5` sur un rail noir à 60 % d'opacité.
  Ainsi ils restent visibles sur une image claire comme sombre.

## Thème

- **Toujours sombre** (décidé le 2026-10-29), sur TV comme au doigt : on
  regarde des vidéos, souvent le soir, et le clair éblouit dans le noir. La
  palette claire reste décrite ci-dessus pour une éventuelle option.

## Unités et typographie

Les maquettes sont dessinées sur un écran de 1280 × 720. Dans les interfaces :

- **Android TV** (Compose for TV, écran de 960 × 540 dp) : tailles en dp / sp.
- **Apple TV** (tvOS, écran de 1920 × 1080 pt) : **deux fois** les valeurs
  Android TV, en pt.
- **Tablette et téléphone** : dp (Android) ou pt (Apple), valeurs ci-dessous.

Police **Inter** (licence OFL), embarquée dans l'app. Titres 600–700, texte
400–500, chiffres tabulaires pour heures et numéros.

| Usage | Android TV (sp) | tvOS (pt) | Tablette / téléphone |
|---|---|---|---|
| Titre d'écran | 22–36 | 44–72 | 22–28 |
| Texte courant | 14–16 | 28–32 | 15–17 |
| Petit texte (minimum) | 12 | 24 | 13 |

Exceptions : les lignes de catégorie du Direct, des Films et des Séries sont à **13 sp** à la
TV (0.9.8, listes de noms du fournisseur souvent longs) ; les heures suivent le réglage 12/24 h
de l'appareil, pas la langue de l'app.

## Formes et icônes

- Coins arrondis (tuiles, affiches, boutons, panneaux) : **12** dp / pt sur
  tablette et téléphone, **8** dp sur Android TV, **16** pt sur tvOS ; la
  moitié pour les petits badges.
- Icônes **Lucide** (licence ISC), trait fin 1,5–1,75.
- Pas de carte à bordure latérale colorée, pas d'emoji.

## Focus et sélection

Style « gris doux », décidé le 2026-10-29 (maquettes A, B, C : A retenue).

- **Télécommande** : contour **bleu `#1F6BFF`** de 2 dp tracé 2 dp autour de
  l'élément (lisible aussi sur un bouton blanc), ombre douce et
  agrandissement **×1,05** ; les lignes pleine largeur ne grossissent pas.
  Rien ne bouge autour.
- **Élément sélectionné** (catégorie, chaîne en aperçu, saison, réglage),
  partout : fond **Surface 2**, texte blanc demi-gras. Le blanc plein est
  réservé au bouton principal (« Lecture »).
- Barre du haut (au doigt) : 48 dp, sur le fond de l'écran, retour sans fond.
  Direct, Films et Séries n'en ont pas : retour et titre en tête de la
  colonne des catégories (maquette C, 2026-10-29).
- Grille commune : marges d'écran de 16 dp (téléphone), 24 dp (tablette),
  48 × 27 dp (TV) ; espacements de 8, 16, 24 ou 32 dp ; coins de 12 dp
  partout.
- Zones tactiles ≥ 48 dp sur tablette Android, ≥ 40 dp sur téléphone / 44 pt
  (Apple).
- Noms de films, séries et chaînes affichés sans la mention du français
  (« FR - », « |FR| », « _fr »), implicite dans l'app, ni la mention de
  qualité en tête (« 4K », « 4KL », « UHD », « FHD », « HD »), sans badge à la
  place (décidé le 2026-11-02) ; les autres langues restent écrites, les
  catégories gardent leur nom. Films et séries seulement (2026-11-03) :
  espaces en trop, noms de fichiers de publication et mentions techniques en
  fin de nom (« FHD », « HDR », « x265 »…) nettoyés, sauf MULTI, VOSTFR et
  VOST ; sur la fiche, l'année déjà montrée par la ligne d'infos quitte le
  titre. Les chaînes gardent leurs mentions.

## Allègement (2026-11-03)

Principe : une information s'écrit **une fois**, et une aide n'occupe pas
l'écran en permanence.

- **Catégories** : le nom du fournisseur, tel quel (inchangé), sans compteur à
  droite. Le nombre de titres de la catégorie ouverte s'écrit seulement dans
  l'en-tête de la grille (Films, Séries : « ACTION  579 films ») ; le Direct
  n'affiche aucun nombre de chaînes.
- **Pas d'aide permanente** : « Maintenez OK sur une chaîne… » (sous l'aperçu
  du Direct) ne se montre que tant qu'il n'y a aucun favori ; « Maintenez OK ou
  appuyez sur MENU… » (épisodes) que tant qu'aucun épisode n'est vu ni commencé.
  Une catégorie Favoris vide n'est pas listée (rien ne l'explique là).
- **Épisode sans titre** : « Épisode 2 » sans numéro à côté quand aucun épisode
  de la liste n'a de titre ; sinon le numéro reste en tête de toutes les lignes
  (alignement).
- **Options qui se comprennent seules** : « Doublée, sans sous-titres » plutôt
  qu'un paragraphe d'explication.
- **Réglages** : une phrase d'introduction par volet au plus, sans exemples ni
  rappels que la fenêtre de confirmation ou le message d'erreur donnent au
  bon moment (mise en garde de la déconnexion, blocage après 5 codes faux). La
  version du cœur n'est écrite que si elle diffère de celle de l'app. Les
  lignes qui s'ouvrent (crédits) montrent un chevron, pas un libellé répété.

## Animations

Niveau moyen :

- Focus : agrandissement et contour en 120–150 ms, courbe « ease-out ».
- Changement d'écran : fondu court 150–200 ms.
- **Aperçu → plein écran** n'est pas un changement d'écran : le **même
  lecteur** s'agrandit (aucun fondu entre deux lecteurs, jamais deux flux
  ouverts, même un instant ; voir `SPEC_V1.md`).
- Rien d'autre (pas de parallaxe, pas de glissement d'affiches, pas de flou).
  Toute animation qui fait tomber la Mi Box sous 60 i/s est retirée.

## Écrans

### Accueil

- En haut : logo à gauche, heure et date à droite.
- Trois grandes tuiles **Direct / Films / Séries** (icône, titre, sous-titre).
- En bas : **Rechercher** et **Réglages** ; à droite, l'abonnement (connu hors
  ligne) :
  - « Abonnement valable jusqu’au 14 mars 2027 » ;
  - « Abonnement sans date de fin » (compte illimité) ;
  - « Abonnement expiré le 14 mars 2027 », en Texte gras, une fois la date
    passée.
- Pas de rangée « Continuer » ni de bouton Favoris sur l'accueil.

### Direct — 3 panneaux

1. Catégories, sans compteur ; **Favoris** et **Récents** en tête.
2. Chaînes : logo, nom, et le programme en cours **seulement s'il est déjà en
   cache** ; sinon la ligne n'a pas de deuxième ligne de texte. Jamais de
   requête pour remplir la liste. Pas de numéro de chaîne dans les listes
   (retiré depuis la 0.2.0) ; le bandeau du plein écran garde celui du fournisseur,
   s'il en donne un.
3. Aperçu 16:9 avec badge « EN DIRECT », puis le programme **en cours** (avec
   sa progression), le **suivant** et les deux d'après, chacun avec « début –
   fin », demandés à la sélection de la chaîne. Faute de place (téléphone),
   les dernières lignes disparaissent plutôt que d'être coupées.

OK sur une chaîne déjà en aperçu → plein écran. Mêmes trois panneaux sur
téléphone, plus étroits.

### Films / Séries

- Catégories à gauche : **Continuer** (titres commencés ; pour les séries, une
  entrée par série), **Favoris**, puis celles du fournisseur.
- Grille d'affiches 2:3 **avec le titre dessous, sur deux lignes** (6
  colonnes sur TV ; deux lignes aussi à la TV depuis le 2026-11-02).
- **Barre de progression** sur toute affiche commencée, dans toutes les
  catégories (série : son dernier épisode commencé).
- **Coche « vu »** sur l'affiche d'un film vu ou d'une série entièrement vue :
  pastille ronde en haut à droite, icône Lucide `check` en `#F4F4F5` sur fond
  noir à 60 % (hors thème, comme la barre). Pas de barre sur un titre vu
  sauf s'il est en cours de revisionnage.
- OK ouvre la **fiche** (jamais la lecture directe).

### Fiche film / série

- Affiche à gauche ; titre, **année**, **durée** (films), **note**, résumé
  (4 lignes au plus). Seulement les champs fournis : un champ absent
  disparaît, sans tiret ni « inconnu ».
- « Vu jusqu’à … » et la barre de progression si le titre est commencé.
- Boutons : **Reprendre** (ou **Lecture**), **Depuis le début**, Favori,
  **Marquer comme vu / non vu** (icône `check`, libellé lu par
  l'accessibilité). Le premier bouton a le focus à l'ouverture.
- Série : saisons puis épisodes sous les boutons.

## Textes

L'app est multilingue (français et anglais d'abord, voir `DECISIONS.md`) :
aucun texte en dur, tout passe par les ressources de traduction de chaque
plateforme. En français : vouvoiement, apostrophe typographique ’ et
guillemets « ». Les interfaces traduisent les types d'erreur du cœur (le cœur
ne produit aucun texte affiché).
