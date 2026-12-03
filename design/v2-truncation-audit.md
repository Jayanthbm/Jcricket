# Text truncation audit — phone, 2.0.0

Two passes: a code sweep of every `maxLines` / `TextOverflow` in `app/src/main/java/com/jayanth/jcricket`,
then a walkthrough on the device (OnePlus Nord, 1080×2400) through **all six matches** in the feed —
1 live, 3 upcoming, 2 completed — on every tab each state allows.

**Status:** P1–P3 implemented and verified on the device (2.0.0 debug); P4 font-scale pass still outstanding.

Screenshots used as evidence are in `/tmp`: `q_home_results_s.png`, `q_live_live_s.png`, `s_live_tab_s.png`,
`s_sc_top_s.png`, `t_tie_live_s.png`, `t_tie_sc_top_s.png`, `u_aus_live_s.png`, `u_aus_sc_top_s.png`,
`s_cm_top_s.png`.

## What actually truncates today

Confirmed on screen (ellipsis or clipped text), not just suspected from code:

| # | Screen / element | Current rule | What the device showed | Severity |
| --- | --- | --- | --- | --- |
| 1 | Home row verdict (`MatchCard.kt:213`) | `maxLines = 1`, ellipsis | Tie row reads `Match tied (Perth Scorchers Women won the super ov…` | **High** — the result is the whole point of a finished row |
| 2 | Commentary ball text (`CommentaryTab.kt:127`) | `maxLines = 4`, ellipsis | `…It's a short of a length delivery just outside off, …`, `…shapes away, T…` | **High** — commentary is prose; four lines is arbitrary |
| 3 | Hero meta line (`MatchHero.kt:81`) | `maxLines = 1`, ellipsis | `International League T20 2026 · 17…`, `England tour of Australia, 2026 …` | **Medium** — and it repeats what the header already says |
| 4 | Scorecard dismissal (`ScorecardTab.kt:318`) | `maxLines = 1`, ellipsis | Fits today (`c Phillip Salt b Sam Curran`), but Test/subbed dismissals are longer | **Medium** |
| 5 | Scorecard partnership names (`ScorecardTab.kt:188`) | `maxLines = 1`, ellipsis | `Rahmanullah Gurbaz & Ibrahim Zadran` only just fits at this width | **Medium** |
| 6 | Venue value (`LiveTab.kt:375`) | `maxLines = 1`, ellipsis | Short venues fit; `Dubai International Cricket Stadium, Dubai` will not | **Medium** |
| 7 | Details header series (`MatchDetailsScreen.kt:192`) | `maxLines = 1`, ellipsis | Fits at 1.0×; long series names clip, and 1.3× font scale guarantees it | **Medium** |
| 8 | Batter / bowler names (`LiveTab.kt:211`, `:243`) | `maxLines = 1`, ellipsis | `Alishan Sharafu` fits; `Rahmanullah Gurbaz` + `54 (38)` + `142.1` competes for one line | **Low–Medium** |
| 9 | Award name (`LiveTab.kt:330`) | `maxLines = 1` | Fits (`Beth Mooney`, `Mitchell Marsh`); long names clip | **Low** |
| 10 | Hero team score (`MatchHero.kt`, `ScoreText`) | `maxLines = 1`, ellipsis | T20 `154/5 (20)` fine; a Test `287/10 & 277/10` at 21sp will clip | **Low now, high for Tests** |
| 11 | Fact rail label (`FactRail.kt:58`) | `maxLines = 1`, ellipsis | `PARTNERSHIP` in a one-third column is tight; 1.3× will ellipsize | **Low** |

Not a problem: team marks, state/format pills, filter chips, innings-switch pills (they scroll), the
`Did not bat:` line (no `maxLines`, it wrapped correctly), hero status text (3 lines, verdict fit).

## Why these happened

Three separate causes, so a blanket "remove maxLines everywhere" is the wrong fix:

1. **Wrong cap for prose.** Commentary and verdicts are sentences rendered with a one-line/row cap meant
   for labels.
2. **Duplicated content competing for width.** The hero prints `series · matchDesc` while the header prints
   the same series above it — so the line is both redundant and squeezed by the two pills beside it.
3. **Fixed numeric columns beside flexible text.** Rows give the name `weight(1f)` and then take space for
   two or three numbers; the name is the first thing to give way on a long surname or larger font.

## Rules to adopt

- **Never truncate**: team score, batter/bowler figures, verdict (`result.text`), dismissal text, commentary.
- **May wrap, never ellipsize short**: names, series, venue, partnership pairings.
- **Must stay one line** only where the value is genuinely short and surrounded by other content:
  pills, chips, over chips, table numerals.
- **No duplicated line**: if the header already shows the series, the hero must not repeat it.

## Fix plan

### P1 — visible defects (do first)
1. `MatchCard.kt` row footer → `maxLines = 2` (verdicts are two lines in the longest real case).
2. `CommentaryTab.kt` ball text → drop `maxLines` entirely; rows grow with the text. Over summaries and
   info rows keep one line each.
3. `MatchHero.kt` top line → stop composing `series · matchDesc`; show `matchDesc` only (`17th Match`,
   `Challenger`), because the series is already the header. Removes the truncation and the duplication in
   one change. Keep `matchDesc` at 1 line — it is short by construction.

### P2 — wrapping instead of ellipsis
4. `ScorecardTab.kt` dismissal → `maxLines = 2`.
5. `ScorecardTab.kt` partnership names → `maxLines = 2`; keep the `runs (balls)` column pinned right.
6. `LiveTab.kt` venue → `maxLines = 2`, wrap under the label rather than beside it if width is tight.
7. `MatchDetailsScreen.kt` header series → `maxLines = 2` (the header row can grow; the back button and pill
   are fixed size).

### P3 — long-name resilience
8. `LiveTab.kt` batter/bowler name → `maxLines = 2`, and drop the strike-rate / economy column to the
   second line when the name needs it (single row layout, not a second card).
9. `LiveTab.kt` award name → `maxLines = 2`.
10. `MatchHero.kt` team score → `maxLines = 2` for the hero only (`ScoreText` keeps `maxLines = 1` for rows),
    so a Test aggregate shows in full. Score strings are never shortened.
11. `FactRail.kt` label → `maxLines = 2` with a smaller line height, so `PARTNERSHIP` wraps instead of
    becoming `PARTNE…`.

### P4 — verification
12. Re-walk all six matches on the device after the fixes, capturing the same set of screens.
13. Font-scale check at 1.3× **needs your OK** — it changes a system display setting on your phone
    (`settings put system font_scale 1.3`, restored afterwards). Without it the long-name fixes are
    reasoned, not seen.
14. A short note in `design/v2-implementation.md` recording the rule table above so new UI does not
    reintroduce `maxLines = 1` on prose.

## Deliberately not changing

- `ScoreText`'s ellipsis for list rows and table cells — those are short by construction, and wrapping a
  score would break row rhythm.
- Pills and chips: one line is the design.
- The tab bar and filter row: labels are translations of "Live/Scorecard/Commentary" and fit at 1.3×.

## Estimate

P1–P3 is a small diff: 7 files, layout-only, no model or network changes. P4 is device time.
