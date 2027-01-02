package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.domain.source.interactor.SourceTestResult
import eu.kanade.presentation.browse.components.BaseSourceItem
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.source.SOURCE_TIMEOUT
import eu.kanade.tachiyomi.ui.browse.source.SourceTestViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.domain.source.model.Source
import tachiyomi.i18n.MR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import kotlin.time.DurationUnit

/**
 * SY-specific file
 */
@Composable
fun SourceTestScreen(
    state: SourceTestViewModel.State,
    navigateUp: () -> Unit,
    onStartTest: () -> Unit,
    onCancelTest: () -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(SYMR.strings.source_test),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        val sources = state.sources
        if (sources == null) {
            LoadingScreen(Modifier.padding(contentPadding))
            return@Scaffold
        }
        if (sources.isEmpty()) {
            EmptyScreen(
                stringRes = MR.strings.source_empty_screen,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }

        FastScrollLazyColumn(contentPadding = contentPadding) {
            item(key = "header", contentType = "header") {
                SourceTestHeader(
                    state = state,
                    onStartTest = onStartTest,
                    onCancelTest = onCancelTest,
                )
            }
            items(
                items = sources,
                key = { it.id },
                contentType = { "source" },
            ) { source ->
                SourceTestItem(
                    source = source,
                    result = state.results[source.id],
                    isRunning = state.isRunning,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun SourceTestHeader(
    state: SourceTestViewModel.State,
    onStartTest: () -> Unit,
    onCancelTest: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(MaterialTheme.padding.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Text(
            text = stringResource(SYMR.strings.source_test_info),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (state.isInconclusive) {
            Text(
                text = stringResource(SYMR.strings.source_test_inconclusive),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (state.isRunning) {
            val total = state.sources.orEmpty().size
            LinearProgressIndicator(
                progress = { state.results.size / total.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = onCancelTest, modifier = Modifier.fillMaxWidth()) {
                Text(text = "${stringResource(MR.strings.action_cancel)} (${state.results.size}/$total)")
            }
        } else {
            Button(onClick = onStartTest, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(SYMR.strings.source_test_start))
            }
        }
    }
}

@Composable
private fun SourceTestItem(
    source: Source,
    result: SourceTestResult?,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
) {
    BaseSourceItem(
        modifier = modifier,
        source = source,
        content = { _, _ ->
            Column(
                modifier = Modifier
                    .padding(horizontal = MaterialTheme.padding.medium)
                    .weight(1f),
            ) {
                val language = LocaleHelper.getSourceDisplayName(source.lang, LocalContext.current)
                Text(
                    text = "${source.name} ($language)",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                SourceTestStatus(result = result, isRunning = isRunning)
            }
        },
    )
}

/** Shows nothing for a source that wasn't tested. */
@Composable
fun SourceTestStatus(
    result: SourceTestResult?,
    isRunning: Boolean,
) {
    val status = when (result) {
        is SourceTestResult.Working -> stringResource(
            SYMR.strings.source_test_working,
            result.responseTime.toString(DurationUnit.SECONDS, 1).removeSuffix("s"),
        )
        is SourceTestResult.Failed -> stringResource(SYMR.strings.source_test_failed, result.message)
        SourceTestResult.Incompatible -> stringResource(SYMR.strings.source_incompatible)
        SourceTestResult.InsecureConnection -> stringResource(SYMR.strings.exception_tls)
        SourceTestResult.NoResults -> stringResource(SYMR.strings.source_test_no_results)
        SourceTestResult.TimedOut -> stringResource(
            SYMR.strings.source_test_timed_out,
            SOURCE_TIMEOUT.inWholeSeconds,
        )
        null if isRunning -> stringResource(SYMR.strings.source_test_waiting)
        null -> return
    }

    Text(
        text = status,
        color = if (result?.hasFailed == true) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodySmall,
    )
}
