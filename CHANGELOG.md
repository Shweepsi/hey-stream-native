# Journal des versions

Une entrée par version, la plus récente en haut. La version vient de
`[workspace.package] version` dans `Cargo.toml` (voir `docs/DECISIONS.md`,
« Versions »).

## 0.11.1 — 2026-12-23

Affiches téléchargées d’avance (branche d’essai de l’habillage verre).

- **Accueil** : le mur télécharge lui-même les affiches qui lui manquent (44
  au plus), sans avoir à ouvrir Films › Récents et Séries › Récents.
- **Films et Séries** : à l’ouverture d’une catégorie, ses 300 premières
  affiches au plus sont téléchargées d’avance, pour défiler sans attendre.
- Deux affiches à la fois, vers le cache disque seulement ; arrêt en quittant
  l’écran (jamais pendant une lecture) ou après cinq échecs de suite.

## 0.11.0 — 2026-12-07

Habillage verre : l’app prend l’apparence de HeyWatchlist. **Branche d’essai** :
les règles de performance de `docs/MATERIEL.md` (Mi Box S 2e génération, 2 Go)
y sont levées, le flou et les fonds animés ne sont pas ménagés. Vu sur la
Mi Box (Android 11) le 2026-12-09 : accueil, Films, Séries et fiche film ; le
Direct et le lecteur n’y ont pas été ouverts.

- **Jetons et formes** : nouvelles couleurs (fond `#0C0C0F`, verre, bleu
  d’accent), formes à grands rayons (`Hs.shapes`), thème toujours sombre ; les
  captures des tests Roborazzi sont publiées en artefact de la CI.
- **Composants** : panneaux de verre floutés, boutons (un principal en
  dégradé bleu par écran), lignes et cartes au focus clair de la télécommande,
  affiches arrondies, badges, rails de progression et logos de chaînes
  refaits ; l’interrupteur allumé est plus lisible.
- **Accueil** : un mur d’affiches en défilement lent derrière des panneaux de
  verre teintés sombres, et des halos de couleur quand il n’y a pas d’affiche.
- **Films et Séries** : catégories dans un panneau de verre, grille d’affiches
  sur le fond à halos. Le fond ne suit plus l’affiche focalisée pendant le
  défilement (inutile, et le flou du panneau était refait à chaque
  déplacement) : l’ambiance d’une affiche n’apparaît qu’à l’ouverture de sa
  fiche. Mesuré sur la Mi Box : la grille passe de 51 à 57 images/s (55 en
  0.10.0).
- **Fiches** : ambiance de l’affiche en fond, résumé et boutons sur du verre ;
  le bouton « Lecture » est le bouton principal.
- **Direct** : chaînes, catégories et aperçu sur du verre ; sur l’aperçu vidéo,
  des bandeaux translucides sans flou.
- **Lecteur** : commandes et barres sur fond translucide sans flou, jamais de
  flou sur la vidéo.
- **Connexion et recherche** : mur d’affiches derrière le formulaire de
  connexion, champs en pastille, recherche sur verre.
- **Réglages et fenêtres modales** : rubriques et contenu sur du verre ;
  fenêtres modales sur un verre presque opaque (pas de flou dans un dialogue).
- **Android 11 et 12** : le mur d’affiches ne défile pas et l’ambiance change
  sans fondu ; une image du mur chargée ou une nouvelle ambiance redessine la
  source du flou, pour que le verre la suive.
- **Verre en retard sur le fond (Android 11 et 12)** : sur un écran immobile,
  le verre gardait l’ancien fond (panneau resté bleu sur une ambiance brune)
  jusqu’au prochain appui ; il suit maintenant le fond en une fraction de
  seconde.
- **Noms de catégories coupés (TV)** : le panneau des catégories des Films et
  Séries passe de 180 à 244 dp, celui des Réglages de 210 à 230 dp ; les
  affiches de la grille sont un peu plus étroites (environ 76 dp au lieu de
  81), avec des écarts resserrés. Le Direct ne change pas.
