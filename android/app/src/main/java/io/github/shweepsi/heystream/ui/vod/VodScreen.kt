package io.github.shweepsi.heystream.ui.vod

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy as LayerCompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import io.github.shweepsi.heystream.R
import io.github.shweepsi.heystream.core.Section
import io.github.shweepsi.heystream.ui.appGraph
import io.github.shweepsi.heystream.ui.components.AppBackdrop
import io.github.shweepsi.heystream.ui.components.CategoryRow
import io.github.shweepsi.heystream.ui.components.GlassSurface
import io.github.shweepsi.heystream.ui.components.LoadingState
import io.github.shweepsi.heystream.ui.components.MessageState
import io.github.shweepsi.heystream.ui.components.PanelBackHeader
import io.github.shweepsi.heystream.ui.components.PanelLabel
import io.github.shweepsi.heystream.ui.components.ParentalPinDialog
import io.github.shweepsi.heystream.ui.components.PinPurpose
import io.github.shweepsi.heystream.ui.components.PosterCard
import io.github.shweepsi.heystream.ui.components.POSTER_TITLE_GAP
import io.github.shweepsi.heystream.ui.components.POSTER_TITLE_LINES
import io.github.shweepsi.heystream.ui.components.isMeteredNetwork
import io.github.shweepsi.heystream.ui.components.posterTitleStyle
import io.github.shweepsi.heystream.ui.components.prefetchPoster
import io.github.shweepsi.heystream.ui.components.prefetchPosters
import io.github.shweepsi.heystream.ui.currentLocale
import io.github.shweepsi.heystream.ui.theme.Hs
import io.github.shweepsi.heystream.ui.theme.Lucide
import io.github.shweepsi.heystream.ui.toUiText
import java.text.NumberFormat
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Films ou séries : catégories à gauche, grille d'affiches à droite. */
@Composable
fun VodScreen(section: Section, onOpenItem: (Long) -> Unit, onBack: () -> Unit) {
    val session = appGraph().session
    val viewModel = viewModel { VodViewModel(session, section) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pin by viewModel.pin.collectAsStateWithLifecycle()
    // « Continuer » est une simple liste ; les autres catégories sont paginées.
    val pagingKey = state.selected?.takeIf { it != CategoryKey.Continue }
    val pagedFlow = remember(pagingKey) { pagingKey?.let(viewModel::pagedItems) }
    val pagedItems = pagedFlow?.collectAsLazyPagingItems()
    // Premières affiches de la catégorie ouverte, téléchargées d'avance tant que l'écran est
    // affiché (jamais pendant une lecture ni en données mobiles) ; celles à l'écran passent d'abord.
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(pagingKey, context, lifecycle) {
        if (pagingKey == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            delay(PREFETCH_DELAY_MILLIS)
            if (isMeteredNetwork(context)) return@repeatOnLifecycle
            prefetchPosters(viewModel.firstPosters(pagingKey), fetch = { prefetchPoster(context, it) })
        }
    }
    // Affiche ouverte en dernier : le focus y revient au retour de la fiche.
    var lastOpened by rememberSaveable { mutableStateOf<Long?>(null) }
    BackHandler(onBack = onBack)
    VodContent(
        state = state,
        pagedItems = pagedItems,
        onCategoryClick = viewModel::onCategoryClick,
        onOpenItem = { id ->
            lastOpened = id
            onOpenItem(id)
        },
        onRetry = viewModel::retry,
        onRefreshCatalog = viewModel::refreshCatalog,
        onBack = onBack,
        focusPosterId = lastOpened,
    )
    pin?.let { request ->
        ParentalPinDialog(
            purpose = if (request.create) PinPurpose.Create else PinPurpose.Unlock,
            onSuccess = viewModel::onPinSuccess,
            onDismiss = viewModel::onPinDismiss,
        )
    }
}

/** Attente avant de télécharger d'avance : les affiches visibles d'abord, rien si on ne fait que passer. */
private const val PREFETCH_DELAY_MILLIS = 1_000L

/** Images laissées à un élément pour être composé avant de lui donner le focus (1 s environ). */
private const val FOCUS_FRAMES = 60

/**
 * Écran sans logique (captures d'écran). [pagedItems] : grille de la
 * catégorie ouverte, sauf « Continuer » ([VodUiState.continueItems]).
 * [focusPosterId] : affiche qui reprend le focus (retour d'une fiche) ; à
 * défaut, la catégorie ouverte le prend.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VodContent(
    state: VodUiState,
    pagedItems: LazyPagingItems<PosterUi>?,
    onCategoryClick: (VodCategory) -> Unit,
    onOpenItem: (Long) -> Unit,
    onRetry: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onBack: () -> Unit,
    focusPosterId: Long? = null,
) {
    val dimens = Hs.dimens
    val isTv = dimens.isTv
    val title = stringResource(if (state.section == Section.SERIES) R.string.vod_title_series else R.string.vod_title_movies)
    val categoryRequester = remember { FocusRequester() }
    val restore = remember { FocusRestore(focusPosterId.takeIf { isTv }) }
    val categoriesState = rememberLazyListState()
    val latestState by rememberUpdatedState(state)

    // Télécommande : l'affiche ouverte en dernier, sinon la catégorie ouverte.
    LaunchedEffect(Unit) {
        if (!isTv) return@LaunchedEffect
        snapshotFlow { restore.settled }.first { it }
        if (restore.restored) return@LaunchedEffect
        snapshotFlow { latestState.categories.isNotEmpty() }.first { it }
        val opening = latestState
        // Catalogue vide (pas en téléchargement) : « Réessayer » prend le focus.
        if (opening.selected == null && !opening.downloading) return@LaunchedEffect
        // La catégorie ouverte peut être hors de la liste affichée (liste défilée) :
        // elle n'est pas composée, et ne pourrait pas prendre le focus.
        val layout = snapshotFlow { categoriesState.layoutInfo }.first { it.totalItemsCount > 0 }
        val index = opening.categories.indexOfFirst { it.key == opening.selected }.coerceAtLeast(0)
        if (layout.visibleItemsInfo.none { it.index == index }) categoriesState.scrollToItem(index)
        categoryRequester.requestWhenAttached()
    }

    val grid = @Composable { modifier: Modifier, edge: Dp, bottom: Dp ->
        GridPane(
            state = state,
            pagedItems = pagedItems,
            restore = restore,
            onOpenItem = onOpenItem,
            onRetry = onRetry,
            onRefreshCatalog = onRefreshCatalog,
            edge = edge,
            bottom = bottom,
            modifier = modifier,
        )
    }
    val categories = @Composable { modifier: Modifier, padding: PaddingValues ->
        CategoriesPanel(
            categories = shownCategories(state.categories, state.selected),
            selected = state.selected,
            onClick = onCategoryClick,
            requester = categoryRequester,
            listState = categoriesState,
            contentPadding = padding,
            modifier = modifier,
        )
    }

    // Fond : les halos, fixes. L'ambiance tirée d'une affiche n'apparaît qu'à l'ouverture de sa
    // fiche : la changer à chaque affiche focalisée n'apportait rien et faisait refaire le flou du
    // panneau à chaque déplacement (choix du propriétaire, 2026-12-09).
    AppBackdrop {
        if (isTv) {
            // Comme sur Google TV : l'élément focalisé se place au tiers haut de la liste.
            CompositionLocalProvider(LocalBringIntoViewSpec provides TvBringIntoViewSpec) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(start = dimens.screenHorizontal, end = dimens.screenHorizontal - GRID_EDGE, top = dimens.screenVertical),
                ) {
                    Column(
                        Modifier
                            .width(dimens.vodCategoriesPanelWidth)
                            .fillMaxHeight(),
                    ) {
                        PanelLabel(title)
                        categories(Modifier.weight(1f).padding(bottom = dimens.screenVertical), PaddingValues(top = FOCUS_RING_ROOM, bottom = dimens.screenVertical))
                    }
                    Spacer(Modifier.width(dimens.gap - GRID_EDGE))
                    grid(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        GRID_EDGE,
                        dimens.screenVertical,
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                // Pas de barre du haut (maquette C) : retour et titre en tête des
                // catégories, grille d'affiches dès le haut de l'écran.
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    Column(
                        Modifier
                            .width(dimens.vodCategoriesPanelWidth)
                            .fillMaxHeight()
                            .padding(start = 8.dp),
                    ) {
                        PanelBackHeader(title, onBack)
                        categories(
                            Modifier.weight(1f),
                            PaddingValues(start = 4.dp, end = 12.dp, bottom = dimens.screenVertical),
                        )
                    }
                    grid(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        dimens.screenHorizontal,
                        dimens.screenVertical,
                    )
                }
            }
        }
    }
}

/**
 * Marge autour de la grille sur TV : l'affiche focalisée (×1,05) et son
 * contour ne sont pas rognés par les bords de la liste.
 */
private val GRID_EDGE = 8.dp

/** Part de la hauteur de la liste au-dessus de l'élément focalisé (télécommande). */
private const val PIVOT_FRACTION = 0.3f

/**
 * Défilement à la télécommande, comme sur Google TV : l'élément focalisé
 * s'aligne au tiers haut de la liste, sans jamais en déborder. Il n'est pas
 * rogné au focus, et la rangée suivante reste visible.
 */
@OptIn(ExperimentalFoundationApi::class)
private val TvBringIntoViewSpec = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val pivot = containerSize * PIVOT_FRACTION
        val target = if (size <= containerSize && containerSize - pivot < size) containerSize - size else pivot
        return offset - target
    }
}

