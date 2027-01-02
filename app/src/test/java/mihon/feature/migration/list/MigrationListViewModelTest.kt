package mihon.feature.migration.list

import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import mihon.domain.source.models.RemoteMangaUpdate
import mihon.feature.migration.list.models.MigratingManga
import mihon.feature.migration.list.models.MigratingManga.SearchResult
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.core.common.preference.InMemoryPreferenceStore.InMemoryPreference
import tachiyomi.domain.chapter.model.ChapterSummary
import tachiyomi.domain.chapter.model.NoChaptersException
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
    fun `a source cancelling its own request is passed over and named`() {
        val cancelling = source(1).also {
            coEvery { it.getSearchManga(any(), any(), any()) } coAnswers { withTimeout(1) { awaitCancellation() } }
        }
        val result = migrate(cancelling, source(2, TITLE)) as SearchResult.Success

        assertEquals(2, result.manga.source)
        assertEquals(listOf("Source 1"), result.failedSources)
    }

    @Test
    fun `a source cancelling the request for a missing cover doesn't end the migration`() {
        val result = migrate(
            source(1, TITLE),
            withoutCover = setOf(1),
            updateFailures = mapOf(1L to CancellationException()),
        )

        assertEquals(1, (result as SearchResult.Success).manga.source)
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

    @Test
    fun `a source listing no chapter is passed over for the next one`() {
        val result = migrate(source(1, TITLE), source(2, TITLE), updateFailures = mapOf(1L to NoChaptersException()))

        result as SearchResult.Success
        assertEquals(2, result.manga.source)
        assertEquals(emptyList<String>(), result.failedSources)
    }

    @Test
    fun `chapters stored earlier don't save a source that no longer lists any`() {
        val result = migrate(source(1, TITLE), updateFailures = mapOf(1L to NoChaptersException()))

        assertEquals(SearchResult.NotFound, result)
    }

    @Test
    fun `an empty local entry is passed over`() {
        val result = migrate(source(1, TITLE), source(2, TITLE), withoutChapters = setOf(1)) as SearchResult.Success

        assertEquals(2, result.manga.source)
        assertEquals(emptyList<String>(), result.failedSources)
    }

    @Test
    fun `a source whose chapters can't be loaded is passed over and named`() {
        val result = migrate(
            source(1, TITLE),
            source(2, TITLE),
            withoutChapters = setOf(1),
            updateFailures = mapOf(1L to IOException("HTTP error 503")),
        ) as SearchResult.Success

        assertEquals(2, result.manga.source)
        assertEquals(listOf("Source 1"), result.failedSources)
    }

    @Test
    fun `chapters stored earlier keep a match when they can't be refreshed`() {
        val result = migrate(source(1, TITLE), updateFailures = mapOf(1L to IOException("HTTP error 503")))

        assertEquals(1, (result as SearchResult.Success).manga.source)
    }

    @Test
    fun `a manga is not found when no source lists chapters`() {
        val sources = arrayOf(source(1, TITLE), source(2, TITLE))
        val noChapters = mapOf(1L to NoChaptersException(), 2L to NoChaptersException())

        assertEquals(SearchResult.NotFound, migrate(*sources, updateFailures = noChapters))
        assertEquals(
            SearchResult.NotFound,
            migrate(*sources, updateFailures = noChapters, prioritizeByChapters = true),
        )
    }

    @Test
    fun `an entry picked by hand needs chapters`() {
        assertInstanceOf(NoChaptersException::class.java, pickByHand(withoutChapters = setOf(2)))
        assertInstanceOf(NoChaptersException::class.java, pickByHand(updateFailures = mapOf(2L to NoChaptersException())))
        assertNull(pickByHand())
    }

    @Test
    fun `an entry picked by hand whose source fails isn't said to have no chapters`() {
        val failure = pickByHand(updateFailures = mapOf(2L to IOException("HTTP error 503")))

        assertInstanceOf(IOException::class.java, failure)
    }

    @Test
    fun `refusing an entry picked by hand keeps the match already found`() {
        val viewModel = viewModel(
            listOf(source(1, TITLE), source(2)),
            prioritizeByChapters = false,
            withoutChapters = setOf(2),
            updateFailures = emptyMap(),
        )

        runBlocking {
            withTimeout(5_000) {
                val manga = viewModel.awaitManga()
                val match = manga.awaitResult()
                val failure = CompletableDeferred<Exception>()
                viewModel.useMangaForMigration(current = CURRENT_ID, target = 2, onFailure = failure::complete)

                assertInstanceOf(NoChaptersException::class.java, failure.await())
                assertEquals(1, (match as SearchResult.Success).manga.source)
                assertEquals(match, manga.awaitResult())
            }
        }
    }

    @Test
    fun `a source behind the current one is passed over for one that isn't`() {
        val result = migrateFrom150(1L to 100.0, 2L to 150.0, 3L to 200.0)

        assertEquals(2, result.manga.source)
    }

    @Test
    fun `the source furthest ahead is kept when all are behind`() {
        assertEquals(2, migrateFrom150(1L to 100.0, 2L to 120.0, 3L to 110.0).manga.source)
        assertEquals(1, migrateFrom150(1L to 100.0, 2L to 100.0).manga.source)
    }

    @Test
    fun `a source with unknown chapter numbers is the last resort`() {
        assertEquals(2, migrateFrom150(1L to UNKNOWN, 2L to 100.0).manga.source)

        val onlyMatch = migrateFrom150(1L to UNKNOWN)
        assertEquals(1, onlyMatch.manga.source)
        assertNull(onlyMatch.latestChapter)
    }

    @Test
    fun `the first source is kept when the current chapter numbers are unknown`() {
        val result = migrate(
            source(1, TITLE),
            source(2, TITLE),
            latestChapters = mapOf(CURRENT_ID to UNKNOWN, 1L to 100.0, 2L to 200.0),
        ) as SearchResult.Success

        assertEquals(1, result.manga.source)
    }

    @Test
    fun `an entry that couldn't be migrated stays in the list`() {
        val viewModel = viewModel(
            listOf(source(1, TITLE)),
            mangaIds = listOf(CURRENT_ID, OTHER_ID),
            migrationFailures = mapOf(CURRENT_ID to IOException("HTTP error 503")),
        )

        runBlocking {
            withTimeout(5_000) {
                viewModel.state.first { it.migrationComplete }
                val failure = CompletableDeferred<Throwable>()
                viewModel.migrateNow(CURRENT_ID, replace = true, onFailure = failure::complete)

                assertInstanceOf(IOException::class.java, failure.await())
                assertEquals(listOf(CURRENT_ID, OTHER_ID), viewModel.state.value.mangaIds)

                viewModel.migrateNow(OTHER_ID, replace = true, onFailure = {})
                viewModel.state.first { it.mangaIds == listOf(CURRENT_ID) }
            }
        }
    }

    @Test
    fun `migrating the list keeps the entries that failed`() {
        val viewModel = viewModel(
            listOf(source(1, TITLE)),
            mangaIds = listOf(CURRENT_ID, OTHER_ID),
            migrationFailures = mapOf(CURRENT_ID to IOException("HTTP error 503")),
        )

        runBlocking {
            withTimeout(5_000) {
                viewModel.state.first { it.migrationComplete }
                val failedCount = CompletableDeferred<Int>()
                viewModel.migrateMangas(onFailures = failedCount::complete)

                assertEquals(1, failedCount.await())
                val state = viewModel.state.first { it.dialog == null }
                assertEquals(listOf(CURRENT_ID), state.mangaIds)
                assertNull(withTimeoutOrNull(200) { viewModel.navigateBackEvent.first() })
            }
        }
    }

    @Test
    fun `the list closes once every entry is migrated`() {
        val viewModel = viewModel(listOf(source(1, TITLE)), mangaIds = listOf(CURRENT_ID, OTHER_ID))

        runBlocking {
            withTimeout(5_000) {
                viewModel.state.first { it.migrationComplete }
                viewModel.migrateMangas(onFailures = { error("$it failed") })

                viewModel.navigateBackEvent.first()
            }
        }
    }

    private fun migrateFrom150(vararg latestChapters: Pair<Long, Double>) = migrate(
        *latestChapters.map { (sourceId, _) -> source(sourceId, TITLE) }.toTypedArray(),
        latestChapters = mapOf(CURRENT_ID to 150.0, *latestChapters),
    ) as SearchResult.Success

    private fun migrate(
        vararg sources: Source,
        prioritizeByChapters: Boolean = false,
        withoutChapters: Set<Long> = emptySet(),
        updateFailures: Map<Long, Exception> = emptyMap(),
        latestChapters: Map<Long, Double> = emptyMap(),
        withoutCover: Set<Long> = emptySet(),
    ): SearchResult {
        val viewModel = viewModel(
            sources.toList(),
            prioritizeByChapters,
            withoutChapters,
            updateFailures,
            latestChapters,
            withoutCover,
        )
        return runBlocking {
            withTimeout(5_000) { viewModel.awaitManga().awaitResult() }
        }
    }

    /** Picks the entry of source 2 and returns why it was refused, or null if it was accepted. */
    private fun pickByHand(
        withoutChapters: Set<Long> = emptySet(),
        updateFailures: Map<Long, Exception> = emptyMap(),
    ): Exception? {
        val viewModel = viewModel(listOf(source(1), source(2)), false, withoutChapters, updateFailures)
        return runBlocking {
            withTimeout(5_000) {
                val manga = viewModel.awaitManga()
                manga.awaitResult()

                val failure = CompletableDeferred<Exception>()
                viewModel.useMangaForMigration(current = CURRENT_ID, target = 2, onFailure = failure::complete)
                when (manga.awaitResult()) {
                    is SearchResult.Success -> null
                    else -> failure.await()
                }
            }
        }
    }

    private suspend fun MigrationListViewModel.awaitManga() = state.first { it.items.isNotEmpty() }.items.single()

    private suspend fun MigratingManga.awaitResult() = searchResult.first { it != SearchResult.Searching }

    /** The entry a source has for the manga gets the id of that source. */
    private fun viewModel(
        sources: List<Source>,
        prioritizeByChapters: Boolean = false,
        withoutChapters: Set<Long> = emptySet(),
        updateFailures: Map<Long, Exception> = emptyMap(),
        latestChapters: Map<Long, Double> = emptyMap(),
        withoutCover: Set<Long> = emptySet(),
        mangaIds: List<Long> = listOf(CURRENT_ID),
        migrationFailures: Map<Long, Exception> = emptyMap(),
    ): MigrationListViewModel {
        return MigrationListViewModel(
            mangaIds = mangaIds,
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
                coEvery { await(any<Long>()) } answers { entry(firstArg()) }
            },
            networkToLocalManga = mockk {
                coEvery { this@mockk.invoke(any<Manga>()) } answers {
                    val sourceId = firstArg<Manga>().source
                    if (sourceId in withoutCover) entry(sourceId).copy(ogThumbnailUrl = null) else entry(sourceId)
                }
            },
            getChapterSummaryByMangaId = mockk {
                coEvery { await(any()) } answers {
                    val id = firstArg<Long>()
                    if (id in withoutChapters) ChapterSummary(0, null) else ChapterSummary(3, latestChapters[id] ?: 3.0)
                }
            },
            migrateManga = mockk {
                coEvery { this@mockk.invoke(any(), any(), any(), any()) } answers {
                    migrationFailures[firstArg<Manga>().id]?.let { Result.failure(it) } ?: Result.success(Unit)
                }
            },
            updateMangaFromRemote = mockk {
                val update = { manga: Manga ->
                    updateFailures[manga.source]?.let { Result.failure(it) }
                        ?: Result.success(RemoteMangaUpdate(manga, emptyList()))
                }
                coEvery { this@mockk.invoke(any<Manga>(), any(), any(), any(), any(), any()) } answers {
                    update(firstArg())
                }
                coEvery { this@mockk.invoke(any(), any<Manga>(), any(), any(), any(), any(), any()) } answers {
                    update(secondArg())
                }
            },
        )
    }

    private fun entry(id: Long) = Manga.create().copy(
        id = id,
        source = if (id == CURRENT_ID || id == OTHER_ID) 0 else id,
        ogTitle = TITLE,
        ogThumbnailUrl = "cover",
    )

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
        private const val CURRENT_ID = 100L
        private const val OTHER_ID = 101L
        private const val UNKNOWN = -1.0
    }
}
