# Jcricket 2.0.0 — implementation plan (phone first, then watch)

Companion to `design/v2-mockup.html` (the approved design) and `design/v2-integration-plan.md` (the reasoning).
This is the document to work from while coding. It is written against the repository as it stands today:
`master`, modules `:app` / `:core` / `:wear`, both apps on `versionName = "2.0"`, `versionCode = 3`.

**Order of work:** branches and version first, then `:core` v2, then the **phone app end to end**, review it,
then the watch app. The watch keeps running on v1 the whole time.

---

## 0. Guardrails

These are hard rules for every commit in this effort. If a rule has to be broken, say so in the commit message
and in the PR description.

### G1 — Branch, never master
All 2.0.0 work happens on a new branch cut from `master`. `master` stays releasable.

```bash
git switch master
git pull --ff-only            # if a remote is configured
git switch -c feat/v2.0.0-phone
```

One branch for the whole phone effort, merged once it is reviewed and installed on a device. The watch work gets
its own branch off the merged result (`feat/v2.0.0-watch`), not a long-lived mixed branch.

### G2 — Version 2.0.0, both modules
In the same first commit, in **both** application modules:

| File | Field | From | To |
| --- | --- | --- | --- |
| `app/build.gradle.kts` | `versionCode` | 3 | **4** |
| `app/build.gradle.kts` | `versionName` | `"2.0"` | **`"2.0.0"`** |
| `wear/build.gradle.kts` | `versionCode` | 3 | **4** |
| `wear/build.gradle.kts` | `versionName` | `"2.0"` | **`"2.0.0"`** |

Both apps stay on the same version name; they are released together but installed independently.
The release tag is `v2.0.0`, created only after Phase 9. Do not tag a build that still calls v1 endpoints.

### G3 — Phone first; the watch is frozen
Until Phase 8, **no file under `wear/` may change**. Every commit must still build the watch:

```bash
./gradlew :wear:assembleDebug
```

Any change to `:core` that would break `:wear` is a bug, not an acceptable cost.

### G4 — `:core` stays additive until the end
`JcricketApiService`, `MatchRepository`, `ApiResponse`, `Match`, `MatchDetails` and the v1 payload models are
**read-only** until Phase 9. v2 goes into new files/packages. No "temporary" edits to v1 models.

### G5 — Render the API, don't rebuild it
These are rendered exactly as received, never re-derived:

`teams[i].innings[].display` · `displayShort` · `stateLabel` · `formatLabel` · `status` (prose only) ·
`result.text` · `toss.decisionText` · `extras.text` · `fallOfWickets[].display` · `powerplay[].oversText` ·
`live.partnership.display` · `playerOfMatch[].batting`

Never concatenate `runs/wickets/overs` yourself, never parse "won by", never convert `"41.3"` with `toFloat()`.
Overs strings use `.` as a ball separator; use the `balls` field for arithmetic.

### G6 — `null` means unknown
`null` is not `0`, not `""`, and not `—` in the model. Decide the placeholder in the composable, once per field.
A known zero must still render as `0`.

### G7 — Polling rules (fixed, lifecycle-aware)
| Screen | Beat | Stop |
| --- | --- | --- |
| Home list | 30 s fixed | never (app in foreground) |
| Match details, live | 10 s on `/v2/matches/{id}/live` | `isComplete`/`isAbandoned`, app backgrounded, screen closed |
| Scorecard | none | reload once on `live.inningsId` change |
| Commentary | 10 s | tab hidden, screen closed |
| Award gap | one read ~60 s after complete | that read |
| Watch (Phase 8) | same, and suspended in ambient | same |

No adaptive backoff, no exponential retry, no polling the hub, no `enrich=full`.

### G8 — Errors never block
No `AlertDialog` for network failures. Each screen renders inline: cached content stays, a one-line error strip
appears with a retry action. Typed v2 codes (`MATCH_NOT_FOUND`, `UPSTREAM_ERROR`, `UPSTREAM_TIMEOUT`,
`INTERNAL_ERROR`) map to those messages.

### G9 — No new dependencies, no secrets
Use what is already in the build: Retrofit + kotlinx.serialization + OkHttp (via `:core`), Coil, Compose BOM +
Material 3, Horologist on wear. A test-only dependency (`testImplementation(libs.junit)` in `:core`) is the one
pre-approved addition. No API keys; the base URL stays inside `RetrofitClient`.