/** Demande le focus dès que l'élément est composé (quelques images au plus). */
private suspend fun FocusRequester.requestWhenAttached(frames: Int = FOCUS_FRAMES): Boolean {
    repeat(frames) {
        if (runCatching { requestFocus(FocusDirection.Enter) }.getOrDefault(false)) return true
        withFrameNanos { }
    }
    return false
}

/**
 * Retour d'une fiche, à la télécommande : l'affiche ouverte reprend le focus
 * si elle est affichée ; sinon (titre vu sorti de « Continuer », catégorie
 * vide…), la catégorie ouverte le prend.
 */
@Stable
private class FocusRestore(posterId: Long?) {
    /** Affiche qui doit reprendre le focus, tant que ce n'est pas réglé. */
    var posterId by mutableStateOf(posterId)
        private set

    /** Réglé : l'affiche a le focus, ou ne peut pas l'avoir. */
    var settled by mutableStateOf(posterId == null)
        private set

    var restored = false
        private set

    fun done(focused: Boolean) {
        if (settled) return
        restored = focused
        posterId = null
        settled = true
    }
}

/** Rien d'affiché qui puisse reprendre le focus (message, liste vide). */
@Composable
private fun FocusRestore.GiveUp() {
    if (posterId != null) LaunchedEffect(Unit) { done(focused = false) }
}

