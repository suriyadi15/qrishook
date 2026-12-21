package io.github.suriyadi15.qrishook.notification

/**
 * Remembers recent (notification key, post time, amount) triples so a re-posted or
 * updated notification is not recorded as a second payment.
 */
class RecentPaymentDeduplicator(private val capacity: Int = 200) {
    private val seen = object : LinkedHashMap<String, Unit>(capacity, 0.75f, false) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Unit>?) = size > capacity
    }

    /** True the first time a triple is seen, false for duplicates. */
    @Synchronized
    fun markNew(notificationKey: String, postTimeMillis: Long, amount: Long): Boolean {
        return seen.put("$notificationKey|$postTimeMillis|$amount", Unit) == null
    }
}