### G10 — Accessibility and sizing
Touch targets ≥ 44dp on phone, ≥ 40dp on watch. Text sizes in `sp`, spacing in `dp`. Every icon/monogram has a
`contentDescription` naming the team or player. Contrast: body text ≥ 4.5:1, large score text ≥ 3:1 — the mockup
palette is built for this; do not lower alpha to "soften" a pill.

### G11 — Tests where the risk is
Every v2 mapper gets a JVM unit test driven by a **captured JSON payload** committed as a test resource
(live match, completed-with-award, scheduled/RSA-BAN, one-innings scorecard, commentary page). No network in tests.
No mocking the JSON string in Kotlin — read the file, so the contract stays honest.

### G12 — Commits
Conventional commits, one phase per commit where practical: `feat(core): add v2 api layer`, `feat(phone): night
stadium theme`, `feat(phone): v2 home list`, … Never `git push`, never force-push, never tag without being asked.

---

## 1. Baseline (verified today)

| Item | Value |
| --- | --- |
| Branch / tree | `master`, clean except untracked `design/` |
| Modules | `:app` (`com.jayanth.jcricket`), `:wear` (`com.jayanth.jcricket.wear`), `:core` (`com.jayanth.jcricket.core`) |
| Versions | both apps `versionCode 3`, `versionName "2.0"` |
| SDK / Java | compile 36, min 28, target 36, Java 11 |
| Networking | Retrofit + kotlinx.serialization, `RetrofitClient.BASE_URL = https://cricket-scores.jayanthbharadwajm.workers.dev/` |
| Current polling | dashboard 15 s, details 10 s when `"in progress"`/`"innings break"`, else 30 s — all in `MatchViewModel.startTimers()` |
| Existing tests | `app/src/test/.../ModelSerializationTest.kt`, `ExampleUnitTest.kt` |
| Phone UI to be replaced | `HomeScreen.kt`, `MatchCard.kt`, `MatchDetailsScreen.kt`, `components/*`, `ui/theme/*` |
| Watch UI to be replaced (Phase 8 only) | `WearHomeScreen.kt`, `wear/ui/theme/Theme.kt` |

Known problems this plan removes, for reference during review: string-compared states, hand-built scores,
a blocking error dialog, one 15 s timer that also runs while the details screen is open, no tabs, and 10sp pills
at 12% alpha.

---

## 2. Phase 0 — branch, version, baseline

1. Cut `feat/v2.0.0-phone` from `master` (G1).
2. Set `versionCode = 4`, `versionName = "2.0.0"` in `app/build.gradle.kts` and `wear/build.gradle.kts` (G2).
3. Move the design docs into the branch: `design/v2-mockup.html`, `design/v2-integration-plan.md`,
   `design/v2-implementation.md`.
4. Baseline build before changing behaviour:

```bash
./gradlew :core:assembleDebug :app:assembleDebug :wear:assembleDebug
./gradlew :app:testDebugUnitTest
```

**Acceptance:** three modules build; existing tests pass; version reads 2.0.0 in the installed app's app info.
**Commit:** `chore: branch v2.0.0, set version 2.0.0, add design docs`

---

## 3. Phase 1 — `:core` v2 layer (no UI change)

**Goal:** one typed v2 API surface that both apps can use, with v1 untouched.

New package `core/src/main/java/com/jayanth/jcricket/data/model/v2/`:

| File | Contents |
| --- | --- |
| `Envelope.kt` | `ApiResponseV2<T>` (`success`, `v`, `meta`, `data`), `ApiMeta`, `ApiErrorBody`, `sealed class ApiFailure` (`NotFound`, `Upstream`, `UpstreamTimeout`, `Internal`, `Network`, `Unknown`) |
| `MatchV2.kt` | `MatchCard`, `MatchV2` (hub), `TeamCard`, `TeamScore`, `Innings`, `Toss`, `Result`, `Margin`, `PlayerAward`, `InningsSummary`, `WinProbability` |
| `LiveV2.kt` | `Live`, `Target`, `Partnership`, `LastWicket`, `Batsman`, `Bowler`, `Drs`, `TestContext`, `RecentPerformance` |
| `ScorecardV2.kt` | `Scorecard`, `InningsCard`, `BattingRow`, `BowlingRow`, `Extras`, `Powerplay`, `FallOfWicket`, `PartnershipRow` |
| `CommentaryV2.kt` | `Commentary`, `CommentaryEntry` (sealed by `type`: `Ball`, `Over`, `Info`) |

Rules for the models:
- `@Serializable` on every DTO; `Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }`
  in a `V2Json` object (do not reuse `RetrofitClient.json`, which is `private`; either widen it or add `V2Json`).
