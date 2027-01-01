// Modified by DrainLife for TachiyomiSY_Z, see CHANGES.md
package tachiyomi.core.common.storage

import android.content.Context
import android.os.Environment
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.File

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AndroidStorageFolderProvider(
    private val context: Context,
) : FolderProvider {

    override fun directory(): File {
        return File(
            Environment.getExternalStorageDirectory().absolutePath + File.separator +
                // SY -->
                // Not app_name: renaming the app must not move the default folder away from existing downloads
                "TachiyomiSY",
            // SY <--
        )
    }

    override fun path(): String {
        return directory().toUri().toString()
    }
}