@Composable
private fun CategoriesPanel(
    categories: List<VodCategory>,
    selected: CategoryKey?,
    onClick: (VodCategory) -> Unit,
    requester: FocusRequester,
    listState: LazyListState,
    contentPadding: PaddingValues,
    modifier: Modifier,
) {
    // Panneau de verre : il floute l'ambiance derrière lui.
    GlassSurface(modifier) {
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(if (Hs.isTv) 3.dp else 2.dp),
            // Retour depuis la grille : la dernière catégorie focalisée, sinon
            // la catégorie ouverte (pas la plus proche à l'écran).
            modifier = Modifier
                .fillMaxSize()
                .padding(CATEGORIES_GLASS_PADDING)
                .focusRestorer(requester),
        ) {
            itemsIndexed(categories, key = { _, category -> category.key.listKey }, contentType = { _, _ -> "category" }) { index, category ->
                val isSelected = category.key == selected
                // Focus d'ouverture : la catégorie ouverte, sinon la première.
                val focusTarget = isSelected || (selected == null && index == 0)
                CategoryRow(
                    name = category.label(),
                    onClick = { onClick(category) },
                    selected = isSelected,
                    locked = category.locked,
                    dense = true,
                    modifier = if (focusTarget) Modifier.focusRequester(requester) else Modifier,
                )
            }
        }
    }
}

