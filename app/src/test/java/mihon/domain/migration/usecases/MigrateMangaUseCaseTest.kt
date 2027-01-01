package mihon.domain.migration.usecases

import eu.kanade.domain.manga.interactor.UpdateManga
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.source.Source
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import mihon.domain.migration.models.MigrationFlag
import mihon.domain.source.interactor.UpdateMangaFromRemote
import mihon.domain.source.models.RemoteMangaUpdate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.model.NoChaptersException
import tachiyomi.domain.manga.model.Manga
import tachiyomi.source.local.LocalSource

/**
 * SY-specific file
 */
class MigrateMangaUseCaseTest {

    private val updateManga = mockk<UpdateManga> { coEvery { awaitAll(any()) } returns true }

    @Test
    fun `an entry the source lists no chapter for isn't migrated to`() = runTest {
        val result = migrate(targetSource = 2, update = Result.failure(NoChaptersException()))

        assertInstanceOf(NoChaptersException::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { updateManga.awaitAll(any()) }
    }

    @Test
    fun `an empty local entry isn't migrated to`() = runTest {
        val result = migrate(targetSource = LocalSource.ID)

        assertInstanceOf(NoChaptersException::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { updateManga.awaitAll(any()) }
    }

    @Test
    fun `an entry with chapters is migrated to`() = runTest {
        val result = migrate(targetSource = 2, chapters = listOf(Chapter.create()))

        assertEquals(Result.success(Unit), result)
        coVerify(exactly = 1) { updateManga.awaitAll(any()) }
    }

    private suspend fun migrate(
        targetSource: Long,
        chapters: List<Chapter> = emptyList(),
        update: Result<RemoteMangaUpdate> = Result.success(RemoteMangaUpdate(Manga.create(), emptyList())),
    ): Result<Unit> {
        val useCase = MigrateMangaUseCase(
            scope = mockk(),
            sourcePreferences = SourcePreferences(InMemoryPreferenceStore()).also {
                it.migrationFlags.set(emptySet<MigrationFlag>())
            },
            trackerManager = mockk { every { trackers } returns emptyList() },
            sourceManager = mockk {
                coEvery { this@mockk.get(any()) } answers {
                    val sourceId = firstArg<Long>()
                    mockk<Source> { every { id } returns sourceId }
                }
            },
            downloadManager = mockk(),
            updateManga = updateManga,
            getChaptersByMangaId = mockk { coEvery { await(any()) } returns chapters },
            getHistoryByMangaId = mockk(),
            updateChapter = mockk(),
            updateHistory = mockk(),
            getCategories = mockk(),
            setMangaCategories = mockk(),
            getTracks = mockk { coEvery { await(any<Long>()) } returns emptyList() },
            upsertTrack = mockk(),
            coverCache = mockk(),
            setMangaUserInfo = mockk(),
            updateMangaFromRemote = mockk<UpdateMangaFromRemote> {
                coEvery { this@mockk.invoke(any<Manga>(), any(), any(), any(), any(), any()) } returns update
            },
        )
        return useCase(
            current = Manga.create().copy(id = 1, source = 1),
            target = Manga.create().copy(id = 2, source = targetSource),
            replace = true,
        )
    }
}
