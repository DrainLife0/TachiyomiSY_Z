package eu.kanade.tachiyomi.data.backup.create.creators

import eu.kanade.domain.sync.SyncPreferences
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.PreferenceStore

/**
 * SY-specific file
 */
class PreferenceBackupCreatorTest {

    private val preferenceStore = mockk<PreferenceStore> {
        every { getAll() } returns mapOf(SyncPreferences.API_KEY to "secret", "sync_client_host" to "https://example.org")
    }
    private val creator = PreferenceBackupCreator(sourceManager = mockk(), preferenceStore = preferenceStore)

    @Test
    fun `the sync key is only backed up along with the sensitive settings`() {
        assertEquals(listOf("sync_client_host"), creator.createApp(includePrivatePreferences = false).map { it.key })
        assertEquals(
            setOf(SyncPreferences.API_KEY, "sync_client_host"),
            creator.createApp(includePrivatePreferences = true).map { it.key }.toSet(),
        )
    }
}