/** Marge intérieure du panneau de verre des catégories. */
private val CATEGORIES_GLASS_PADDING = 10.dp

/** Place du contour de focus, tracé hors de l'élément (HsSurface). */
private val FOCUS_RING_ROOM = 4.dp

/** Nombre de titres de la catégorie ouverte (« Continuer » : ceux de la liste). */
private fun categoryCount(state: VodUiState, selected: VodCategory): Long? =
    if (selected.key == CategoryKey.Continue) state.continueItems.size.toLong() else selected.count

@Composable
private fun VodCategory.label(): String = when (key) {
    CategoryKey.Continue -> stringResource(R.string.continue_watching)
    CategoryKey.Favorites -> stringResource(R.string.favorites)
    CategoryKey.Latest -> stringResource(R.string.recents)
    is CategoryKey.Provider -> name.orEmpty()
}

@Composable
private fun GridPane(
    state: VodUiState,
    pagedItems: LazyPagingItems<PosterUi>?,
    restore: FocusRestore,
    onOpenItem: (Long) -> Unit,
    onRetry: () -> Unit,
    onRefreshCatalog: () -> Unit,
    edge: Dp,
    bottom: Dp,
    modifier: Modifier,
) {
    val selected = state.selectedCategory
    // Sur TV, [edge] laisse la place de l'agrandissement au focus, en haut aussi.
    // En bas, la hauteur du fondu en plus : la dernière rangée et ses titres remontent au-dessus.
    val gridPadding = PaddingValues(
        start = edge,
        end = edge,
        top = if (Hs.isTv) edge else Hs.dimens.screenVertical,
        bottom = bottom + GRID_FADE_HEIGHT,
    )
    Box(modifier) {
        Column(Modifier.fillMaxSize()) {
            when {
                state.loading -> LoadingState()
                state.error != null -> {
                    restore.GiveUp()
                    // Aucune catégorie à focaliser : « Réessayer » prend le focus.
                    RetryMessage(title = state.error.resolve(), message = null, icon = Lucide.CircleAlert, onRetry = onRetry, alert = true)
                }
                selected == null -> {
                    restore.GiveUp()
                    CatalogEmpty(state.downloading, onRefreshCatalog)
                }
                else -> {
                    // Au doigt, pas d'en-tête : la catégorie ouverte et son nombre de
                    // titres sont dans la colonne voisine, la place va aux affiches.
                    if (Hs.isTv) {
                        GridHeader(
                            title = selected.label(),
                            count = categoryCount(state, selected),
                            section = state.section,
                            modifier = Modifier.padding(horizontal = edge),
                        )
                    }
                    // Une grille par catégorie : position et focus propres à chacune.
                    key(selected.key.listKey) {
                        val gridState = rememberSaveable(saver = LazyGridState.Saver) { LazyGridState() }
                        val body = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                        val poster = @Composable { item: PosterUi, index: Int ->
                            PosterItem(item, index, state.section, restore, onOpenItem)
                        }
                        if (selected.key == CategoryKey.Continue) {
                            if (state.continueItems.isEmpty()) {
                                restore.GiveUp()
                                EmptyMessage(selected.key, state.section, body)
                            } else {
                                PosterGrid(gridState, gridPadding, restore, body) {
                                    itemsIndexedList(state.continueItems, poster)
                                }
                            }
                        } else {
                            PagedBody(pagedItems, selected.key, state, gridState, gridPadding, restore, body, poster)
                        }
                    }
                }
            }
        }
    }
}

