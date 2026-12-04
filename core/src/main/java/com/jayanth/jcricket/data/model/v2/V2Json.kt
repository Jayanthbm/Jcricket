package com.jayanth.jcricket.data.model.v2

import kotlinx.serialization.json.Json

/**
 * Lenient by design: the worker adds fields over time, and a new upstream enum value must never
 * fail a deserialisation. Enums are read as strings in the DTOs and interpreted at the UI edge.
 */
object V2Json {
    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
    }
}
