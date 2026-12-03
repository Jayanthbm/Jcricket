# v2 UI — design review and integration plan

Status: **draft for review**. No app code changed yet.
Mockup: `design/v2-mockup.html`. Source notes: `cricket-scores/docs/v2/06-android-integration.md`, `03-api-contract.md`.

**The watch is the product.** The phone app is a secondary surface; the watch gets the full feature set,
including a real scorecard. Both are independent apps.

---

## 1. Two independent apps

- `:wear` and `:app` each launch, navigate and render on their own. No pairing, no phone relay, no
  "open on phone" hand-off: a watch installed alone is complete.
- Both call the Worker directly (`https://cricket-scores.jayanthbharadwajm.workers.dev`) — unchanged from today.
- `:core` is a **library**, not a connection: v2 models, envelope, service, repository. No shared UI module,
  no shared navigation.
- Independent release cadence: the watch can ship v2 while the phone stays on v1 (and the reverse), because the
  v1 and v2 models coexist in `:core`.

| Screen / capability | Watch | Phone | Note |
| --- | --- | --- | --- |
| Match list, live scores | ✓ | ✓ | Watch: live first, then upcoming, then results |
| Live summary | ✓ | ✓ | Score, over, batters, partnership, last wicket |
| **Scorecard** | ✓ | ✓ | Watch: batting/bowling + one innings at a time |
| Commentary | — | ✓ | Paragraph text does not work at wrist size |
| Result + Player of the Match | ✓ | ✓ | Award from the same hub call |
| Filters / sections | — | ✓ | Watch scrolls a single list |

## 2. What the current UI does that the redesign changes

| Today | Problem | Change |
| --- | --- | --- |
| Header card "Cricket **Scores**" with gradient wordmark | ~120dp of nothing above the first match | 56dp header: title, live count, data age |
| `statusType.lowercase() == "live"` | TOSS / BREAK / DELAYED / ABANDONED all fall through | `state` enum + `isLive/isComplete/isDelayed` |
| Scores built from runs/wickets/overs by hand | Declarations, follow-on, revised overs need client logic | Render `teams[i].innings[].display` |
| `status` parsed for results | Super-over text is unparseable | `result.text` prose, `result.winnerTeamId` for the mark |
| 15sp score, same weight as everything | Score is not the focal point | 40sp watch / 46sp phone, mono, tabular |
| 10sp pills at 12–15% alpha | Fails contrast | 9–10sp uppercase 700 on 30%-alpha borders |
| Watch has no scorecard, three nested cards, refresh chip | The product is crippled; duplicated phone layout | Watch list / summary / scorecard / result, ambient |
| Error = non-dismissible `AlertDialog` | Blocks the screen, loses last good data | Inline error strip over cached data, retry chip |

## 3. Design language

**Night Stadium** — dark-first, score-led, defined once and shared as tokens.

- Canvas `#070C16`; surfaces `#1D2A40 → #0D1421` gradients with a 1px hairline; radius 22–24 (phone), 16–20 (watch).
- Colour is state only: lime `#C9FA4B` (now / striker / active), coral `#FF4D6D` (live dot, wicket),
  green `#3DDC97` (winner), format tints on chips.
- Monospace, tabular numerals for every number. Scores 40sp (watch) / 46sp (phone).
- Every value comes from the API as a string; the client never recomputes overs, margins or formats.

### Wrist typography floor

The mockup is drawn at 1× (row name 10px, second line 7.4px) to fit four batters per screen. In Compose the floor
should be **12sp primary / 10sp secondary**, which means three rows of two lines are visible on a 41 mm device and
the rest scrolls under a scaling header. Verify on hardware before locking the table; if 12/10 does not fit,
switch to the single-line R/B/SR variant (Q2 in the mockup).

## 4. Screens → endpoints → cadence

