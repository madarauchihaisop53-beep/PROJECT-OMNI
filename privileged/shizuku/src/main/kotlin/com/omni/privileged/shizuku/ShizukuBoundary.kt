package com.omni.privileged.shizuku

/**
 * Marker for the future optional Shizuku integration boundary.
 *
 * Phase 1 intentionally ships NO this functionality: no Shizuku dependency,
 * no privileged shell calls, and no code path in the app references this
 * module. It exists so a future phase can add an optional, clearly-separated
 * privileged provider behind domain interfaces without touching the normal
 * (non-privileged) collectors.
 */
object ShizukuBoundary {
    /** Phase 1: privileged access is not implemented. */
    const val PRIVILEGED_ACCESS_AVAILABLE: Boolean = false
}