- **Ambiance d’une affiche sans couleur** : au lieu d’un fond gris et plat,
  l’image s’efface en partie et les halos de couleur reviennent.
- **Logo en verre** : le triangle de lecture devient un objet en verre dépoli
  à filet bleu, les deux ondes passent au bleu (plus de rouge), le mot « Hey
  Stream » est en Plus Jakarta Sans ExtraBold ; icône et bannière Android TV
  sur fond sombre à halo bleu, à la façon de HeyWatchlist.
- **Fluidité sur la Mi Box (Android 11)** : mesurée, la version en verre
  était hachée (accueil sans une suite de cinq images sans trou, grille à
  34 images/s contre 55 en 0.10.0). Le flou n’est plus refait pendant
  l’animation du focus, le décor fixe et le verre des tuiles sont gardés en
  texture, le halo de focus est rendu une seule fois, le fondu de la grille
  ne passe plus toute la grille hors écran : accueil à 59 images/s (60 en
  0.10.0), grille à 51 (55 en 0.10.0), pour 70 Mo de mémoire de plus
  (`docs/DESIGN.md`, « Mesures sur la Mi Box »). Sur Android 11 et 12,
  l’élément de verre focalisé ne passe plus au premier plan : la fin de son
  halo passe sous son voisin.
- **Mur de l’accueil resté vide** : après une première connexion ou une mise
  à jour, le mur n’avait pas d’affiches jusqu’au prochain lancement ; il est
  relu dès que le catalogue est rafraîchi.
- **Bas de la grille des Films et Séries** : les affiches s’effacent vers le
  transparent, sans rectangle sombre, et la dernière rangée remonte au-dessus
  du fondu.
- **Densité** : lignes du Direct et des catégories plus basses, grille des
  Films et Séries plus serrée (7 colonnes sur TV, 6 au téléphone, en-tête sur
  une ligne) et fiche film à grande affiche, carte de verre à sa hauteur et
  résumé de 6 lignes sur TV et tablette (`docs/DESIGN.md`, « Densité »).
- **Plein écran au téléphone** : barre d’état et boutons de navigation masqués
  dans toute l’app (un glissement depuis le bord les rappelle), pour gagner de
  la place ; tablette et TV inchangées.

## 0.10.0 — 2026-12-01

Catégorie « Récents » aux Films et aux Séries.

- **Récents** : une catégorie spéciale, après « Continuer » et « Favoris »,
  liste les **100 derniers** films ajoutés (aux Séries : les 100 dernières
  mises à jour), du plus récent au plus ancien. Elle suit les mêmes règles que
  les autres listes : catégories masquées et adultes verrouillées exclues,
  barre de progression et coche « vu » sur les affiches. Elle se range parmi
  les catégories que l'app rouvre au lancement. Aucun appel de plus au
  fournisseur et aucun identifiant de plus : elle se calcule à partir des
  dates déjà présentes dans les listes de films (`added`) et de séries
  (`last_modified`), désormais gardées dans le cache.
- Si le fournisseur ne donne aucune date, « Récents » reste masquée au lieu
  de s'afficher vide.
- Mise à jour : le catalogue des films et des séries enregistré par une
  version précédente n'a pas ces dates ; il est téléchargé de nouveau une
  fois, au premier lancement (le cache reste lisible en attendant).
- Cœur : migration 9 du cache (colonne `added`, index par date),
  `Catalog::latest` / `latest_count`, `LATEST_LIMIT`.

## 0.9.11 — 2026-11-05

Outils de mesure et écran « infos du flux » (lot 9 du plan de révision).

- **Infos du flux** : un appui long sur OK dans le lecteur (films et
  épisodes) ouvre un panneau en haut à gauche : codec, résolution, images par
  seconde et plage dynamique (SDR, HDR10, HLG, Dolby Vision) de la vidéo,
  débit vidéo, décodeur vidéo, audio (codec, voies, fréquence) et son décodeur,
  débit réseau mesuré, images perdues. Retour ou un nouvel appui long le
  ferme. Aucune adresse ni aucun identifiant n'y figure. Un appui court sur OK
  agit maintenant au relâchement (pause et commandes), pour qu'un appui long
  ne mette pas d'abord en pause.
