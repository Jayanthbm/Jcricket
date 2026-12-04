package com.jayanth.jcricket.data.api

import com.jayanth.jcricket.data.model.v2.ApiResponseV2
import com.jayanth.jcricket.data.model.v2.CommentaryData
import com.jayanth.jcricket.data.model.v2.MatchData
import com.jayanth.jcricket.data.model.v2.MatchListData
import com.jayanth.jcricket.data.model.v2.ScorecardData
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * v2 API. Read-only, additive: the v1 [JcricketApiService] stays in place until both apps
 * have moved (see design/v2-implementation.md, Phase 9).
 *
 * `enrich = "full"` is deliberately not exposed — nothing in the app needs it.
 */
interface JcricketV2ApiService {

    @GET("v2/matches")
    suspend fun getMatches(
        @Query("state") state: String? = null,
        @Query("format") format: String? = null,
        @Query("seriesId") seriesId: Int? = null,
        @Query("enrich") enrich: String = "live",
    ): ApiResponseV2<MatchListData>

    @GET("v2/matches/{id}")
    suspend fun getMatch(@Path("id") id: Int): ApiResponseV2<MatchData>

    @GET("v2/matches/{id}/live")
    suspend fun getLive(@Path("id") id: Int): ApiResponseV2<MatchData>

    @GET("v2/matches/{id}/scorecard")
    suspend fun getScorecard(@Path("id") id: Int): ApiResponseV2<ScorecardData>

    @GET("v2/matches/{id}/commentary")
    suspend fun getCommentary(@Path("id") id: Int): ApiResponseV2<CommentaryData>
}
