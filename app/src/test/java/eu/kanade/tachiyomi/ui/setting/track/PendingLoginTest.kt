package eu.kanade.tachiyomi.ui.setting.track

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * SY-specific file
 */
class PendingLoginTest {

    private val start = Instant.parse("2027-01-02T12:00:00Z")
    private val pendingLogin = PendingLogin(InMemoryPreferenceStore())

    @Test
    fun `a login the app didn't open is refused`() {
        assertFalse(pendingLogin.finish(PendingLogin.ANILIST))
        assertFalse(pendingLogin.finish(null))
        assertFalse(pendingLogin.finish(""))
    }

    @Test
    fun `a login the app opened is accepted once`() {
        pendingLogin.start(PendingLogin.ANILIST, start)

        assertTrue(pendingLogin.finish(PendingLogin.ANILIST, start + 5.minutes))
        assertFalse(pendingLogin.finish(PendingLogin.ANILIST, start + 6.minutes))
    }

    @Test
    fun `a link for another site neither passes nor cancels the login`() {
        pendingLogin.start(PendingLogin.ANILIST, start)

        assertFalse(pendingLogin.finish(PendingLogin.SHIKIMORI, start + 1.minutes))
        assertTrue(pendingLogin.finish(PendingLogin.ANILIST, start + 2.minutes))
    }

    @Test
    fun `a login left aside for too long is refused`() {
        pendingLogin.start(PendingLogin.ANILIST, start)

        assertFalse(pendingLogin.finish(PendingLogin.ANILIST, start + 61.minutes))
    }
}
