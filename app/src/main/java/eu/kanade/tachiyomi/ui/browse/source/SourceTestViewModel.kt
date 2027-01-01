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
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.source.service.SourceTestManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tachiyomi.core.common.preference.getAndSet
import tachiyomi.domain.source.model.Source
import tachiyomi.source.local.isLocal
import kotlin.time.Duration.Companion.seconds

/**
 * SY-specific file
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SourceTestViewModel(
    getEnabledSources: GetEnabledSources,
    private val sourcePreferences: SourcePreferences,
    private val sourceTestManager: SourceTestManager,
) : ViewModel() {

    val state: StateFlow<State> = combine(
        getEnabledSources.subscribe(),
        sourcePreferences.suspendedSources.changes(),
        sourceTestManager.state,
    ) { sources, suspendedSources, test ->
        State(
            sources = sources
                .filterNot { it.isUsedLast || it.isLocal() }
                .sortedBy { "${it.id}" !in suspendedSources },
            suspendedSources = suspendedSources,
            test = test,
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun startTest() = sourceTestManager.start()

    fun cancelTest() = sourceTestManager.cancel()

    fun toggleSuspended(source: Source) {
        sourcePreferences.suspendedSources.getAndSet { suspended ->
            val id = "${source.id}"
            if (id in suspended) suspended - id else suspended + id
        }
    }

    @Immutable
    data class State(
        val sources: List<Source>? = null,
        val suspendedSources: Set<String> = emptySet(),
        val test: SourceTestManager.State = SourceTestManager.State(),
    )
}
