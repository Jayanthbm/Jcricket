package com.jayanth.jcricket.data.repository

import com.jayanth.jcricket.data.api.RetrofitClient
import com.jayanth.jcricket.data.model.v2.ApiErrorBody
import com.jayanth.jcricket.data.model.v2.ApiFailure
import com.jayanth.jcricket.data.model.v2.ApiResponseV2
import com.jayanth.jcricket.data.model.v2.Commentary
import com.jayanth.jcricket.data.model.v2.MatchV2
import com.jayanth.jcricket.data.model.v2.ScorecardData
import com.jayanth.jcricket.data.model.v2.V2Json
import kotlinx.serialization.Serializable
import retrofit2.HttpException
import java.io.IOException

/**
 * Throws [ApiFailure] — never a bare [Exception] — so the UI can tell "match removed" from
 * "no network" without parsing messages.
 */
class MatchV2Repository(
    private val api: com.jayanth.jcricket.data.api.JcricketV2ApiService = RetrofitClient.v2Api,
) {

    suspend fun getMatches(
        state: String? = null,
        format: String? = null,
        seriesId: Int? = null,
    ): List<MatchV2> = call { api.getMatches(state = state, format = format, seriesId = seriesId) }
        .matches

    suspend fun getMatch(id: Int): MatchV2 = call { api.getMatch(id) }.match

    suspend fun getLive(id: Int): MatchV2 = call { api.getLive(id) }.match

    suspend fun getScorecard(id: Int): ScorecardData = call { api.getScorecard(id) }

    suspend fun getCommentary(id: Int): Commentary? =
        call { api.getCommentary(id) }.commentary
            ?: Commentary(available = false)

    private suspend fun <T> call(block: suspend () -> ApiResponseV2<T>): T {
        val response = try {
            block()
        } catch (e: IOException) {
            throw ApiFailure.Network("No connection to the score service", e)
        } catch (e: HttpException) {
            throw failureFromBody(e)
        } catch (e: ApiFailure) {
            throw e
        } catch (e: Exception) {
            throw ApiFailure.Unknown(e.message ?: "Request failed", e)
        }

        if (response.success) {
            return response.data
                ?: throw ApiFailure.Unknown("Empty response body")
        }

        val error: ApiErrorBody? = response.error
        throw ApiFailure.from(error?.code, error?.message)
    }

    /** A non-2xx reply still carries the v2 error envelope; read it before falling back on the status. */
    private fun failureFromBody(e: HttpException): ApiFailure {
        val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val envelope = body?.let {
            runCatching { V2Json.json.decodeFromString<ErrorEnvelope>(it) }.getOrNull()
        }
        val code = envelope?.error?.code
        return if (code != null) {
            ApiFailure.from(code, envelope.error?.message)
        } else {
            ApiFailure.Unknown("Request failed (HTTP ${e.code()})", e)
        }
    }

    @Serializable
    private data class ErrorEnvelope(val error: ApiErrorBody? = null)
}
