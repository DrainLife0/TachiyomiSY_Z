// Modified by DrainLife for TachiyomiSY_Z, see CHANGES.md
package mihon.feature.migration.list.models

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import tachiyomi.domain.manga.model.Manga
import kotlin.coroutines.CoroutineContext

class MigratingManga(
    val manga: Manga,
    val chapterCount: Int,
    val latestChapter: Double?,
    val source: String,
    parentContext: CoroutineContext,
) {
    val migrationScope = CoroutineScope(parentContext + SupervisorJob() + Dispatchers.Default)

    val searchResult = MutableStateFlow<SearchResult>(SearchResult.Searching)

    // SY -->

    /** Whether a match ending at [matchLatestChapter] lacks chapters. Never the case if our own latest is unknown. */
    fun isAheadOf(matchLatestChapter: Double?): Boolean {
        return latestChapter != null && (matchLatestChapter == null || matchLatestChapter < latestChapter)
    }
    // SY <--

    sealed interface SearchResult {
        data object Searching : SearchResult
        data object NotFound : SearchResult
        data class Success(
            val manga: Manga,
            val chapterCount: Int,
            val latestChapter: Double?,
            val source: String,
            // SY -->
            /** Sources that could have been picked instead, had they answered the search. */
            val failedSources: List<String> = emptyList(),
            // SY <--
        ) : SearchResult
    }
}
