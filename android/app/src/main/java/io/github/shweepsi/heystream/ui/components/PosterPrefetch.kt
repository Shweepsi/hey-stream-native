package io.github.shweepsi.heystream.ui.components

import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.decode.BlackholeDecoder
import coil3.decode.DataSource
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Affiches téléchargées d'avance en même temps : peu, pour ménager le serveur du fournisseur. */
internal const val PREFETCH_PARALLEL = 2

/** Échecs de suite qui arrêtent le téléchargement d'avance (serveur en panne ou qui refuse). */
internal const val PREFETCH_MAX_FAILURES = 5

/** Affiches annoncées ensemble par [prefetchPosters] : l'écran ne se redessine pas à chacune. */
internal const val PREFETCH_BATCH = 11

/** Ce qu'a donné une affiche demandée d'avance. */
internal enum class Prefetched { AlreadyCached, Downloaded, Failed }

/**
 * Demande chaque affiche de [urls] à [fetch], dans l'ordre, [PREFETCH_PARALLEL]
 * à la fois. [onDownloaded] reçoit par lots de [PREFETCH_BATCH] celles qui
 * viennent d'arriver du réseau, puis le reste à la fin. S'arrête après
 * [PREFETCH_MAX_FAILURES] échecs de suite. Annulable à tout moment. À appeler
 * d'un seul fil (celui de l'interface) : les compteurs ne sont pas protégés.
 */
internal suspend fun prefetchPosters(
    urls: List<String>,
    fetch: suspend (String) -> Prefetched,
    onDownloaded: (List<String>) -> Unit = {},
) {
    val queue = ArrayDeque(urls.distinct())
    val arrived = mutableListOf<String>()
    var failures = 0
    coroutineScope {
        repeat(PREFETCH_PARALLEL) {
            launch {
                while (failures < PREFETCH_MAX_FAILURES) {
                    val url = queue.removeFirstOrNull() ?: break
                    when (fetch(url)) {
                        Prefetched.Failed -> failures++
                        Prefetched.AlreadyCached -> failures = 0
                        Prefetched.Downloaded -> {
                            failures = 0
                            arrived += url
                            if (arrived.size >= PREFETCH_BATCH) {
                                onDownloaded(arrived.toList())
                                arrived.clear()
                            }
                        }
                    }
                }
            }
        }
    }
    if (arrived.isNotEmpty()) onDownloaded(arrived.toList())
}

/** Affiche mise dans le cache disque sans être décodée : rien en mémoire. */
@OptIn(ExperimentalCoilApi::class)
internal fun prefetchRequest(context: PlatformContext, url: String): ImageRequest =
    ImageRequest.Builder(context)
        .data(url)
        .memoryCachePolicy(CachePolicy.DISABLED)
        .decoderFactory(BlackholeDecoder.Factory())
        .build()

/** Met [url] dans le cache disque des images, si elle n'y est pas déjà. */
internal suspend fun prefetchPoster(context: PlatformContext, url: String): Prefetched =
    when (val result = SingletonImageLoader.get(context).execute(prefetchRequest(context, url))) {
        is SuccessResult -> if (result.dataSource == DataSource.NETWORK) Prefetched.Downloaded else Prefetched.AlreadyCached
        is ErrorResult -> Prefetched.Failed
    }
