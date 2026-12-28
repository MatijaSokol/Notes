---
name: verify
description: Run the same checks as the PR checks CI workflow (ktlint, detekt, XML format, SQLDelight migrations, Android Lint, Android, server and iOS builds, unit, Konsist and build-logic tests) and report each result. Use before committing code, pushing or opening a pull request.
---

# Verify

Run the checks from `.github/workflows/pr_checks.yml` locally and report each result. Only check: don't edit files, add
lint findings to the baseline, or run `ktlintFormat`.

## Run

Run these commands from the repository root, one after another, because they share the same build folders. Run all that
apply even if an earlier one fails. They can take several minutes, so use a 10-minute timeout or run them in the
background and wait for each to finish.

1. Static analysis (CI job `static_analysis`):

   ```bash
   ./gradlew ktlintCheck detekt xmlFormatCheck verifySqlDelightMigration :androidApp:lintProdRelease --continue
   ```

2. Android build (CI job `build_android`, as a debug build because the release build needs the signing passwords):

   ```bash
   ./gradlew :androidApp:assembleProdDebug
   ```

3. Server build with its tests (CI job `build_server`):

   ```bash
   ./gradlew :server:build --continue
   ```

4. Tests (CI job `unit_tests`):

   ```bash
   ./gradlew androidApp:test shared:jvmTest shared:testAndroidHostTest server:test konsist:test :build-logic:convention:test --continue
   ```

5. iOS (CI job `build_ios`), only when the change can affect it:

   ```bash
   ./gradlew :shared:compileTestKotlinIosSimulatorArm64
   ```

   ```bash
   xcodebuild build -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' ARCHS=arm64 CODE_SIGNING_ALLOWED=NO
   ```

### When to run the iOS checks

List the changed files, committed and uncommitted. If the branch's pull request targets another branch than `develop`,
use that branch instead:

```bash
git fetch --quiet origin develop
git diff --no-renames --name-only origin/develop...HEAD
git status --short
```

Run step 5 when a file changed in `shared`, `test`, `iosApp`, `build-logic` or `gradle`, when `build.gradle.kts`,
`settings.gradle.kts` or `gradle.properties` in the root changed, or when the iOS commands in `pr_checks.yml` or in this
file changed. Run it too when you are unsure or the user asks for all checks. It needs macOS with Xcode. If it is needed
but can't run, report it as "not run".

## Report

`--continue` runs every check that doesn't depend on a failed one, so use the failed task names to decide each result.
If a task did not run because something it depends on failed, report its check as "not run", never as passed.

| Check                 | Tasks                                                                            | Reports                                               |
|-----------------------|----------------------------------------------------------------------------------|-------------------------------------------------------|
| ktlint                | `ktlintCheck`                                                                    | `<module>/build/reports/ktlint/`                      |
| detekt                | `detekt`                                                                         | `<module>/build/reports/detekt/`                      |
| XML format            | `xmlFormatCheck`                                                                 | `<module>/build/reports/xml-format.txt`               |
| SQLDelight migrations | `verify*Migration`                                                               | none, see the console output                          |
| Android Lint          | `:androidApp:lintProdRelease`                                                    | `androidApp/build/reports/lint-results-prodRelease.*` |
| Android debug build   | `:androidApp:assembleProdDebug`                                                  |                                                       |
| Server build          | `:server:build`                                                                  |                                                       |
| Unit tests            | `androidApp:test`, `shared:jvmTest`, `shared:testAndroidHostTest`, `server:test` | `<module>/build/reports/tests/`                       |
| Konsist tests         | `:konsist:test`                                                                  | `konsist/build/reports/tests/`                        |
| build-logic tests     | `:build-logic:convention:test`                                                   | `build-logic/convention/build/reports/tests/`         |
| iOS test sources      | `:shared:compileTestKotlinIosSimulatorArm64`                                     | none, see the console output                          |
| iOS app build         | `xcodebuild build`                                                               | none, see the console output                          |

Reply with one table row per check: passed, failed, not run, or not needed for the iOS checks of a change that can't
affect them. Below the table, for each failure, give the module, the file and line or the test name, and the message.
Read the report when the console output isn't enough.

Finish with whether the change is ready to push, and note that the signed release build with R8 runs only in CI.