/** Fondu du bas de la grille : les affiches deviennent transparentes sur cette hauteur. */
private val GRID_FADE_HEIGHT = 64.dp

/**
 * Débord de la couche du fondu à gauche et à droite de la grille : plus que le
 * débord permis par la grille elle-même (30 dp, `clipScrollableContainer`),
 * où tient le halo de focus des affiches (28 dp).
 */
private val GRID_FADE_SIDE_ROOM = 32.dp

/**
 * Bas de la grille : son propre contenu s'efface vers le transparent sur
 * [GRID_FADE_HEIGHT] (masque d'opacité dans une couche hors écran), le vrai
 * fond se voit à travers ; aucun rectangle posé dessus. Seule la bande du
 * fondu passe par la couche hors écran : le reste de la grille est dessiné
 * directement (une couche de toute la grille, refaite à chaque image d'un
 * défilement, chargeait la puce graphique de la Mi Box). La bande déborde de
 * [GRID_FADE_SIDE_ROOM] de chaque côté, contenu décalé d'autant : le halo des
 * affiches des colonnes du bord n'est pas rogné, et rien ne bouge (ni la mise
 * en page, ni les zones d'appui). Dessiné seulement : ni focus, ni appui.
 */
private fun Modifier.fadeOutBottom(): Modifier = drawWithCache {
    val layer = obtainGraphicsLayer().apply { compositingStrategy = LayerCompositingStrategy.Offscreen }
    val room = GRID_FADE_SIDE_ROOM.roundToPx()
    val fade = GRID_FADE_HEIGHT.toPx().coerceAtMost(size.height)
    val top = size.height - fade
    // Bande du fondu, calée sur un pixel entier.
    val bandTop = floor(top).toInt()
    val band = IntSize(ceil(size.width).toInt() + room * 2, ceil(size.height).toInt() - bandTop)
    val maskTop = top - bandTop
    val mask = Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = maskTop, endY = maskTop + fade)
    onDrawWithContent {
        // Au-dessus de la bande : la grille telle quelle, débord des côtés compris.
        clipRect(left = -room.toFloat(), top = 0f, right = size.width + room, bottom = bandTop.toFloat()) {
            this@onDrawWithContent.drawContent()
        }
        layer.record(size = band) {
            translate(left = room.toFloat(), top = -bandTop.toFloat()) { this@onDrawWithContent.drawContent() }
            drawRect(brush = mask, topLeft = Offset(0f, maskTop), size = Size(band.width.toFloat(), fade), blendMode = BlendMode.DstIn)
        }
        layer.topLeft = IntOffset(-room, bandTop)
        drawLayer(layer)
    }
}

private fun LazyGridScope.itemsIndexedList(items: List<PosterUi>, poster: @Composable (PosterUi, Int) -> Unit) {
    items(items.size, key = { items[it].id }, contentType = { POSTER }) { index -> poster(items[index], index) }
}

private const val POSTER = "poster"

