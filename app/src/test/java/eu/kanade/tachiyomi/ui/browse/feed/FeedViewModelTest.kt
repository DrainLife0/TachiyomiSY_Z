package eu.kanade.tachiyomi.ui.browse.feed

import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.FeedItemUI
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.MangasPage
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.FeedSavedSearch
import java.io.IOException

/**
 * SY-specific file
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    @BeforeEach
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a source that fails shows its error`() {
        val item = viewModel(source(1) { throw IOException("HTTP error 503") }).loadedItem(1)

        assertEquals("HTTP error 503", item.error?.message)
    }

    @Test
    fun `a source without results has no error`() {
        assertNull(viewModel(source(1) { MangasPage(emptyList(), false) }).loadedItem(1).error)
    }

    @Test
    fun `a source that doesn't answer lets the next ones load`() {
        val silentStarted = CompletableDeferred<Unit>()
        val viewModel = viewModel(
            source(1) {
                silentStarted.complete(Unit)
                awaitCancellation()
            },
            source(2) {
                silentStarted.await()
                MangasPage(emptyList(), false)
            },
        )

        assertNull(viewModel.loadedItem(2).error)
    }

    private fun FeedViewModel.loadedItem(sourceId: Long): FeedItemUI = runBlocking {
        withTimeout(5_000) {
            state
                .mapNotNull { state -> state.items?.find { it.source?.id == sourceId && it.results != null } }
                .first()
        }
    }

    private fun viewModel(vararg sources: Source) = FeedViewModel(
        sourceManager = mockk {
            coEvery { this@mockk.get(any()) } answers { sources.find { it.id == firstArg<Long>() } }
        },
        sourcePreferences = SourcePreferences(InMemoryPreferenceStore()),
        getManga = mockk(),
        networkToLocalManga = mockk { coEvery { this@mockk.invoke(any<List<Manga>>()) } returns emptyList() },
        getFeedSavedSearchGlobal = mockk {
            every { subscribe() } returns flowOf(
                sources.map { FeedSavedSearch(it.id, it.id, savedSearch = null, global = true, feedOrder = it.id) },
            )
        },
        getSavedSearchGlobalFeed = mockk { coEvery { await() } returns emptyList() },
        countFeedSavedSearchGlobal = mockk(),
        getSavedSearchBySourceId = mockk(),
        insertFeedSavedSearch = mockk(),
        deleteFeedSavedSearchById = mockk(),
        reorderFeed = mockk(),
        appScope = mockk(),
    )

    private fun source(sourceId: Long, latestUpdates: suspend () -> MangasPage) = mockk<Source> {
        every { id } returns sourceId
        every { name } returns "Source $sourceId"
        every { lang } returns "en"
        coEvery { getLatestUpdates(any()) } coAnswers { latestUpdates() }
    }
}
