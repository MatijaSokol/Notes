# Notes Development Guide

This file is the single source of truth for project rules. `CLAUDE.md` only imports it so that Claude Code loads the
same rules; add or change rules here, not in `CLAUDE.md`.

## Project Structure

Notes is a Kotlin Multiplatform project targeting Android, iOS, and a JVM server. Gradle includes the
`androidApp`, `shared`, `server`, and `quality` projects; `iosApp` is the Xcode host project.

- `androidApp`: Android application module (AGP built-in Kotlin, no Kotlin Multiplatform). It owns the application
  ID, `dev` and `prod` product flavors, build types, signing, the manifest, Android resources, and the Android entry
  points (`App`, `MainActivity`), and depends on `shared`.
- `shared`: Kotlin Multiplatform library (`com.android.kotlin.multiplatform.library` for Android) with code shared by
  the clients and server: models, API contracts, networking, authentication, SQLDelight client persistence, and the
  Compose Multiplatform UI. `clientMain` (Android and iOS) holds the mobile UI, presentation code, Compose resources,
  and mobile-only dependencies; `serverMain` feeds the JVM target and must never see Compose or other client
  dependencies. It also produces the `Shared` iOS framework.
- `server`: Ktor/Netty JVM backend. It depends on `shared` and contains server routes, services, Firebase
  authentication, PostgreSQL/H2 access, and the server SQLDelight database.
- `iosApp`: SwiftUI application shell. Open this directory in Xcode to run iOS; it initializes Firebase and embeds the
  `Shared` framework through `:shared:embedAndSignAppleFrameworkForXcode`.
- `quality`: no code of its own. It holds `detekt.yml` and applies the `notes.quality` checks to `build-logic` and the
  root Gradle scripts, which no module owns.
- `build-logic`: Gradle convention plugins for the Android application and Kotlin Multiplatform library modules,
  Android flavors and build types, quality checks, and versioning.

The Compose plugin always generates the `Res` class and expect resource collectors into `commonMain`.
`shared/build.gradle.kts` moves that generated code to `clientMain` and drops the JVM collectors so the server never
compiles against Compose; keep that block when changing Compose resources or upgrading Compose.

Keep platform-independent code in the narrowest applicable shared source set. Use `androidMain` or `iosMain` only
when an implementation genuinely depends on that platform.

## Toolchain

- Use JDK 21. CI uses Temurin 21. The Java/JVM bytecode target of every module and of `build-logic` comes from the
  `java` version in `gradle/libs.versions.toml` (read through `javaVersion`/`jvmTarget` in
  `build-logic/convention/src/main/kotlin/VersionCatalogExt.kt`); change it there, never hardcode it in a module.
- Use the checked-in Gradle wrapper (`./gradlew`) rather than a system Gradle installation.
- `gradle/gradle-daemon-jvm.properties` requires a JDK 21 to run the Gradle daemon; Gradle fails instead of using
  another JDK if none is installed. Regenerate it with `./gradlew updateDaemonJvm --jvm-version=<version>` when the JDK
  changes (that task needs toolchain download repositories, otherwise edit `toolchainVersion` directly).
- `gradle.properties` enables the configuration cache, build cache, and parallel execution. Configuration-cache
  problems fail the build: keep build logic free of `Project` references in task actions or lazy filters, and read
  environment variables and files through `providers` or at execution time.
- Android builds require an installed Android SDK. iOS builds require macOS and Xcode.

## Build And Validation

Run the checks relevant to a change. Before submitting broad changes, mirror the complete PR checks CI validation
(`.github/workflows/pr_checks.yml`):

```sh
./gradlew ktlintCheck detekt xmlFormatCheck :androidApp:lintProdRelease --continue --stacktrace
./gradlew assembleProdRelease --stacktrace
./gradlew :server:build --stacktrace
./gradlew androidApp:test shared:jvmTest shared:testAndroidHostTest server:test :build-logic:convention:test \
  --continue --stacktrace
xcodebuild build -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'generic/platform=iOS Simulator' ARCHS=arm64 CODE_SIGNING_ALLOWED=NO
```

- Every Gradle CI job (`pr_checks.yml` and `distribute_release_prod_apk_artifact.yml`) checks out the repository and
  then uses the shared `.github/actions/setup-build` composite action (Temurin JDK 21 and Gradle setup).
- The `build_ios` job runs that `xcodebuild` command on a macOS runner. It needs macOS with Xcode, builds only the
  arm64 simulator slice (the only simulator target Gradle configures), and needs no signing. Its build phase runs
  `:shared:embedAndSignAppleFrameworkForXcode`, so it checks both the Swift host app and the Kotlin framework. The
  `iosApp` scheme is shared (`iosApp/iosApp.xcodeproj/xcshareddata`) so CI can find it.
- The static-analysis and unit-test jobs in `pr_checks.yml` upload their reports as the `static-analysis-reports` (which
  includes the console log) and `unit-test-reports` artifacts on every run, including failed ones.
- `assembleProdRelease` builds the signed production Android release and therefore needs the release signing
  environment variables described below. Only the Android build job receives them; the other PR checks use no
  secrets.
