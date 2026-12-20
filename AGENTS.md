# Notes Development Guide

This file is the single source of truth for project rules. `CLAUDE.md` only imports it so that Claude Code loads the
same rules; add or change rules here, not in `CLAUDE.md`.

## Project Structure

Notes is a Kotlin Multiplatform project targeting Android, iOS, and a JVM server. Gradle includes the
`androidApp`, `shared`, `server`, `test`, `konsist`, and `quality` projects; `iosApp` is the Xcode host project.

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
- `test`: Kotlin Multiplatform library that holds the fakes, mocks and other helpers the tests share. Use it only as a
  test dependency.
- `konsist`: Konsist architecture and naming tests that read every module's sources; it has no production code.
- `quality`: no code of its own. It holds `detekt.yml` and applies the `notes.quality` checks to `build-logic` and the
  root Gradle scripts, which no module owns.
- `build-logic`: Gradle convention plugins for the Android application, Kotlin Multiplatform library and Kotlin/JVM
  (`notes.jvm.library`, used by `server`) modules, Android flavors and build types, quality checks, and versioning.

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
./gradlew androidApp:test shared:jvmTest shared:testAndroidHostTest server:test konsist:test \
  :build-logic:convention:test --continue --stacktrace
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
  `build-logic/convention/src/main/kotlin/ConfigureKotlin.kt` for `androidApp`, `shared` and the
  `notes.jvm.library` modules, including the iOS compilations and framework links). Fix the cause. If that isn't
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

## Testing

- Every module asserts with Kotest's infix matchers (`kotest-assertions-core`): `actual shouldBe expected`,
  `value.shouldBeNull()`, `flag.shouldBeTrue()`, `list.shouldBeEmpty()`. Don't use `kotlin.test` assertions
  (`assertEquals`, ...) or other assertion libraries. Kotest assertions are multiplatform, so the same style works in
  `shared` (including the iOS compilation) and in the JVM modules.
- `shared` tests use `kotlin-test` for `@Test` (`kotlin.test.Test`), Kotest assertions, `kotlinx-coroutines-test` and
  Turbine (`flow.test { awaitItem() }`). `configureKotlinMultiplatform` adds them to `commonTest`, so every test
  source set has them. JUnit and MockK run only on the JVM; don't use them in `shared`.
- Put a test in the narrowest test source set that sees the code under test: `commonTest` for `commonMain` code (runs
  in `shared:jvmTest`, `shared:testAndroidHostTest` and the iOS compilation), `clientTest` for `clientMain` code (runs
  in `shared:testAndroidHostTest`), `jvmTest` for server-only shared code.
- The iOS test executable can't link because GitLive Firebase needs the native `FirebaseCore` framework, which only
  the Xcode app provides. `shared/build.gradle.kts` therefore disables `linkDebugTestIosSimulatorArm64` and
  `iosSimulatorArm64Test`; the iOS test sources are still compiled.
- Use an existing fake from the `test` module if there is one; otherwise mock the dependency in the test. `shared`
  tests use Mokkery (the `dev.mokkery` plugin in `shared/build.gradle.kts`): `mock<T>()`, `everySuspend { } returns`,
  `verifySuspend { }`. Mokkery mocks are strict, so stub every call the code under test makes. It mocks only
  interfaces and open classes, so build final classes (use cases such as `RegisterUser`, UI mappers, `ErrorMapper`) as
  real instances on mocked dependencies. `server` tests use MockK, which also mocks final classes such as the
  SQLDelight `NoteQueries`/`UserQueries`.
- Put every reusable fake and mock in the `test` module (`com.matijasokol.notes.test`) so that all modules can use it;
  don't keep per-module copies. Use the narrowest source set: `commonMain` for all tests, `clientMain` for helpers that
  need `shared`'s client code, `jvmMain` for server helpers (the only one with MockK). It contains:
  - `test.fakes`: `UUIDProviderFake` returns predictable UUIDs (`...0001`, `...0002`, ...). Give the code under test
    its own new fake, and take a test's IDs from one test-side fake (`private val uuidProvider = UUIDProviderFake()`)
    instead of writing them out: first the IDs the code will generate, in order, then the IDs the test passes in, so
    they all differ. `DictionaryFake` (`clientMain`) returns the resource key it is asked for, so tests assert on
    keys such as `Res.string.error_network.key`.
  - `test.mocks` (`jvmMain`): `queryOf`, `queryOfList` and `executableQueryOf` mock SQLDelight queries;
    `uniqueViolation` builds the PostgreSQL error for a duplicate record.
  - `test.models`: `email()`, `nonEmpty()` and `timestamp()` build validated models; `authUser()` (`clientMain`)
    builds an `AuthUser`.
  - `test.coroutines`: `testAppDispatchers` keeps all work on the calling coroutine's dispatcher, so on `runTest`'s;
    `TestDispatcher.asAppDispatchers()` builds `AppDispatchers` on one test dispatcher, e.g.
    `StandardTestDispatcher(testScheduler).asAppDispatchers()`.
