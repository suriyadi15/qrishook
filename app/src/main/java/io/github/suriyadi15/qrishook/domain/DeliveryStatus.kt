package io.github.suriyadi15.qrishook.domain

enum class DeliveryStatus {
    Pending,
    Sending,
    Sent,
    Failed,
    /** Stored but never delivered (simulation "In" mode); the worker skips it. */
    Skipped,
}
