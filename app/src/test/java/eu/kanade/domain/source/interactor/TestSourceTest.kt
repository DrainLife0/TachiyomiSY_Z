package eu.kanade.domain.source.interactor

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import java.io.IOException
import javax.net.ssl.SSLHandshakeException

/**
 * SY-specific file
 */
class TestSourceTest {

    private val source: Source = mockk {
        every { getFilterList() } returns FilterList()
    }

    private suspend fun TestScope.testSource() = TestSource().await(source, StandardTestDispatcher(testScheduler))

    private fun page(vararg titles: String) = MangasPage(
        titles.map { title ->
            SManga.create().apply {
                url = title
                this.title = title
            }
        },
        false,
    )

    @Test
    fun `a source that finds a title it lists works`() = runTest {
        coEvery { source.getPopularManga(1) } returns page("Blue Period")
        coEvery { source.getSearchManga(1, "Blue Period", any()) } returns page("Blue Period")

        assertInstanceOf(SourceTestResult.Working::class.java, testSource())
    }

    @Test
    fun `the longest word is tried when the full title finds nothing`() = runTest {
        coEvery { source.getPopularManga(1) } returns page("Blue Period!")
        coEvery { source.getSearchManga(1, "Blue Period!", any()) } returns page()
        coEvery { source.getSearchManga(1, "Period", any()) } returns page("Blue Period!")

        assertInstanceOf(SourceTestResult.Working::class.java, testSource())
    }

    @Test
    fun `a source whose listing fails still works when its search answers`() = runTest {
        coEvery { source.getPopularManga(1) } throws IOException("HTTP error 500")
        coEvery { source.getSearchManga(1, any(), any()) } returns page("One")

        assertInstanceOf(SourceTestResult.Working::class.java, testSource())
    }

    @Test
    fun `a source that lists and finds nothing has no results`() = runTest {
        coEvery { source.getPopularManga(1) } returns page()
        coEvery { source.getSearchManga(1, any(), any()) } returns page()

        assertEquals(SourceTestResult.NoResults, testSource())
        coVerify(exactly = 1) { source.getSearchManga(1, any(), any()) }
    }

    @Test
    fun `a source that never answers times out`() = runTest {
        coEvery { source.getPopularManga(1) } coAnswers { awaitCancellation() }
        coEvery { source.getSearchManga(1, any(), any()) } coAnswers { awaitCancellation() }

        assertEquals(SourceTestResult.TimedOut, testSource())
    }

    @Test
    fun `exceptions and linkage errors are reported`() = runTest {
        coEvery { source.getPopularManga(1) } returns page("Title")

        coEvery { source.getSearchManga(1, any(), any()) } throws IOException("HTTP error 403")
        assertEquals(SourceTestResult.Failed("HTTP error 403"), testSource())

        coEvery { source.getSearchManga(1, any(), any()) } throws NoSuchMethodError("removed")
        assertEquals(SourceTestResult.Incompatible, testSource())

        coEvery { source.getSearchManga(1, any(), any()) } throws SSLHandshakeException("closed by peer")
        assertEquals(SourceTestResult.InsecureConnection, testSource())
    }
}
