package io.github.suriyadi15.qrishook.notification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentPaymentDeduplicatorTest {
    @Test
    fun rejectsRepostedSameNotification() {
        val dedupe = RecentPaymentDeduplicator()
        assertTrue(dedupe.markNew("0|id.dana|21003", 1_000L, 4L))
        assertFalse(dedupe.markNew("0|id.dana|21003", 1_000L, 4L))
    }

    @Test
    fun acceptsSameKeyWithNewPostTimeOrAmount() {
        val dedupe = RecentPaymentDeduplicator()
        assertTrue(dedupe.markNew("k", 1_000L, 4L))
        assertTrue(dedupe.markNew("k", 2_000L, 4L))
        assertTrue(dedupe.markNew("k", 1_000L, 5L))
    }

    @Test
    fun forgetsOldestBeyondCapacity() {
        val dedupe = RecentPaymentDeduplicator(capacity = 2)
        dedupe.markNew("a", 1L, 1L)
        dedupe.markNew("b", 1L, 1L)
        dedupe.markNew("c", 1L, 1L)
        assertTrue(dedupe.markNew("a", 1L, 1L))
    }
}
