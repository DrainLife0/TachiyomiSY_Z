package eu.kanade.tachiyomi.ui.updates

import eu.kanade.presentation.updates.UpdatesUiModel
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.util.lang.toLocalDate
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import org.junit.jupiter.api.Test
import tachiyomi.domain.updates.model.UpdatesWithRelations
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * SY-specific file
 */
class UpdatesGroupTest {

    private val today = Clock.System.now()
    private val yesterday = today - 1.days

    // Manga 1 and 2 both got several chapters today, mixed together
    private val items = listOf(
        item(mangaId = 1, chapterId = 10, today),
        item(mangaId = 2, chapterId = 20, today),
        item(mangaId = 1, chapterId = 11, today),
        item(mangaId = 3, chapterId = 30, today),
        item(mangaId = 2, chapterId = 21, today),
        item(mangaId = 1, chapterId = 12, yesterday),
    ).sortedByGroup()

    @Test
    fun `the chapters of a manga are next to each other within a day`() {
        items.map { it.update.chapterId } shouldBe listOf(10L, 11L, 20L, 21L, 30L, 12L)
    }

    @Test
    fun `several chapters make a group and a lone one stays as it is`() {
        describe(expanded = emptySet()) shouldBe listOf("day", "group 1", "group 2", "30", "day", "12")
    }

    @Test
    fun `an expanded group lists its chapters under it`() {
        describe(expanded = setOf(UpdatesGroupKey(mangaId = 2, today.toLocalDate()))) shouldBe
            listOf("day", "group 1", "group 2", "20 in group", "21 in group", "30", "day", "12")
    }

    @Test
    fun `without grouping every chapter is listed`() {
        describe(expanded = emptySet(), isGrouped = false) shouldBe
            listOf("day", "10", "11", "20", "21", "30", "day", "12")
    }

    private fun describe(expanded: Set<UpdatesGroupKey>, isGrouped: Boolean = true) =
        UpdatesViewModel.State(items = items, isGrouped = isGrouped, expandedGroups = expanded).getUiModel().map {
            when (it) {
                is UpdatesUiModel.Header -> "day"
                is UpdatesUiModel.Group -> "group ${it.key.mangaId}"
                is UpdatesUiModel.Item -> "${it.item.update.chapterId}" + if (it.isInGroup) " in group" else ""
            }
        }

    private fun item(mangaId: Long, chapterId: Long, dateFetch: Instant) = UpdatesItem(
        update = UpdatesWithRelations(
            mangaId = mangaId,
            ogMangaTitle = "Manga $mangaId",
            chapterId = chapterId,
            chapterName = "Chapter $chapterId",
            scanlator = null,
            chapterUrl = "",
            read = false,
            bookmark = false,
            lastPageRead = 0,
            sourceId = 1,
            dateFetch = dateFetch,
            coverData = mockk(),
        ),
        downloadStateProvider = { Download.State.NOT_DOWNLOADED },
        downloadProgressProvider = { 0 },
    )
}
