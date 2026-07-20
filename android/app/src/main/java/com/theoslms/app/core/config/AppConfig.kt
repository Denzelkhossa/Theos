package com.theoslms.app.core.config

import com.theoslms.app.BuildConfig

object AppConfig {
    const val DEFAULT_API_BASE_URL = "https://api.example.invalid/"
    val demoMode: Boolean get() = BuildConfig.DEMO_MODE
}
