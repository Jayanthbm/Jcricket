package com.jayanth.jcricket.data.model.v2

import kotlinx.serialization.Serializable

/**
 * `data` payloads of the v2 endpoints. Kept as separate types so Retrofit can resolve a generic
 * `ApiResponseV2<T>` per call.
 */

@Serializable
data class MatchListData(
    val matches: List<MatchV2> = emptyList(),
)

@Serializable
data class MatchData(
    val match: MatchV2,
)

@Serializable
data class ScorecardData(
    val match: MatchV2? = null,
    val innings: List<InningsCard> = emptyList(),
)

@Serializable
data class CommentaryData(
    val match: MatchV2? = null,
    val commentary: Commentary? = null,
)
