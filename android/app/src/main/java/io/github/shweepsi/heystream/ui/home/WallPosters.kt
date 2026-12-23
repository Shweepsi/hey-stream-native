package io.github.shweepsi.heystream.ui.home

import io.github.shweepsi.heystream.core.CatalogItem
import io.github.shweepsi.heystream.core.Section
import io.github.shweepsi.heystream.data.CoreSession
import io.github.shweepsi.heystream.data.SessionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Affiches du mur de l'accueil, au plus (11 colonnes de 4). */
const val WALL_POSTERS = 44

/**
 * Affiches du mur de l'accueil : les derniers films et séries ajoutés, lus une
 * seule fois par compte. Un mur resté vide est relu quand le catalogue est
 * rafraîchi ([reloadIfEmpty]) : au premier téléchargement, ou après une mise à
 * jour de l'app qui apporte les dates d'ajout, la première lecture ne trouve
 * rien. Contrôle parental déverrouillé : mur vide (pas d'affiche adulte au
 * fond de l'accueil), et pas de relecture une fois le code saisi.
 */
class WallPosters(
    private val unlocked: suspend () -> Boolean,
    private val latest: suspend (Section, Int) -> List<CatalogItem>,
) {
    /** Lit le cœur de [session] ; oublie les affiches dès que la session n'est plus prête ou change de compte. */
    constructor(session: CoreSession, scope: CoroutineScope) : this(
        unlocked = { session.withCore { it.isParentalUnlocked() } },
        latest = { section, limit -> session.withCore { it.latest(section, 0u, limit.toUInt()) } },
    ) {
        scope.launch {
            session.state.collect { state -> if (state != SessionState.Ready) reset() }
        }
        // Changement de compte sans quitter Ready (« Modifier l'adresse du serveur ») ;
        // pas au démarrage : la première lecture n'est pas jetée.
        scope.launch {
            session.signIns.drop(1).collect { reset() }
        }
        // Catalogue rafraîchi : le mur, s'il était resté vide, a peut-être de quoi s'afficher.
        scope.launch {
            session.catalogVersion.drop(1).collect { reloadIfEmpty() }
        }
    }

    private val lock = Mutex()
    private val _urls = MutableStateFlow<List<String>>(emptyList())

    /** Adresses des affiches, film et série en alternance, sans doublon. */
    val urls: StateFlow<List<String>> = _urls.asStateFlow()

    /** Une lecture a réussi depuis le dernier [reset]. */
    @Volatile private var done = false

    /** Change à chaque [reset] : une lecture en cours pour l'ancien compte est jetée. */
    @Volatile private var generation = 0

    /** Lit les affiches si ce n'est pas déjà fait ; une erreur laisse le mur vide, à relire. Ne lève rien. */
    suspend fun load() {
        lock.withLock {
            if (done) return
            val start = generation
            val read = try {
                if (unlocked()) {
                    emptyList<String>()
                } else {
                    wallUrls(latest(Section.MOVIES, WALL_POSTERS / 2), latest(Section.SERIES, WALL_POSTERS / 2))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                return
            }
            if (start != generation) return
            _urls.value = read
            done = true
        }
    }

    /** Catalogue rafraîchi : relit les affiches si le mur est vide, sinon ne touche à rien. Ne lève rien. */
    suspend fun reloadIfEmpty() {
        lock.withLock { if (_urls.value.isEmpty()) done = false }
        load()
    }

    /** Oublie les affiches (changement de compte, déconnexion) : la prochaine [load] relit. */
    fun reset() {
        generation++
        done = false
        _urls.value = emptyList()
    }
}

/** Film et série en alternance, images non vides, sans doublon, [WALL_POSTERS] au plus. */
private fun wallUrls(movies: List<CatalogItem>, series: List<CatalogItem>): List<String> =
    (0 until maxOf(movies.size, series.size)).asSequence()
        .flatMap { index -> sequenceOf(movies.getOrNull(index), series.getOrNull(index)) }
        .mapNotNull { item -> item?.image?.takeIf { it.isNotBlank() } }
        .distinct()
        .take(WALL_POSTERS)
        .toList()
