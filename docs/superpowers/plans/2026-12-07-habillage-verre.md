# Habillage verre Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** donner à tous les écrans de l'app Android Hey Stream l'apparence de HeyWatchlist (verre flouté sur fonds riches), sans changer leur organisation.

**Architecture:** l'app est déjà pilotée par des jetons (`Hs.colors`, `Hs.dimens`) et une poignée de composants (`HsSurface`, `HsButton`, `PosterCard`). On change d'abord les jetons, puis ces composants, puis chaque écran reçoit un fond (halos, mur d'affiches ou ambiance) qui sert de source au flou. Le flou vient de la bibliothèque Haze ; sans source de flou, le verre devient opaque.

**Tech Stack:** Kotlin, Jetpack Compose (Foundation, Material 3 conservé), Haze 1.7.1, Coil 3, Robolectric et Roborazzi, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-07-habillage-verre-design.md` (maquettes : `…-maquettes.html`, même dossier ; captures des maquettes : `/config/workspace/hs-verre/maquette-*.png`, cadres « B »).

## Global Constraints

- Abréviations de chemins : `UI` = `android/app/src/main/java/io/github/shweepsi/heystream/ui`, `TEST` = `android/app/src/test/java/io/github/shweepsi/heystream/ui`.
- **Aucune compilation locale** : ni JDK, ni SDK Android, ni cargo sur cette machine. Ne jamais lancer `gradlew` ni `cargo`. On ne peut donc pas voir un test échouer avant de coder : chaque tâche écrit ses tests et son code, puis la CI tranche.
- **Vérification CI** (à la fin de chaque tâche) : `git push -u origin feat/habillage-verre`, puis `gh pr checks <PR> --watch --interval 60`. Attendu : « application (tests, APK de test, clippy Android) » en succès, en 21 min environ. En cas d'échec : `gh run view <id> --log-failed`, corriger, repousser.
- **Captures** : `gh run download <id> -n captures-<sha> -D /tmp/captures-<sha>`, puis lire les PNG et les comparer aux maquettes « B ». Elles montrent le verre de repli (pas de flou sous Robolectric).
- Ne jamais écrire qu'une chose a été compilée, testée ou vue si elle ne l'a pas été.
- Commits signés (`git commit -s`), un par tâche au moins, messages en français.
- `minSdk = 30` inchangé. Aucun changement sous `core/` ni `ffi/`.
- Toujours sombre. Police Inter, icônes Lucide et tailles de `Type.kt` inchangées. Material 3 reste pour `Text`, `Icon`, `LocalContentColor`, `MaterialTheme`.
- Aucun texte en dur : tout nouveau libellé va dans `strings.xml`, en français et en anglais.
- Aucune requête réseau ajoutée : les images du mur et de l'ambiance sont lues dans le cache seulement.
- Lecture intouchée : `player/VideoSurface.kt` reste un `SurfaceView`, aperçu et plein écran restent le même lecteur.
- Sur une vidéo ou dans une fenêtre modale (`Dialog`), pas de flou : teinte opaque ou translucide.
- Jamais d'appel au panneau du fournisseur depuis la CI ou un script (`CLAUDE.md`).

### Deux décisions du plan (la spec laisse les valeurs fines au constructeur)

Un verre clair (blanc à 9 %) posé sur une image très claire ne tient pas le contraste AA exigé par la spec. D'où :

1. **Sur le mur d'affiches** (accueil, connexion), les surfaces de verre prennent la teinte `chromeFill` (`#101015` à 68 %) avec le flou. Elles sont plus sombres que sur la maquette.
2. **L'image d'ambiance** (fiches, grilles) est plafonnée en luminance, pixel par pixel, à **0,13** : la teinte reste, les zones trop claires s'assombrissent. Le verre posé dessus reste clair, comme sur la maquette.

## Review Focus

- **Affiche très claire sous du texte** (fiche, grille, mur) : le texte et le texte secondaire gardent 4,5:1. Tests `ContrastTest` des tâches 4 et 6.
- **Changement de compte sans relancer l'app** : le mur ne montre plus les affiches de l'ancien compte. Test `WallPostersTest.resetForgetsThePreviousAccount`, tâche 4.
- **Touche maintenue dans une grille** : l'ambiance ne change pas à chaque affiche traversée, seulement une fois le focus posé. Test `AmbientTest.settledKeepsOnlyTheLastOfAQuickRun`, tâche 6.
- **Titre sans image, ou image absente du cache** : halos à la place de l'ambiance, affiche dessinée dans le mur, jamais d'écran noir. Tests `AmbientTest.withoutAnImageTheBackdropStillComposes` (tâche 6) et `PosterWallTest.anEmptyWallComposes` (tâche 4).
- **Animations supprimées dans le système** : mur fixe, focus sans agrandissement. Tests `PosterWallTest.theWallIsStillWithoutAnimations` (tâche 4) et `GlassControlsTest.focusDoesNotGrowWithoutAnimations` (tâche 3).

---

# Lot 1 : jusqu'à l'essai sur la Mi Box

### Task 1: Jetons, formes, version, captures en CI, pull request

**Files:**
- Modify: `UI/theme/Colors.kt` (tout le fichier), `UI/theme/Theme.kt:60-118`
- Create: `UI/theme/Shapes.kt`
- Modify: `Cargo.toml:8`, `Cargo.lock:698`, `Cargo.lock:2406`, `CHANGELOG.md` (tête), `docs/DESIGN.md` (tête), `docs/DECISIONS.md` (fin)
- Modify: `.github/workflows/android.yml:46-49` et après l'envoi de l'APK
- Test: `TEST/theme/Contrast.kt`, `TEST/theme/ContrastTest.kt`

**Interfaces:**
- Produces:
  - `HsColors` : champs `background`, `surface`, `surface2`, `separator`, `text`, `textSecondary`, `primary`, `primaryFill`, `primaryFillEnd`, `onPrimary`, `glassFill`, `glassFillFallback`, `glassBorder`, `glassHighlight`, `chromeFill`, `accent`, `error`, `success`, `warning`, `focusEdge` (tous `Color`). Plus de `isDark`.
  - `HsColors.Focus`, `.Alert`, `.Favorite` gardent leur nom ; `OnMedia`, `OnMediaText`, `MediaScrim`, `Video` inchangés.
  - `HsShapes(card, pill, poster, row, logo : RoundedCornerShape)`, `Hs.shapes`, `val CardRadius = 28.dp`, `fun concentric(parentRadius: Dp, padding: Dp): RoundedCornerShape`.
  - Tests : `fun contrast(foreground: Color, background: Color): Double`.

- [ ] **Step 1: Écrire le test de contraste**

`TEST/theme/Contrast.kt` : `contrast` compose `foreground` sur `background` (`compositeOver`) s'il est translucide, puis rend le rapport WCAG `(clair + 0,05) / (sombre + 0,05)` avec `Color.luminance()`.

`TEST/theme/ContrastTest.kt` (JUnit simple, sans Robolectric) :

```kotlin
class ContrastTest {
    private val c = DarkColors
    private val fallback = c.glassFillFallback.compositeOver(c.background)

    @Test fun textOnBackground() = assertTrue(contrast(c.text, c.background) >= 4.5)
    @Test fun secondaryTextOnBackground() = assertTrue(contrast(c.textSecondary, c.background) >= 4.5)
    @Test fun textOnFallbackGlass() = assertTrue(contrast(c.text, fallback) >= 4.5)
    @Test fun secondaryTextOnFallbackGlass() = assertTrue(contrast(c.textSecondary, fallback) >= 4.5)
    @Test fun whiteOnThePrimaryButton() {
        assertTrue(contrast(c.onPrimary, c.primaryFill) >= 4.5)
        assertTrue(contrast(c.onPrimary, c.primaryFillEnd) >= 4.5)
    }
    @Test fun accentsOnBackground() {
        assertTrue(contrast(c.primary, c.background) >= 4.5)
        assertTrue(contrast(c.error, c.background) >= 4.5)
    }
    @Test fun focusEdgeStandsOut() = assertTrue(contrast(c.focusEdge, c.background) >= 3.0)
}
```

- [ ] **Step 2: Remplacer les jetons dans `UI/theme/Colors.kt`**

`DarkColors` prend ces valeurs ; `LightColors` et `isDark` sont supprimés (thème toujours sombre).

| Champ | Valeur |
|---|---|
| `background` | `0xFF0C0C0F` |
| `surface` (transitoire, retiré à la tâche 12) | égal à `glassFillFallback` |
| `surface2` | blanc à 16 % |
| `separator` | blanc à 14 % |
| `text` | `0xFFF5F5F8` |
| `textSecondary` | `0xFFF5F5F8` à 72 % |
| `primary` | `0xFF4F9CF7` |
| `primaryFill`, `primaryFillEnd` | `0xFF2E74DB`, `0xFF2462C8` |
| `onPrimary` | blanc |
| `glassFill` | blanc à 9 % |
| `glassFillFallback` | `0xFF1B1B22` à 88 % |
| `glassBorder`, `glassHighlight` | blanc à 20 %, blanc à 42 % |
| `chromeFill` | `0xFF101015` à 68 % |
| `accent` | `0xFF7C5CFF` |
| `error`, `success`, `warning` | `0xFFFF8A80`, `0xFF5FD49A`, `0xFFF2B65A` |
| `focusEdge` | `0xFF8EC1FF` |

Dans le `companion` : `Focus = Color(0xFF8EC1FF)`, `Alert = Color(0xFFFF8A80)`, `Favorite = Color(0xFF4F9CF7)` ; `Blue` et `Red` supprimés.

- [ ] **Step 3: Créer `UI/theme/Shapes.kt` et brancher le thème**

`GlassShapes = HsShapes(card = 28 dp, pill = 50 %, poster = 16 dp, row = 18 dp, logo = 10 dp)`. `concentric` rend le rayon du parent moins la marge, jamais négatif. Dans `Theme.kt` : `LocalHsShapes`, `Hs.shapes`, la seule branche `darkColorScheme`, et la sélection de texte en `colors.primary` (poignée) et `colors.primary` à 35 % (fond).

- [ ] **Step 4: Version 0.11.0 et documentation**

- `Cargo.toml:8`, `Cargo.lock:698` et `:2406` : `0.10.0` devient `0.11.0`.
- `CHANGELOG.md`, en tête : `## 0.11.0 — 2026-12-07`, une phrase (« Habillage verre : l'app prend l'apparence de HeyWatchlist. Branche d'essai. »), puis une puce par tâche livrée, complétée au fil des tâches.
- `docs/DESIGN.md`, sous le titre : section « Habillage verre (branche d'essai) », trois lignes, qui renvoie à la spec et dit que sur cette branche elle remplace « Couleurs », « Formes et icônes » et « Focus et sélection ».
- `docs/DECISIONS.md`, à la fin : `## Habillage verre (2026-12-07)` : choix du propriétaire (voie B), contrainte de performance levée pour cette branche seulement, fusion dans `main` non décidée.

- [ ] **Step 5: Captures en CI (`.github/workflows/android.yml`)**

L'étape « Tests et Android Lint » devient `./gradlew --console=plain :app:testDebugUnitTest -Proborazzi.test.record=true :app:lintDebug`. Après l'envoi de l'APK, ajouter :

```yaml
      - name: Captures d'écran (Roborazzi)
        if: ${{ !cancelled() }}
        uses: actions/upload-artifact@v4
        with:
          name: captures-${{ github.sha }}
          path: android/app/build/outputs/roborazzi/
          if-no-files-found: error
          retention-days: 7
```

Si l'artefact est vide, remplacer la propriété par une étape `./gradlew --console=plain :app:recordRoborazziDebug` après les tests.

- [ ] **Step 6: Commit, push, pull request**

```bash
git add -A && git commit -s -m "Habillage verre : jetons, formes, version 0.11.0, captures en CI"
git push -u origin feat/habillage-verre
gh pr create --base main --head feat/habillage-verre \
  --title "Habillage verre (essai, ne pas fusionner sans décision)" --body-file /tmp/pr-verre.md
```

Corps de la PR : les trois titres de `.github/pull_request_template.md`. « Ce qui change » : l'essai, le lien vers la spec, la liste des tâches. « Comment c'est testé » : CI seulement, appareils à venir.

- [ ] **Step 7: Vérification CI**

Attendu : succès, artefacts `hey-stream-0.11.0-<sha>` et `captures-<sha>` (contient `home_tv.png`). Lire `home_tv.png` : fond `#0C0C0F`, accents bleus, organisation inchangée.

### Task 2: Verre, fond à halos, flou

**Files:**
- Modify: `android/gradle/libs.versions.toml`, `android/app/build.gradle.kts` (bloc `dependencies`)
- Create: `UI/components/GlassSurface.kt`, `UI/components/Backdrop.kt`
- Test: `TEST/components/GlassSurfaceTest.kt`

**Interfaces:**
- Consumes: `HsColors`, `Hs.shapes` (tâche 1).
- Produces:
  - `val LocalHazeState: ProvidableCompositionLocal<HazeState?>` (défaut `null`)
  - `fun Modifier.glass(shape: Shape, hazeState: HazeState?, colors: HsColors, tint: Color = colors.glassFill): Modifier`
  - `fun Modifier.chrome(shape: Shape, colors: HsColors): Modifier`
  - `fun glassEdge(colors: HsColors): Brush`
  - `@Composable fun GlassSurface(modifier: Modifier = Modifier, shape: Shape = Hs.shapes.card, tint: Color = Hs.colors.glassFill, content: @Composable BoxScope.() -> Unit)`
  - `@Composable fun AuroraBackground(modifier: Modifier = Modifier)`
  - `@Composable fun AppBackdrop(modifier: Modifier = Modifier, decor: @Composable BoxScope.() -> Unit = { AuroraBackground(Modifier.matchParentSize()) }, content: @Composable BoxScope.() -> Unit)`

- [ ] **Step 1: Écrire les tests** (`@RunWith(AndroidJUnit4::class)`, `createComposeRule()`, thème `HeyStreamTheme(isTv = true)`)

```kotlin
@Test fun withoutABackdropTheGlassShowsItsContent() {
    compose.setContent { HeyStreamTheme(isTv = true) { GlassSurface { Text("Direct") } } }
    compose.onNodeWithText("Direct").assertIsDisplayed()
}

@Test fun theBackdropGivesItsSurfacesABlurSource() {
    var state: HazeState? = null
    compose.setContent {
        HeyStreamTheme(isTv = true) { AppBackdrop { state = LocalHazeState.current; GlassSurface { Text("Direct") } } }
    }
    compose.onNodeWithText("Direct").assertIsDisplayed()
    assertNotNull(state)
}
```

- [ ] **Step 2: Ajouter Haze** : `haze = "1.7.1"`, `haze = { module = "dev.chrisbanes.haze:haze", version.ref = "haze" }`, `implementation(libs.haze)`.

- [ ] **Step 3: Écrire `GlassSurface.kt`**, d'après `ui/components/GlassSurface.kt` de HeyWatchlist

- `glass` : `clip(shape)`, puis `hazeEffect(hazeState, HazeStyle(backgroundColor = colors.background, tints = listOf(HazeTint(tint)), blurRadius = 24.dp, noiseFactor = 0.04f, fallbackTint = HazeTint(colors.glassFillFallback)))` si `hazeState` existe, sinon `background(colors.glassFillFallback)` ; puis `border(1.dp, glassEdge(colors), shape)`.
- `glassEdge` : dégradé vertical `0f → glassHighlight`, `0.35f → glassBorder`, `1f → glassBorder`.
- `chrome` : `clip(shape)`, `background(colors.chromeFill)`, même filet. Aucun flou.

- [ ] **Step 4: Écrire `Backdrop.kt`**

- `AuroraBackground` : deux dégradés radiaux dessinés, `primary` à 45 % centré à (15 %, 18 %) de rayon 0,6 × le plus grand côté, `accent` à 35 % centré à (90 %, 85 %) de rayon 0,7 ×.
- `AppBackdrop` : `rememberHazeState(blurEnabled = true)` (c'est ce qui active le flou sous Android 11), une boîte pleine taille sur `colors.background`, `decor` dans une boîte marquée `hazeSource(state)`, puis `content` avec `LocalHazeState` fourni.

- [ ] **Step 5: Commit, push, vérification CI.** Si Haze fait échouer le second test sous Robolectric, le retirer, garder le premier, et le noter dans le compte rendu de la tâche.

### Task 3: Focus en verre, boutons, effet d'appui

**Files:**
- Modify: `UI/components/HsSurface.kt`, `UI/components/Buttons.kt`, `UI/theme/Theme.kt`
- Create: `UI/components/Motion.kt`, `UI/components/FocusGlow.kt`
- Test: `TEST/components/GlassControlsTest.kt`

**Interfaces:**
- Consumes: `Modifier.glass`, `LocalHazeState`, `glassEdge` (tâche 2).
- Produces:
  - `enum class FocusStyle { Glass, Ring, Primary }`
  - `HsSurface` : trois paramètres de plus, `glass: Color? = null` (teinte du verre, `null` : pas de verre), `fill: Brush? = null` (prime sur `color`), `focusStyle: FocusStyle = FocusStyle.Glass`. Forme par défaut : `Hs.shapes.row`.
  - `internal fun focusScaleTarget(focused: Boolean, focusScale: Float, animations: Boolean): Float`
  - `@Composable fun rememberAnimationsEnabled(): Boolean`
  - `class PressVeil(color: Color, animated: Boolean) : IndicationNodeFactory`
  - `fun Modifier.focusGlow(alpha: () -> Float, shape: Shape, color: Color, radius: Dp = 30.dp): Modifier`

- [ ] **Step 1: Écrire les tests** (même montage TV que `TEST/FoundationFocusTest.kt` : `KeyboardInput`, `HeyStreamTheme(isTv = true)`)

```kotlin
@Test fun focusDoesNotGrowWithoutAnimations() {
    assertEquals(1f, focusScaleTarget(focused = true, focusScale = 1.05f, animations = false))
    assertEquals(1.05f, focusScaleTarget(focused = true, focusScale = 1.05f, animations = true))
    assertEquals(1f, focusScaleTarget(focused = false, focusScale = 1.05f, animations = true))
}

@Test fun everyButtonStyleClicks() {
    val clicked = mutableListOf<ButtonStyle>()
    tv { Column { ButtonStyle.entries.forEach { style -> HsButton(style.name, { clicked += style }, style = style) } } }
    ButtonStyle.entries.forEach { compose.onNodeWithText(it.name).performClick() }
    assertEquals(ButtonStyle.entries.toList(), clicked)
}

@Test fun aDisabledPrimaryButtonDoesNotClick() {
    var clicks = 0
    tv { HsButton("Lecture", { clicks++ }, style = ButtonStyle.Primary, enabled = false) }
    compose.onNodeWithText("Lecture").performClick()
    assertEquals(0, clicks)
}

@Test fun aGlassSurfaceTakesTheFocus() {
    val focus = FocusRequester()
    tv { HsSurface({}, Modifier.focusRequester(focus), glass = Hs.colors.glassFill) { Text("Direct") } }
    compose.runOnIdle { focus.requestFocus() }
    compose.onNode(hasText("Direct") and hasClickAction()).assertIsFocused()
}
```

- [ ] **Step 2: `Motion.kt`** : `rememberAnimationsEnabled` (lit `Settings.Global.ANIMATOR_DURATION_SCALE`, faux si 0) et `PressVeil` (voile de la couleur donnée, 150 ms), repris de `ui/components/Motion.kt` de HeyWatchlist. Dans `Theme.kt` : `LocalIndication provides PressVeil(colors.text.copy(alpha = 0.08f), animations)`.

- [ ] **Step 3: `HsSurface`**

- Fond : sélectionné → `colors.surface2` et filet de 1 dp blanc à 18 % ; sinon `fill`, sinon `glass` (par `Modifier.glass` avec `LocalHazeState.current`), sinon `color`.
- Agrandissement : `focusScaleTarget(focused, focusScale, rememberAnimationsEnabled())`, durée `FOCUS_ANIMATION_MS` inchangée.
- Focus, selon `focusStyle` (le contour bleu `focusRing` actuel disparaît) :

| Style | Dessin au focus |
|---|---|
| `Glass` | voile blanc à 20 % sur la surface, liseré intérieur de 2 dp `focusEdge`, reflet blanc à 80 % sur le bord haut, `focusGlow` en `primary` à 60 % (30 dp), ombre de 12 dp |
| `Ring` | contour de 2 dp `focusEdge` à 2 dp de la forme (le tracé de `focusRing` actuel, recoloré), `focusGlow` en `primary` à 75 % (28 dp) |
| `Primary` | aplat `0xFF3D86EA → 0xFF2A6AD4`, liseré intérieur de 2 dp `0xFFDBEAFF`, `focusGlow` en `primary` à 90 % (30 dp) |

- Au doigt : `indication = LocalIndication.current` à la place de `ripple()`.

- [ ] **Step 4: `FocusGlow.kt`** : halo flou dessiné derrière l'élément, de la couleur et du rayon donnés, d'opacité `alpha()`. Le moyen de dessin est libre ; il doit marcher sous Android 11.

- [ ] **Step 5: `Buttons.kt`**

| Style | `HsButton` |
|---|---|
| `Primary` | `fill` dégradé `primaryFill → primaryFillEnd`, texte `onPrimary`, reflet blanc 20 % → 0 à 60 % de la hauteur, halo `primaryFill` à 45 % dessous, `focusStyle = Primary`. Inactif : verre neutre, texte `textSecondary` |
| `Secondary`, `Surface` | `glass = colors.glassFill` |
| `Ghost` | inchangé |

Tous en `Hs.shapes.pill`. `HsIconButton` : `CircleShape`, verre sauf `Ghost`.

- [ ] **Step 6: Commit, push, vérification CI.** `FoundationFocusTest`, `SearchFocusTest`, `SettingsFocusTest` et `VodFocusTest` doivent rester verts.

### Task 4: Accueil : mur d'affiches et tuiles de verre

**Files:**
- Create: `UI/components/PosterWall.kt`, `UI/home/WallPosters.kt`
- Modify: `UI/AppGraph.kt`, `HeyStreamApp.kt` (à côté de `session`), `UI/home/HomeViewModel.kt:44-48`, `UI/home/HomeScreen.kt`
- Test: `TEST/home/WallPostersTest.kt`, `TEST/components/PosterWallTest.kt`, `TEST/theme/ContrastTest.kt`, `TEST/HomeScreenshotTest.kt`

**Interfaces:**
- Consumes: `AppBackdrop`, `AuroraBackground`, `HsSurface(glass = …)`, `rememberAnimationsEnabled` (tâches 2 et 3).
- Produces:
  - `class WallPosters(unlocked: suspend () -> Boolean, latest: suspend (Section, Int) -> List<CatalogItem>)`, constructeur secondaire `WallPosters(session: CoreSession, scope: CoroutineScope)` ; `val urls: StateFlow<List<String>>` ; `suspend fun load()` ; `fun reset()` ; `const val WALL_POSTERS = 44`.
  - `AppGraph(session, player, wall: WallPosters = WallPosters(unlocked = { true }, latest = { _, _ -> emptyList() }))` (par défaut : mur dessiné, pour les tests qui construisent un `AppGraph`), `HeyStreamApp.wall`.
  - `@Composable fun PosterWall(posters: List<String>, modifier: Modifier = Modifier)`, `@Composable fun WallVeil(modifier: Modifier = Modifier)`.
  - `internal fun wallRequest(context: PlatformContext, url: String): ImageRequest`, `internal fun wallDrift(loop: Float, animations: Boolean): Float`.
  - `internal const val WALL_DIM_CENTER = 0.40f`, `WALL_DIM_EDGE = 0.86f`, `WALL_STILL_DRIFT = 0.2f`.
  - `HomeContent(…, wall: List<String> = emptyList())`.

- [ ] **Step 1: Écrire `WallPostersTest`** (`runTest` ; `item(id, image)` construit un `CatalogItem` de `Section.MOVIES` nommé `"t$id"`, les autres champs vides)

```kotlin
private var unlocked = false
private var reads = 0
private var movies = listOf(item(1, "a"), item(2, null), item(3, " "), item(4, "a"), item(5, "b"))
private val wall = WallPosters(
    unlocked = { unlocked },
    latest = { section, _ -> reads++; if (section == Section.MOVIES) movies else emptyList() },
)

@Test fun readsOnceWhileLocked() = runTest {
    wall.load(); wall.load()
    assertEquals(listOf("a", "b"), wall.urls.value)   // sans image, vide ou en double : écarté
    assertEquals(2, reads)                             // films et séries, une seule fois
}
@Test fun staysEmptyOnceUnlocked() = runTest {
    unlocked = true; wall.load()
    assertEquals(emptyList<String>(), wall.urls.value); assertEquals(0, reads)
}
@Test fun neverRereadsAfterTheCodeIsEntered() = runTest {
    wall.load(); unlocked = true; movies = listOf(item(9, "adulte")); wall.load()
    assertEquals(listOf("a", "b"), wall.urls.value)
}
@Test fun anEmptyCatalogGivesAnEmptyWall() = runTest {
    movies = emptyList(); wall.load(); assertEquals(emptyList<String>(), wall.urls.value)
}
@Test fun resetForgetsThePreviousAccount() = runTest {
    wall.load(); wall.reset(); assertEquals(emptyList<String>(), wall.urls.value)
    movies = listOf(item(7, "c")); wall.load(); assertEquals(listOf("c"), wall.urls.value)
}
@Test fun aFailedReadCanBeRetried() = runTest {
    var closed = true
    val flaky = WallPosters(unlocked = { false }, latest = { _, _ -> if (closed) error("fermé") else listOf(item(1, "a")) })
    flaky.load(); assertEquals(emptyList<String>(), flaky.urls.value)
    closed = false; flaky.load(); assertEquals(listOf("a"), flaky.urls.value)
}
```

- [ ] **Step 2: Écrire `PosterWallTest` et compléter `ContrastTest`**

```kotlin
@Test fun wallImagesNeverTouchTheNetwork() =
    assertEquals(CachePolicy.DISABLED, wallRequest(context, "https://exemple.com/a.jpg").networkCachePolicy)
@Test fun theWallIsStillWithoutAnimations() {
    assertEquals(WALL_STILL_DRIFT, wallDrift(loop = 0.7f, animations = false)); assertEquals(0.7f, wallDrift(0.7f, true))
}
@Test fun anEmptyWallComposes() {
    compose.setContent { HeyStreamTheme(isTv = true) { AppBackdrop(decor = { PosterWall(emptyList()); WallVeil() }) { Text("Accueil") } } }
    compose.onNodeWithText("Accueil").assertIsDisplayed()
}
```

```kotlin
// ContrastTest : la pire affiche est blanche.
@Test fun tilesStayReadableOnAWhiteWall() {
    val wall = c.background.copy(alpha = WALL_DIM_CENTER).compositeOver(Color.White)
    val tile = c.chromeFill.compositeOver(wall)
    assertTrue(contrast(c.text, tile) >= 4.5); assertTrue(contrast(c.textSecondary, tile) >= 4.5)
}
@Test fun theClockStaysReadableAtTheTopOfAWhiteWall() {
    val top = c.background.copy(alpha = WALL_DIM_EDGE).compositeOver(Color.White)
    assertTrue(contrast(c.text, top) >= 4.5); assertTrue(contrast(c.textSecondary, top) >= 4.5)
}
```

`HomeScreenshotTest` : une capture de plus, `home_wall`, avec `wall = List(44) { "https://exemple.com/$it.jpg" }` (rien en cache : affiches dessinées).

- [ ] **Step 3: `WallPosters`**

`load()` ne fait rien si une lecture a déjà réussi. Sinon : si `unlocked()` est vrai, la liste reste vide et la lecture compte comme faite. Sinon lire `latest(Section.MOVIES, 22)` et `latest(Section.SERIES, 22)`, alterner film et série, garder les images non vides, sans doublon, 44 au plus. Une exception laisse la liste vide et la lecture à refaire. `reset()` vide la liste et rouvre la lecture. Le constructeur de session appelle `reset()` chaque fois que `session.state` n'est pas `SessionState.Ready`.

- [ ] **Step 4: `PosterWall` et `WallVeil`**, d'après `ui/components/PosterWall.kt` de HeyWatchlist

- 11 colonnes, écart de 12 dp, incliné de −9°, débordant de l'écran ; dérive verticale d'une boucle en 90 s, lue au dessin seulement ; `wallDrift` la fige à `WALL_STILL_DRIFT` sans animations.
- Chaque case : une affiche dessinée (dégradé à deux teintes, coins de 10 dp), et par-dessus l'image de `wallRequest` si elle est dans le cache. Une liste plus courte que le mur se répète.
- `wallRequest` : `networkCachePolicy(CachePolicy.DISABLED)`.
- `WallVeil` : `background` à `WALL_DIM_CENTER` au centre, dégradé jusqu'à `WALL_DIM_EDGE` sur le quart haut et le quart bas.

- [ ] **Step 5: `HomeScreen.kt`**

- Racine : `AppBackdrop(decor = { AuroraBackground(Modifier.matchParentSize()); PosterWall(wall, Modifier.matchParentSize()); WallVeil(Modifier.matchParentSize()) })` à la place de `.background(Hs.colors.background)`.
- `HomeTile` : `glass = Hs.colors.chromeFill`, `shape = Hs.shapes.card`, plus de `color`.
- Ligne d'abonnement : dans une pastille `background` à 86 %, texte `colors.error` en gras si elle demande l'attention, sinon `textSecondary`.
- `HomeViewModel(session, wall)` : expose `wall.urls` et lance `wall.load()` à sa création.

- [ ] **Step 6: Commit, push, vérification CI.** Lire `home_tv.png` et `home_wall_tv.png` à côté de `maquette-accueil.png` (cadre B, tuiles plus sombres attendues).

- [ ] **Step 7: Émulateur Android 11**

```bash
gh workflow run android --ref feat/habillage-verre
gh run watch "$(gh run list --workflow android --event workflow_dispatch --limit 1 --json databaseId -q '.[0].databaseId')"
```

Attendu : le job « émulateur (connexion, catalogue, direct) » réussit. Il tourne sous l'API 30 et traverse l'accueil : le flou expérimental de Haze ne plante donc pas sous Android 11.

## ARRÊT : essai du propriétaire

Rien du lot 2 ne commence avant sa réponse. Lui donner le lien de la dernière exécution de la PR (artefact `hey-stream-0.11.0-<sha>`), et lui demander d'essayer l'accueil sur la Mi Box (Android 11) et la tablette : le verre est-il flouté, le flou suit-il le mur, le focus se voit-il ? Si le flou n'apparaît pas sur la Mi Box, lui demander de choisir entre le verre de repli sur la box et un flou écrit à la main. Ne pas choisir à sa place.

---

# Lot 2 : les autres écrans

Chaque tâche se termine par : commit, push, vérification CI, lecture des captures concernées à côté des maquettes.

### Task 5: Composants partagés (affiches, barres, badges, lignes)

**Files:**
- Modify: `UI/components/Media.kt`, `UI/components/Rows.kt`, `UI/components/Chrome.kt:95-110`
- Test: `TEST/PosterSemanticsTest.kt` (inchangé, doit rester vert), `TEST/components/GlassControlsTest.kt`

**Interfaces:**
- Consumes: `FocusStyle`, `Hs.shapes`, `glassEdge`.
- Produces: `fun Modifier.imageEdge(shape: Shape, color: Color): Modifier` (filet intérieur de 1 dp dessiné sur l'image).

- [ ] **Step 1: Test** : dans `GlassControlsTest`, `aPosterTakesTheFocusAndClicks` (un `PosterCard("Mirage", null, { clicks++ })` reçoit le focus par `FocusRequester`, `assertIsFocused()`, puis `performClick()` donne `clicks == 1`).
- [ ] **Step 2: `Media.kt`** : `PosterCard` en `Hs.shapes.poster`, `focusStyle = FocusStyle.Ring`, `imageEdge(shape, colors.glassBorder)`, titre en demi-gras quand `LocalSurfaceFocused` est vrai. `ProgressRail` hors image : barre `colors.primary` sur rail `colors.surface2`. `LiveBadge` en `Hs.shapes.pill`. `ChannelLogo` en `Hs.shapes.logo`.
- [ ] **Step 3: `Rows.kt`** : `CategoryRow` en `Hs.shapes.pill`. **`Chrome.kt`** : `HsTopBar` perd son `.background(Hs.colors.background)`.
- [ ] **Step 4: Commit, push, vérification CI.**

### Task 6: Ambiance, puis Films et Séries

**Files:**
- Create: `UI/components/Ambient.kt`
- Modify: `UI/vod/VodScreen.kt` (racines `:199` et `:224`, séparateur `:250`, `CategoriesPanel:329`, `GridPane:378`, `PosterItem:545`, `PosterPlaceholder:574-582`, `GridHeader:590`)
- Test: `TEST/components/AmbientTest.kt`, `TEST/theme/ContrastTest.kt`, `TEST/vod/VodFocusTest.kt` et `VodScreenshotTest.kt` (inchangés, verts)

**Interfaces:**
- Consumes: `AppBackdrop`, `AuroraBackground`, `GlassSurface`, `wallRequest` (même règle : cache seulement).
- Produces:
  - `internal const val AMBIENT_MAX_LUMINANCE = 0.13f`
  - `internal fun capLuminance(argb: Int, max: Float = AMBIENT_MAX_LUMINANCE): Int`
  - `internal fun ambientBitmap(source: Bitmap): Bitmap`
  - `internal fun <T> Flow<T>.settled(millis: Long = 300): Flow<T>`
  - `@Composable fun AmbientBackdrop(imageUrl: String?, dimTop: Float, dimBottom: Float, modifier: Modifier = Modifier)`
  - `const val AMBIENT_GRID_TOP = 0.60f`, `AMBIENT_GRID_BOTTOM = 0.82f`, `AMBIENT_DETAIL_TOP = 0.42f`, `AMBIENT_DETAIL_BOTTOM = 0.70f`

- [ ] **Step 1: Écrire `AmbientTest` et compléter `ContrastTest`**

`AmbientTest` tourne sous Robolectric avec `@GraphicsMode(GraphicsMode.Mode.NATIVE)`, comme `TEST/HomeScreenshotTest.kt` (vrais pixels de `Bitmap`).

```kotlin
@Test fun brightPixelsAreCapped() {
    assertTrue(Color(capLuminance(0xFFFFFFFF.toInt())).luminance() <= 0.131f)
    val green = Color(capLuminance(0xFF00FF00.toInt()))
    assertTrue(green.luminance() <= 0.131f); assertTrue(green.green > green.red && green.green > green.blue)   // teinte gardée
}
@Test fun darkPixelsAreUntouched() = assertEquals(0xFF101830.toInt(), capLuminance(0xFF101830.toInt()))
@Test fun theAmbientBitmapIsSmallAndCapped() {
    val out = ambientBitmap(Bitmap.createBitmap(300, 450, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) })
    assertEquals(32, out.width); assertTrue(Color(out.getPixel(16, 24)).luminance() <= 0.131f)
}
@Test fun settledKeepsOnlyTheLastOfAQuickRun() = runTest {
    val seen = flow { emit("a"); delay(100); emit("b"); delay(100); emit("c"); delay(1_000) }.settled(300).toList()
    assertEquals(listOf("c"), seen)
}
@Test fun withoutAnImageTheBackdropStillComposes() {
    compose.setContent { HeyStreamTheme(isTv = true) { AppBackdrop(decor = { AmbientBackdrop(null, 0.42f, 0.70f) }) { Text("Fiche") } } }
    compose.onNodeWithText("Fiche").assertIsDisplayed()
}
```

```kotlin
// ContrastTest : la zone la plus claire possible d'une ambiance, sous un verre clair.
private fun underGlass(dim: Float): Color {
    val brightest = Color(capLuminance(0xFFFFFFFF.toInt()))
    return c.glassFill.compositeOver(c.background.copy(alpha = dim).compositeOver(brightest))
}
@Test fun aCardStaysReadableOnTheBrightestAmbient() = listOf(AMBIENT_DETAIL_TOP, AMBIENT_GRID_TOP).forEach { dim ->
    assertTrue(contrast(c.text, underGlass(dim)) >= 4.5); assertTrue(contrast(c.textSecondary, underGlass(dim)) >= 4.5)
}
```

- [ ] **Step 2: `Ambient.kt`**

- `capLuminance` : si la luminance du pixel dépasse `max`, multiplier ses trois composantes linéaires par `max / luminance` ; alpha inchangé.
- `ambientBitmap` : réduire à 32 px de large (hauteur au prorata), trois passes de flou de boîte de rayon 2, puis `capLuminance` sur chaque pixel. Pur Kotlin : marche sous Android 11.
- `AmbientBackdrop` : `AuroraBackground` dessous ; l'image est demandée au cache seulement, passée par `ambientBitmap`, étirée plein cadre, en fondu de 300 ms (aucun si les animations sont coupées) ; par-dessus, dégradé vertical de `background` de `dimTop` à `dimBottom`. Sans image : les halos seuls.
- `settled` : `debounce(millis)` puis `distinctUntilChanged()`.

- [ ] **Step 3: `VodScreen.kt`**

- Racines : `AppBackdrop(decor = { AmbientBackdrop(settledUrl, AMBIENT_GRID_TOP, AMBIENT_GRID_BOTTOM) })`. `settledUrl` : l'image de l'affiche qui a le focus, passée par `settled()` ; `null` au doigt.
- `PosterItem` : nouveau paramètre `onFocused: (String?) -> Unit`, appelé avec l'image quand l'affiche prend le focus.
- `CategoriesPanel` dans un `GlassSurface` (marge intérieure de 16 dp) ; le séparateur vertical de la ligne 250 disparaît.
- `GridHeader` : nom de la catégorie en `Hs.type.headline`, compte dessous en `Hs.type.small` et `textSecondary`.
- Bas de la grille : dégradé de 64 dp vers `background` à 92 %.
- `PosterPlaceholder` en `Hs.shapes.poster`.

- [ ] **Step 4: Commit, push, vérification CI.** Comparer `vod_movies_tv.png` à `maquette-films.png`.

### Task 7: Fiches film et série

**Files:**
- Modify: `UI/detail/DetailUi.kt` (`DetailFrame:73`, `PosterLayout:96-122`, `FavoriteButton:235`), `UI/detail/MovieDetailScreen.kt:75`, `UI/detail/SeriesDetailScreen.kt` (`SeriesBody:123`, `SeasonTabs:257`, `EpisodeItem:338`), `UI/theme/Lucide.kt`
- Test: `TEST/detail/DetailScreenshotTest.kt`, `DetailKeysTest.kt`, `DetailRelockTest.kt` (appels mis à jour, verts)

**Interfaces:**
- Consumes: `AmbientBackdrop`, `AMBIENT_DETAIL_TOP`, `AMBIENT_DETAIL_BOTTOM`, `GlassSurface`, `imageEdge`.
- Produces: `DetailFrame(imageUrl: String?, …)` (nouveau premier paramètre) ; `Lucide.HeartFilled` (même tracé que `Heart`, rempli).

- [ ] **Step 1: Tests** : passer l'image de la fixture à chaque appel de `DetailFrame`. Aucun test de touches ni de reverrouillage ne change.
- [ ] **Step 2: `DetailUi.kt`** : `DetailFrame` enveloppe son contenu dans `AppBackdrop(decor = { AmbientBackdrop(imageUrl, AMBIENT_DETAIL_TOP, AMBIENT_DETAIL_BOTTOM) })`. Affiche en `Hs.shapes.poster` avec `imageEdge`. Colonne de droite dans un `GlassSurface` (marge de 28 dp à la TV, 20 dp au doigt). `FavoriteButton` : `Lucide.HeartFilled` teinté `colors.primary` si favori, sinon `Lucide.Heart` en couleur de texte.
- [ ] **Step 3: Série** : saisons et épisodes dans un second `GlassSurface` sous le premier ; onglets de saison en pastilles ; un seul bouton principal par écran (les autres boutons de `SeriesBody` passent en `Secondary`).
- [ ] **Step 4: Commit, push, vérification CI.** Comparer à `maquette-fiche.png`.

### Task 8: Direct

**Files:**
- Modify: `UI/live/LiveContent.kt` (racine `:130`, `CategoriesPanel:377-408`, `ChannelsPanel:450-471`, `PreviewPanel:668`, `NowBlock:711`, `LiveToast:798-809`), `UI/live/LiveVideo.kt:80-93` et `:179-194`
- Test: `TEST/live/LiveInteractionTest.kt`, `LiveRelockTest.kt`, `LivePagingTest.kt`, `LiveScreenshotTest.kt` (inchangés, verts)

**Interfaces:**
- Consumes: `AppBackdrop`, `GlassSurface`, `Modifier.chrome`, `imageEdge`, `ProgressRail`.

- [ ] **Step 1: `LiveContent.kt`** : racine en `AppBackdrop` (halos). Les trois panneaux deviennent trois `GlassSurface` séparés de 12 dp, sans trait `endLine` ni fond `colors.surface`. Lignes de chaîne en `Hs.shapes.row`. `LiveToast` : `chrome(Hs.shapes.pill, colors)`, texte `colors.text`.
- [ ] **Step 2: `LiveVideo.kt`** : aperçu en `Hs.shapes.poster` avec `imageEdge` à la place du `border` ; plein écran inchangé (`RectangleShape`). Les pastilles posées sur la vidéo (`:179-194`) prennent `chrome(…)` à la place de `MediaScrim`. Le composable `VideoSurface` et sa place dans l'arbre ne bougent pas.
- [ ] **Step 3: Commit, push, vérification CI.** Comparer à `maquette-direct.png` (cadre « A et B »).

### Task 9: Lecteur

**Files:**
- Modify: `UI/player/PlayerContent.kt` (`:376-377`, `:517-518`, `:546-547`, `TrackMenuPanel:937-959`, `NextEpisodeCard:1021-1032`, `FailureCard:1067-1079`), `UI/player/StreamInfoUi.kt:53`
- Test: `TEST/player/*Test.kt` (inchangés, verts)

**Interfaces:**
- Consumes: `Modifier.chrome`, `Hs.shapes`.

- [ ] **Step 1** : chaque `.background(HsColors.MediaScrim)` et `.background(Hs.colors.surface)` listé devient `chrome(shape, colors)` : `Hs.shapes.pill` pour les pastilles, `Hs.shapes.card` pour le menu des pistes, la carte de l'épisode suivant, la carte d'erreur et le panneau d'infos. Le voile `ControlsScrim` et la barre d'avancement (`HsColors.OnMedia`) ne changent pas.
- [ ] **Step 2: Commit, push, vérification CI.** Tous les tests du lecteur (touches, gestes, reprise, avance) restent verts.

### Task 10: Connexion et Recherche

**Files:**
- Create: `UI/components/Fields.kt`
- Modify: `UI/login/LoginScreen.kt` (racine `:106`, `LoginField:188-226`), `UI/search/SearchScreen.kt` (racine `:144`, `SearchField:190-232`, `ChannelResult:349-353`), `UI/settings/SettingsDialogs.kt:149`
- Test: `TEST/HomeScreenshotTest.kt` (captures `login`), `TEST/search/SearchFocusTest.kt`, `SearchScreenshotTest.kt` (verts)

**Interfaces:**
- Consumes: `AppBackdrop`, `PosterWall`, `WallVeil`, `GlassSurface`.
- Produces: `fun Modifier.field(focused: Boolean, shape: Shape, colors: HsColors): Modifier` (fond `surface2`, filet de 2 dp `primary` si `focused`, sinon 1 dp `glassBorder`).

- [ ] **Step 1: `Fields.kt`**, puis remplacer par `field(…)` les trois paires `border` / `background` (`LoginScreen:225-226`, `SearchScreen:231-232`, `SettingsDialogs:149`). Champs en `Hs.shapes.pill`.
- [ ] **Step 2: Connexion** : racine `AppBackdrop(decor = { AuroraBackground(…); PosterWall(emptyList(), …); WallVeil(…) })` ; le formulaire dans `GlassSurface(tint = Hs.colors.chromeFill)`.
- [ ] **Step 3: Recherche** : racine en `AppBackdrop` (halos) ; `ChannelResult` avec `glass = Hs.colors.glassFill` à la place de `color = Hs.colors.surface`.
- [ ] **Step 4: Commit, push, vérification CI.**

### Task 11: Réglages et fenêtres modales

**Files:**
- Modify: `UI/settings/SettingsContent.kt` (racine `:229`, `SectionList:265`, `Pane:304`, `SectionTabs:407-419`, `SwitchMark:523-542`, séparateur `:827`), `UI/settings/SettingsDialogs.kt:69` et `:137`, `UI/components/ParentalPin.kt:201`, `:235-236`, `:280`, `:297`, `UI/update/UpdateUi.kt:68`
- Test: `TEST/settings/SettingsFocusTest.kt`, `SettingsScreenshotTest.kt`, `TEST/update/UpdateUiTest.kt`, `TEST/FoundationFocusTest.kt` (verts)

**Interfaces:**
- Consumes: `AppBackdrop`, `GlassSurface`, `Modifier.glass`.

- [ ] **Step 1: Réglages** : racine en `AppBackdrop` (halos) ; `SectionList` et `Pane` chacun dans un `GlassSurface` ; `SectionTabs` en pastilles ; `SwitchMark` coché en `colors.primary` (rond `onPrimary`), décoché en `surface2`.
- [ ] **Step 2: Fenêtres modales** : les quatre cartes (`SignOutPanel`, `LicensePanel`, `PinPad`, `UpdatePanel`) remplacent `.background(Hs.colors.surface, RoundedCornerShape(dimens.radius))` par `glass(Hs.shapes.card, LocalHazeState.current, Hs.colors)`. Dans une `Dialog`, `LocalHazeState` vaut `null` : le verre de repli s'applique de lui-même. Touches du pavé du code parental : rondes, `glass = Hs.colors.glassFill`.
- [ ] **Step 3: Commit, push, vérification CI.**

### Task 12: Nettoyage et documentation finale

**Files:**
- Modify: `UI/theme/Colors.kt`, `UI/theme/Dimens.kt`, tout fichier encore concerné par les recherches ci-dessous, `CHANGELOG.md`, `docs/DESIGN.md`

- [ ] **Step 1: Retirer les jetons transitoires** : `HsColors.surface`, `HsColors.Focus`, `.Alert`, `.Favorite` (remplacés par `colors.focusEdge`, `colors.error`, `colors.primary`), `HsDimens.radius` et `badgeRadius` (remplacés par `Hs.shapes`).
- [ ] **Step 2: Vérifier qu'il n'en reste rien**

```bash
rtk bypass grep -rnE "colors\.surface\b|HsColors\.(Focus|Alert|Favorite)|dimens\.(radius|badgeRadius)|ripple\(" android/app/src/main/java
```

Attendu : aucune ligne.

- [ ] **Step 3: Documentation** : `CHANGELOG.md` (entrée 0.11.0 complète, une puce par écran) ; `docs/DESIGN.md` (la section « Habillage verre » décrit jetons, formes, focus, fonds, et les deux décisions du plan sur la lisibilité).
- [ ] **Step 4: Commit, push, vérification CI**, puis relire toutes les captures TV à côté des quatre maquettes et lister les écarts restants.
- [ ] **Step 5: Compte rendu au propriétaire** : lien de l'APK, écrans faits, écarts connus avec les maquettes, ce qui n'a été vu que par la CI et jamais sur appareil.
