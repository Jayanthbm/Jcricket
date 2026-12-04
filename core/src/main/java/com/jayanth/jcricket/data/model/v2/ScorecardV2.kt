package com.jayanth.jcricket.data.model.v2

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * `data.innings[]` of `/v2/matches/{id}/scorecard`. A Test match has one entry per innings, each
 * carrying its own batting/bowling tables.
 */
@Serializable
data class InningsCard(
    val inningsId: Int,
    val battingTeam: TeamRef? = null,
    val bowlingTeam: TeamRef? = null,
    val score: Score? = null,
    val isDeclared: Boolean = false,
    val isFollowOn: Boolean = false,
    val extras: Extras? = null,
    val powerplay: List<Powerplay> = emptyList(),
    val batting: List<BattingRow> = emptyList(),
    val bowling: List<BowlingRow> = emptyList(),
    val didNotBat: List<PlayerRef> = emptyList(),
    val fallOfWickets: List<FallOfWicket> = emptyList(),
    val partnerships: List<PartnershipRow> = emptyList(),
)

@Serializable
data class BattingRow(
    val id: Int,
    val name: String? = null,
    val shortName: String? = null,
    val isCaptain: Boolean = false,
    val isKeeper: Boolean = false,
    val isOverseas: Boolean = false,
    val runs: Int? = null,
    val balls: Int? = null,
    val fours: Int? = null,
    val sixes: Int? = null,
    val dots: Int? = null,
    val minutes: Int? = null,
    val strikeRate: Double? = null,
    val isOut: Boolean = false,
    val isNotOut: Boolean = false,
    val didNotBat: Boolean = false,
    val dismissalType: String? = null,
    /** `"c Andre Russell b Jason Holder"`, or `"not out"`/`"retired hurt"`. Render as-is. */
    val dismissalText: String? = null,
    val bowlerId: Int? = null,
    val fielderIds: List<Int> = emptyList(),
    val inMatchChange: JsonElement? = null,
)

@Serializable
data class BowlingRow(
    val id: Int,
    val name: String? = null,
    val shortName: String? = null,
    val isCaptain: Boolean = false,
    val isKeeper: Boolean = false,
    val isOverseas: Boolean = false,
    val overs: String? = null,
    val balls: Int? = null,
    val maidens: Int? = null,
    val runs: Int? = null,
    val wickets: Int? = null,
    val economy: Double? = null,
    val dots: Int? = null,
    val wides: Int? = null,
    val noBalls: Int? = null,
    val inMatchChange: JsonElement? = null,
)

@Serializable
data class Extras(
    val total: Int? = null,
    val byes: Int? = null,
    val legByes: Int? = null,
    val wides: Int? = null,
    val noBalls: Int? = null,
    val penalty: Int? = null,
    /** `"lb 2, w 2"` — render as-is; can be null when there are no extras. */
    val text: String? = null,
)

@Serializable
data class Powerplay(
    val id: Int? = null,
    val type: String? = null,
    val fromOvers: Double? = null,
    val toOvers: Double? = null,
    val runs: Int? = null,
    /** `"0.1-6"` — render as-is. */
    val oversText: String? = null,
)

@Serializable
data class FallOfWicket(
    val wicket: Int? = null,
    val runs: Int? = null,
    val overs: String? = null,
    val balls: Int? = null,
    val batsmanId: Int? = null,
    val batsmanName: String? = null,
    /** `"0/1 (0.2)"` — render as-is. */
    val display: String? = null,
)

@Serializable
data class PartnershipRow(
    val runs: Int? = null,
    val balls: Int? = null,
    val batsmen: List<PartnershipBatsman> = emptyList(),
)

@Serializable
data class PartnershipBatsman(
    val id: Int? = null,
    val name: String? = null,
    val runs: Int? = null,
    val balls: Int? = null,
    val fours: Int? = null,
    val sixes: Int? = null,
)

@Serializable
data class PlayerRef(
    val id: Int? = null,
    val name: String? = null,
)
