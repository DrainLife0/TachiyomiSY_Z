package mihon.feature.migration.list

import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import mihon.feature.migration.list.models.MigratingManga.SearchResult
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.core.common.preference.InMemoryPreferenceStore.InMemoryPreference
import tachiyomi.domain.chapter.model.ChapterSummary
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.service.SourceManager
import java.io.IOException

/**
 * SY-specific file
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MigrationListViewModelTest {

    @BeforeEach
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a match names the sources that failed before it`() {
        val result = migrate(failingSource(1), source(2, TITLE)) as SearchResult.Success

        assertEquals(2, result.manga.source)
        assertEquals(listOf("Source 1"), result.failedSources)
    }

    @Test
    fun `picking by chapters names every source that failed`() {
        val result = migrate(
            source(1, TITLE),
            failingSource(2),
            failingSource(3),
            prioritizeByChapters = true,
        ) as SearchResult.Success

        assertEquals(1, result.manga.source)
        assertEquals(listOf("Source 2", "Source 3"), result.failedSources)
    }

    @Test
    fun `a source without the manga isn't reported as failed`() {
        val result = migrate(source(1), source(2, TITLE)) as SearchResult.Success

        assertEquals(emptyList<String>(), result.failedSources)
    }

    @Test
    fun `a manga no source has stays not found, even when one failed`() {
        assertEquals(SearchResult.NotFound, migrate(failingSource(1), source(2)))
    }

    private fun migrate(vararg sources: Source, prioritizeByChapters: Boolean = false): SearchResult {
        val viewModel = MigrationListViewModel(
            mangaIds = listOf(1),
            extraSearchQuery = null,
            preferences = SourcePreferences(
                InMemoryPreferenceStore(
                    sequenceOf<InMemoryPreference<*>>(
                        InMemoryPreference("migration_sources", sources.map { it.id }, emptyList()),
                        InMemoryPreference("migration_prioritize_by_chapters", prioritizeByChapters, false),
                    ),
                ),
            ),
            sourceManager = mockk<SourceManager> {
                coEvery { this@mockk.get(any()) } answers { sources.find { it.id == firstArg<Long>() } }
                coEvery { getOrStub(any()) } answers { sources.find { it.id == firstArg<Long>() } ?: source(0) }
            },
            getManga = mockk {
                coEvery { await(any<Long>()) } returns Manga.create().copy(id = 1, source = 0, ogTitle = TITLE)
            },
            networkToLocalManga = mockk { coEvery { this@mockk.invoke(any<Manga>()) } answers { firstArg() } },
            getChapterSummaryByMangaId = mockk { coEvery { await(any()) } returns ChapterSummary(3, 3.0) },
            migrateManga = mockk(),
            updateMangaFromRemote = mockk {
                coEvery { this@mockk.invoke(any<Manga>(), any(), any(), any(), any(), any()) } throws IOException()
            },
        )
        return runBlocking {
            withTimeout(5_000) {
                val manga = viewModel.state.first { it.items.isNotEmpty() }.items.single()
                manga.searchResult.first { it != SearchResult.Searching }
            }
        }
    }

    private fun source(sourceId: Long, vararg titles: String) = mockk<Source> {
        every { id } returns sourceId
        every { name } returns "Source $sourceId"
        every { lang } returns "en"
        every { getFilterList() } returns FilterList()
        coEvery { getSearchManga(any(), any(), any()) } returns MangasPage(
            titles.map { title ->
                SManga.create().also {
                    it.url = "/$title"
                    it.title = title
                }
            },
            false,
        )
        every { this@mockk.toString() } returns "Source $sourceId"
    }

    private fun failingSource(sourceId: Long) = source(sourceId).also {
        coEvery { it.getSearchManga(any(), any(), any()) } throws IOException("HTTP error 503")
    }

    companion object {
        private const val TITLE = "One Piece"
    }
}