- **Mesure** : l'APK testeur est profilable par adb (`<profileable>`, pour
  simpleperf, Perfetto et `am profile`) ; l'APK public reste fermé. Une
  variante de mesure (`-Pheystream.mesure=true`, jamais publiée) ajoute les
  traces Compose (`runtime-tracing`) pour voir dans Perfetto quelles
  fonctions composables coûtent dans la grille.
- Le commentaire du lecteur dit ce que fait vraiment l'extension FFmpeg
  (audio, et vidéo logicielle de secours) ; décision du 3 novembre : décodeur
  gardé.

## 0.9.10 — 2026-11-05

Accessibilité (lecteur d'écran), d'après l'analyse des arbres d'écran de la nuit
du 2 au 3 novembre.

- Affiches (Films, Séries, recherche) : la zone qui prend le focus porte
  maintenant le titre (« Heat (1995) »), avec « Vu » et l'avancement
  (« Heat (1995), 42 % regardé ») ; le titre écrit dessous sort de l'arbre
  d'accessibilité, il était lu deux fois. Le libellé d'action « appuyez deux
  fois pour titre », qui nommait l'action au lieu de lire le titre, disparaît.
- Aperçu vidéo du Direct : la zone se nomme (« Aperçu vidéo : France 2 »),
  au lieu d'être un bouton sans libellé.

Reste à vérifier avec TalkBack, avec Loïc devant la télé : l'état des
interrupteurs, et un parcours complet de l'accueil à un film.

## 0.9.9 — 2026-11-05

Parcours de mise à jour de l'appli (essais sur la Mi Box, 3 novembre).

- Le bouton d'installation dit l'étape : « Télécharger et installer »,
  « Téléchargement… 42 % », puis « Confirmez dans la fenêtre d'Android ». Il
  n'agit pas pendant le téléchargement. Pendant la confirmation, un appui
  rouvre la fenêtre de la **même** session d'installation (un deuxième appui
  en ouvrait une nouvelle) ; l'installateur ne répond que pour la session en
  cours, une session abandonnée ne peut plus afficher « annulée ».
- À la TV, le panneau annonce ce qu'Android va demander (« choisissez
  Installer, flèche droite » : la fenêtre met le focus sur « Annuler ») ; sur
  téléphone et tablette, le texte reste neutre. Une confirmation annulée affiche
  « Installation annulée. Rappuyez sur Installer pour reprendre », avec l'APK
  déjà téléchargé. Au retour à l'appli, si Android n'a plus la session,
  « Installer » redevient possible ; une installation annulée ne bloque plus la
  recherche quotidienne.
- L'autorisation « applis inconnues » ferme l'appli : la version voulue est
  retenue, et à la réouverture l'installation reprend sans appui (« Reprise de
  la mise à jour… » : la boîte s'ouvre, « Plus tard » annule la reprise). Le
  texte explique l'écran d'Android (à la TV : descendre jusqu'à Hey Stream
  avant d'appuyer sur OK) et ne promet plus une reprise qui n'avait pas lieu.
  Sur une box à profil professionnel, où l'interrupteur reste sans effet,
  l'aide renvoie vers le fichier APK de la page GitHub du projet.
- Nouvel interrupteur « Rechercher les mises à jour automatiquement »
  (Réglages › À propos, activé par défaut) : coupé, seule la recherche à la main
  interroge GitHub. Spec et politique de confidentialité à jour (30 octobre →
  5 novembre).
- Notes de version : les lignes de suite d'un même point sont rejointes (plus
  de décalage ni de mot seul en bout de ligne).

## 0.9.8 — 2026-11-05

Petits défauts relevés sur la Mi Box (essais des 2 et 3 novembre).

- Les boutons d'avance et de recul du lecteur disent leur pas réel : « Avancer
  de 30 s » (le bouton saute 30 s ; il était annoncé « 10 s »), « Reculer de
  10 s ». Le libellé est lu dans les constantes du lecteur, il ne peut plus
  s'en écarter.
