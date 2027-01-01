package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.source.service.SourceTestManager
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.source.Source
import exh.source.isEhBasedSource
import kotlinx.coroutines.launch
import mihon.domain.extension.model.ContentWarning
import tachiyomi.domain.manga.interactor.GetManga
import tachiyomi.domain.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.source.repository.SourceCategoryRepository
import tachiyomi.domain.source.service.SourceManager

@AssistedInject
class GlobalSearchViewModel(
    @Assisted initialQuery: String,
    @Assisted initialExtensionFilter: String?,
    // SY -->
    @Assisted initialCategoryId: Long?,
    // SY <--
    sourcePreferences: SourcePreferences,
    sourceManager: SourceManager,
    // SY -->
    private val extensionManager: ExtensionManager,
    // SY <--
    networkToLocalManga: NetworkToLocalManga,
    getManga: GetManga,
    // SY -->
    private val preferences: SourcePreferences,
    sourceCategoryRepository: SourceCategoryRepository,
    private val sourceTestManager: SourceTestManager,
    // SY <--
) : SearchViewModel(
    // SY -->
    initialState = State(searchQuery = initialQuery, categoryFilter = initialCategoryId),
    // SY <--
    sourcePreferences = sourcePreferences,
    sourceManager = sourceManager,
    extensionManager = extensionManager,
    networkToLocalManga = networkToLocalManga,
    getManga = getManga,
    preferences = preferences,
    // SY -->
    sourceCategoryRepository = sourceCategoryRepository,
    sourceTestManager = sourceTestManager,
    // SY <--
) {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        // SY -->
        fun create(initialQuery: String, initialExtensionFilter: String?, initialCategoryId: Long?): GlobalSearchViewModel
        // SY <--
    }

    init {
        extensionFilter = initialExtensionFilter
        // SY -->
        // A search aimed at one extension must not come up empty because of filters saved earlier
        if (initialExtensionFilter.isNullOrEmpty()) {
            updateState {
                it.copy(
                    languageFilter = preferences.globalSearchLanguages.get(),
                    excludedContentWarnings = preferences.globalSearchExcludedContentWarnings.get(),
                )
            }
        }
        viewModelScope.launch {
            val languages = super.getEnabledSources().mapTo(mutableSetOf()) { it.lang }
            updateState { it.copy(availableLanguages = languages) }
        }
        if (initialQuery.isNotBlank() || !initialExtensionFilter.isNullOrBlank() || initialCategoryId != null) {
            // SY <--
            if (extensionFilter != null) {
                // we're going to use custom extension filter instead
                setSourceFilter(SourceFilter.All)
            } /* SY --> */ else if (initialCategoryId != null) {
                // a category filter narrows the sources
                setSourceFilter(SourceFilter.All)
            }
            // SY <--
            search()
        }
    }

    // SY -->
    fun testSources() = sourceTestManager.start()
    // SY <--

    override suspend fun getEnabledSources(): List<Source> {
        return super.getEnabledSources()
            .filter { state.value.sourceFilter != SourceFilter.PinnedOnly || "${it.id}" in pinnedSources }
            // SY -->
            .filterByLanguage()
            .filterByContentWarning()
        // SY <--
    }

    // SY -->
    private fun List<Source>.filterByLanguage(): List<Source> {
        val languages = state.value.languageFilter
        if (languages.isEmpty()) return this
        return filter { it.lang in languages }
    }

    private suspend fun List<Source>.filterByContentWarning(): List<Source> {
        val excludedContentWarnings = state.value.excludedContentWarnings
        if (excludedContentWarnings.isEmpty()) return this

        val extensionContentWarnings = extensionManager.getLoadedExtensions()
            .flatMap { extension -> extension.sources.map { it.id to extension.contentWarning } }
            .toMap()
        return filterNot { source ->
            val contentWarning = when {
                // Built into the app, so no extension declares its content
                source.isEhBasedSource() -> ContentWarning.NSFW
                else -> extensionContentWarnings[source.id] ?: ContentWarning.SAFE
            }
            contentWarning in excludedContentWarnings
        }
    }

    fun setLanguageFilter(languages: Set<String>) {
        preferences.globalSearchLanguages.set(languages)
        updateState { it.copy(languageFilter = languages) }
        search()
    }

    fun setExcludedContentWarnings(contentWarnings: Set<ContentWarning>) {
        preferences.globalSearchExcludedContentWarnings.set(contentWarnings)
        updateState { it.copy(excludedContentWarnings = contentWarnings) }
        search()
    }
    // SY <--
}