@Composable
private fun PagedBody(
    items: LazyPagingItems<PosterUi>?,
    key: CategoryKey,
    state: VodUiState,
    gridState: LazyGridState,
    gridPadding: PaddingValues,
    restore: FocusRestore,
    modifier: Modifier,
    poster: @Composable (PosterUi, Int) -> Unit,
) {
    val refresh = items?.loadState?.refresh
    when {
        items == null -> LoadingState(modifier)
        items.itemCount > 0 -> {
            val keys = rememberPosterKeys(items)
            PosterGrid(gridState, gridPadding, restore, modifier) {
                items(
                    count = items.itemCount,
                    key = keys,
                    contentType = items.itemContentType { POSTER },
                ) { index ->
                    val item = items[index]
                    if (item == null) PosterPlaceholder() else poster(item, index)
                }
            }
        }
        refresh is LoadState.Error -> {
            restore.GiveUp()
            MessageState(
                title = refresh.error.toUiText().resolve(),
                icon = Lucide.CircleAlert,
                alert = true,
                action = stringResource(R.string.retry),
                onAction = items::retry,
                modifier = modifier,
            )
        }
        // Fin de liste atteinte sans rien : la catégorie est vide.
        refresh is LoadState.NotLoading && items.loadState.append.endOfPaginationReached -> {
            restore.GiveUp()
            if (state.downloading && key is CategoryKey.Provider) {
                LoadingState(modifier, text = stringResource(R.string.catalog_downloading))
            } else {
                EmptyMessage(key, state.section, modifier)
            }
        }
        else -> LoadingState(modifier)
    }
}

/**
 * Clés de la grille paginée, lues dans le même instantané que les titres
 * en double. Un rafraîchissement du catalogue pendant le défilement peut
 * décaler les pages déjà lues : un titre apparaît alors deux fois jusqu'à
 * la relecture (catalogVersion), et deux clés égales feraient planter la
 * grille.
 */
@Composable
private fun rememberPosterKeys(items: LazyPagingItems<PosterUi>): (Int) -> Any {
    val snapshot = items.itemSnapshotList
    return remember(snapshot) {
        val repeated = repeatedPositions(snapshot.placeholdersBefore, snapshot.items.map(PosterUi::id))
        val keys: (Int) -> Any = { index -> posterKey(index, snapshot[index]?.id, repeated) }
        keys
    }
}

@Composable
private fun PosterGrid(
    gridState: LazyGridState,
    contentPadding: PaddingValues,
    restore: FocusRestore,
    modifier: Modifier,
    content: LazyGridScope.() -> Unit,
) {
    val dimens = Hs.dimens
    // Affiche à refocaliser hors de l'écran (liste changée entre-temps) : abandon.
    if (restore.posterId != null) {
        LaunchedEffect(gridState) {
            val layout = snapshotFlow { gridState.layoutInfo }.first { it.totalItemsCount > 0 }
            if (layout.visibleItemsInfo.none { it.key == restore.posterId }) restore.done(focused = false)
        }
    }
    LazyVerticalGrid(
        columns = if (dimens.posterColumns > 0) GridCells.Fixed(dimens.posterColumns) else GridCells.Adaptive(dimens.posterMinWidth),
        state = gridState,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(dimens.posterGapHorizontal),
        verticalArrangement = Arrangement.spacedBy(dimens.posterGapVertical),
        // Retour depuis les catégories : la dernière affiche focalisée.
        modifier = modifier.fadeOutBottom().focusRestorer(),
        content = content,
    )
}

@Composable
private fun PosterItem(
    poster: PosterUi,
    index: Int,
    section: Section,
    restore: FocusRestore,
    onOpenItem: (Long) -> Unit,
) {
    val dimens = Hs.dimens
    var modifier: Modifier = Modifier
    if (poster.id == restore.posterId) {
        val requester = remember { FocusRequester() }
        modifier = modifier.focusRequester(requester)
        LaunchedEffect(Unit) { restore.done(focused = requester.requestWhenAttached(frames = 3)) }
    }
    // Haut depuis la première rangée : le focus reste dans la grille.
    if (dimens.isTv && index < dimens.posterColumns) modifier = modifier.focusProperties { up = FocusRequester.Cancel }
    PosterCard(
        title = poster.title,
        imageUrl = poster.image,
        onClick = { onOpenItem(poster.id) },
        progress = poster.progress,
        watched = poster.watched,
        fallbackIcon = if (section == Section.SERIES) Lucide.MonitorPlay else Lucide.Film,
        modifier = modifier,
    )
}

