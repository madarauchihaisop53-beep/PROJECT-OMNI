package com.omni.core.common

/** Injectable clock so collectors and repositories are deterministically testable. */
fun interface TimeProvider {
    fun nowEpochMs(): Long
}

object SystemTimeProvider : TimeProvider {
    override fun nowEpochMs(): Long = System.currentTimeMillis()
}
