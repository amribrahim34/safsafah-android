package com.example.core.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Generic `{ "data": ... }` wrapper used by every Laravel API resource/collection.
 */
@JsonClass(generateAdapter = true)
data class DataEnvelope<T>(
    val data: T
)

/**
 * Laravel paginated resource collection: `{ "data": [...], "meta": {...}, "links": {...} }`.
 */
@JsonClass(generateAdapter = true)
data class PaginatedEnvelope<T>(
    val data: List<T> = emptyList(),
    val meta: PaginationMeta? = null
)

@JsonClass(generateAdapter = true)
data class PaginationMeta(
    @Json(name = "current_page") val currentPage: Int = 1,
    @Json(name = "last_page") val lastPage: Int = 1,
    @Json(name = "per_page") val perPage: Int = 0,
    val total: Int = 0
) {
    val hasNextPage: Boolean get() = currentPage < lastPage
}

/**
 * Simple `{ "message": "..." }` responses returned by action endpoints.
 */
@JsonClass(generateAdapter = true)
data class MessageResponse(
    val message: String? = null
)
