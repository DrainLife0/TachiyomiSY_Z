package eu.kanade.tachiyomi.ui.browse.source

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.SourceTestScreen
import mihon.core.navigation.LocalNavigator

/**
 * SY-specific file
 */
@Composable
fun SourceTestScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<SourceTestViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    SourceTestScreen(
        state = state,
        navigateUp = navigator::pop,
        onStartTest = viewModel::startTest,
        onCancelTest = viewModel::cancelTest,
        onClickSource = viewModel::toggleSuspended,
    )
}
