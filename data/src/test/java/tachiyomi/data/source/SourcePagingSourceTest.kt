package tachiyomi.data.source

import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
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
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException

/**
 * SY-specific file
 */
class SourcePagingSourceTest {

    @Test
    fun `an outdated extension is reported instead of crashing`() = runTest {
        val result = load { throw NoSuchMethodError("removed") }

        result.shouldBeInstanceOf<LoadResult.Error<*, *>>()
    }

    @Test
    fun `a source cancelling its own request is reported instead of loading forever`() = runTest {
        val result = load { withTimeout(1) { awaitCancellation() } }

        result.shouldBeInstanceOf<LoadResult.Error<*, *>>().throwable.shouldBeInstanceOf<IOException>()
    }

    @Test
    fun `a cancelled load stays cancelled`() = runTest {
        val started = CompletableDeferred<Unit>()
        val loading = async {
            load {
                started.complete(Unit)
                awaitCancellation()
            }
        }
        started.await()
        loading.cancel()

        assertThrows<CancellationException> { loading.await() }
    }

    private suspend fun load(answer: suspend () -> Nothing): LoadResult<Long, *> {
        val source = mockk<Source> { coEvery { getPopularManga(any()) } coAnswers { answer() } }
        return SourcePopularPagingSource({ source }, mockk())
            .load(LoadParams.Refresh(key = null, loadSize = 25, placeholdersEnabled = false))
    }
}
