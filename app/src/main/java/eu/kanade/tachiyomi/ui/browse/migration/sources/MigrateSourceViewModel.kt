// Modified by DrainLife for Ikkiyomi, see CHANGES.md
package eu.kanade.tachiyomi.ui.browse.migration.sources

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.source.interactor.GetSourcesWithFavoriteCount
import eu.kanade.domain.source.interactor.SetMigrateSorting
import eu.kanade.domain.source.interactor.SourceTestResult
import eu.kanade.domain.source.interactor.TestSources
import eu.kanade.domain.source.service.SourcePreferences
import exh.source.MERGED_SOURCE_ID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.preference.getAndSet
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.source.model.Source
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MigrateSourceViewModel(
    private val preferences: SourcePreferences,
    private val getSourcesWithFavoriteCount: GetSourcesWithFavoriteCount,
    // SY -->
    private val testSources: TestSources,
    // SY <--
) : ViewModel() {

    private val _channel = Channel<Event>(Int.MAX_VALUE)
    val channel = _channel.receiveAsFlow()

    // SY -->
    private val sourceTest = MutableStateFlow(SourceTest())
    private var testJob: Job? = null
    // SY <--

    val state: StateFlow<State> = combine(
        getSourcesWithFavoriteCount.subscribe()
            .catch {
                logcat(LogPriority.ERROR, it)
                _channel.send(Event.FailedFetchingSourcesWithCount)
            },
        preferences.migrationSortingMode.changes(),
        preferences.migrationSortingDirection.changes(),
        // SY -->
        sourceTest,
        // SY <--
    ) { sources, sortingMode, sortingDirection, /* SY --> */ sourceTest /* SY <-- */ ->
        State(
            isLoading = false,
            items = /* SY --> */ sourceTest.withFailedFirst(sources) /* SY <-- */,
            sortingMode = sortingMode,
            sortingDirection = sortingDirection,
            // SY -->
            sourceTest = sourceTest,
            // SY <--
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun toggleSortingMode() {
        preferences.migrationSortingMode.getAndSet { mode ->
            when (mode) {
                SetMigrateSorting.Mode.ALPHABETICAL -> SetMigrateSorting.Mode.TOTAL
                SetMigrateSorting.Mode.TOTAL -> SetMigrateSorting.Mode.ALPHABETICAL
            }
        }
    }

    fun toggleSortingDirection() {
        preferences.migrationSortingDirection.getAndSet { direction ->
            when (direction) {
                SetMigrateSorting.Direction.ASCENDING -> SetMigrateSorting.Direction.DESCENDING
                SetMigrateSorting.Direction.DESCENDING -> SetMigrateSorting.Direction.ASCENDING
            }
        }
    }

    // SY -->
    fun startTest() {
        if (testJob?.isActive == true) return
        val sourceIds = state.value.items
            .filterNot { (source, _) -> source.isStub || source.id == MERGED_SOURCE_ID }
            .map { (source, _) -> source.id }
        sourceTest.value = SourceTest(testedIds = sourceIds.toSet(), isRunning = true)
        testJob = viewModelScope.launch(Dispatchers.IO) {
            testSources.await(sourceIds) { sourceId, result ->
                sourceTest.update { it.copy(results = it.results + (sourceId to result)) }
            }
            sourceTest.update { it.copy(isRunning = false) }
        }
    }

    fun cancelTest() {
        testJob?.cancel()
        sourceTest.update { it.copy(isRunning = false) }
    }

    @Immutable
    data class SourceTest(
        val testedIds: Set<Long> = emptySet(),
        val results: Map<Long, SourceTestResult> = emptyMap(),
        val isRunning: Boolean = false,
    ) {
        /** Waits for the end of the test, so that the list doesn't keep moving. */
        fun withFailedFirst(sources: List<Pair<Source, Long>>): List<Pair<Source, Long>> {
            if (isRunning) return sources
            return sources.sortedByDescending { (source, _) -> results[source.id]?.hasFailed == true }
        }
    }
    // SY <--

    @Immutable
    data class State(
        val isLoading: Boolean = true,
        val items: List<Pair<Source, Long>> = listOf(),
        val sortingMode: SetMigrateSorting.Mode = SetMigrateSorting.Mode.ALPHABETICAL,
        val sortingDirection: SetMigrateSorting.Direction = SetMigrateSorting.Direction.ASCENDING,
        // SY -->
        val sourceTest: SourceTest = SourceTest(),
        // SY <--
    ) {
        val isEmpty = items.isEmpty()
    }

    sealed interface Event {
        data object FailedFetchingSourcesWithCount : Event
    }
}
