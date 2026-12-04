package com.jayanth.jcricket.data.v2

import com.jayanth.jcricket.data.model.v2.ApiFailure
import com.jayanth.jcricket.data.model.v2.ApiResponseV2
import com.jayanth.jcricket.data.model.v2.CommentaryData
import com.jayanth.jcricket.data.model.v2.MatchData
import com.jayanth.jcricket.data.model.v2.MatchListData
import com.jayanth.jcricket.data.model.v2.ScorecardData
import com.jayanth.jcricket.data.model.v2.V2Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parses real captured payloads from the deployed worker. If this breaks, the contract changed —
 * fix the DTO or the worker, never the assertion.
 */
class V2ParsingTest {

    private fun payload(name: String): String {
        val stream = javaClass.classLoader!!.getResourceAsStream("v2/$name")
            ?: error("missing test resource v2/$name")
        return stream.bufferedReader().use { it.readText() }
    }

    @Test
    fun `list payload keeps cards, states and display strings`() {
        val body = V2Json.json.decodeFromString<ApiResponseV2<MatchListData>>(payload("list.json"))

        assertTrue(body.success)
        assertEquals(2, body.v)
        assertEquals(6, body.meta?.count)
        assertEquals("live", body.meta?.filters?.enrich)

        val matches = body.data!!.matches
        assertEquals(6, matches.size)

        val live = matches.first { it.id == 175360 }
        assertEquals("LIVE", live.state)
        assertEquals("Live", live.stateLabel)
        assertEquals("T20", live.formatLabel)
        assertEquals(2, live.teams.size)
        assertTrue(live.isLive)
        // Values are this payload's own snapshot: it was one ball behind live.json.
        assertEquals("124/4", live.teams.first().score)
        assertEquals("124/4 (16.4)", live.teams.first().innings.first().display)
        assertEquals("16.4", live.teams.first().innings.first().overs)

        val scheduled = matches.first { it.state == "SCHEDULED" }
        assertTrue(scheduled.teams.all { it.score == null && it.innings.isEmpty() })
        assertNull(scheduled.toss)
    }

    @Test
    fun `live hub exposes batsmen, last wicket and win probability`() {
        val body = V2Json.json.decodeFromString<ApiResponseV2<MatchData>>(payload("live.json"))
        val match = body.data!!.match

        val live = match.live!!
        assertEquals(1, live.inningsId)
        assertEquals("Gulf Giants", live.battingTeam?.name)
        assertEquals("125/4 (16.5)", live.score?.display)
        assertEquals(101, live.score?.balls)
        assertNull(live.target)

        assertEquals("Heinrich Klaasen", live.batsmen?.striker?.name)
        assertEquals(54, live.batsmen?.striker?.runs)
        assertEquals(142.11, live.batsmen?.striker?.strikeRate)

        assertEquals("Tahir Zaman", live.bowlers?.striker?.name)
        assertEquals("3.5", live.bowlers?.striker?.overs)

        assertEquals("46 (34)", live.partnership?.display)
        assertEquals("79/4", live.lastWicket?.score)
        assertEquals(4, live.lastWicket?.wicketNumber)
        assertEquals(listOf("0", "6", "4", "1", "1"), live.recentBalls)

        assertEquals("Bowling", match.toss?.decisionText)
        assertEquals(57, match.winProbability?.team1?.percent)
        assertEquals(0, match.winProbability?.drawTiePercent)
    }

    @Test
    fun `completed hub keeps the verdict and the award verbatim`() {
        val body = V2Json.json.decodeFromString<ApiResponseV2<MatchData>>(payload("complete.json"))
        val match = body.data!!.match

        assertTrue(match.isComplete)
        assertTrue(match.isSuperOver)
        assertEquals("TIE", match.result?.type)
        assertEquals(
            "Match tied (Perth Scorchers Women won the super over)",
            match.result?.text,
        )
        assertNull(match.live)
        assertEquals(2, match.inningsSummary.size)
        assertEquals("199/2 (20)", match.inningsSummary.first().score?.display)

        val award = match.playerOfMatch.single()
        assertEquals("Beth Mooney", award.name)
        assertEquals("100*(55)", award.batting)
        assertNull(award.teamId)
        assertNotNull(award.faceImageUrl)
    }