- Every nullable field stays nullable. Do not default a score to `Score(0,0,"",…)`.
- Enums: keep `state`, `format`, `result.type`, `toss.decision`, `dismissalType` as `String` in the DTO and expose
  a derived `enum`/flags — an unknown new upstream value must not crash deserialization.
- `format` can arrive as `OTHER`; treat unknown as `OTHER`, never throw.

New `core/.../data/api/JcricketV2ApiService.kt`:

```kotlin
@GET("v2/matches")
suspend fun getMatches(
    @Query("state") state: String? = null,
    @Query("format") format: String? = null,
    @Query("seriesId") seriesId: Int? = null,
    @Query("enrich") enrich: String = "live",
): ApiResponseV2<MatchListData>

@GET("v2/matches/{id}")            suspend fun getMatch(@Path("id") id: Int): ApiResponseV2<MatchData>
@GET("v2/matches/{id}/live")       suspend fun getLive(@Path("id") id: Int): ApiResponseV2<MatchData>
@GET("v2/matches/{id}/scorecard")  suspend fun getScorecard(@Path("id") id: Int): ApiResponseV2<ScorecardData>
@GET("v2/matches/{id}/commentary") suspend fun getCommentary(@Path("id") id: Int): ApiResponseV2<CommentaryData>
```

New `core/.../data/repository/MatchV2Repository.kt`:
- One function per endpoint, returning the payload or throwing a typed `ApiFailure`.
- Convert `success = false` and non-2xx into `ApiFailure` using `error.code`. `MATCH_NOT_FOUND` → `NotFound`.
- `getMatches` default `enrich = "live"`; the watch will pass `"none"` in Phase 8. Nothing calls `"full"`.
- Add `RetrofitClient.v2Api` next to `apiService` (same client, same base URL, same timeouts).

Add to `core/build.gradle.kts`: `testImplementation(libs.junit)` (pre-approved, G9).
Tests in `core/src/test/java/com/jayanth/jcricket/data/v2/`:
`V2SerializationTest` (live, completed-with-award, scheduled; null fields survive; unknown keys ignored),
`V2ErrorTest` (error body for each code), `V2FormatTrapTest` (overs `"41.3"`, ISO timestamps, award `teamId = null`,
`winProbability` shapes with and without `draw`).

**Acceptance:** `./gradlew :core:test` green; `:app` and `:wear` build unchanged; no v1 file touched.
**Commit:** `feat(core): add v2 models, service and repository`

---

## 4. Phase 2 — phone design system

**Goal:** the Night Stadium tokens and primitives, with no screen behaviour change yet.

`ui/theme/Color.kt` — replace the palette: `Canvas #070C16`, `Surface #0F1725`, `SurfaceGradient`, `Hairline
rgba(148,163,184,.13)`, `TextPrimary #F3F6FC`, `TextSecondary #9AA8BE`, `TextTertiary #66748C`, `Signal #C9FA4B`,
`Live #FF4D6D`, `Won #3DDC97`, `T20 #FFB020`, `ODI #4CC9F0`, `Test #B69CFF`. Delete the old blue/red/green names
so nothing can accidentally keep using them.
`ui/theme/Type.kt` — add the score scale (`ScoreDisplay 46sp`, `ScoreCard 20sp`, `Numeral 11sp`, all `FontFamily.Monospace`,
`fontFeatureSettings = "tnum"`) plus label/title styles; body stays system sans.
`ui/theme/Theme.kt` — keep forcing dark (design decision Q4); map `primary = Signal`, `background = Canvas`,
`surface = Surface`.

New components in `ui/views/components/` (one file each, previews included):
`TeamMark` (Coil icon with monogram fallback — must not render an empty box when `icon` is null),
`ScoreText` (monospace, tabular, `display`-first), `StatePill` (live/upcoming/complete/delayed), `FormatPill`,
`StatRail`, `SectionHeader`, `InlineError` (message + retry, no dialog), `SkeletonCard`.

**Acceptance:** `:app` compiles; previews render at 360×800 and 412×915; no screen is using a removed color name.
**Commit:** `feat(phone): night stadium theme and v2 components`

---

## 5. Phase 3 — phone home

Files: `ui/views/HomeScreen.kt`, `ui/views/MatchCard.kt` (rewritten as `LiveHeroCard` + `MatchRow`),
new `ui/viewmodel/HomeViewModel.kt`, `MainActivity.kt` wiring.

