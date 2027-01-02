package eu.kanade.tachiyomi.ui.updates

import eu.kanade.presentation.updates.UpdatesUiModel
import eu.kanade.tachiyomi.util.lang.toLocalDate
import kotlinx.datetime.LocalDate

/**
 * SY-specific file
 * The chapters a manga got on the same day.
 */
data class UpdatesGroupKey(val mangaId: Long, val date: LocalDate)

private val UpdatesItem.groupKey get() = UpdatesGroupKey(update.mangaId, update.dateFetch.toLocalDate())

/** Puts the chapters of each group next to each other, groups staying in the order of their first chapter. */
internal fun List<UpdatesItem>.sortedByGroup(): List<UpdatesItem> = groupBy { it.groupKey }.values.flatten()

/** A chapter that is alone in its group is shown as it is without grouping. */
internal fun List<UpdatesItem>.toGroupedUiModels(expandedGroups: Set<UpdatesGroupKey>): List<UpdatesUiModel> {
    return groupBy { it.groupKey }.flatMap { (key, chapters) ->
        if (chapters.size == 1) return@flatMap listOf(UpdatesUiModel.Item(chapters.single()))

        val isExpanded = key in expandedGroups
        val group = UpdatesUiModel.Group(key, chapters, isExpanded)
        if (isExpanded) listOf(group) + chapters.map { UpdatesUiModel.Item(it, isInGroup = true) } else listOf(group)
    }
}

internal val UpdatesUiModel.date: LocalDate
    get() = when (this) {
        is UpdatesUiModel.Header -> date
        is UpdatesUiModel.Item -> item.update.dateFetch.toLocalDate()
        is UpdatesUiModel.Group -> key.date
    }
