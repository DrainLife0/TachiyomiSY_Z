package eu.kanade.tachiyomi.ui.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryGroup

/**
 * SY-specific file
 */
class LibraryStateTest {

    private val reading = Category(1, "Reading", 0, 0)
    private val paused = Category(2, "Paused", 1, 0)
    private val finished = Category(3, "Finished", 2, 0)

    @Test
    fun `a search hides the categories without results`() {
        val state = state(isSearching = true, reading to emptyList(), paused to listOf(10), finished to listOf(11))

        assertEquals(listOf(paused, finished), state.displayedCategories)
        assertEquals(2, state.getIndexAmongAllCategories(1))
    }

    @Test
    fun `a search without any result keeps every category`() {
        val state = state(isSearching = true, reading to emptyList(), paused to emptyList())

        assertEquals(listOf(reading, paused), state.displayedCategories)
    }

    @Test
    fun `empty categories are displayed without a search`() {
        val state = state(isSearching = false, reading to emptyList(), paused to listOf(10))

        assertEquals(listOf(reading, paused), state.displayedCategories)
        assertEquals(1, state.getIndexAmongAllCategories(1))
        assertEquals(1, state.getIndexAmongAllCategories(5))
    }

    @Test
    fun `the library starts on the opening category`() {
        assertEquals(paused, startingState(openingCategoryId = 2).activeCategory)
    }

    @Test
    fun `the last category is used when the opening category isn't set or is gone`() {
        assertEquals(finished, startingState(openingCategoryId = -1).activeCategory)
        assertEquals(finished, startingState(openingCategoryId = 9).activeCategory)
    }

    @Test
    fun `the opening category only applies to the library grouped by category`() {
        val state = startingState(openingCategoryId = 2, groupType = LibraryGroup.BY_STATUS)

        assertEquals(finished, state.activeCategory)
    }

    private fun startingState(openingCategoryId: Int, groupType: Int = LibraryGroup.BY_DEFAULT) =
        LibraryViewModel.State(
            activeCategoryIndex = 2,
            groupedFavorites = listOf(reading, paused, finished).associateWith { emptyList() },
            groupType = groupType,
            openingCategoryId = openingCategoryId,
        )

    private fun state(isSearching: Boolean, vararg categories: Pair<Category, List<Long>>) = LibraryViewModel.State(
        libraryData = LibraryViewModel.LibraryData(isSearching = isSearching),
        groupedFavorites = mapOf(*categories),
    )
}
