# Modrinth dev update config

Status: implemented with dev checks enabled by default. Verification results are recorded below.

GOAL: Expose and document dev update checks enabled by default while preserving existing server settings.

STEPS:
1. core/src/main/resources/config.yml: VERSION97 ->98. Under UPDATE-CHECKER.ENABLED add `INCLUDE-DEV-BUILDS: true # Also checks for newer dev builds on Modrinth when the update checker is enabled.` Keep ENABLED true master switch.
2. core/src/test/resources/snapshots/config.keys: update only via `./gradlew :core:test --tests '*ResourceVersionSnapshotTest' -PupdateSnapshots -PlocalApi=false`, expecting VERSION98 and added UPDATE-CHECKER.INCLUDE-DEV-BUILDS only.
3. gitbook/informations/configuration/file-management.md: revise existing Modrinth update paragraph to document ENABLED true master switch, INCLUDE-DEV-BUILDS true default; set false to disable Modrinth beta dev builds while stable checks remain enabled. Alpha/non-dev beta excluded. Checks run startup so restart after changing. Briefly explain dev builds of same base release count as newer, matching project's post-release dev numbering. Preserve permission/download explanation.

TESTS: ResourceVersionSnapshotTest ensures VERSION/key snapshot; existing ConfigMigrationTest preservation suite + all fast tests run below. In UpdateCheckerTest add devUpdatesAreEnabledByDefault asserting TestResources.load("config.yml").getBoolean("UPDATE-CHECKER.ENABLED") true and .getBoolean("UPDATE-CHECKER.INCLUDE-DEV-BUILDS", false) true so missing key fails too.

CONFIG/LANG: config.yml VERSION98, new UPDATE-CHECKER.INCLUDE-DEV-BUILDS default true. No rename/removal migration or language changes.

VERIFY: update snapshot command in step2; ./gradlew -q :core:compileJava :core:test -PlocalApi=false; git diff --check; graphify update . . Scope excludes deployment/full plugin tests.

## Verification results

- Snapshot update task: passed; config snapshot records VERSION 98 and `UPDATE-CHECKER.INCLUDE-DEV-BUILDS`.
- Focused `UpdateCheckerTest`: passed, 9 tests including the enabled-by-default assertion.
- `./gradlew -q :core:compileJava :core:test -PlocalApi=false`: passed with the full fast test suite.
- `git diff --check`: passed.
- `graphify update .`: passed; optional parser/label warnings for unrelated inputs.
