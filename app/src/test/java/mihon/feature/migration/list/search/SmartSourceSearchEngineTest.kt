package mihon.feature.migration.list.search

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceTimeoutException
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

/**
 * SY-specific file
 */
class SmartSourceSearchEngineTest {

    @ParameterizedTest
    @CsvSource("One Piece, ONE PIECE", "ONE PIECE, One Piece")
    fun `a title written in another case is picked over a similar one`(title: String, sourceTitle: String) {
        val source = source("One Place", "ONE PLACE", sourceTitle)

        val result = runBlocking { SmartSourceSearchEngine(null).regularSearch(source, title) }

        assertEquals(sourceTitle, result?.title)
    }

    @Test
    fun `a deep search keeps the match found when another of its queries fails`() {
        val source = source("One Piece")
        coEvery { source.getSearchManga(any(), "piece", any()) } throws SourceTimeoutException()

        val result = runBlocking { SmartSourceSearchEngine(null).deepSearch(source, "One Piece") }

        assertEquals("One Piece", result?.title)
    }

    @Test
    fun `a deep search needs an answer for the full title`() {
        val source = source("One Place")
        coEvery { source.getSearchManga(any(), "one piece", any()) } throws SourceTimeoutException()

        assertThrows<SourceTimeoutException> {
            runBlocking { SmartSourceSearchEngine(null).deepSearch(source, "One Piece") }
        }
    }

    @Test
    fun `a deep search without a match tells that a query failed`() {
        val source = source()
        coEvery { source.getSearchManga(any(), "piece", any()) } throws SourceTimeoutException()

        assertThrows<SourceTimeoutException> {
            runBlocking { SmartSourceSearchEngine(null).deepSearch(source, "One Piece") }
        }
    }

    private fun source(vararg titles: String) = mockk<Source> {
        every { id } returns 1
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
    }
}
