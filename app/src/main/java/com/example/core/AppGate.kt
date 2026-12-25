package com.example.core

/** Whether the app may be used, as decided by Remote Config. */
enum class AppGate { OPEN, UPDATE_REQUIRED, MAINTENANCE }

/** Maintenance comes first: updating would not help while the shop is closed. */
fun appGate(versionCode: Int, minSupported: Long, maintenance: Boolean): AppGate = when {
    maintenance -> AppGate.MAINTENANCE
    versionCode < minSupported -> AppGate.UPDATE_REQUIRED
    else -> AppGate.OPEN
}
