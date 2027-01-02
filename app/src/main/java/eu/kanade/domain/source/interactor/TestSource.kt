package eu.kanade.domain.source.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceTimeoutException
import eu.kanade.tachiyomi.source.withSourceTimeout
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import tachiyomi.domain.source.service.SourceIncompatibleException
import javax.net.ssl.SSLException
import kotlin.time.Duration
import kotlin.time.measureTimedValue

/**
 * SY-specific file
 * Tells whether a source answers searches, by looking up a title it lists itself.
 */
@Inject
class TestSource {

    suspend fun await(source: Source, dispatcher: CoroutineDispatcher): SourceTestResult {
        val popularTitle = getPopularTitle(source, dispatcher)
        val result = search(source, popularTitle ?: FALLBACK_QUERY, dispatcher)
        if (result != SourceTestResult.NoResults || popularTitle == null) return result

        // Some sites only match short queries
        val longestWord = popularTitle.split(WORD_SEPARATOR).maxBy { it.length }
        if (longestWord.isEmpty() || longestWord == popularTitle) return result
        return search(source, longestWord, dispatcher)
    }

    private suspend fun getPopularTitle(source: Source, dispatcher: CoroutineDispatcher): String? = try {
        withSourceTimeout(dispatcher) { source.getPopularManga(1) }.mangas.firstOrNull()?.title?.ifBlank { null }
    } catch (_: Exception) {
        currentCoroutineContext().ensureActive()
        null
    }

    private suspend fun search(source: Source, query: String, dispatcher: CoroutineDispatcher): SourceTestResult = try {
        val (page, responseTime) = measureTimedValue {
            withSourceTimeout(dispatcher) { source.getSearchManga(1, query, source.getFilterList()) }
        }
        if (page.mangas.isEmpty()) SourceTestResult.NoResults else SourceTestResult.Working(responseTime)
    } catch (_: SourceTimeoutException) {
        SourceTestResult.TimedOut
    } catch (_: SourceIncompatibleException) {
        SourceTestResult.Incompatible
    } catch (_: SSLException) {
        SourceTestResult.InsecureConnection
    } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        SourceTestResult.Failed(e.message ?: e.javaClass.simpleName)
    }

    companion object {
        private const val FALLBACK_QUERY = "one"
        private val WORD_SEPARATOR = Regex("[^\\p{L}\\p{N}]+")
    }
}

sealed interface SourceTestResult {
    val hasFailed get() = this !is Working

    data class Working(val responseTime: Duration) : SourceTestResult
    data object NoResults : SourceTestResult
    data object TimedOut : SourceTestResult
    data object Incompatible : SourceTestResult
    data object InsecureConnection : SourceTestResult
    data class Failed(val message: String) : SourceTestResult
}
