package eu.kanade.domain.source.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.source.Source
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

/**
 * SY-specific file
 * Tells whether a source answers searches, by looking up a title it lists itself.
 */
@Inject
class TestSource {

    suspend fun await(source: Source): SourceTestResult {
        val popularTitle = getPopularTitle(source)
        val result = search(source, popularTitle ?: FALLBACK_QUERY)
        if (result != SourceTestResult.NoResults || popularTitle == null) return result

        // Some sites only match short queries
        val longestWord = popularTitle.split(WORD_SEPARATOR).maxBy { it.length }
        if (longestWord.isEmpty() || longestWord == popularTitle) return result
        return search(source, longestWord)
    }

    private suspend fun getPopularTitle(source: Source): String? = try {
        withTimeoutOrNull(POPULAR_TIMEOUT) {
            source.getPopularManga(1).mangas.firstOrNull()?.title?.ifBlank { null }
        }
    } catch (_: Throwable) {
        currentCoroutineContext().ensureActive()
        null
    }

    // Catches Throwable because outdated extensions fail with linkage errors
    private suspend fun search(source: Source, query: String): SourceTestResult = try {
        val (page, responseTime) = measureTimedValue {
            withTimeoutOrNull(SEARCH_TIMEOUT) { source.getSearchManga(1, query, source.getFilterList()) }
        }
        when {
            page == null -> SourceTestResult.TimedOut
            page.mangas.isEmpty() -> SourceTestResult.NoResults
            else -> SourceTestResult.Working(responseTime)
        }
    } catch (e: Throwable) {
        currentCoroutineContext().ensureActive()
        SourceTestResult.Failed(e.message ?: e.javaClass.simpleName)
    }

    companion object {
        // Leaves time for the Cloudflare challenge, which takes up to 30 seconds
        private val POPULAR_TIMEOUT = 35.seconds
        private val SEARCH_TIMEOUT = 15.seconds

        private const val FALLBACK_QUERY = "one"
        private val WORD_SEPARATOR = Regex("[^\\p{L}\\p{N}]+")
    }
}

sealed interface SourceTestResult {
    data class Working(val responseTime: Duration) : SourceTestResult
    data object NoResults : SourceTestResult
    data object TimedOut : SourceTestResult
    data class Failed(val message: String) : SourceTestResult
}