- L'heure suit le réglage 12/24 h de l'appareil, plus la langue de l'appli :
  l'appli en anglais sur une box réglée en 24 h n'affiche plus « 11:48 PM »
  (accueil, Direct, programmes, dernière mise à jour du catalogue). Sans
  réglage posé, c'est l'usage de la langue du système qui décide, pas celui de
  l'appli (vérifié sur la Mi Box : `DateFormat.is24HourFormat` passait en 12 h
  dès que l'appli était en anglais). Un motif d'heure que le java.time
  d'Android ne connaît pas retombe sur le formatage de la langue.
- Sous-titre des tuiles de l'accueil : deux lignes au lieu d'une seule coupée
  net (« Chaînes et » en police agrandie).
- Lecteur : le sous-titre d'un épisode ne répète plus le code quand le
  fournisseur ne donne que « S01E01 » (« S1 · E1 · S01E01 » devient
  « S1 · E1 »), pour l'épisode en cours comme pour le suivant. Le nom de la
  série est retiré comme sur la fiche (nom du catalogue et de la fiche, avec
  ou sans l'année) et un code au milieu du titre ne laisse plus « - - ».
- Listes de catégories du Direct, des Films et des Séries à la TV : texte à
  13 sp au lieu de 14, pour que davantage de noms tiennent (les plus longs
  défilent toujours au focus).

## 0.9.7 — 2026-11-05

Trois défauts du Direct, relevés à la télécommande sur la Mi Box (essais des
2 et 3 novembre).

- Après une fermeture de l'appli par Android (mémoire), la télécommande
  retrouve le focus à la réouverture : l'indicateur « focus de départ donné »
  n'est plus restauré avec l'état sauvegardé alors que le focus, lui, est perdu.
- Le premier favori ajouté montre tout de suite la ligne Favoris. La ligne était
  bien créée (les catégories se rechargent à chaque changement de favoris),
  mais une liste paresseuse garde la ligne qu'elle montrait : la nouvelle,
  insérée en tête, se glissait au-dessus de la zone visible et n'apparaissait
  qu'en remontant la liste (vérifié sur la Mi Box). La liste des catégories
  remonte maintenant en haut pour la montrer ; le dernier favori retiré la
  fait disparaître, comme avant.
- Flèche droite depuis une catégorie : le focus entre sur la chaîne en aperçu
  si elle est affichée, sinon sur la première chaîne affichée, au lieu de la
  chaîne située « en face » de la catégorie.

## 0.9.6 — 2026-11-04

- Démarrage plus rapide après une installation ou une mise à jour : l'APK
  embarque un profil de référence (Baseline Profile) tiré de l'usage réel
  sur la Mi Box (démarrage, Direct, zapping, plein écran, Films, fiches,
  Séries, recherche), qui permet à Android de compiler à l'avance le code de
  l'appli et des bibliothèques au lieu d'attendre que l'usage le désigne. Le
  fichier de règles compte 15 086 méthodes et 3 457 classes ; le profil binaire
  embarqué passe de 5,6 à 10,9 Ko (R8 ignore les règles dont la classe est
  fusionnée ou générée à la compilation). Mi Box, démarrage à froid une fois le
  profil installé et l'appli compilée de force : ≈ 480 → ≈ 400 ms (−17 %, 16
  mesures de chaque côté). Après une installation simple, sans compilation
  forcée : le profil s'installe au premier lancement, et quand le système
  recompile l'appli (`compile -r bg-dexopt`) le démarrage passe de ≈ 535 à
  ≈ 370 ms (−31 %, deux manches) ; l'APK sans ce profil n'est pas recompilé
  par le système (≈ 535 ms, statut inchangé). Régénération : `ANDROID_SERIAL=… scripts/profil_reference.sh`.

## 0.9.5 — 2026-11-04

