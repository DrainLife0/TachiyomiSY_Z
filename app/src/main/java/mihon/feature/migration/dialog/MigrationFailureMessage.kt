package mihon.feature.migration.dialog

import android.content.Context
import eu.kanade.presentation.util.formattedMessage
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.chapter.model.NoChaptersException
import tachiyomi.i18n.MR
import tachiyomi.i18n.sy.SYMR

/**
 * SY-specific file
 * Tells an entry without chapters apart from one whose source couldn't be read.
 */
fun Context.migrationFailureMessage(failure: Throwable): String {
    if (failure is NoChaptersException) {
        return stringResource(MR.strings.migrationListScreen_matchWithoutChapterToast)
    }
    val reason = with(this) { failure.formattedMessage }
    return stringResource(SYMR.strings.migration_target_failed, reason)
}
