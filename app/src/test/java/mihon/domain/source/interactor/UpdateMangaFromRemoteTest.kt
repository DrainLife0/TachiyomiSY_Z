package mihon.domain.source.interactor

import eu.kanade.tachiyomi.source.Source
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import mihon.domain.source.models.RemoteMangaUpdate
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.service.SourceIncompatibleException
import java.io.IOException

/**
 * SY-specific file
 */
class UpdateMangaFromRemoteTest {

    @Test
    fun `an outdated extension is reported instead of crashing`() = runTest {
        val result = update { throw NoSuchMethodError("removed") }

        result.exceptionOrNull().shouldBeInstanceOf<SourceIncompatibleException>()
    }

    @Test
    fun `a source cancelling its own request isn't taken for a cancelled update`() = runTest {
        val result = update { withTimeout(1) { awaitCancellation() } }

        result.exceptionOrNull().shouldBeInstanceOf<IOException>()
    }

    @Test
    fun `a cancelled update stays cancelled`() = runTest {
        val started = CompletableDeferred<Unit>()
        val updating = async {
            update {
                started.complete(Unit)
                awaitCancellation()
            }
        }
        started.await()
        updating.cancel()

        assertThrows<CancellationException> { updating.await() }
    }

    private suspend fun update(answer: suspend () -> Nothing): Result<RemoteMangaUpdate> {
        val source = mockk<Source> {
            coEvery { getMangaUpdate(any(), any(), any(), any()) } coAnswers { answer() }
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

        return updateMangaFromRemote(source, manga, fetchChapters = true)
    }
}