- `:server:build` includes server compilation and tests. For targeted validation, run the per-module test tasks
  individually, for example `./gradlew shared:jvmTest --stacktrace`.
- Kotlin compiler warnings fail the build in every module, target and source set (`allWarningsAsErrors` in
  `build-logic/convention/src/main/kotlin/ConfigureKotlin.kt` for `androidApp` and `shared`, including the iOS
  compilations and framework links, and in `server/build.gradle.kts` for `server`). Fix the cause. If that isn't
  possible yet, for example a deprecation from a Dependabot update, add `@Suppress("<WARNING_NAME>")` to the smallest
  declaration or expression with a comment saying why. Never suppress warnings for a whole module or source set.
- `ktlintCheck`, `ktlintFormat`, `detekt` and `xmlFormatCheck` come from the `notes.quality` plugin, which every
  module applies. Its `notesQuality` extension sets `kotlinSources`, the files ktlint and detekt check (every
  `*.kt`/`*.kts` file under `src` plus the module's scripts); `xmlFormatCheck` checks every `*.xml` file under `src`.
  The `quality` project applies it to `build-logic` and the root scripts, which no module owns.
- ktlint runs through its CLI, at the `ktlint` version in `gradle/libs.versions.toml`. The ktlint tasks aren't part of
  `build` or `check`, so run `ktlintCheck` explicitly.
- detekt builds on its default configuration; `quality/detekt.yml` holds only the project's overrides, including the
  `io.nlopez.compose.rules` Compose rule set.
- `xmlFormatCheck` (`build-logic/convention/src/main/kotlin/quality/`) requires an indentation width that is a multiple
  of 4 (spaces or tabs; a tab counts as 4 spaces), no trailing whitespace, and a newline at the end of the file. Text
  inside multi-line `<!-- -->` comments is not indentation-checked. Unlike the ktlint tasks it is part of `check`, so
  `build` runs it too. It is unit-tested in `build-logic` (`:build-logic:convention:test`).
- Android Lint runs on `androidApp` and, through `checkDependencies`, on the Android code of `shared`; the shared
  configuration is `configureLint` in `build-logic/convention/src/main/kotlin/ConfigureLint.kt`. Every warning fails the
  build. CI runs the `prodRelease` variant (`./gradlew :androidApp:lintProdRelease`), whose reports are in
  `androidApp/build/reports/lint-results-prodRelease.*`.
- `androidApp/lint-baseline.xml` lists the findings that existed when lint was added. Fix new findings; never add them
  to the baseline. After fixing baselined findings, regenerate it with
  `./gradlew :androidApp:updateLintBaselineProdRelease` and check that the diff only removes entries.
- Run `./gradlew ktlintFormat` only when intentionally formatting Kotlin sources, then inspect its changes before
  keeping them.

## Configuration And Secrets

- `NOTES_STORE_PASSWORD` and `NOTES_KEY_PASSWORD` provide Android release-keystore passwords for release builds.
- `NOTES_FIREBASE_CREDENTIALS` provides the Base64-encoded Firebase service-account credentials required to run the
  server.
- The client server URL is currently configured by `BASE_URL` in
  `shared/src/clientMain/kotlin/com/matijasokol/notes/data/client/HttpClient.kt`; it is a source constant, not an
  environment variable.
- Local server database defaults are in `server/src/main/resources/application.yaml`.
- `NOTES_CORS_ALLOWED_HOSTS` optionally overrides the server's CORS hosts (`cors.allowedHosts` in the same file) with a
  comma-separated list.

Never commit credential values, populated local configuration, signing material, or machine-specific paths. Refer to
secret names only and obtain values through the project's established secure channel. Do not print secrets in test or
build output.

## Android Network Security

- Debug builds allow cleartext traffic and trust user-installed CAs (`androidApp/src/debug/AndroidManifest.xml` +
  `androidApp/src/debug/res/xml/network_security_config.xml`, user CAs inside `<debug-overrides>` on top of system
  CAs), so the app can reach a local HTTP server and Charles Proxy, Proxyman or mitmproxy can decrypt its
  traffic. Release builds keep `android:usesCleartextTraffic="false"` and default trust, so they reject HTTP and fail
  TLS through a proxy, which is expected.
- Keep this config in the `debug` source set; never move it to `main`, and don't add certificate pinning here.

## Style And Generated Code

- Follow `.editorconfig`: spaces, four-space indentation, a 120-character line limit, final newlines, and no trailing
  whitespace. YAML uses two-space indentation.
- Kotlin permits trailing commas in declarations and call sites. Preserve the repository's ktlint exceptions rather
  than overriding them locally.
- Name platform-specific counterparts of shared Kotlin files `<Name>.<platform>.kt`, for example `Toast.android.kt` and
  `Toast.ios.kt` for `Toast.kt`. Do not embed the platform in the base name (`ToastAndroid.kt`).
- Keep changes focused and place code according to existing package and source-set boundaries.
- Do not edit Gradle output, generated Compose resources, or SQLDelight-generated sources. Change the source Kotlin,
  resources, or `.sq`/`.sqm` files instead.
- When changing a SQLDelight schema, add or update migrations as required; migration verification is enabled in both
  database configurations.
