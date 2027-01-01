package eu.kanade.domain.source.service

import android.content.Context
import android.widget.Toast
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.source.interactor.SourceTestResult
import eu.kanade.domain.source.interactor.TestSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import mihon.core.metro.AppCoroutineScope
import tachiyomi.core.common.i18n.pluralStringResource
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.i18n.sy.SYMR
import tachiyomi.source.local.isLocal
import java.time.LocalDate
import kotlin.time.Duration.Companion.hours

/**
 * SY-specific file
 * Tests the enabled sources and suspends the ones that don't answer searches.
 */
@Inject
@SingleIn(AppScope::class)
class SourceTestManager(
    private val context: Context,
    @AppCoroutineScope private val scope: CoroutineScope,
    private val sourceManager: SourceManager,
    private val sourcePreferences: SourcePreferences,
    private val testSource: TestSource,
) {

    val state: StateFlow<State>
        field = MutableStateFlow(State())

    private var job: Job? = null

    fun onAppOpen() {
        if (!testedRecently()) start()
    }

    fun onSearch() {
        val today = LocalDate.now().toEpochDay()
        if (sourcePreferences.lastSearchDay.get() == today) return
        sourcePreferences.lastSearchDay.set(today)
        if (!testedRecently()) start()
    }

    @Synchronized
    fun start() {
        if (job?.isActive == true) return
        job = scope.launch {
            try {
                testSources()
            } finally {
                state.update { it.copy(isRunning = false) }
            }
        }
    }

    @Synchronized
    fun cancel() {
        job?.cancel()
    }

    private fun testedRecently(): Boolean {
        val elapsed = System.currentTimeMillis() - sourcePreferences.lastSourceTest.get()
        return elapsed in 0..<RECENT_TEST.inWholeMilliseconds
    }

    private suspend fun testSources() {
        if (!context.isOnline()) {
            state.value = State(isInconclusive = true)
            return
        }

        val sources = getTestableSources()
        state.value = State(isRunning = true, total = sources.size)

        val semaphore = Semaphore(CONCURRENT_TESTS)
        coroutineScope {
            sources.forEach { source ->
                launch {
                    val result = semaphore.withPermit { testSource.await(source) }
                    state.update { it.copy(results = it.results + (source.id to result)) }
                }
            }
        }

        val (workingResults, failingResults) = state.value.results.entries
            .partition { it.value is SourceTestResult.Working }
        val working = workingResults.mapTo(mutableSetOf()) { "${it.key}" }
        val failing = failingResults.mapTo(mutableSetOf()) { "${it.key}" }

        // When nothing works the connection is the likely culprit, not every source at once
        if (working.isEmpty()) {
            state.update { it.copy(isInconclusive = sources.isNotEmpty()) }
            return
        }

        val suspended = sourcePreferences.suspendedSources.get()
        sourcePreferences.suspendedSources.set(suspended - working + failing)
        sourcePreferences.lastSourceTest.set(System.currentTimeMillis())
        notifyChanges(suspendedCount = (failing - suspended).size, restoredCount = (working intersect suspended).size)
    }

    private suspend fun notifyChanges(suspendedCount: Int, restoredCount: Int) {
        val message = listOf(
            SYMR.plurals.source_test_suspended_count to suspendedCount,
            SYMR.plurals.source_test_restored_count to restoredCount,
        )
            .filter { (_, count) -> count > 0 }
            .joinToString("\n") { (resource, count) -> context.pluralStringResource(resource, count, count) }
        if (message.isEmpty()) return
        withContext(Dispatchers.Main) { context.toast(message, Toast.LENGTH_LONG) }
    }

    private suspend fun getTestableSources(): List<Source> {
        val enabledLanguages = sourcePreferences.enabledLanguages.get()
        val disabledSources = sourcePreferences.disabledSources.get()
        return sourceManager.getVisibleSources()
            .filter { !it.isLocal() && it.lang in enabledLanguages && "${it.id}" !in disabledSources }
    }

    data class State(
        val isRunning: Boolean = false,
        val total: Int = 0,
        val results: Map<Long, SourceTestResult> = emptyMap(),
        val isInconclusive: Boolean = false,
    )

    companion object {
        private val RECENT_TEST = 1.hours
        private const val CONCURRENT_TESTS = 5
    }
}
