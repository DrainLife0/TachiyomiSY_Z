package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceTimeoutException
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import exh.source.EH_SOURCE_ID
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import mihon.domain.extension.model.ContentWarning
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.core.common.preference.InMemoryPreferenceStore.InMemoryPreference
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.LocalSource
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference

/**
 * SY-specific file
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GlobalSearchViewModelTest {

    private val frenchSafe = source(1, "fr")
    private val frenchNsfw = source(2, "fr")
    private val englishMixed = source(3, "en")
    private val disabledLanguage = source(4, "de")
    private val ehentai = source(EH_SOURCE_ID, "all")
    private val local = source(LocalSource.ID, "other")

    private val extensions = listOf(
        extension("safe", ContentWarning.SAFE, frenchSafe, disabledLanguage),
        extension("nsfw", ContentWarning.NSFW, frenchNsfw),
        extension("mixed", ContentWarning.MIXED, englishMixed),
    )

    @BeforeEach
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `every enabled source is searched without filters`() {
        val viewModel = viewModel()

        viewModel.assertSearches(frenchSafe, frenchNsfw, englishMixed, ehentai, local)
        assertEquals(setOf("fr", "en", "all", "other"), viewModel.state.value.availableLanguages)
    }

    @Test
    fun `sources sharing a name and language are all searched`() {
        val twins = listOf(source(5, "en", "Twin"), source(6, "en", "Twin"))

        viewModel(sources = twins).assertSearches(*twins.toTypedArray())
    }

    @Test
    fun `ten sources are searched at a time`() {
        val searching = MutableStateFlow(0)
        val answer = CompletableDeferred<MangasPage>()
        val waiting = List(12) { index ->
            source(10L + index, "en").also { source ->
                coEvery { source.getSearchManga(any(), any(), any()) } coAnswers {
                    searching.update { it + 1 }
                    answer.await()
                }
            }
        }
        val viewModel = viewModel(sources = waiting)

        runBlocking {
            withTimeout(5_000) { searching.first { it == 10 } }
            delay(200)
        }
        assertEquals(10, searching.value)

        answer.complete(MangasPage(emptyList(), false))
        viewModel.assertSearches(*waiting.toTypedArray())
    }

    @Test
    fun `two sources of an extension are searched at a time, without holding up the other extensions`() {
        val searching = MutableStateFlow(emptyList<Long>())
        val answer = CompletableDeferred<MangasPage>()
        fun waitingSource(id: Long) = source(id, "en").also { source ->
            coEvery { source.getSearchManga(any(), any(), any()) } coAnswers {
                searching.update { it + id }
                answer.await()
            }
        }
        val sameExtension = List(12) { waitingSource(10L + it) }
        val others = List(2) { waitingSource(30L + it) }
        val viewModel = viewModel(
            sources = sameExtension + others,
            searchedExtensions = listOf(extension("languages", ContentWarning.SAFE, *sameExtension.toTypedArray())),
        )

        val searchedFirst = runBlocking {
            withTimeout(5_000) { searching.first { it.size == 4 } }
            delay(200)
            searching.value
        }
        assertEquals(2, searchedFirst.count { it < 30L })
        assertEquals(4, searchedFirst.size)

        answer.complete(MangasPage(emptyList(), false))
        viewModel.assertSearches(*(sameExtension + others).toTypedArray())
    }

    @Test
    fun `a language filter keeps the sources of the picked languages`() {
        val viewModel = viewModel()

        viewModel.setLanguageFilter(setOf("fr"))
        viewModel.assertSearches(frenchSafe, frenchNsfw)

        viewModel.setLanguageFilter(setOf("fr", "en"))
        viewModel.assertSearches(frenchSafe, frenchNsfw, englishMixed)

        viewModel.setLanguageFilter(emptySet())
        viewModel.assertSearches(frenchSafe, frenchNsfw, englishMixed, ehentai, local)
    }

    @Test
    fun `excluding 18+ drops its extensions and the built-in E-Hentai`() {
        val viewModel = viewModel()

        viewModel.setExcludedContentWarnings(setOf(ContentWarning.NSFW))

        viewModel.assertSearches(frenchSafe, englishMixed, local)
    }

    @Test
    fun `excluding safe and mixed leaves only 18+`() {
        val viewModel = viewModel()

        viewModel.setExcludedContentWarnings(setOf(ContentWarning.SAFE, ContentWarning.MIXED))

        viewModel.assertSearches(frenchNsfw, ehentai)
    }

    @Test
    fun `both filters narrow the pinned sources`() {
        val viewModel = viewModel(pinned = setOf("1", "2", "3"))

        viewModel.setSourceFilter(SourceFilter.PinnedOnly)
        viewModel.setLanguageFilter(setOf("fr"))
        viewModel.setExcludedContentWarnings(setOf(ContentWarning.NSFW))

        viewModel.assertSearches(frenchSafe)
    }

    @Test
    fun `saved filters apply to a new search`() {
        val viewModel = viewModel(savedLanguages = setOf("fr"), savedExclusions = setOf(ContentWarning.NSFW))

        viewModel.assertSearches(frenchSafe)
    }

    @Test
    fun `saved filters are ignored when searching a single extension`() {
        val viewModel = viewModel(
            savedLanguages = setOf("en"),
            savedExclusions = setOf(ContentWarning.NSFW),
            extensionFilter = "nsfw",
        )

        viewModel.assertSearches(frenchNsfw)
    }

    @Test
    fun `filters picked when searching a single extension aren't saved`() {
        val preferences = preferences(
            savedLanguages = setOf("en", "fr"),
            savedExclusions = setOf(ContentWarning.NSFW),
        )
        val viewModel = viewModel(preferences = preferences, extensionFilter = "safe")

        viewModel.setLanguageFilter(setOf("fr"))
        viewModel.setExcludedContentWarnings(emptySet())

        viewModel.assertSearches(frenchSafe)
        assertEquals(setOf("en", "fr"), preferences.globalSearchLanguages.get())
        assertEquals(setOf(ContentWarning.NSFW), preferences.globalSearchExcludedContentWarnings.get())
    }

    @Test
    fun `a filter changed before a new search shows its sources doesn't keep the old results`() {
        val loading = AtomicReference<CountDownLatch?>(null)
        val viewModel = viewModel(
            savedExclusions = setOf(ContentWarning.NSFW),
            loadExtensions = {
                loading.get()?.await()
                extensions
            },
        )
        viewModel.assertSearches(frenchSafe, englishMixed, local)
        val newQueryHeldUp = CountDownLatch(1).also(loading::set)

        viewModel.updateSearchQuery("new query")
        viewModel.search()
        viewModel.setExcludedContentWarnings(emptySet())
        viewModel.assertSearches(frenchSafe, frenchNsfw, englishMixed, ehentai, local)
        newQueryHeldUp.countDown()

        coVerify(exactly = 1) { frenchSafe.getSearchManga(any(), "new query", any()) }
    }

    @Test
    fun `a replaced search does not overwrite the new one`() {
        val searchStarted = CountDownLatch(1)
        val extensionsLoaded = CountDownLatch(1)
        val viewModel = viewModel(
            savedExclusions = setOf(ContentWarning.NSFW),
            loadExtensions = {
                searchStarted.countDown()
                extensionsLoaded.await()
                extensions
            },
        )
        searchStarted.await()

        viewModel.setExcludedContentWarnings(emptySet())
        viewModel.assertSearches(frenchSafe, frenchNsfw, englishMixed, ehentai, local)

        extensionsLoaded.countDown()
        Thread.sleep(200)
        viewModel.assertSearches(frenchSafe, frenchNsfw, englishMixed, ehentai, local)
    }

    @Test
    fun `retrying a source searches it alone`() {
        coEvery { frenchNsfw.getSearchManga(any(), any(), any()) } throws SourceTimeoutException()
        val viewModel = viewModel()
        viewModel.assertSearches(frenchSafe, frenchNsfw, englishMixed, ehentai, local)
        assertTrue(viewModel.resultOf(frenchNsfw) is SearchItemResult.Error)
        clearMocks(frenchSafe, answers = false)

        coEvery { frenchNsfw.getSearchManga(any(), any(), any()) } returns MangasPage(emptyList(), false)
        viewModel.retry(frenchNsfw)

        runBlocking {
            withTimeout(5_000) { viewModel.state.first { viewModel.resultOf(frenchNsfw) is SearchItemResult.Success } }
        }
        coVerify(exactly = 0) { frenchSafe.getSearchManga(any(), any(), any()) }
    }

    @Test
    fun `a search is reported empty when no pinned source matches the filters`() {
        val viewModel = viewModel(pinned = setOf("3"))
        viewModel.assertSearches(frenchSafe, frenchNsfw, englishMixed, ehentai, local)
        assertFalse(viewModel.state.value.isEmptySearch)

        viewModel.setSourceFilter(SourceFilter.PinnedOnly)
        viewModel.setLanguageFilter(setOf("fr"))

        viewModel.assertSearches()
        assertTrue(viewModel.state.value.isEmptySearch)
    }

    @Test
    fun `a search is not reported empty before it starts or while it loads`() {
        assertFalse(SearchViewModel.State().isEmptySearch)
        assertFalse(
            SearchViewModel.State(
                onlyShowHasResults = true,
                items = mapOf(frenchSafe to SearchItemResult.Loading),
                itemsQuery = "query",
            ).isEmptySearch,
        )
    }

    @Test
    fun `a search whose sources found nothing is empty only when showing those with results`() {
        val state = SearchViewModel.State(
            items = mapOf(frenchSafe to SearchItemResult.Success(emptyList())),
            itemsQuery = "query",
        )

        assertFalse(state.isEmptySearch)
        assertTrue(state.copy(onlyShowHasResults = true).isEmptySearch)
    }

    @Test
    fun `sources that can be retried stay listed when showing those with results`() {
        val state = SearchViewModel.State(
            onlyShowHasResults = true,
            items = mapOf(
                frenchSafe to SearchItemResult.Error(SourceTimeoutException()),
                frenchNsfw to SearchItemResult.Error(IOException("HTTP error 503")),
                englishMixed to SearchItemResult.Success(emptyList()),
            ),
            itemsQuery = "query",
        )

        assertEquals(setOf(frenchSafe), state.filteredItems.keys)
        assertFalse(state.isEmptySearch)
    }

    private fun GlobalSearchViewModel.assertSearches(vararg expected: Source) {
        val expectedIds = expected.map { it.id }.toSet()
        val searchedIds = runBlocking {
            runCatching {
                withTimeout(5_000) { state.first { it.searchedIds() == expectedIds && it.progress == it.total } }
            }
            state.value.searchedIds()
        }
        assertEquals(expectedIds, searchedIds)
    }

    private fun GlobalSearchViewModel.resultOf(source: Source) =
        state.value.items.entries.single { it.key.id == source.id }.value

    private fun SearchViewModel.State.searchedIds() = items.keys.map { it.id }.toSet()

    private fun viewModel(
        pinned: Set<String> = emptySet(),
        savedLanguages: Set<String> = emptySet(),
        savedExclusions: Set<ContentWarning> = emptySet(),
        preferences: SourcePreferences = preferences(pinned, savedLanguages, savedExclusions),
        extensionFilter: String? = null,
        sources: List<Source> = listOf(frenchSafe, frenchNsfw, englishMixed, disabledLanguage, ehentai, local),
        searchedExtensions: List<Extension.Loaded> = extensions,
        loadExtensions: () -> List<Extension.Loaded> = { searchedExtensions },
    ): GlobalSearchViewModel {
        val sourceManager = mockk<SourceManager> {
            coEvery { getVisibleSources() } returns sources
        }
        val extensionManager = mockk<ExtensionManager> {
            coEvery { getLoadedExtensions() } answers { loadExtensions() }
            coEvery { getExtensionPackage(any()) } answers {
                val sourceId = firstArg<Long>()
                searchedExtensions.find { extension -> extension.sources.any { it.id == sourceId } }?.pkgName
            }
        }
        return GlobalSearchViewModel(
            initialQuery = "query",
            initialExtensionFilter = extensionFilter,
            initialCategoryId = null,
            sourcePreferences = preferences,
            sourceManager = sourceManager,
            extensionManager = extensionManager,
            networkToLocalManga = mockk { coEvery { this@mockk.invoke(any<List<Manga>>()) } returns emptyList() },
            getManga = mockk(),
            preferences = preferences,
            sourceCategoryRepository = mockk(relaxed = true),
        ).apply { setSourceFilter(SourceFilter.All) }
    }

    private fun preferences(
        pinned: Set<String> = emptySet(),
        savedLanguages: Set<String>,
        savedExclusions: Set<ContentWarning>,
    ) = SourcePreferences(
        InMemoryPreferenceStore(
            sequenceOf<InMemoryPreference<*>>(
                InMemoryPreference("source_languages", setOf("all", "en", "fr"), emptySet()),
                InMemoryPreference("pinned_catalogues", pinned, emptySet()),
                InMemoryPreference("__APP_STATE_global_search_languages", savedLanguages, emptySet()),
                InMemoryPreference(
                    "__APP_STATE_global_search_excluded_content_warnings",
                    savedExclusions,
                    emptySet(),
                ),
            ),
        ),
    )

    private fun source(sourceId: Long, language: String, sourceName: String = "Source $sourceId") = mockk<Source> {
        every { id } returns sourceId
        every { name } returns sourceName
        every { lang } returns language
        every { getFilterList() } returns FilterList()
        coEvery { getSearchManga(any(), any(), any()) } returns MangasPage(emptyList(), false)
    }

    private fun extension(packageName: String, warning: ContentWarning, vararg extensionSources: Source) =
        mockk<Extension.Loaded> {
            every { pkgName } returns packageName
            every { contentWarning } returns warning
            every { sources } returns extensionSources.toList()
        }
}
