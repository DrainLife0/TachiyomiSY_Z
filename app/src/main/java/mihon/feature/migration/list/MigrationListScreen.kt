// Modified by DrainLife for TachiyomiSY_Z, see CHANGES.md
package mihon.feature.migration.list

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.tachiyomi.util.system.toast
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.MigrateSearchRoute
import mihon.feature.migration.dialog.migrationFailureMessage
import mihon.feature.migration.list.components.MigrationExitDialog
import mihon.feature.migration.list.components.MigrationMangaDialog
import mihon.feature.migration.list.components.MigrationProgressDialog
import tachiyomi.core.common.i18n.pluralStringResource
import tachiyomi.i18n.sy.SYMR

@Composable
fun MigrationListScreen(
    mangaIds: Collection<Long>,
    extraSearchQuery: String?,
) {
    val navigator = LocalNavigator.current
    val viewModel =
        assistedMetroViewModel<MigrationListViewModel, MigrationListViewModel.Factory> {
            create(mangaIds = mangaIds, extraSearchQuery = extraSearchQuery)
        }
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // SY -->
    val onFailure: (Throwable) -> Unit = { e -> context.toast(context.migrationFailureMessage(e), Toast.LENGTH_LONG) }
    val onFailures: (Int) -> Unit = { count ->
        context.toast(context.pluralStringResource(SYMR.plurals.migration_entries_failed, count, count), Toast.LENGTH_LONG)
    }
    // SY <--

    ResultEffect<MatchOverrideEvent> {
        viewModel.useMangaForMigration(
            current = it.current,
            target = it.target,
            // SY -->
            onFailure = onFailure,
            // SY <--
        )
    }

    LaunchedEffect(viewModel) {
        viewModel.navigateBackEvent.collect {
            navigator.pop()
        }
    }
    MigrationListScreenContent(
        items = state.items,
        migrationComplete = state.migrationComplete,
        finishedCount = state.finishedCount,
        onItemClick = {
            navigator.push(MangaRoute(it.id, true))
        },
        onSearchManually = { migrationItem ->
            navigator.push(MigrateSearchRoute(migrationItem.manga.id))
        },
        onSkip = { viewModel.removeManga(it) },
        onMigrate = { viewModel.migrateNow(mangaId = it, replace = true, /* SY --> */ onFailure /* SY <-- */) },
        onCopy = { viewModel.migrateNow(mangaId = it, replace = false, /* SY --> */ onFailure /* SY <-- */) },
        openMigrationDialog = viewModel::showMigrateDialog,
    )

    when (val dialog = state.dialog) {
        is MigrationListViewModel.Dialog.Migrate -> {
            MigrationMangaDialog(
                onDismissRequest = viewModel::dismissDialog,
                copy = dialog.copy,
                totalCount = dialog.totalCount,
                skippedCount = dialog.skippedCount,
                onMigrate = {
                    if (dialog.copy) {
                        viewModel.copyMangas(/* SY --> */ onFailures /* SY <-- */)
                    } else {
                        viewModel.migrateMangas(/* SY --> */ onFailures /* SY <-- */)
                    }
                },
            )
        }
        is MigrationListViewModel.Dialog.Progress -> {
            MigrationProgressDialog(
                progress = dialog.progress,
                exitMigration = viewModel::cancelMigrate,
            )
        }
        MigrationListViewModel.Dialog.Exit -> {
            MigrationExitDialog(
                onDismissRequest = viewModel::dismissDialog,
                exitMigration = navigator::pop,
            )
        }
        null -> Unit
    }

    BackHandler(true) {
        viewModel.showExitDialog()
    }
}

data class MatchOverrideEvent(val current: Long, val target: Long)
