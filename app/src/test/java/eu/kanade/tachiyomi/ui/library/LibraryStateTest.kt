package eu.kanade.tachiyomi.ui.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category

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

    private fun state(isSearching: Boolean, vararg categories: Pair<Category, List<Long>>) = LibraryViewModel.State(
        libraryData = LibraryViewModel.LibraryData(isSearching = isSearching),
        groupedFavorites = mapOf(*categories),
    )
}
