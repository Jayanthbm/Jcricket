package com.jayanth.jcricket.data.model.v2

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * One match, used for both the list card and the hub (`/v2/matches/{id}`), because the worker returns
 * the same shape for both. Every score-ish field is a pre-formatted string or number from the API —
 * nothing here is recomputed in the app.
 */
@Serializable
data class MatchV2(
    val id: Int,
    val format: String? = null,
    val formatLabel: String? = null,
    val matchDesc: String? = null,
    val matchType: String? = null,
    val state: String? = null,
    val stateLabel: String? = null,
    val rawState: String? = null,
    val status: String? = null,
    val shortStatus: String? = null,
    val isLive: Boolean = false,
    val isUpcoming: Boolean = false,
    val isComplete: Boolean = false,
    val isDelayed: Boolean = false,
    val isSuperOver: Boolean = false,
    val series: SeriesRef? = null,
    val venue: Venue? = null,
    val startTime: String? = null,
    val startTimeText: String? = null,
    val endTime: String? = null,
    val dayNight: Boolean = false,
    val dayNumber: Int? = null,
    val year: Int? = null,
    val hasScorecard: Boolean = false,
    val teams: List<TeamCard> = emptyList(),
    val toss: Toss? = null,
    val result: MatchResult? = null,
    val playerOfMatch: List<PlayerAward> = emptyList(),
    val playerOfSeries: List<PlayerAward> = emptyList(),
    val inningsSummary: List<InningsSummary> = emptyList(),
    val live: Live? = null,
    val winProbability: WinProbability? = null,
)

@Serializable
data class SeriesRef(
    val id: Int? = null,
    val name: String? = null,
    val desc: String? = null,
)

@Serializable
data class Venue(
    val id: Int? = null,
    val name: String? = null,
    val city: String? = null,
    val country: String? = null,
    val timezone: String? = null,
    val latitude: String? = null,
    val longitude: String? = null,
    val short: String? = null,
)

@Serializable
data class TeamRef(
    val id: Int? = null,
    val name: String? = null,
    val shortName: String? = null,
)

@Serializable
data class TeamCard(
    val id: Int,
    val name: String? = null,
    val shortName: String? = null,
    val icon: String? = null,
    val isBatting: Boolean = false,
    /** Flattened across innings on Test/ODI matches: `"287/10 & 277/10"`. Render as-is. */
    val score: String? = null,
    val overs: String? = null,
    val innings: List<Score> = emptyList(),
)

/**
 * A single innings score. [inningsId] is null when the worker embeds a score without it
 * (`teams[].innings[]` on some payloads, `live.score`).
 */
@Serializable
data class Score(
    val inningsId: Int? = null,
    val runs: Int? = null,
    val wickets: Int? = null,
    /** Scorer string: `"16.5"` means 16 overs 5 balls. Never parse as a decimal. */
    val overs: String? = null,
    val balls: Int? = null,
    val runRate: Double? = null,
    val declared: Boolean = false,
    val followOn: Boolean = false,
    val revisedOvers: JsonElement? = null,
    /** `"125/4 (16.5)"` — the primary string the UI shows. */
    val display: String? = null,
    /** `"125/4"` — for tight rows. */
    val displayShort: String? = null,
)

@Serializable
data class Toss(
    val winnerTeamId: Int? = null,
    val winnerTeamName: String? = null,
    val winnerTeamShortName: String? = null,
    val decision: String? = null,
    /** `"Bowling"` — already prose, render as-is. */
    val decisionText: String? = null,
)

@Serializable
data class MatchResult(
    val type: String? = null,
    /** `"Match tied (Perth Scorchers Women won the super over)"` — render as-is. */
    val text: String? = null,
    val winnerTeamId: Int? = null,
    val winnerTeamName: String? = null,
    val winnerTeamShortName: String? = null,
    val margin: JsonElement? = null,
)

@Serializable
data class PlayerAward(
    val id: Int? = null,
    val name: String? = null,
    val fullName: String? = null,
    val teamId: Int? = null,
    val teamName: String? = null,
    val faceImageUrl: String? = null,
    /** `"100*(55)"` — render as-is. */
    val batting: String? = null,
    val bowling: String? = null,
)

@Serializable
data class InningsSummary(
    val inningsId: Int,
    val team: TeamRef? = null,
    val score: Score? = null,
)

@Serializable
data class WinProbability(
    val team1: WinProbabilitySide? = null,
    val team2: WinProbabilitySide? = null,
    val drawTiePercent: Int? = null,
    val updatedOver: Double? = null,
    val odds: WinProbabilityOdds? = null,
)

@Serializable
data class WinProbabilitySide(
    val id: Int? = null,
    val name: String? = null,
    val shortName: String? = null,
    val percent: Int? = null,
    val colors: List<String> = emptyList(),
)

@Serializable
data class WinProbabilityOdds(
    val team1: Double? = null,
    val team2: Double? = null,
    val draw: Double? = null,
)
