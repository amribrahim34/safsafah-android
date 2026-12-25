package com.example.core

import com.google.firebase.perf.FirebasePerformance

/**
 * Performance Monitoring custom traces. Where Firebase is not set up (unit tests, no
 * google-services.json) the block just runs.
 */
object Tracing {
    const val HOME_LOAD = "home_load"
    const val PRODUCT_PAGE_LOAD = "product_page_load"
    const val CHECKOUT_SUBMIT = "checkout_submit"

    /** Times [block]. [succeeded] tells a failed load apart from a fast one. */
    suspend fun <T> trace(name: String, succeeded: (T) -> Boolean, block: suspend () -> T): T {
        val trace = runCatching { FirebasePerformance.getInstance().newTrace(name).apply { start() } }.getOrNull()
        var result = "failed"
        try {
            return block().also { if (succeeded(it)) result = "ok" }
        } finally {
            runCatching {
                trace?.putAttribute("result", result)
                trace?.stop()
            }
        }
    }
}