    @Test
    fun `scorecard parses batting, bowling, extras and fall of wickets`() {
        val body = V2Json.json.decodeFromString<ApiResponseV2<ScorecardData>>(payload("scorecard.json"))
        val innings = body.data!!.innings.single()

        assertEquals(1, innings.inningsId)
        assertEquals("Gulf Giants", innings.battingTeam?.name)
        assertEquals("125/4 (16.5)", innings.score?.display)

        val gurbaz = innings.batting.first()
        assertTrue(gurbaz.isOut)
        assertEquals("c Andre Russell b Jason Holder", gurbaz.dismissalText)
        assertEquals(0, gurbaz.runs)

        val holder = innings.bowling.first()
        assertEquals("3", holder.overs)
        assertEquals(2, holder.wickets)
        assertEquals(6.3, holder.economy)

        assertEquals(4, innings.extras?.total)
        assertEquals("lb 2, w 2", innings.extras?.text)
        assertEquals("0.1-6", innings.powerplay.single().oversText)
        assertEquals(42, innings.powerplay.single().runs)
        assertEquals("0/1 (0.2)", innings.fallOfWickets.first().display)
        assertEquals(5, innings.didNotBat.size)
        assertEquals(2, innings.partnerships.first().batsmen.size)
    }

    @Test
    fun `commentary parses ball, over and info entries`() {
        val body = V2Json.json.decodeFromString<ApiResponseV2<CommentaryData>>(payload("commentary.json"))
        val commentary = body.data!!.commentary!!

        assertTrue(commentary.available)
        assertEquals(1, commentary.inningsId)
        assertEquals(22, commentary.entries.size)

        val ball = commentary.entries.first { it.type == "BALL" }
        assertEquals("16.5", ball.label)
        assertEquals("RUN", ball.outcome)
        assertEquals("Tahir Zaman", ball.bowler?.name)
        assertFalse(ball.isWicket)

        val over = commentary.entries.first { it.type == "OVER" }
        assertEquals("2 0 1 1 1 2", over.summaryText)
        assertEquals("113/4", over.score?.display)
        assertEquals("3-0-23-1", over.bowler?.figuresText)
        assertEquals(2, over.batsmen.size)

        val info = commentary.entries.first { it.type == "INFO" }
        assertTrue(info.text!!.startsWith("Timeout!"))
    }

    @Test
    fun `error envelope maps to a typed failure`() {
        val body = V2Json.json.decodeFromString<ApiResponseV2<MatchData>>(payload("not_found.json"))

        assertFalse(body.success)
        assertNull(body.data)
        assertEquals("MATCH_NOT_FOUND", body.error?.code)

        val failure = ApiFailure.from(body.error?.code, body.error?.message)
        assertTrue(failure is ApiFailure.NotFound)
        assertEquals("Match 99999999 was not found", failure.message)
    }

    @Test
    fun `unknown fields and missing optional blocks do not fail parsing`() {
        val json = """
            {
              "success": true,
              "v": 2,
              "meta": { "count": 1, "somethingNew": true },
              "data": {
                "matches": [
                  {
                    "id": 1,
                    "state": "UPCOMING",
                    "format": "T10",
                    "newUpstreamField": "ignored",
                    "teams": [],
                    "inningsSummary": []
                  }
                ]
              }
            }
        """.trimIndent()

        val body = V2Json.json.decodeFromString<ApiResponseV2<MatchListData>>(json)
        val match = body.data!!.matches.single()
        assertEquals("UPCOMING", match.state)
        assertEquals("T10", match.format)
        assertNull(match.formatLabel) // absent stays absent, no invented label
        assertNull(match.live)
        assertEquals(0, match.teams.size)
    }
}
