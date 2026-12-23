package io.github.shweepsi.heystream.ui.components

import android.content.Context
import android.net.ConnectivityManager
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.decode.BlackholeDecoder
import coil3.decode.DataSource
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Affiches téléchargées d'avance en même temps : peu, pour ménager le serveur du fournisseur. */
internal const val PREFETCH_PARALLEL = 2

/** Échecs de suite qui arrêtent le téléchargement d'avance (serveur en panne ou qui refuse). */
internal const val PREFETCH_MAX_FAILURES = 5

/** Affiches annoncées ensemble par [prefetchPosters] : l'écran ne se redessine pas à chacune. */
internal const val PREFETCH_BATCH = 11

/**
 * Octets téléchargés d'avance d'un coup, au plus : des affiches en pleine
 * résolution videraient sinon le cache disque (150 Mo) de tout le reste.
 */
internal const val PREFETCH_MAX_BYTES = 40L * 1024 * 1024

/** Ce qu'a donné une affiche demandée d'avance. */
internal sealed interface Prefetched {
    data object AlreadyCached : Prefetched

    data class Downloaded(val bytes: Long) : Prefetched

    data object Failed : Prefetched
}

/**
 * Demande chaque affiche de [urls] à [fetch], dans l'ordre, [PREFETCH_PARALLEL]
 * à la fois. [onDownloaded] reçoit par lots de [PREFETCH_BATCH] celles qui
 * viennent d'arriver du réseau, puis le reste à la fin. S'arrête après
 * [PREFETCH_MAX_FAILURES] échecs de suite ou [PREFETCH_MAX_BYTES] octets. Annulable à tout moment. À appeler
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
    var bytes = 0L
    coroutineScope {
        repeat(PREFETCH_PARALLEL) {
            launch {
                while (failures < PREFETCH_MAX_FAILURES && bytes < PREFETCH_MAX_BYTES) {
                    val url = queue.removeFirstOrNull() ?: break
                    when (val result = fetch(url)) {
                        Prefetched.Failed -> failures++
                        Prefetched.AlreadyCached -> failures = 0
                        is Prefetched.Downloaded -> {
                            failures = 0
                            bytes += result.bytes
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
internal suspend fun prefetchPoster(context: PlatformContext, url: String): Prefetched {
    val loader = SingletonImageLoader.get(context)
    return when (val result = loader.execute(prefetchRequest(context, url))) {
        is SuccessResult -> if (result.dataSource == DataSource.NETWORK) {
            val key = result.diskCacheKey ?: url
            val bytes = withContext(Dispatchers.IO) {
                loader.diskCache?.let { cache -> cache.openSnapshot(key)?.use { cache.fileSystem.metadataOrNull(it.data)?.size } }
            }
            Prefetched.Downloaded(bytes ?: 0L)
        } else {
            Prefetched.AlreadyCached
        }
        is ErrorResult -> Prefetched.Failed
    }
}

/** Réseau facturé au volume (données mobiles, partage de connexion) : pas de téléchargement d'avance d'une catégorie. */
internal fun isMeteredNetwork(context: Context): Boolean =
    context.getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered ?: true
