package com.jayanth.jcricket.data.model.v2

/**
 * Typed failures for the v2 API. Codes come from the worker's error envelope; anything
 * unrecognised (or a transport failure) stays visible instead of being flattened into one message.
 */
sealed class ApiFailure(message: String, cause: Throwable? = null) : Exception(message, cause) {

    class NotFound(message: String) : ApiFailure(message)

    class Upstream(message: String) : ApiFailure(message)

    class UpstreamTimeout(message: String) : ApiFailure(message)

    class Internal(message: String) : ApiFailure(message)

    class Network(message: String, cause: Throwable? = null) : ApiFailure(message, cause)

    class Unknown(message: String, cause: Throwable? = null) : ApiFailure(message, cause)

    companion object {
        fun from(code: String?, message: String?): ApiFailure = when (code) {
            "MATCH_NOT_FOUND" -> NotFound(message ?: "Match not found")
            "UPSTREAM_ERROR" -> Upstream(message ?: "The score feed is unavailable")
            "UPSTREAM_TIMEOUT" -> UpstreamTimeout(message ?: "The score feed timed out")
            "INTERNAL_ERROR" -> Internal(message ?: "Server error")
            else -> Unknown(message ?: "Request failed")
        }
    }
}
