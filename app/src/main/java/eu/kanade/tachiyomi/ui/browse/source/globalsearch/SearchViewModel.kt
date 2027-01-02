// Modified by DrainLife for Ikkiyomi, see CHANGES.md
package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.source.ExtensionQueue
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceQueue
import eu.kanade.tachiyomi.source.SourceTimeoutException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import mihon.domain.extension.model.ContentWarning
import mihon.domain.manga.model.toDomainManga
import tachiyomi.core.common.preference.toggle
import tachiyomi.domain.manga.interactor.GetManga
import tachiyomi.domain.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.SourceCategory
import tachiyomi.domain.source.repository.SourceCategoryRepository
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.isLocal

abstract class SearchViewModel(
    initialState: State = State(),
    sourcePreferences: SourcePreferences,
    private val sourceManager: SourceManager,
    private val extensionManager: ExtensionManager,
    private val networkToLocalManga: NetworkToLocalManga,
    private val getManga: GetManga,
    private val preferences: SourcePreferences,
    // SY -->
    private val sourceCategoryRepository: SourceCategoryRepository,
    // SY <--
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(initialState)

    // Subclasses can't touch the backing field (Kotlin forbids a visibility modifier on one),
    // so state writes from them go through here.
    protected fun updateState(function: (State) -> State) {
        state.update(function)
    }

    // SY -->
    private val sourceQueue = SourceQueue(PARALLEL_SEARCHES)
    private val extensionQueue = ExtensionQueue(extensionManager)
    // SY <--

    private var searchJob: Job? = null

    private val enabledLanguages = sourcePreferences.enabledLanguages.get()
    private val disabledSources = sourcePreferences.disabledSources.get()
    protected val pinnedSources = sourcePreferences.pinnedSources.get()

    private var lastQuery: String? = null

    // SY -->
    private var lastFilters: SearchFilters? = null
    // SY <--

    protected var extensionFilter: String? = null

    open val sortComparator = { map: Map<Source, SearchItemResult> ->
        compareBy<Source>(
            { (map[it] as? SearchItemResult.Success)?.isEmpty ?: true },
            { "${it.id}" !in pinnedSources },
            { "${it.name.lowercase()} (${it.lang})" },
        )
    }

    init {
        viewModelScope.launch {
            preferences.globalSearchFilterState.changes().collectLatest { onlyShowHasResults ->
                state.update { it.copy(onlyShowHasResults = onlyShowHasResults) }
            }
        }
        // SY -->
        viewModelScope.launch {
            sourceCategoryRepository.getCategoriesAsFlow().collectLatest { categories ->
                state.update { it.copy(categories = categories) }
            }
        }
        // SY <--
    }

    @Composable
    fun getManga(initialManga: Manga): androidx.compose.runtime.State<Manga> {
        return produceState(initialValue = initialManga) {
            getManga.subscribe(initialManga.url, initialManga.source)
                .filterNotNull()
                .collectLatest { manga ->
                    value = manga
                }
        }
    }

    open suspend fun getEnabledSources(): List<Source> {
        return sourceManager./* SY --> */getVisibleSources()/* SY <-- */
            .filter { (it.lang in enabledLanguages || it.isLocal()) && "${it.id}" !in disabledSources }
            .sortedWith(
                compareBy(
                    { "${it.id}" !in pinnedSources },
                    { "${it.name.lowercase()} (${it.lang})" },
                ),
            )
    }

    private suspend fun getSelectedSources(): List<Source> {
        val enabledSources = getEnabledSources()

        val filter = extensionFilter
        if (filter.isNullOrEmpty()) {
            // SY -->
            val categoryId = state.value.categoryFilter
            if (categoryId == null) return enabledSources
            val assignedSourceIds = sourceCategoryRepository.getAssignments()
                .entries
                .filter { categoryId in it.value }
                .mapTo(mutableSetOf()) { it.key }
            return enabledSources.filter { it.id in assignedSourceIds }
            // SY <--
        }

        // SY -->
        val filteredSourceIds = extensionManager.getLoadedExtensions()
            .filter { it.pkgName == filter }
            .flatMap { it.sources }
            .map { it.id }
        return enabledSources.filter { it.id in filteredSourceIds }
        // SY <--
    }

    fun updateSearchQuery(query: String?) {
        state.update { it.copy(searchQuery = query) }
    }

    fun setSourceFilter(filter: SourceFilter) {
        state.update { it.copy(sourceFilter = filter) }
        search()
    }

    // SY -->
    fun setCategoryFilter(categoryId: Long?) {
        if (categoryId != null) {
            // an active extension filter would take precedence and ignore the category filter
            extensionFilter = null
        }
        state.update {
            it.copy(
                categoryFilter = categoryId,
                // a category filter narrows the sources
                sourceFilter = if (categoryId != null) SourceFilter.All else it.sourceFilter,
            )
        }
        search()
    }
    // SY <--

    fun toggleFilterResults() {
        preferences.globalSearchFilterState.toggle()
    }

    fun search() {
        val query = state.value.searchQuery
        // SY -->
        val filters = state.value.filters
        // SY <--

        if (query.isNullOrBlank()) return

        if (this.lastQuery == query && /* SY --> */ this.lastFilters == filters /* SY <-- */) return

        this.lastQuery = query
        // SY -->
        this.lastFilters = filters
        // SY <--

        searchJob?.cancel()

        // SY -->
        // Outlives the search itself, so that replacing it also stops the retries
        val currentSearch = SupervisorJob(viewModelScope.coroutineContext.job)
        searchJob = currentSearch
        // SY <--
        viewModelScope.launch(Dispatchers.IO /* SY --> */ + currentSearch /* SY <-- */) {
            val sources = getSelectedSources()

            // Reuse previous results if possible
            // SY -->
            val previousState = state.value
            val existingResults = if (previousState.itemsQuery == query) previousState.items else emptyMap()
            updateItems(
                query,
                sources.associateWith { existingResults[it] ?: SearchItemResult.Loading },
            )
            // SY <--

            sources.map { source ->
                async {
                    if (state.value.items[source] !is SearchItemResult.Loading) {
                        return@async
                    }

                    // SY -->
                    searchSource(source, query)
                    // SY <--
                }
            }
                .awaitAll()
        }
    }

    // SY -->
    private suspend fun searchSource(source: Source, query: String) {
        try {
            // The extension's place comes first, so that waiting for it doesn't take one from the other extensions
            val page = extensionQueue.withPlace(source.id) {
                sourceQueue.ask {
                    source.getSearchManga(1, query, source.getFilterList())
                }
            }

            val titles = page.mangas
                .map { it.toDomainManga(source.id) }
                .distinctBy { it.url }
                .let { networkToLocalManga(it) }

            updateItem(source, SearchItemResult.Success(titles))
        } catch (e: Exception) {
            updateItem(source, SearchItemResult.Error(e))
        }
    }

    fun retry(source: Source) {
        val currentSearch = searchJob ?: return
        val query = lastQuery ?: return
        viewModelScope.launch(Dispatchers.IO + currentSearch) {
            updateItem(source, SearchItemResult.Loading)
            searchSource(source, query)
        }
    }
    // SY <--

    private /* SY --> */suspend /* SY <-- */ fun updateItems(
        // SY -->
        query: String,
        // SY <--
        items: Map<Source, SearchItemResult>,
    ) {
        // SY -->
        val job = currentCoroutineContext().job
        // SY <--
        state.update {
            // SY -->
            // A cancelled search runs on until it suspends, and must not overwrite the one that replaced it
            if (!job.isActive) return
            // SY <--
            it.copy(
                items = items.sorted(),
                // SY -->
                itemsQuery = query,
                // SY <--
            )
        }
    }

    private /* SY --> */suspend /* SY <-- */ fun updateItem(source: Source, result: SearchItemResult) {
        // SY -->
        val job = currentCoroutineContext().job
        // SY <--
        state.update { currentState ->
            // SY -->
            if (!job.isActive) return
            // SY <--
            val key = currentState.items.keys.find { it.id == source.id } ?: return@update currentState
            val newItems = currentState.items + (key to result)
            currentState.copy(
                items = newItems.sorted(),
            )
        }
    }

    private fun Map<Source, SearchItemResult>.sorted(): Map<Source, SearchItemResult> {
        return toList()
            .sortedWith(compareBy(sortComparator(this)) { it.first })
            .toMap()
    }

    fun setMigrateDialog(currentId: Long, target: Manga) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = getManga.await(currentId) ?: return@launch
            state.update { it.copy(dialog = Dialog.Migrate(target, current)) }
        }
    }

    fun clearDialog() {
        state.update { it.copy(dialog = null) }
    }

    @Immutable
    data class State(
        val from: Manga? = null,
        val searchQuery: String? = null,
        val sourceFilter: SourceFilter = SourceFilter.PinnedOnly,
        val onlyShowHasResults: Boolean = false,
        val items: Map<Source, SearchItemResult> = mapOf(),
        val dialog: Dialog? = null,
        // SY -->
        val categoryFilter: Long? = null,
        val categories: List<SourceCategory> = emptyList(),
        val availableLanguages: Set<String> = emptySet(),
        /** Languages to search in, empty for all of them. */
        val languageFilter: Set<String> = emptySet(),
        val excludedContentWarnings: Set<ContentWarning> = emptySet(),
        /** The query [items] were searched for, null before the first search. */
        val itemsQuery: String? = null,
        // SY <--
    ) {
        val progress: Int = items.count { it.value !is SearchItemResult.Loading }
        val total: Int = items.size
        val filteredItems = items.filter { (_, result) -> result.isVisible(onlyShowHasResults) }

        // SY -->
        val filters = SearchFilters(sourceFilter, categoryFilter, languageFilter, excludedContentWarnings)
        val isEmptySearch = itemsQuery != null && progress == total && filteredItems.isEmpty()
        // SY <--
    }

    sealed interface Dialog {
        data class Migrate(val target: Manga, val current: Manga) : Dialog
    }
}

// SY -->
private const val PARALLEL_SEARCHES = 10

/** What picks the sources to search. */
data class SearchFilters(
    val sourceFilter: SourceFilter,
    val categoryId: Long?,
    val languages: Set<String>,
    val excludedContentWarnings: Set<ContentWarning>,
)
// SY <--

enum class SourceFilter {
    All,
    PinnedOnly,
}

sealed interface SearchItemResult {
    data object Loading : SearchItemResult

    data class Error(
        val throwable: Throwable,
    ) : SearchItemResult

    data class Success(
        val result: List<Manga>,
    ) : SearchItemResult {
        val isEmpty: Boolean
            get() = result.isEmpty()
    }

    fun isVisible(onlyShowHasResults: Boolean): Boolean {
        return !onlyShowHasResults || (this is Success && !this.isEmpty) /* SY --> */ || canBeRetried /* SY <-- */
    }

    // SY -->
    private val canBeRetried get() = this is Error && throwable is SourceTimeoutException
    // SY <--
}