- Zapping plus rapide : le lecteur garde ses décodeurs ouverts d'une chaîne à
  l'autre (mode premier plan de Media3) au lieu de libérer puis recréer le
  décodeur matériel à chaque changement. Sur la Mi Box, la première image
  arrive ≈ 90 ms plus tôt (médiane 862 → 770 ms sur 40 zappings alternés) ;
  le décodeur est réutilisé sans reconfiguration deux fois sur trois. Les
  décodeurs sont rendus au système dès que l'app passe en arrière-plan, ou que
  le lecteur n'a pas servi depuis 30 s (navigation dans le catalogue).

## 0.9.4 — 2026-11-03

- Interface plus légère à l'œil, sans rien changer aux données ni aux noms :
  les lignes de catégories (Direct, Films, Séries) n'affichent plus leur
  compteur ; aux Films et aux Séries, le nombre de titres de la catégorie
  ouverte s'écrit une fois, dans l'en-tête de la grille (« ACTION  579 films »).
  Le Direct ne compte plus du tout les chaînes de chaque catégorie (moins de
  requêtes au chargement). Les aides ne restent plus affichées en permanence :
  « Maintenez OK sur une chaîne pour l'ajouter aux favoris » (Direct) n'apparaît
  que tant qu'il n'y a aucun favori, « Maintenez OK ou appuyez sur MENU… »
  (épisodes) que tant qu'aucun épisode n'est vu ni commencé. Un épisode sans
  titre n'écrit plus son numéro deux fois (« 2  Épisode 2 » devient
  « Épisode 2 », dans une liste où aucun épisode n'a de titre).
