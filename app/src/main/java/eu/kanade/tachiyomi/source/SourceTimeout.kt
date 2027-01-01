package eu.kanade.tachiyomi.source

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * SY-specific file
 * How long a source gets to answer a request before it's given up on.
 */
val SOURCE_TIMEOUT = 15.seconds

class SourceTimeoutException : Exception("No answer after $SOURCE_TIMEOUT")

/**
 * Runs [request] on [dispatcher], throwing [SourceTimeoutException] once it ran for [SOURCE_TIMEOUT]. Time spent waiting
 * for the dispatcher doesn't count.
 */
suspend fun <T : Any> withSourceTimeout(dispatcher: CoroutineDispatcher, request: suspend () -> T): T {
    val started = CompletableDeferred<Unit>()
    // Detached from the caller, which would otherwise have to wait for sources that block their thread
    val answer = CoroutineScope(dispatcher).async {
        started.complete(Unit)
        request()
    }
    try {
        started.await()
        return withTimeoutOrNull(SOURCE_TIMEOUT) { answer.await() } ?: throw SourceTimeoutException()
    } finally {
        answer.cancel()
    }
}
