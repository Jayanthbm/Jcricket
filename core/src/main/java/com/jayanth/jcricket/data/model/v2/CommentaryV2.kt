package com.jayanth.jcricket.data.model.v2

import kotlinx.serialization.Serializable

/**
 * `/v2/matches/{id}/commentary`. Entries are newest-first and cover the latest innings only;
 * this is not a full archive.
 */
@Serializable
data class Commentary(
    val available: Boolean = false,
    val inningsId: Int? = null,
    val latestInningsOnly: Boolean? = null,
    val entries: List<CommentaryEntry> = emptyList(),
    val updatedAt: String? = null,
)

/**
 * One row. [type] is `"BALL"`, `"OVER"` or `"INFO"` and decides which of the optional groups is
 * populated: BALL uses [label]/[outcome]/[batsman]/[text]; OVER uses [overNumber]/[summary]/
 * [summaryText]/[score]/[batsmen]/[bowler figures]; INFO uses [text] only.
 */
@Serializable
data class CommentaryEntry(
    val id: String,
    val type: String? = null,
    val inningsId: Int? = null,
    val over: Int? = null,
    val ball: Int? = null,
    val label: String? = null,
    val outcome: String? = null,
    val runs: Int? = null,
    val isWicket: Boolean = false,
    val isBoundary: Boolean = false,
    val isExtra: Boolean = false,
    val batsman: CommentaryPerson? = null,
    val bowler: CommentaryBowler? = null,
    val text: String? = null,
    val tags: List<String> = emptyList(),
    val timestamp: String? = null,
    // OVER-only
    val overNumber: Int? = null,
    val summary: List<String> = emptyList(),
    val summaryText: String? = null,
    val score: OverScore? = null,
    val teamName: String? = null,
    val batsmen: List<CommentaryBatsman> = emptyList(),
)

@Serializable
data class CommentaryPerson(
    val id: Int? = null,
    val name: String? = null,
)

@Serializable
data class CommentaryBatsman(
    val id: Int? = null,
    val name: String? = null,
    val runs: Int? = null,
    val balls: Int? = null,
    /** `"11(12)"` — render as-is. */
    val text: String? = null,
)

/** Over-summary bowler: `"3-0-23-1"` plus the figures it was built from. */
@Serializable
data class CommentaryBowler(
    val id: Int? = null,
    val name: String? = null,
    val figures: BowlingFigures? = null,
    val figuresText: String? = null,
)

@Serializable
data class BowlingFigures(
    val overs: String? = null,
    val maidens: Int? = null,
    val runs: Int? = null,
    val wickets: Int? = null,
)

@Serializable
data class OverScore(
    val runs: Int? = null,
    val wickets: Int? = null,
    /** `"113/4"` — render as-is. */
    val display: String? = null,
)