Work:
- `HomeViewModel`: `repository.getMatches(state = selectedFilter)` every **30 s fixed**; keeps the last good
  `DashboardUiState.Success` across failures and exposes `lastUpdated` + `errorLine`.
- MainActivity owns `HomeViewModel` and the details VM; the list poll pauses while the details screen is open
  (the current single timer does not — this is the bug to fix, see `MatchViewModel.startTimers()`).
- UI: header (title, live count, data age), state chips (All / Live / Upcoming / Results — default on; still an
  open question Q1 in the design review, so keep it behind one `filtersEnabled` constant for easy removal),
  live hero card, sectioned compact rows.
- Pull to refresh → immediate read, does not reset the 30 s beat.
- Empty, loading (skeletons) and error states per the mockup.

**Acceptance (device or emulator, airplane-mode tested):** list renders all six captured matches; turning off the
network mid-session keeps the board and shows the inline error; retry recovers; no dialog appears.
**Commit:** `feat(phone): v2 home list`

---

## 6. Phase 4 — phone match screen

Files: `ui/views/MatchDetailsScreen.kt` (rewrite), new `ui/views/match/{MatchHero,Tabs}.kt`,
`ui/viewmodel/MatchViewModel.kt` (details-only), `MainActivity.kt`.

Work:
- Split the old VM: `openMatch(id)` → hub read once; `MatchDetailsUiState.Open(match, isRefreshing)`.
- Live ticker: `viewModelScope` job, 10 s, `repository.getLive(id)`, patches `match.teams`, `live`, `status`,
  `state`; cancelled on `isComplete`/`isAbandoned` after one final read; cancelled on background (`ON_PAUSE`) and
  when the screen closes.
- Award re-read: on complete with `playerOfMatch.isEmpty()`, schedule one hub read at +60 s, no loop.
- Hero: `live.score.display`, `CRR`, partnership, last wicket; target banner only when `live.target != null`;
  Test strip only when `live.test != null`; win probability only when present.
- Tab bar: Live / Scorecard / Commentary, scroll state per tab, hero always visible.
- Errors: inline strip over the last state, retry chip; `MATCH_NOT_FOUND` shows a terminal "match not found"
  state and stops all polling.

**Acceptance:** opening a LIVE match updates within 10 s; completing a match stops the ticker (log/verify with the
network inspector); reopening a finished match makes exactly one hub call; airplane mode shows the cached hub.
**Commit:** `feat(phone): v2 match hub with live polling`

---

## 7. Phase 5 — phone scorecard tab

Files: new `ui/views/match/ScorecardTab.kt`, `ui/viewmodel/ScorecardViewModel.kt` (or a section of `MatchViewModel`).

Work:
- Fetch on first open of the tab, not on match open; refetch only when `live.inningsId` changes.
- Innings switcher (pills), batting table with a dismissal sub-row, extras + total, bowling table, fall of wickets,
  partnerships, powerplay, did-not-bat line.
- `hasScorecard = false` → "Scorecard not available yet" empty state, no retry loop.
- Keep scroll position when switching tabs.

**Acceptance:** both innings of the captured match render; a Test innings with `declared`/`followOn` renders the
`display` string untouched; no refetch when switching tabs and back.
**Commit:** `feat(phone): scorecard tab`

---

## 8. Phase 6 — phone commentary tab

Files: new `ui/views/match/CommentaryTab.kt`.

Work: 10 s poll while the tab is visible; newest first; `OVER` entries render as dividers carrying `summaryText`
and score; `BALL` rows show `label`, text and an outcome badge from `outcome`/`isWicket`/`isBoundary`; `INFO` rows
are italic notes. De-duplicate by `id` when prepending. Stop on tab hidden and screen close.
**Acceptance:** repeated polls do not duplicate rows; leaving the tab stops the call; empty commentary shows a
friendly empty state.
**Commit:** `feat(phone): commentary tab`

---

## 9. Phase 7 — phone polish and removal

- Delete unused v1-era components (`ScoreSummaryCard`, `FinishedScoreCard`, `BatterBowlerStats`, `RecentBallsList`,
  `UdrsDetailsCard`, `MatchInfoCard`, `FormatUtils`) once nothing references them.
- All new user-facing strings in `res/values/strings.xml`.
- TalkBack pass over home + match + scorecard: marks announce team names, scores read as "66 for 2".
- Font-scale check at 1.3×; no clipped score lines.
- `./gradlew :app:assembleRelease` (minify) and install the release build once.
- `./gradlew :app:lintDebug` and fix findings this change introduced (ignore pre-existing ones).

