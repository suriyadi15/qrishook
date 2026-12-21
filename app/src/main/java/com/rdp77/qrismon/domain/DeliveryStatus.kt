package com.rdp77.qrismon.domain

enum class DeliveryStatus {
    Pending,
    Sending,
    Sent,
    Failed,
    /** Stored but never delivered (simulation "In" mode); the worker skips it. */
    Skipped,
}
