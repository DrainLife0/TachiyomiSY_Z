package mihon.domain.source.interactor

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceIncompatibleException
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import tachiyomi.domain.manga.model.Manga

/**
 * SY-specific file
 */
class UpdateMangaFromRemoteTest {

    @Test
    fun `an outdated extension is reported instead of crashing`() = runTest {
        val source = mockk<Source> {
            coEvery { getMangaUpdate(any(), any(), any(), any()) } throws NoSuchMethodError("removed")
        }
        val updateMangaFromRemote = UpdateMangaFromRemote(
            sourceManager = mockk(),
            chapterRepository = mockk { coEvery { getChapterByMangaId(any()) } returns emptyList() },
            mangaRepository = mockk(),
            syncChaptersWithSource = mockk(),
            coverCache = mockk(),
            libraryPreferences = mockk(),
            downloadManager = mockk(),
        )
        val manga = Manga.create().copy(id = 1, ogTitle = "One Piece", url = "/one-piece")

        val result = updateMangaFromRemote(source, manga, fetchChapters = true)

        result.exceptionOrNull().shouldBeInstanceOf<SourceIncompatibleException>()
    }
}
