package com.jayanth.jcricket.data.model.v2

import kotlinx.serialization.Serializable

/**
 * `match.live` — present only for LIVE / INNINGS_BREAK (and sometimes DELAYED). Null means
 * "no live block", not "no score".
 */
@Serializable
data class Live(
    val inningsId: Int? = null,
    val battingTeam: TeamRef? = null,
    val bowlingTeam: TeamRef? = null,
    val score: Score? = null,
    val target: Target? = null,
    val partnership: Partnership? = null,
    val lastWicket: LastWicket? = null,
    val batsmen: Batsmen? = null,
    val bowlers: Bowlers? = null,
    /** Newest first, e.g. `["0","6","4","1","1"]`. */
    val recentBalls: List<String> = emptyList(),
    val recentPerformance: List<RecentPerformance> = emptyList(),
    val drs: Drs? = null,
    val test: TestContext? = null,
    val updatedAt: String? = null,
)

@Serializable
data class Target(
    val runs: Int? = null,
    val runsNeeded: Int? = null,
    val ballsRemaining: Int? = null,
    val requiredRunRate: Double? = null,
    val requiredRunsPerBall: Double? = null,
)

@Serializable
data class Partnership(
    val runs: Int? = null,
    val balls: Int? = null,
    /** `"46 (34)"` — render as-is. */
    val display: String? = null,
)

@Serializable
data class LastWicket(
    /** Full sentence, already assembled by the API. */
    val text: String? = null,
    val batter: String? = null,
    val dismissal: String? = null,
    val runs: Int? = null,
    val balls: Int? = null,
    val score: String? = null,
    val overs: String? = null,
    val wicketNumber: Int? = null,
    val isLatest: Boolean = false,
    val source: String? = null,
)

@Serializable
data class Batsman(
    val id: Int? = null,
    val name: String? = null,
    val runs: Int? = null,
    val balls: Int? = null,
    val fours: Int? = null,
    val sixes: Int? = null,
    val strikeRate: Double? = null,
    val isStriker: Boolean = false,
)

@Serializable
data class Batsmen(
    val striker: Batsman? = null,
    val nonStriker: Batsman? = null,
)

@Serializable
data class Bowler(
    val id: Int? = null,
    val name: String? = null,
    val overs: String? = null,
    val maidens: Int? = null,
    val runs: Int? = null,
    val wickets: Int? = null,
    val economy: Double? = null,
    val dots: Int? = null,
    val wides: Int? = null,
    val noBalls: Int? = null,
    val isStriker: Boolean = false,
)

@Serializable
data class Bowlers(
    val striker: Bowler? = null,
    val nonStriker: Bowler? = null,
)

@Serializable
data class RecentPerformance(
    val label: String? = null,
    val runs: Int? = null,
    val wickets: Int? = null,
)

/** Test-only block. [target] here is the match target, distinct from [Live.target] in a chase. */
@Serializable
data class TestContext(
    val day: Int? = null,
    val inningsNumber: Int? = null,
    val teamInningsNumber: Int? = null,
    val leadRuns: Int? = null,
    val trailRuns: Int? = null,
    val target: Int? = null,
)

/** Null for matches without UDRS — hide the widget rather than rendering an empty one. */
@Serializable
data class Drs(
    val team1Id: Int? = null,
    val team2Id: Int? = null,
    val team1Remaining: Int? = null,
    val team1Successful: Int? = null,
    val team1Unsuccessful: Int? = null,
    val team2Remaining: Int? = null,
    val team2Successful: Int? = null,
    val team2Unsuccessful: Int? = null,
)
