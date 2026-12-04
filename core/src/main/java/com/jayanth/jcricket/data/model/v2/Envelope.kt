package com.jayanth.jcricket.data.model.v2

import kotlinx.serialization.Serializable

/**
 * v2 response envelope. Every v2 endpoint returns this shape:
 *
 * ```
 * { "success": true, "v": 2, "meta": { ... }, "data": { ... } }
 * { "success": false, "v": 2, "meta": { ... }, "error": { "code", "message" } }
 * ```
 *
 * [data] is null exactly when [error] is present, so callers must check [success] first.
 */
@Serializable
data class ApiResponseV2<T>(
    val success: Boolean,
    val v: Int = 1,
    val meta: ApiMeta? = null,
    val data: T? = null,
    val error: ApiErrorBody? = null,
)

@Serializable
data class ApiMeta(
    val generatedAt: String? = null,
    val source: String? = null,
    val count: Int? = null,
    val total: Int? = null,
    val matchId: Int? = null,
    val lastUpdated: String? = null,
    val filters: ApiMetaFilters? = null,
)

@Serializable
data class ApiMetaFilters(
    val state: String? = null,
    val format: String? = null,
    val seriesId: Int? = null,
    val enrich: String? = null,
)

@Serializable
data class ApiErrorBody(
    val code: String? = null,
    val message: String? = null,
)