| Screen | Call | Cadence | Fields |
| --- | --- | --- | --- |
| Watch list | `GET /v2/matches?enrich=none` | 30 s fixed; suspended in ambient | `teams[].display`, `shortStatus`, `startTimeText`, `isBatting` |
| Watch summary (open) | `GET /v2/matches/{id}` | once | header, toss, result, `playerOfMatch` |
| Watch summary (live) | `GET /v2/matches/{id}/live` | 10 s while `isLive` | `live.score`, `partnership`, `batsmen`, `bowlers`, `recentBalls`, `lastWicket`, `target`, `test` |
| **Watch scorecard** | `GET /v2/matches/{id}/scorecard` | once + on `live.inningsId` change | `innings[].batting/bowling/extras/powerplay/fallOfWickets/didNotBat` |
| Watch result | hub only | no polling | `result.text`, `playerOfMatch[]` |
| Phone home | `GET /v2/matches?enrich=live` | 30 s fixed | as watch + `result.text` |
| Phone match | hub + `/live` | 10 s while live | as watch |
| Phone scorecard | scorecard endpoint | once + innings change | as watch |
| Phone commentary | `/v2/matches/{id}/commentary` | 10 s while visible | `entries[].type/outcome/summaryText` |

Measured payloads: list `enrich=none` ~12 KB (0.4–1.5 s), hub 3.0–3.7 KB, `/live` 3.6 KB, one-innings scorecard
6.9 KB, commentary 13.4 KB. The watch never calls `enrich=full`.

Stops everywhere: `isComplete`/`isAbandoned`, backgrounded, screen closed, ambient entered. One award re-read
~60 s after completion if `playerOfMatch` is empty.

## 5. Phases

**Phase 1 — `:core` v2 layer (additive, no UI)**
`ApiResponse<T>` + `v`/`meta`, typed `ApiError`; `data.model.v2` mirroring the contract; `JcricketV2ApiService`;
`MatchV2Repository`. v1 models and `JcricketApiService` untouched so the watch keeps working.
*Verify:* serialization tests against the three captured payloads (live, complete-with-award, scheduled).

**Phase 2 — watch shell + design system**
Wear theme tokens, `ScoreText`, `WTeamRow`, `WCard`, `WPagerDots`, `WErrorLine`; `AppScaffold` + `ScreenScaffold`
keep their TimeText/scaling behaviour.
*Verify:* Compose preview at 41 mm and 45 mm; contrast of lime-on-surface and coral-on-surface.

**Phase 3 — watch list**
`WearHomeScreen` → `ScalingLazyColumn` of cards (live first, then upcoming, then results), 30 s tick, ambient suspend.
*Verify:* full / empty / error / ambient; failure keeps the last board and shows one line.

**Phase 4 — watch match shell + summary**
`HorizontalPager` (2 pages) inside the match route: Summary and Scorecard. Hub on open, `/live` ticker on the summary
page only, pager state preserved across polls.
*Verify:* LIVE → COMPLETE stops the ticker after one final read; award re-read fires once.

**Phase 5 — watch scorecard**
Batting/bowling switch, innings switch, two-line rows, extras/total, powerplay and FOW chips, did-not-bat as a count.
Reload on `live.inningsId` change only.
*Verify:* both innings, both modes, a Test innings with declarations, and a match with no scorecard yet
(`hasScorecard=false` → empty state, no crash).

**Phase 6 — watch result + ambient polish**
Verdict, winner mark, award card with photo (fallback monogram), ambient monochrome score-only.
*Verify:* award absent → no empty card; ambient suspends polling and resumes cleanly.

**Phase 7 — phone**
Same tokens, phone components and the three match tabs, plus commentary. Home filters. Error handling inline.
Nothing here blocks the watch.

**Phase 8 — remove v1** once both apps are on v2.

## 6. Risks

- **Award timing** — a match opened before upstream publishes MoM shows no award until the single re-read. Accepted.
- **`/live` is not smaller than the hub** — both return the match object; it is only faster. No incremental patching.
- **Team order** is not team1/team2 — index by `id`, never position.
- **Icons and photos can be null** — every mark needs a monogram fallback; the watch should still look right with
  zero images (test in airplane mode).
- **Wrist legibility** — 12sp/10sp may not fit four batters; decide after an on-device check, not from the mockup.
- **Scorecard latency** — 6.9 KB is fine, but the endpoint also calls upstream scorecard; load it when the page is
  first swiped to, not on match open, so the summary appears fast.

## 7. Open questions

1. Watch navigation: swipe pager (mocked) vs tap tabs vs one long scroll?
2. Watch scorecard density: two-line rows (mocked) vs single-line R/B/SR vs one batter per screen?
3. Build order: watch first (recommended now that it is the product) or phone first as previously planned?
4. Dark-only for v2, or plan a light palette later?
