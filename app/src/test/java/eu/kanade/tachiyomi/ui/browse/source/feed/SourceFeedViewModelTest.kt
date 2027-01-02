package eu.kanade.tachiyomi.ui.browse.source.feed

import eu.kanade.domain.ui.UiPreferences
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.manga.model.Manga

/**
 * SY-specific file
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SourceFeedViewModelTest {

    @BeforeEach
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `an outdated extension shows no results instead of crashing`() {
        val viewModel = viewModel(
            mockk {
                every { id } returns 1
                every { supportsLatest } returns false
                every { getFilterList() } returns FilterList()
                coEvery { getPopularManga(any()) } throws NoSuchMethodError("removed")
            },
        )

        runBlocking {
            withTimeout(5_000) { viewModel.state.first { it.items.singleOrNull()?.results != null } }
        }
    }

    private fun viewModel(source: Source) = SourceFeedViewModel(
        sourceId = source.id,
        uiPreferences = UiPreferences(InMemoryPreferenceStore()),
        sourceManager = mockk { coEvery { getOrStub(any()) } returns source },
        getManga = mockk(),
        networkToLocalManga = mockk { coEvery { this@mockk.invoke(any<List<Manga>>()) } returns emptyList() },
        getFeedSavedSearchBySourceId = mockk { every { subscribe(any()) } returns flowOf(emptyList()) },
        getSavedSearchBySourceIdFeed = mockk { coEvery { await(any()) } returns emptyList() },
        countFeedSavedSearchBySourceId = mockk(),
        insertFeedSavedSearch = mockk(),
        deleteFeedSavedSearchById = mockk(),
        getSavedSearchById = mockk(),
        updateSavedSearch = mockk(),
        upsertSavedSearch = mockk(),
        deleteSavedSearchById = mockk(),
        getExhSavedSearch = mockk { coEvery { await(any(), any()) } returns emptyList() },
        reorderFeed = mockk(),
        reorderSavedSearch = mockk(),
        appScope = mockk(),
    )
}
