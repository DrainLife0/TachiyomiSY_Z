package tachiyomi.domain.source.service

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException

/**
 * SY-specific file
 * An extension built for another version of the app, calling code that is no longer there.
 */
class SourceIncompatibleException(cause: LinkageError) : Exception(cause)

/**
 * Runs a [request] to a source, making sure it fails like any other when it goes wrong. A [LinkageError] would get past
 * callers and crash the app, so it's thrown as [SourceIncompatibleException]. Callers would take a source cancelling its
 * own request for their own cancellation and wait forever, so that's thrown as [IOException].
 */
suspend fun <T> requestFromSource(request: suspend () -> T): T {
    return try {
        request()
    } catch (e: LinkageError) {
        throw SourceIncompatibleException(e)
    } catch (e: CancellationException) {
        currentCoroutineContext().ensureActive()
        throw IOException(e.message, e)
    }
}