/** Affiche pas encore lue : même place, rien d'activable. */
@Composable
private fun PosterPlaceholder() {
    Column(verticalArrangement = Arrangement.spacedBy(POSTER_TITLE_GAP)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(Hs.shapes.poster)
                .background(Hs.colors.surface2),
        )
        Text(" ", style = posterTitleStyle(), minLines = POSTER_TITLE_LINES, maxLines = POSTER_TITLE_LINES)
    }
}

/**
 * Nom de la catégorie, et à sa droite, sur la même ligne, le nombre de
 * titres (« 214 films ») : une seule ligne d'en-tête, la place va aux affiches.
 */
@Composable
private fun GridHeader(title: String, count: Long?, section: Section, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(bottom = 15.dp - GRID_EDGE),
        horizontalArrangement = Arrangement.spacedBy(Hs.dimens.gapSmall),
    ) {
        // Nom long : il s'abrège, le nombre de titres reste lisible.
        Text(
            text = title,
            style = Hs.type.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .alignByBaseline(),
        )
        // Liste vide : son explication suffit, pas de « 0 film ».
        if (count != null && count > 0) {
            val quantity = count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val formatted = NumberFormat.getIntegerInstance(currentLocale()).format(count)
            Text(
                text = pluralStringResource(
                    if (section == Section.SERIES) R.plurals.vod_count_series else R.plurals.vod_count_movies,
                    quantity,
                    formatted,
                ),
                style = Hs.type.small,
                color = Hs.colors.textSecondary,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

/** « Continuer », « Favoris » ou catégorie vides : une courte explication. */
@Composable
private fun EmptyMessage(key: CategoryKey, section: Section, modifier: Modifier) {
    val series = section == Section.SERIES
    when (key) {
        CategoryKey.Continue -> MessageState(
            title = stringResource(if (series) R.string.vod_continue_empty_series_title else R.string.vod_continue_empty_movies_title),
            message = stringResource(if (series) R.string.vod_continue_empty_series else R.string.vod_continue_empty_movies),
            icon = Lucide.Clock,
            modifier = modifier,
        )
        CategoryKey.Favorites -> MessageState(
            title = stringResource(R.string.vod_favorites_empty_title),
            message = stringResource(if (series) R.string.vod_favorites_empty_series else R.string.vod_favorites_empty_movies),
            icon = Lucide.Heart,
            modifier = modifier,
        )
        is CategoryKey.Provider, CategoryKey.Latest -> MessageState(
            title = stringResource(R.string.category_empty),
            icon = if (series) Lucide.MonitorPlay else Lucide.Film,
            modifier = modifier,
        )
    }
}

/**
 * Aucune catégorie : catalogue en cours de téléchargement, ou pas encore
 * téléchargé (« Réessayer » prend alors le focus).
 */
@Composable
private fun CatalogEmpty(downloading: Boolean, onRefreshCatalog: () -> Unit) {
    if (downloading) {
        LoadingState(text = stringResource(R.string.catalog_downloading))
    } else {
        RetryMessage(
            title = stringResource(R.string.catalog_empty),
            message = stringResource(R.string.catalog_empty_message),
            icon = Lucide.WifiOff,
            onRetry = onRefreshCatalog,
        )
    }
}

/** Message avec « Réessayer », qui prend le focus à la télécommande. */
@Composable
private fun RetryMessage(title: String, message: String?, icon: ImageVector, onRetry: () -> Unit, alert: Boolean = false) {
    val retry = remember { FocusRequester() }
    if (Hs.isTv) LaunchedEffect(Unit) { retry.requestWhenAttached() }
    Box(
        Modifier
            .fillMaxSize()
            .focusRequester(retry),
    ) {
        MessageState(
            title = title,
            message = message,
            icon = icon,
            action = stringResource(R.string.retry),
            onAction = onRetry,
            alert = alert,
        )
    }
}