- Réglages, mêmes principes : textes d'introduction ramenés à une phrase
  (Contrôle parental, Langue des films et épisodes, Catalogue) ; l'option
  « Doublée » dit ce qu'elle fait (« Doublée, sans sous-titres ») ; la mise en
  garde sous « Se déconnecter » disparaît (la fenêtre de confirmation liste
  déjà ce qui sera effacé) ; « À propos » n'écrit la version du cœur que si elle
  diffère de celle de l'app, et les crédits n'écrivent plus quatre fois « Voir
  la licence » (le chevron suffit, le libellé reste pour l'accessibilité).

## 0.9.3 — 2026-11-03

- Erreurs du lecteur : le cœur décide de la suite selon le code HTTP du
  fournisseur (`playback_retry`). 509 : arrêt, « abonnement utilisé ailleurs » ;
  401 et 403 : arrêt, « compte expiré ou refusé » ; 404 : une seule relance,
  puis « flux introuvable » ; les autres codes et les coupures sans réponse
  gardent les relances après 1, 2, 4, 8, 8 et 8 s. Un format que l'appareil ne
  sait pas lire s'arrête aussitôt avec son message.
- Retour du réseau : après une panne de connexion, une reconnexion qui attend
  son délai part tout de suite, et une lecture abandonnée repart d'elle-même
  (jamais après un refus ou une panne du fournisseur, ni après un décodeur
  planté). Sans réseau, « Pas de connexion Internet » remplace
  « Reconnexion… ».
- Un décodeur matériel qui plante en cours de lecture est écarté jusqu'à la fin
  de l'app : la reprise, à la même position, en prend un autre.
- Direct trop en retard sur son bord (HLS) : retour au bord du direct (trois
  fois par fenêtre de 30 s), sans compter comme une panne.
- Le rafraîchissement automatique du catalogue (ouverture de l'app, tâche
  quotidienne) attend qu'aucun flux ne soit ouvert ; « Mettre à jour
  maintenant » part toujours.
- Télémétrie du testeur et rapports d'abandon : le code HTTP est joint à
  l'erreur de lecture, et un décodeur écarté est noté.

## 0.9.2 — 2026-11-03

- Langue des films et des épisodes : un réglage à trois valeurs dans
  Réglages › Langue. « Automatique » (piste par défaut du fichier, comme
  avant), « Doublée » (piste dans la langue de l'app, sans sous-titres, sauf
  les sous-titres forcés de cette langue) ou « Version originale sous-titrée »
  (la piste annoncée « VO », sinon la première dans une autre langue, avec les
  sous-titres complets dans la langue de l'app). Appliqué une fois au lancement
  (les sous-titres annoncés plus tard que l'audio, comme dans certains flux
  HLS, sont repris à leur arrivée) ; un choix fait ensuite dans le lecteur
  l'emporte, et chaque titre repart des pistes par défaut. Le cœur lit la
  langue d'une piste par son code (« fr », « fra », « fr-CA »…) ou son libellé
  (« VFF », « Français », « TRUEFRENCH »…), met « VFF » avant « VFQ » et
  l'audiodescription en dernier ; une piste « VOSTFR » est l'original, pas une
  version doublée. Pas pour le direct. Propre à l'abonnement.
- Dernière catégorie : le Direct, les Films et les Séries s'ouvrent sur la
  dernière catégorie ouverte, si elle s'ouvre encore (elle existe, n'est ni
  masquée ni verrouillée, et Favoris, Récents ou « Continuer » ne sont pas
  vides) ; sinon, comme avant. Aux Films et aux Séries, elle passe avant
  « Continuer ». Une chaîne venue de la recherche garde la priorité.

## 0.9.1 — 2026-11-03

- Code parental : l'ancien code est vérifié dès la première étape d'un
  changement (plus de nouveau code à saisir pour rien, et la vérification
  compte dans les 5 essais). Un bouton « Supprimer le code » apparaît dans
  les réglages, avec le code actuel ; ensuite, les catégories adultes sont
  verrouillées comme avant tout code (en ouvrir une propose d'en créer un).
- Vus : un film ou un épisode marqué « vu » à la main garde sa position. Il
  quitte « Continuer » et perd sa barre (la coche reste), mais la fiche
  propose toujours « Reprendre » ; « Marquer comme non vu » le ramène dans
  « Continuer ». Vu jusqu'au bout, la position est toujours effacée.
- Séries : quand un épisode est vu jusqu'au bout, « Continuer » propose le
  premier épisode suivant pas encore vu (saison suivante comprise), sans
  barre ; la fiche affiche « Lecture S1 · E6 ». À la fin de la série, elle
  quitte « Continuer ». Le cœur retient l'ordre des épisodes à l'ouverture
  de la fiche (migration 8 du catalogue).

## 0.9.0 — 2026-11-03

- Noms des films et des séries (les chaînes ne changent pas) : une seule
  espace entre les mots, aucune après « ( » ni avant « ) » (« 9 Bullets
  ( 2022) » devient « 9 Bullets (2022) ») ; un nom de fichier de publication
  devient un titre (« 15.Aout.2001.1080p.TF1.WEB-DL » donne « 15 Aout
  (2001) ») ; les mentions techniques en fin de nom disparaissent (« Dune
  (2021) FHD » donne « Dune (2021) » : HD, FHD, UHD, 4K, HDR, HEVC, x265…).
  MULTI, VOSTFR et VOST restent. Tout reste cherchable. Les noms qui peuvent
  changer sont recalculés à l'ouverture (migration 7 du catalogue).
- Fiches : le titre n'affiche plus l'année quand la ligne d'infos la montre
  déjà (« 22 Jump Street (2014) » au-dessus de « 2014 »). Les grilles la
  gardent : elle distingue « Dune (1984) » de « Dune (2021) ».
- Numérotation : la version 0.8.0 est sautée, la série continue en 0.9.x
  (`docs/DECISIONS.md`, « Versions »).

## 0.7.5 — 2026-11-02

- Noms : la mention de qualité en tête (« 4K », « 4KL », « UHD », « FHD »,
  « HD », aussi « |4K| » ou empilée avec « FR - ») est retirée du nom
  affiché, comme celle du français. « 4KL Black Box (2021) » devient
  « Black Box (2021) ». Elle reste cherchable : « 4k gravity » trouve la
  version 4K. Les noms qui peuvent en contenir une sont recalculés à
  l'ouverture (migration 6 du catalogue).
- TV : le titre sous les affiches tient sur deux lignes au lieu d'une, comme
  au doigt ; il ne défile plus au focus.

## 0.7.4 — 2026-11-02

- Lecture : tampon plafonné selon l'appareil, à la moitié du tas Java de
  l'app (entre 32 et 128 Mo, 64 Mo au plus sur une box de 2 Go). Sur une
  NVIDIA Shield, un film 4K occupait 161 Mo du tas (limite 192 Mo), au bord
  du manque de mémoire ; le plafond y est de 96 Mo, soit ~13 s d'une 4K à
  60 Mbit/s, et les 50 s maximales d'un flux HD.
- Recherche : les noms qui commencent par la requête passent en premier
  (« dune » : « Dune (1984) » avant « 4K Dune.Part.Two… »).

## 0.7.3 — 2026-10-31

- Connexion : un œil à droite du mot de passe l'affiche ou le masque, pour
  vérifier la saisie.
- Direct : sous l'aperçu, les 4 programmes connus (en cours, suivant et les
  deux d'après) avec leurs heures de début et de fin. Aucune requête en plus :
  ce sont les 4 déjà demandés au fournisseur.

## 0.7.2 — 2026-10-31

- APK testeur : numéro de version `X.Y.Z-t` (Réglages › À propos, données
  d'usage, rapports de plantage) et fichier `hey-stream-X.Y.Z-t.apk`, pour le
  distinguer de l'APK public d'un coup d'œil.

## 0.7.1 — 2026-10-31

- Données des testeurs stockées en Europe de l'Ouest : le stockage du
  service de collecte devient `hey-stream-donnees-eu` (WEUR). Premier APK
  testeur.

## 0.7.0 — 2026-10-31

- APK testeur (`hey-stream-X.Y.Z-testeur.apk`), remis par le propriétaire
  et jamais publié sur GitHub : il envoie ses données d'usage au service de collecte du projet
  (Cloudflare). Réponses entières du panneau, nettoyées sur l'appareil ;
  écrans, recherches, lectures (démarrage, coupures, formats, décodeurs,
  débit), erreurs, plantages, mémoire et appareil. Numéro aléatoire par
  appareil, jamais d'URL ni d'identifiant. Envoi par lots, jamais pendant
  une lecture ; aucune requête en plus vers le fournisseur. L'APK public
  n'envoie rien. L'APK testeur se met à jour depuis le service de
  collecte, l'APK public depuis GitHub.
- Service de collecte (`cloudflare/collecte`) : conservation un an, coupure
  à distance.

## 0.6.0 — 2026-10-30

- Mise à jour intégrée : à l'ouverture (une fois par jour au plus), l'app
  cherche une nouvelle version parmi les releases GitHub du projet et la
  propose (« Installer » ou « Plus tard », reproposée le lendemain) ; aussi
  dans Réglages › À propos › Rechercher une mise à jour. L'APK est vérifié
  (taille, empreinte SHA-256) puis confié à l'installateur d'Android ;
  favoris, reprise et abonnement sont gardés. La première fois, Android
  demande l'autorisation d'installer des applications et une confirmation ;
  ensuite (Android 12+), « Installer » suffit.
- Publication automatique : fusionner une PR qui monte la version publie la
  release.
- Outils de test cachés (sept appuis sur la version, dans Réglages › À
  propos) : « Enregistrer les réponses du fournisseur » pendant l'usage
  normal, sans requête en plus. Réponses nettoyées avant d'être écrites
  (identifiant, mot de passe, adresse du serveur, hôtes et jetons des URL,
  adresses IP), listes réduites à 300 entrées réparties, nombre de réponses
  plafonné par type. « Partager l'enregistrement » réunit tout en un fichier.
- Politique de confidentialité : vérification des mises à jour auprès de
  GitHub et outils de test.

## 0.5.1 — 2026-10-30

- Licence précisée : GPL-3.0 ou ultérieure, avec une exception pour les
  magasins d'applications.
- Réglages › À propos : listes complètes des bibliothèques Android et Rust
  avec le texte de leurs licences ; lien vers les sources du décodeur FFmpeg.

## 0.5.0 — 2026-10-29

- Nouveau logo (piste C) : triangle blanc aux coins arrondis, ondes bleu
  électrique et rouge vif, sans dégradé. Icône d'app, icône thématique,
  bannière Google TV et logo de l'accueil.
- Le nom s'écrit « Hey Stream » partout, logo compris.

## 0.4.0 — 2026-10-29

- Rapports de plantage anonymes (GlitchTip) : plantages, gels (ANR),
  paniques du cœur Rust (fichier et ligne) et lectures abandonnées après
  toutes les reconnexions (code d'erreur seul). Ni compte, ni identifiant
  d'installation ; URL, noms de serveur et adresses IP retirés de tout texte.
- Interrupteur « Envoyer des rapports de plantage anonymes » dans
  Réglages › À propos, activé par défaut ; coupé, plus rien ne part.
- Seulement dans l'APK release construit par la CI (clé `GLITCHTIP_DSN`) ;
  piles d'appel lisibles (code réduit, noms conservés).

## 0.3.1 — 2026-10-29

- Le cœur retire la mention du français des noms (films, séries, chaînes)
  à l'enregistrement du catalogue, et garde le nom d'origine. Une seule
  règle pour Android et la future app Apple ; les catalogues déjà
  enregistrés sont nettoyés à l'ouverture.
- Recherche sur le nom nettoyé : « fr » ne renvoie plus tout le catalogue.

## 0.3.0 — 2026-10-29

Polissage de l'interface, même style sur TV, tablette et téléphone.

- Élément sélectionné sur fond gris doux partout (plus de pilule blanche
  au doigt).
- Focus à la télécommande : contour bleu électrique autour de l'élément,
  ombre douce, agrandissement de 5 %. Champ de saisie actif bordé de bleu.
- Rouge vif pour les alertes (icônes d'erreur, abonnement expiré ou
  expirant sous 7 jours) et le cœur des favoris (trait rouge).
- Barre du haut fondue dans le fond, plus basse (48 dp).
- Marges et espacements sur une grille commune ; coins de 12 dp partout ;
  lignes de chaînes plus compactes au doigt.
- Le français, implicite, n'est plus écrit dans les noms de films, séries et
  chaînes (« FR - », « |FR| », « FR -4K », « (2016) FR », « _fr ») ; les
  autres langues et la qualité restent (« EN - Dune », « 4K Gravity ») et
  les catégories gardent leur nom.
- Direct, Films, Séries au doigt : plus de barre du haut ni d'en-tête de
  grille. Retour et titre en tête des catégories (la catégorie ouverte et
  son nombre y restent), heure sur l'aperçu vidéo du direct.
- Fiche série : onglets de saisons sur tous les appareils ; épisodes sur
  toute la largeur.

## 0.2.0 — 2026-10-29

Retours du Xiaomi Pad 7.

- Fiche film : durée juste quand le fournisseur envoie « 01:49 » ou 109
  secondes pour 1 h 49.
- Note arrondie à une décimale, virgule française (« 7,3 »).
- Épisodes : vrai titre (sans le nom de la série ni « S01E01 »), résumé
  court ; bouton « Lecture S1 · E2 ».
- Titres des affiches sur 2 lignes au doigt ; icône film ou série quand
  l'affiche manque.
- Accueil sur tablette : tuiles plus basses, centrées.
- Lecteur : commandes sur un dégradé posé sur l'image.
- Consignes d'appui long uniformisées.
- Direct et recherche : numéro de chaîne retiré (le logo et le nom suffisent).
- Réglages › Catalogue : date de la dernière mise à jour (« aujourd’hui à
  14:02 », « hier à … », « le 27 octobre 2026 à … »).

## 0.1.0 — 2026-10-29

Première app Android (téléphone, tablette, TV) : connexion, Direct en trois
panneaux, Films et Séries, fiches, lecteur unique, recherche, réglages,
contrôle parental. Adaptée au téléphone (densité compacte, gestes du
lecteur, avance et recul cumulables).