**Acceptance:** release build installs and runs; lint reports nothing new from these phases.
**Commit:** `refactor(phone): remove v1-era components`

**Stop here and review the phone on a device before Phase 8.**

---

## 10. Phase 8 — watch app (only after phone sign-off)

Branch `feat/v2.0.0-watch` off the merged phone work. No file under `app/` changes in this phase.

| Step | File(s) | Work |
| --- | --- | --- |
| 8.1 theme + components | `wear/ui/theme/Theme.kt`, new `wear/ui/components/` | Night Stadium tokens at watch sizes; `WScore`, `WTeamRow`, `WCard`, `WPagerDots`, `WErrorLine` |
| 8.2 list | `WearHomeScreen.kt`, `WearMatchViewModel.kt` | `ScalingLazyColumn`; live → upcoming → results; 30 s beat; ambient suspends polling |
| 8.3 shell + pager | `WearMainActivity.kt`, new `WearMatchScreen.kt` | `HorizontalPager` (Summary / Scorecard), dots, back handling, TimeText |
| 8.4 summary | `WearMatchScreen.kt` | score, this over, 3 facts, last wicket; `/live` 10 s |
| 8.5 scorecard | new `WearScorecardPage.kt` | innings switch, Batting/Bowling, two-line rows, extras/total, PP + FOW, did-not-bat count |
| 8.6 result + ambient | `WearMatchScreen.kt`, theme | verdict, winner mark, award card, monochrome ambient score |

Watch-specific constraints:
- Design at 41 mm and 45 mm (368×448 / 400×400 logical class sizes); verify on the emulator for both.
- Type floor **12sp primary / 10sp secondary**; if four two-line batting rows do not fit, switch to the
  single-line R/B/SR variant (open question Q2) — decide from the device, not the mockup.
- Scorecard fetch happens when the page is first swiped to, never on match open.
- Player photo is optional on the watch; monogram must be correct with images disabled.
- Ambient: no colour, no dots, no polling.

**Acceptance:** watch installs and runs without the phone app present; live match updates at 10 s; scorecard opens
for a live match and for a finished one; ambient suspends polling and resumes cleanly; images-off test looks right.
**Commit:** `feat(wear): v2 watch app`

---

## 11. Phase 9 — remove v1, release 2.0.0

1. Confirm no references: `grep -rn "JcricketApiService\|MatchRepository\|MatchDetailsData" app/src wear/src core/src`.
2. Delete v1 models, `JcricketApiService`, `MatchRepository`, and the v1 fields they carry.
3. `./gradlew :core:assembleDebug :app:assembleDebug :wear:assembleDebug` + all unit tests.
4. Release builds for both, install both, one live-match sanity pass each.
5. Commit `refactor: remove v1 api`, tag `v2.0.0` (only when asked), then merge the branch.

---

## 12. Contract traps to keep in front of you

- `overs` is a scorer string, not a decimal: `41.3` = 41 overs 3 balls. Use `balls` for maths, `display` for text.
- `x.6` is normalised (`49.6` arrives as `"50"`); never expect a trailing `.6`.
- `startTime`/`endTime` are ISO UTC strings; v1 used epoch longs. Do not mix the two in one model.
- Team order is not team1/team2 — index by `id`.
- `result.margin` can be null for ties; `result.winnerTeamId` is present for TIE + super over.
- Award `teamId` is null; use `teamName`/the player's own team context.
- `winProbability.colors`/`odds` differ by shape (`team1/team2` vs `draw`) — model both as nullable.
- Icons and `faceImageUrl` can be null on a cold Worker isolate.
- `isBatting` is false for every team at innings break and after completion — do not paint a striker dot then.
- Commentary is newest-first and capped upstream; it is not full history.
- `/v2/matches` is the featured home feed (~6 matches), not every live match.

---

## 13. Definition of done (phone, Phase 7)

- [ ] `versionName = "2.0.0"`, `versionCode = 4`, on branch `feat/v2.0.0-phone`.
- [ ] `:core` v2 layer with JVM tests over captured payloads.
- [ ] Home, match (live + complete), scorecard, commentary all on v2 endpoints — zero v1 calls in `:app`.
- [ ] Fixed 30 s / 10 s cadence, lifecycle-aware, stopped on complete and background.
- [ ] No blocking error dialogs; cached data survives failures.
- [ ] `:wear` unchanged and building after every commit.
- [ ] Release build installs and runs; airplane-mode and font-scale checks done.
- [ ] Reviewed on a device; screenshots/notes attached to the PR before Phase 8 starts.
