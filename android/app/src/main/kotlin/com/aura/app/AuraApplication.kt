package com.aura.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point. Hilt's component graph is rooted here; every
 * module's DI bindings (network, database, player, downloads, etc.) attach
 * to this graph rather than each feature managing its own dependencies.
 */
@HiltAndroidApp
class AuraApplication : Application()
