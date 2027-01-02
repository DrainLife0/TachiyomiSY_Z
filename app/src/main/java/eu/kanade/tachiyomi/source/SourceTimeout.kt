package eu.kanade.tachiyomi.source

import eu.kanade.tachiyomi.extension.ExtensionManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import tachiyomi.domain.source.service.requestFromSource
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/**
 * SY-specific file
 * How long a source gets to answer a request before it's given up on.
 */
val SOURCE_TIMEOUT = 10.seconds

class SourceTimeoutException : Exception("No answer after $SOURCE_TIMEOUT")

/** Sources that were given up on can block their thread for minutes, so they don't get to use up [Dispatchers.IO]. */
val sourceDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(64)

/**
 * Runs [request] on [dispatcher], throwing [SourceTimeoutException] once it ran for [SOURCE_TIMEOUT]. Time spent waiting
 * for the dispatcher doesn't count. Other failures are those of [requestFromSource].
 */
suspend fun <T : Any> withSourceTimeout(
    dispatcher: CoroutineDispatcher = sourceDispatcher,
    request: suspend () -> T,
): T {
    val started = CompletableDeferred<Unit>()
    // Detached from the caller, which would otherwise have to wait for sources that block their thread
    val answer = CoroutineScope(dispatcher).async {
        started.complete(Unit)
        requestFromSource(request)
    }
    try {
        started.await()
        return withTimeoutOrNull(SOURCE_TIMEOUT) { answer.await() } ?: throw SourceTimeoutException()
    } finally {
        answer.cancel()
    }
}

/**
 * Asks a few sources at a time. One that is given up on makes room for the next, even while it still blocks its thread.
 */
class SourceQueue(parallelSources: Int = PARALLEL_SOURCES) {
    private val places = Semaphore(parallelSources)

    suspend fun <T : Any> ask(request: suspend () -> T): T = places.withPermit { withSourceTimeout(request = request) }

    companion object {
        const val PARALLEL_SOURCES = 5
    }
}

/**
 * Asks a couple of sources per extension at a time. The languages of an extension are separate sources that often share
 * a site, which could block too many requests at once.
 */
class ExtensionQueue(private val extensionManager: ExtensionManager) {
    private val placesByExtension = ConcurrentHashMap<String, Semaphore>()

    suspend fun <T> withPlace(sourceId: Long, request: suspend () -> T): T {
        // Built-in sources have no extension
        val extensionPackage = extensionManager.getExtensionPackage(sourceId) ?: return request()
        val places = placesByExtension.getOrPut(extensionPackage) { Semaphore(PARALLEL_SOURCES) }
        return places.withPermit { request() }
    }

    private companion object {
        const val PARALLEL_SOURCES = 2
    }
}
