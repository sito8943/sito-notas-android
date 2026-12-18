package dev.sito8943.sitonotas.feature.sync

import dev.sito8943.kit.sync.SyncStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncMarkerTest {
    @Test
    fun `partial and server failures show a marker, offline and healthy states do not`() {
        assertEquals(SyncMarker.Partial(3), SyncMarker.of(SyncStatus.PartialFailure(3, 40, "K7M2QX")))
        assertEquals(SyncMarker.Failed, SyncMarker.of(SyncStatus.Failed("boom", offline = false)))
        assertNull(SyncMarker.of(SyncStatus.Failed("", offline = true)))
        assertNull(SyncMarker.of(SyncStatus.Idle))
        assertNull(SyncMarker.of(SyncStatus.Syncing()))
    }
}
