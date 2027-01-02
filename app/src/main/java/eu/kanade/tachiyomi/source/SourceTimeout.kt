package eu.kanade.tachiyomi.source

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/**
 * SY-specific file
 * How long a source gets to answer a request before it's given up on.
 */
val SOURCE_TIMEOUT = 10.seconds

class SourceTimeoutException : Exception("No answer after $SOURCE_TIMEOUT")

/** Sources that were given up on can block their thread for minutes, so they don't get to use up [Dispatchers.IO]. */
val sourceDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(64)

/** An extension built for another version of the app, calling code that is no longer there. */
class SourceIncompatibleException(cause: LinkageError) : Exception(cause)

/**
 * Runs [request] on [dispatcher], throwing [SourceTimeoutException] once it ran for [SOURCE_TIMEOUT]. Time spent waiting
 * for the dispatcher doesn't count. A [LinkageError], which would get past callers and crash the app, is thrown as
 * [SourceIncompatibleException], and a source cancelling its own request fails like any other.
 */
suspend fun <T : Any> withSourceTimeout(
    dispatcher: CoroutineDispatcher = sourceDispatcher,
    request: suspend () -> T,
): T {
    val started = CompletableDeferred<Unit>()
    // Detached from the caller, which would otherwise have to wait for sources that block their thread
    val answer = CoroutineScope(dispatcher).async {
        started.complete(Unit)
        try {
            request()
        } catch (e: LinkageError) {
            throw SourceIncompatibleException(e)
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            // Callers would take it for their own cancellation and wait forever
            throw IOException(e.message, e)
        }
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
