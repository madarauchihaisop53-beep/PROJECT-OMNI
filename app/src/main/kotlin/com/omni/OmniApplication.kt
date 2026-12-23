package com.omni

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * OMNI application entry point. Phase 1 installs no background work, no
 * periodic collection and no schedulers: telemetry is collected on demand.
 */
@HiltAndroidApp
class OmniApplication : Application()
