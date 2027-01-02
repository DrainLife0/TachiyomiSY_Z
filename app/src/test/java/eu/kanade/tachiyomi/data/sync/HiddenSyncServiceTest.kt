package eu.kanade.tachiyomi.data.sync

import eu.kanade.domain.sync.SyncPreferences
import eu.kanade.tachiyomi.data.sync.SyncManager.SyncService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.core.common.preference.InMemoryPreferenceStore.InMemoryPreference

/**
 * SY-specific file
 */
class HiddenSyncServiceTest {

    @Test
    fun `google drive from a restored backup counts as no sync`() {
        assertEquals(SyncService.NONE, SyncService.fromInt(SyncService.GOOGLE_DRIVE.value))
        assertFalse(syncPreferences(SyncService.GOOGLE_DRIVE).isSyncEnabled())
    }

    @Test
    fun `syncyomi stays available`() {
        assertEquals(SyncService.SYNCYOMI, SyncService.fromInt(SyncService.SYNCYOMI.value))
        assertTrue(syncPreferences(SyncService.SYNCYOMI).isSyncEnabled())
    }

    private fun syncPreferences(service: SyncService) = SyncPreferences(
        InMemoryPreferenceStore(sequenceOf(InMemoryPreference("sync_service", service.value, 0))),
    )
}
