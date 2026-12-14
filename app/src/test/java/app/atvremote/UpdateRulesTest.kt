package app.atvremote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRulesTest {
    private val day = 24 * 3600_000L
    private val now = 1_000 * day
    private fun release(version: String, ageDays: Long) = StoreRelease("com.example.app", "Example", 42, version, now - ageDays * day, "")

    @Test fun newVersionSinceLastSeenIsPending() {
        assertTrue(UpdateRules.isPending("1.0", release("1.1", 200), now))
    }

    @Test fun sameVersionAsSeenIsNotPending() {
        assertFalse(UpdateRules.isPending("1.1", release("1.1", 1), now))
    }

    @Test fun neverSeenAppIsPendingOnlyIfRecent() {
        assertTrue(UpdateRules.isPending(null, release("2.0", 3), now))
        assertFalse(UpdateRules.isPending(null, release("2.0", 30), now))
    }

    @Test fun appleSystemAppsAreSkipped() {
        assertFalse(UpdateRules.isStoreApp("com.apple.TVSettings"))
        assertTrue(UpdateRules.isStoreApp("com.netflix.Netflix"))
    }

    @Test fun storeLinksUseTrackId() {
        assertEquals("com.apple.TVAppStore://itunes.apple.com/app/id42", AppUpdates.storeUrls(42).first())
    }
}
