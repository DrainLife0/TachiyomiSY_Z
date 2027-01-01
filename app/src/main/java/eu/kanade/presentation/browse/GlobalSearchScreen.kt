// Modified by DrainLife for TachiyomiSY_Z, see CHANGES.md
package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import eu.kanade.presentation.browse.components.GlobalSearchCardRow
import eu.kanade.presentation.browse.components.GlobalSearchErrorResultItem
import eu.kanade.presentation.browse.components.GlobalSearchLoadingResultItem
import eu.kanade.presentation.browse.components.GlobalSearchResultItem
import eu.kanade.presentation.browse.components.GlobalSearchTimeoutResultItem
import eu.kanade.presentation.browse.components.GlobalSearchToolbar
import eu.kanade.presentation.browse.components.sourceFailureMessage
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceTimeoutException
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchItemResult
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchViewModel
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import eu.kanade.tachiyomi.util.system.LocaleHelper
import mihon.domain.extension.model.ContentWarning
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DoneAll
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction

@Composable
fun GlobalSearchScreen(
    state: SearchViewModel.State,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onChangeSearchFilter: (SourceFilter) -> Unit,
    onToggleResults: () -> Unit,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    // SY -->
    onRetry: (Source) -> Unit,
    onCategoryFilterChange: (Long?) -> Unit = {},
    onLanguageFilterChange: (Set<String>) -> Unit = {},
    onExcludedContentWarningsChange: (Set<ContentWarning>) -> Unit = {},
    onClickTestSources: () -> Unit = {},
    // SY <--
) {
    Scaffold(
        topBar = { scrollBehavior ->
            GlobalSearchToolbar(
                searchQuery = state.searchQuery,
                progress = state.progress,
                total = state.total,
                navigateUp = navigateUp,
                onChangeSearchQuery = onChangeSearchQuery,
                onSearch = onSearch,
                hideSourceFilter = false,
                sourceFilter = state.sourceFilter,
                onChangeSearchFilter = onChangeSearchFilter,
                onlyShowHasResults = state.onlyShowHasResults,
                onToggleResults = onToggleResults,
                scrollBehavior = scrollBehavior,
                // SY -->
                categoryFilter = state.categoryFilter,
                onCategoryFilterChange = onCategoryFilterChange,
                categories = state.categories,
                availableLanguages = state.availableLanguages,
                languageFilter = state.languageFilter,
                onLanguageFilterChange = onLanguageFilterChange,
                excludedContentWarnings = state.excludedContentWarnings,
                onExcludedContentWarningsChange = onExcludedContentWarningsChange,
                onClickTestSources = onClickTestSources,
                // SY <--
            )
        },
    ) { paddingValues ->
        // SY -->
        if (state.isEmptySearch) {
            EmptyScreen(
                stringRes = if (state.items.isEmpty()) {
                    MR.strings.source_empty_screen
                } else {
                    MR.strings.no_results_found
                },
                modifier = Modifier.padding(paddingValues),
                actions = if (state.sourceFilter == SourceFilter.PinnedOnly) {
                    listOf(
                        EmptyScreenAction(
                            stringRes = MR.strings.all,
                            icon = MaterialSymbols.Rounded.DoneAll,
                            onClick = { onChangeSearchFilter(SourceFilter.All) },
                        ),
                    )
                } else {
                    null
                },
            )
            return@Scaffold
        }
        // SY <--
        GlobalSearchContent(
            items = state.filteredItems,
            contentPadding = paddingValues,
            getManga = getManga,
            onClickSource = onClickSource,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
            // SY -->
            onRetry = onRetry,
            // SY <--
        )
    }
}

@Composable
internal fun GlobalSearchContent(
    items: Map<Source, SearchItemResult>,
    contentPadding: PaddingValues,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    // SY -->
    onRetry: (Source) -> Unit,
    // SY <--
    fromSourceId: Long? = null,
) {
    LazyColumn(
        contentPadding = contentPadding,
    ) {
        items.forEach { (source, result) ->
            item(key = source.id) {
                GlobalSearchResultItem(
                    title = fromSourceId?.let {
                        "▶ ${source.name}".takeIf { source.id == fromSourceId }
                    } ?: source.name,
                    subtitle = LocaleHelper.getLocalizedDisplayName(source.lang),
                    onClick = { onClickSource(source) },
                    modifier = Modifier.animateItem(),
                ) {
                    when (result) {
                        SearchItemResult.Loading -> {
                            GlobalSearchLoadingResultItem()
                        }
                        is SearchItemResult.Success -> {
                            GlobalSearchCardRow(
                                titles = result.result,
                                getManga = getManga,
                                onClick = onClickItem,
                                onLongClick = onLongClickItem,
                            )
                        }
                        is SearchItemResult.Error -> {
                            // SY -->
                            if (result.throwable is SourceTimeoutException) {
                                GlobalSearchTimeoutResultItem(onRetry = { onRetry(source) })
                                return@GlobalSearchResultItem
                            }
                            // SY <--
                            GlobalSearchErrorResultItem(
                                message = /* SY --> */ sourceFailureMessage(result.throwable), /* SY <-- */
                            )
                        }
                    }
                }
            }
        }
    }
}
