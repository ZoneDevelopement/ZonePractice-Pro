# Modrinth dev update checks

Status: implemented. Verification results are recorded below.

GOAL: Include Modrinth dev builds in update checks by default with a separate disable switch, correctly comparing CI dev build numbers.

STEPS:
1. core/src/main/java/dev/nandi0813/practice/util/UpdateChecker.java: in checkAsync read `boolean includeDevBuilds = ConfigManager.getBoolean("UPDATE-CHECKER.INCLUDE-DEV-BUILDS", true);` immediately after master ENABLED guard and BEFORE scheduling async; pass it to fetchReleaseVersions(boolean includeDevBuilds), then parseReleaseVersions(JSONArray releases, boolean includeDevBuilds). Replace existing parser signature (no compatibility overload needed, only tests call it). In parser read version_type and version_number as now; include release always, beta only when includeDevBuilds true AND normalized version contains `-dev-`; alpha/unknown types always excluded. Retain blank/prefix normalization and numeric descending sort. Update fetch JavaDoc to describe optional dev builds. Keep remaining IO, config master disable, async execution, permission and notifications unchanged.
2. Same source: change isNewerThan visibility to package-private for pure tests; update its JavaDoc to describe numeric release/dev comparison rather than full SemVer. Replace parseVersion internals narrowly: split version on `-dev-` with limit 2; parse the left/base portion using existing `[.\\-]` split and NumberFormatException->0 logic, but allocate numeric array with one additional trailing slot. For dev versions only, parse the first `-`-delimited token of the right portion as the build counter into last slot (catch malformed/overflow as 0 as existing policy). Ignore commit hash and Modrinth `-build.N` suffix entirely. Thus our project post-release dev builds compare after stable of same base, higher dev counter wins, hash/suffix never affects order. Keep existing base numeric behavior and SNAPSHOT handling. Add only a short why comment if needed: CI dev builds follow their base release and Modrinth appends publishing metadata.
3. core/src/test/java/dev/nandi0813/practice/util/UpdateCheckerTest.java: update existing parser calls with false. Add includesDevBuildsOnlyWhenEnabled fixture with release8.1.0, beta8.1.0-dev-285-b8daff8-build.285, beta8.1.0-dev-284-a87ac95-build.284, alpha9.0.0-dev-300-hash, beta9.0.0-beta; assert false yields release8.1.0 only, true yields dev285,dev284,release8.1.0 only. Add comparesDevCountersNumerically: candidate8.1.0-dev-10-deadbee-build.10 vs base8.1.0-dev-9-1234567 true and reverse false. Add ignoresHashAndModrinthPublishingSuffix: isNewerThan both directions false for 8.1.0-dev-285-b8daff8 and 8.1.0-dev-285-b8daff8-build.285, plus same counter different all-numeric hash ignored. Add comparesStableAndDevVersions: dev8.1.0-285 newer than stable8.1.0, stable8.2.0 newer than dev8.1.0-285, stable8.0.0 not newer than dev8.1.0-285, stable8.1.0 not newer than dev8.1.0-285. Use assertTrue/assertFalse imports. These directly regress old hash/suffix comparison and channel filtering.

TESTS: all original 4 parser tests updated; four new tests: includesDevBuildsOnlyWhenEnabled, comparesDevCountersNumerically, ignoresHashAndModrinthPublishingSuffix, comparesStableAndDevVersions.

CONFIG/LANG: consumes new key with true fallback; chunk2 supplies YAML/docs.

VERIFY: ./gradlew -q :core:spotlessJavaApply; ./gradlew -q :core:compileJava (report known local API mismatch, do not fix unrelated source); ./gradlew -q :core:compileJava :core:test -PlocalApi=false; git diff --check; graphify update . (can run graphify once at end of both chunks).

## Verification results

- `./gradlew -q :core:spotlessJavaApply`: passed.
- `./gradlew -q :core:compileJava`: default local API mode has the known unrelated `ZonePracticeApiImpl`/`getBotRegistry()` mismatch; CI-mode compilation passed below.
- `./gradlew -q :core:compileJava :core:test -PlocalApi=false`: passed with the full fast test suite.
- Focused `UpdateCheckerTest`: passed, 9 tests.
- `git diff --check`: passed.
- `graphify update .`: passed; optional parser/label warnings for unrelated inputs.
