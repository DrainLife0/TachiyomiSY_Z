package eu.kanade.tachiyomi.ui.browse.source

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.source.interactor.GetEnabledSources
import eu.kanade.domain.source.interactor.SourceTestResult
import eu.kanade.domain.source.interactor.TestSource
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.source.ExtensionQueue
import eu.kanade.tachiyomi.source.sourceDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import tachiyomi.domain.source.model.Source
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.isLocal

/**
 * SY-specific file
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SourceTestViewModel(
    private val getEnabledSources: GetEnabledSources,
    private val sourceManager: SourceManager,
    private val testSource: TestSource,
    private val extensionManager: ExtensionManager,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow(State())

    private var testJob: Job? = null

    init {
        startTest()
    }

    fun startTest() {
        if (testJob?.isActive == true) return
        testJob = viewModelScope.launch(Dispatchers.IO) {
            val sources = getEnabledSources.subscribe().first().filterNot { it.isUsedLast || it.isLocal() }
            state.value = State(sources = sources, isRunning = true)

            val extensionQueue = ExtensionQueue(extensionManager)
            val semaphore = Semaphore(CONCURRENT_TESTS)
            coroutineScope {
                sources.forEach { source ->
                    launch {
                        // The extension's place comes first, so that waiting for it doesn't take one from the others
                        val result = extensionQueue.withPlace(source.id) {
                            semaphore.withPermit {
                                testSource.await(sourceManager.getOrStub(source.id), sourceDispatcher)
                            }
                        }
                        state.update { it.copy(results = it.results + (source.id to result)) }
                    }
                }
            }

            state.update { it.stopped() }
        }
    }

    fun cancelTest() {
        testJob?.cancel()
        state.update { it.stopped() }
    }

    @Immutable
    data class State(
        val sources: List<Source>? = null,
        val results: Map<Long, SourceTestResult> = emptyMap(),
        val isRunning: Boolean = false,
    ) {
        /** Every source failing at once points to the connection rather than to the sources. */
        val isInconclusive = !isRunning &&
            results.isNotEmpty() &&
            results.size == sources?.size &&
            results.values.none { it is SourceTestResult.Working }

        /** Lists the sources with a problem first, then the ones a cancelled test didn't get to. */
        fun stopped() = copy(
            sources = sources?.sortedBy { source ->
                when (results[source.id]) {
                    is SourceTestResult.Working -> 2
                    null -> 1
                    else -> 0
                }
            },
            isRunning = false,
        )
    }

    companion object {
        private const val CONCURRENT_TESTS = 10
    }
}
