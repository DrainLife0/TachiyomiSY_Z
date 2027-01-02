// Modified by DrainLife for TachiyomiSY_Z, see CHANGES.md
package tachiyomi.domain.release.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.release.model.Release
import tachiyomi.domain.release.service.ReleaseService

@Inject
class GetApplicationRelease(
    private val service: ReleaseService,
) {
    suspend fun await(arguments: Arguments): Result {
        /* SY --> */val release = service.latest(arguments.repository)/* SY <-- */

        // Check if latest version is different from current version
        // SY -->
        val isNewVersion = isNewVersion(arguments.versionName, release.version)
        // SY <--
        return when {
            isNewVersion -> Result.NewUpdate(release)
            else -> Result.NoNewUpdate
        }
    }

    // SY -->
    private fun isNewVersion(versionName: String, versionTag: String): Boolean {
        // Removes prefixes like "r" or "v"
        val newVersion = versionTag.replace("[^\\d.]".toRegex(), "")
        val oldVersion = versionName.replace("[^\\d.]".toRegex(), "")

        // Based on releases in "DrainLife0/TachiyomiSY_Z" repo
        // tagged as something like "0.1.2.3"
        val newSemVer = newVersion.split(".").map { it.toInt() }
        val oldSemVer = oldVersion.split(".").map { it.toInt() }

        val firstDifference = newSemVer.zip(oldSemVer).firstOrNull { (new, old) -> new != old }
        return firstDifference != null && firstDifference.first > firstDifference.second
    }
    // SY <--

    data class Arguments(
        val commitCount: Int,
        val versionName: String,
        val repository: String,
        val forceCheck: Boolean = false,
    )

    sealed interface Result {
        data class NewUpdate(val release: Release) : Result
        data object NoNewUpdate : Result
        data object OsTooOld : Result
    }
}
