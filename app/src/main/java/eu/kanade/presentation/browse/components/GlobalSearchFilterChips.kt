package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.util.system.LocaleHelper
import mihon.domain.extension.model.ContentWarning
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FilterList
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * SY-specific file
 * Limits the global search to the picked languages, or searches all of them when none is picked.
 */
@Composable
internal fun GlobalSearchLanguageChip(
    availableLanguages: Set<String>,
    languageFilter: Set<String>,
    onLanguageFilterChange: (Set<String>) -> Unit,
) {
    val context = LocalContext.current
    // A picked language stays listed without any source left for it, so that it can still be unpicked
    val languages = remember(availableLanguages, languageFilter) {
        (availableLanguages + languageFilter).sortedWith(LocaleHelper.comparator)
    }
    val pickedNames = languages
        .filter { it in languageFilter }
        .joinToString { LocaleHelper.getSourceDisplayName(it, context) }

    FilterMenuChip(
        selected = languageFilter.isNotEmpty(),
        label = pickedNames.ifEmpty { stringResource(MR.strings.ext_info_language) },
    ) {
        CheckboxMenuItem(
            label = stringResource(MR.strings.all),
            checked = languageFilter.isEmpty(),
            onClick = { onLanguageFilterChange(emptySet()) },
        )
        languages.forEach { language ->
            val isPicked = language in languageFilter
            CheckboxMenuItem(
                label = LocaleHelper.getSourceDisplayName(language, context),
                checked = isPicked,
                onClick = {
                    onLanguageFilterChange(if (isPicked) languageFilter - language else languageFilter + language)
                },
            )
        }
    }
}

/**
 * Includes or excludes sources from the global search by the content warning of their extension.
 */
@Composable
internal fun GlobalSearchContentWarningChip(
    excludedContentWarnings: Set<ContentWarning>,
    onExcludedContentWarningsChange: (Set<ContentWarning>) -> Unit,
) {
    val labels = mapOf(
        ContentWarning.SAFE to stringResource(MR.strings.ext_content_warning_safe),
        ContentWarning.MIXED to stringResource(MR.strings.ext_content_warning_mixed),
        ContentWarning.NSFW to stringResource(MR.strings.ext_content_warning_nsfw),
    )
    val includedNames = labels
        .filterKeys { it !in excludedContentWarnings }
        .values
        .joinToString()
    val isFiltering = excludedContentWarnings.isNotEmpty()

    FilterMenuChip(
        selected = isFiltering,
        label = if (isFiltering) includedNames else stringResource(MR.strings.ext_content_warning_nsfw),
    ) {
        labels.forEach { (contentWarning, label) ->
            val isIncluded = contentWarning !in excludedContentWarnings
            // Excluding everything would leave nothing to search
            val isLastIncluded = isIncluded && excludedContentWarnings.size == labels.size - 1
            CheckboxMenuItem(
                label = label,
                checked = isIncluded,
                enabled = !isLastIncluded,
                onClick = {
                    onExcludedContentWarningsChange(
                        if (isIncluded) {
                            excludedContentWarnings + contentWarning
                        } else {
                            excludedContentWarnings - contentWarning
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun FilterMenuChip(
    selected: Boolean,
    label: String,
    menuContent: @Composable ColumnScope.() -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected,
            onClick = { showMenu = true },
            leadingIcon = {
                Icon(
                    imageVector = MaterialSymbols.Rounded.FilterList,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
            label = { Text(text = label) },
        )
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            content = menuContent,
        )
    }
}

@Composable
private fun CheckboxMenuItem(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    DropdownMenuItem(
        text = { Text(text = label) },
        onClick = onClick,
        leadingIcon = {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
            )
        },
        enabled = enabled,
    )
}
