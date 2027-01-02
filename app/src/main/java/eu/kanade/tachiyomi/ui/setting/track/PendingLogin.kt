package eu.kanade.tachiyomi.ui.setting.track

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * SY-specific file
 * Remembers which login page the app opened, as any web page can send a login link that logs the user out or into
 * someone else's account. Stored, as Android may close the app while the browser is open.
 */
@Inject
@SingleIn(AppScope::class)
class PendingLogin(
    preferenceStore: PreferenceStore,
) {
    private val target: Preference<String> = preferenceStore.getString(Preference.appStateKey("pending_login_target"), "")
    private val startedAt: Preference<Long> = preferenceStore.getLong(Preference.appStateKey("pending_login_started_at"), 0L)

    fun start(loginTarget: String, now: Instant = Clock.System.now()) {
        target.set(loginTarget)
        startedAt.set(now.toEpochMilliseconds())
    }

    /** Whether the app asked for this login. Each login is accepted once. */
    fun finish(loginTarget: String?, now: Instant = Clock.System.now()): Boolean {
        if (loginTarget.isNullOrEmpty() || loginTarget != target.get()) return false
        val age = now - Instant.fromEpochMilliseconds(startedAt.get())
        target.delete()
        startedAt.delete()
        return age <= MAX_AGE
    }

    companion object {
        private val MAX_AGE = 1.hours

        const val ANILIST = "anilist-auth"
        const val BANGUMI = "bangumi-auth"
        const val COMICK = "comick-auth"
        const val GOOGLE_DRIVE = "eu.kanade.google.oauth"
        const val HIKKA = "hikka-auth"
        const val MANGABAKA = "mangabaka-auth"
        const val MANGADEX = "mangadex-auth"
        const val MY_ANIME_LIST = "myanimelist-auth"
        const val SHIKIMORI = "shikimori-auth"
    }
}
