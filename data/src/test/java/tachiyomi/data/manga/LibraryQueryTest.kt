package tachiyomi.data.manga

import exh.source.MERGED_SOURCE_ID
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import tachiyomi.data.InMemoryDatabase
import tachiyomi.domain.library.model.LibraryManga

/**
 * SY-specific file
 */
class LibraryQueryTest {

    private val db = InMemoryDatabase()
    private val repository = MangaRepositoryImpl(db.database, db.driver)

    @AfterEach
    fun close() {
        db.close()
    }

    @Test
    fun `the library has its own entries with their counts, in the order they were added`() = runTest {
        db.create()
        insertEntries()

        repository.getLibraryManga().map(::summary) shouldContainExactly listOf(
            Summary(id = MERGE, total = 3, read = 1),
            Summary(id = IN_LIBRARY, total = 2, read = 1),
            Summary(id = WITHOUT_CHAPTERS, total = 0, read = 0),
        )
    }

    @Test
    fun `entries read outside the library keep their counts`() = runTest {
        db.create()
        insertEntries()

        repository.getReadMangaNotInLibraryView().map(::summary) shouldContainExactly listOf(
            Summary(id = READ_ELSEWHERE, total = 3, read = 2),
        )
    }

    @Test
    fun `chapters of excluded scanlators aren't counted`() = runTest {
        db.create()
        insertEntries()
        db.execute("INSERT INTO excluded_scanlator (manga_id, scanlator) VALUES ($IN_LIBRARY, 'read')")

        repository.getLibraryMangaAsFlow().first().map(::summary) shouldContainExactly listOf(
            Summary(id = MERGE, total = 2, read = 0),
            Summary(id = IN_LIBRARY, total = 1, read = 0),
            Summary(id = WITHOUT_CHAPTERS, total = 0, read = 0),
        )
    }

    @Test
    fun `the library is sent again when a chapter is read`() = runTest {
        db.create()
        insertEntries()

        val readCounts = async {
            repository.getLibraryMangaAsFlow()
                .take(2)
                .toList()
                .map { library -> library.single { it.id == IN_LIBRARY }.readCount }
        }
        testScheduler.runCurrent()
        db.execute("UPDATE chapter SET user_read = 1")
        db.driver.notifyListeners("chapter")

        readCounts.await() shouldContainExactly listOf(1L, 2L)
    }

    @Test
    fun `an empty library is sent too`() = runTest {
        db.create()

        repository.getLibraryMangaAsFlow().first().shouldBeEmpty()
    }

    private suspend fun insertEntries() {
        insertManga(id = MERGE, source = MERGED_SOURCE_ID, favorite = true)
        insertManga(id = IN_LIBRARY, favorite = true)
        insertManga(id = READ_ELSEWHERE, favorite = false)
        insertManga(id = ONLY_OPENED, favorite = false)
        insertManga(id = WITHOUT_CHAPTERS, favorite = true)
        insertChapters(mangaId = IN_LIBRARY, read = 1, unread = 1)
        insertChapters(mangaId = READ_ELSEWHERE, read = 2, unread = 1)
        insertChapters(mangaId = ONLY_OPENED, read = 0, unread = 1)
        db.execute("INSERT INTO merge (manga_id) VALUES ($MERGE)")
        db.execute("INSERT INTO merged_entry (merge_id, manga_id) VALUES ($MERGE, $IN_LIBRARY), ($MERGE, $ONLY_OPENED)")
    }

    private suspend fun insertManga(id: Long, favorite: Boolean, source: Long = 1) {
        db.execute(
            """
            INSERT INTO manga (
                id, source_id, remote_url, remote_title, remote_status, remote_update_strategy, remote_memo,
                user_favorite_at, user_notes, user_reader_flags, user_chapter_flags, state_chapter_fetch_interval,
                state_initialized, state_last_modified_at
            ) VALUES ($id, $source, '/$id', 'm', 0, 0, X'7B7D', ${if (favorite) 1 else "NULL"}, '', 0, 0, 0, 0, 0)
            """.trimIndent(),
        )
    }

    private suspend fun insertChapters(mangaId: Long, read: Int, unread: Int) {
        repeat(read + unread) { index ->
            val isRead = index < read
            db.execute(
                """
                INSERT INTO chapter (
                    manga_id, remote_url, remote_name, remote_scanlator, remote_chapter_number, remote_order,
                    remote_memo, user_read, user_bookmark, user_last_page_read, state_date_fetch
                ) VALUES (
                    $mangaId, '/$mangaId/$index', 'ch', '${if (isRead) "read" else "unread"}', $index, $index,
                    X'7B7D', ${if (isRead) 1 else 0}, 0, 0, 0
                )
                """.trimIndent(),
            )
        }
    }

    private data class Summary(val id: Long, val total: Long, val read: Long)

    private fun summary(entry: LibraryManga) = Summary(entry.id, entry.totalChapters, entry.readCount)

    private companion object {
        const val MERGE = 1L
        const val IN_LIBRARY = 2L
        const val READ_ELSEWHERE = 3L
        const val ONLY_OPENED = 4L
        const val WITHOUT_CHAPTERS = 5L
    }
}