- `runMainTest { }` (`shared`'s `clientTest`, `test.coroutines`) replaces `Dispatchers.Main` for `viewModelScope` code
  and resets it after `runTest` returns.
- Test a ViewModel's `state` (a `stateIn(WhileSubscribed)` flow) by collecting it with Turbine, calling
  `advanceUntilIdle()` and checking `expectMostRecentItem()`; test `actions` with `actions.test { awaitItem() }`.
  Create the ViewModel inside `runMainTest`, because `stateIn` starts a coroutine on `Dispatchers.Main`.
- ViewModels take their navigation route as a constructor parameter (e.g. `NoteDetailsViewModel(destination:
  Destination.Details, ...)`), passed from the nav entry with `koinViewModel(parameters = { parametersOf(
  backStackEntry.toRoute<Destination.Details>()) })`. Don't read routes from `SavedStateHandle` in a ViewModel:
  `toRoute` needs `android.os.Bundle`, which Android host tests don't have.
- `server` tests (`./gradlew server:test`) use JUnit 6 (`org.junit.jupiter.api.Test`), Kotest assertions, MockK and
  Ktor's `testApplication`. Install only the plugins a test needs (see `HTTPTest`); `Application.module` needs
  Firebase credentials and a database. Use the query mocks and `testAppDispatchers` from the `test`
  module for use cases that query the database.
- Konsist tests live in `konsist/src/test/kotlin/com/matijasokol/notes/konsist` and run with
  `./gradlew konsist:test` (part of the CI unit-test job). They read every module's sources, so they always rerun.
  Scopes are in `KonsistScopes.kt` and shared checks in `KonsistAssertions.kt`; `productionScope` is every source set
  whose name doesn't contain `test`. They follow GitHubApp's Konsist tests. The rules:
  - architecture: domain (`com.matijasokol.notes.domain..`) doesn't import Android, data (`data`, the SQLDelight
    `client` package) or UI (`ui` and the feature packages) code; packages are lowercase and match their paths;
  - data: `*Impl` classes implement the contract of the same name; data doesn't import UI; DTOs
    (`com.matijasokol.notes.data.api.models`) end with `Dto` and are `@Serializable`;
  - ViewModels end with `ViewModel`, have one constructor whose parameters are named after their types (navigation
    routes excepted), don't depend on `Navigator`, expose `state: StateFlow<...>` and `actions: Flow<...>`, and take
    UI input only through a public `onEvent(event)`;
  - every feature package with a ViewModel has a `*State`, `*Event`, `*Action` and `*UiMapper`; events and actions
    are sealed; states are data or sealed classes; data classes have only `val` properties; UI models expose
    `ImmutableList`, not `List`;
  - use cases (the server's `usecase` packages, and domain classes with an `operator fun invoke`) expose only
    `invoke` and name constructor parameters after their types; parameter names ignore case, so
    `uuidProvider: UUIDProvider` passes;
  - every ViewModel has a `<Name>Test`, and every use case a `<Name>Test` with a class-level `sut`;
  - only `DictionaryImpl` turns string resources into text; ViewModels and mappers don't import Android or Compose
    resources;
  - `kotlinx.coroutines.Dispatchers` is imported only in `AppDispatchers.kt` (`shared` `commonMain`, used by the
    clients and the server); inject `AppDispatchers` instead;
  - no wildcard imports, no empty `.kt` files, no `m`-prefixed properties, and no JUnit 4 `@Test` in tests;
  - `Color(0x...)` is used only in `shared/src/clientMain/kotlin/com/matijasokol/notes/ui/theme`. Use a
    `MaterialTheme.colorScheme` role, or add a named color to `ui/theme/Color.kt`. The rule checks production code,
    including `@Preview` functions; tests may use hard-coded colors.
- Existing violations are listed in the rules with a reason instead of being fixed: the DTO and SQLDelight mappings
  in `domain/notes/model/Note.kt`, `UserRepository.kt` and `RegisterUser.kt`; and `SplashViewModel`, which has
  no UI input. Fix new code instead of adding entries, and remove an entry once its violation is fixed.
- Test dependency versions come from `gradle/libs.versions.toml`; JVM modules get JUnit through `junit-bom` and the
  `jvm-test` bundle.
- Name the object under test `sut`.
- Name test methods `` `should RESULT when condition` ``: the expected result in capitals, then the condition, e.g.
  `` `should RETURN NoteNotFoundById when note does not exist` ``. Keep type names (`NoteNotFoundById`) as written.
  Rule-style tests (Konsist, `build-logic`) state the rule instead, e.g. `` `wildcard imports are not used` ``.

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
