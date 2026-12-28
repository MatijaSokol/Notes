# Notes Development Guide

This file is the single source of truth for project rules. `CLAUDE.md` only imports it so that Claude Code loads the
same rules; add or change rules here, not in `CLAUDE.md`.

[README.md](README.md) is the user-facing documentation: overview, architecture diagrams, setup and run instructions,
configuration, commands and CI. This file holds the rules for changing the code. Keep the two in sync: when a change
affects what both describe (modules, source sets, layers, commands, configuration, workflows), update both in the same
change, and link to the other file instead of copying long passages.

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
- `konsist`: Konsist tests that check the architecture and naming rules of every module (see
  [Konsist Rules](#konsist-rules)). It has no production code.
- `quality`: no code of its own. It holds `detekt.yml` and applies the `notes.quality` checks to `build-logic` and the
  root Gradle scripts, which no module owns.
- `build-logic`: Gradle convention plugins (`build-logic/convention/src/main/kotlin`). Keep the plugins thin and put
  shared logic in internal `Project.configure*` functions there, so module build scripts keep only what belongs to
  that module:
  - `notes.android.application` (`androidApp`): SDK levels, Java target and desugaring, Kotlin compiler options,
    target SDK and the app version, the `dev`/`prod` flavors, build types and signing, lint with the baseline and
    `checkDependencies`, the APK name, and the Koin and Ktor BOMs. It applies `notes.versioning` and `notes.quality`.
  - `notes.kmp.library` (`shared`, `test`): the `jvm`, `android`, `iosArm64` and `iosSimulatorArm64` targets, the
    `clientMain`/`serverMain` hierarchy, the Android target's SDK levels, lint for the Android and JVM targets, Kotlin
    compiler options with the `ExperimentalCoroutinesApi` opt-in and `-Xexpect-actual-classes`, the Koin and Ktor BOMs
    in `commonMain`, and the `commonTest` libraries. Modules add their namespace, iOS framework and dependencies.
  - `notes.jvm.library` (`server`, `konsist`): Java target, Kotlin compiler options, the Koin and Ktor BOMs, and
    JUnit Jupiter through the JVM test suite (`useJUnitJupiter(libs.versions.junit)`) with Kotest assertions and
    `kotlinx-coroutines-test`.
  - `notes.sqldelight` (`shared`, `server`): applies SQLDelight and sets `verifyMigrations` and
    `schemaOutputDirectory` for every database. Modules only create their database with its package name and dialect.
  - `notes.quality`: ktlint, detekt and `xmlFormatCheck`. `notes.versioning`: the app version tasks.

  Every Kotlin module gets `allWarningsAsErrors`, the `java` catalog version as JVM target and the project-wide
  `kotlin.uuid.ExperimentalUuidApi` opt-in from `configureKotlinCompilerOptions` (`ConfigureKotlin.kt`). Add opt-ins
  through `compilerOptions.optIn`, not `-opt-in=` arguments; module-specific ones go in the module's `kotlin {}`
  block. `build-logic` compiles against the third-party Gradle plugins as `compileOnly`, so keep a root
  `apply false` for every plugin the conventions apply by ID.

The Compose plugin always generates the `Res` class and expect resource collectors into `commonMain`.
`shared/build.gradle.kts` moves that generated code to `clientMain` and drops the JVM collectors so the server never
compiles against Compose; keep that block when changing Compose resources or upgrading Compose.

Keep platform-independent code in the narrowest applicable shared source set. Use `androidMain` or `iosMain` only
when an implementation genuinely depends on that platform.

## Architecture

The client code is in `shared/src/clientMain/kotlin/com/matijasokol/notes`, in packages by layer and screen:

- Presentation: one package per screen (`auth`, `list`, `details`, `splash`), `navigation` (`Destination`,
  `Navigator`, `NavigationEffect`) and `ui` (theme, shared components, `Dictionary`, `ErrorMapper`). `AppContent.kt`
  is the root composable and navigation graph of both apps.
- Domain (`domain`): the contracts the presentation layer uses (`NotesRepository`, `UserRepository`, `AuthProvider`),
  the domain models (`Note`, `AuthUser`) and the use cases (`RegisterUser`).
- Data (`data`): the implementations of those contracts (`NotesRepositoryImpl`, `UserRepositoryImpl`,
  `FirebaseAuthProvider`), the Ktor client (`data/client`) and the SQLDelight DAO (`data/database`).
- `ClientError.kt` holds the client error hierarchy, and `di` the Koin modules.

`shared/src/commonMain` holds what the clients and the server share: the validated value types (`core/models`:
`Email`, `NonEmptyString`, `Timestamp`, ...), the API contract (`data/api`: the `V1` Ktor resources in `Routes.kt` and
the `NoteDto`/`UserDto` DTOs), `AppDispatchers`, `UUIDProvider` and `sharedModule`. Change the API contract on the
client and the server in the same change.

The server (`server/src/main/kotlin/com/matijasokol/notes/server`) is organized by feature (`note`, `user`), each with
`routing`, `service`, `usecase` and `model` packages, plus `auth`, `core` (errors and routing helpers), `database`,
`plugins` (Ktor plugin setup) and `system`.

`README.md` has diagrams of the modules, source sets and layers; update them when adding or removing one.

## Presentation (MVI)

- Each screen has these types in its package, named after the screen: `*State`, `*Event`, `*Action`, `*ViewModel` and
  `*UiMapper`, e.g. `NoteListState`, `NoteListEvent`, `NoteListAction`, `NoteListViewModel` and `NoteListUiMapper`
  (`Auth*` in `auth`, `NoteDetails*` in `details`). `splash` has only `SplashViewModel`, which `MainActivity` uses to
  pick the start destination.
- `*State` is an immutable `data class` whose properties all have defaults, so the initial state is `*State()`, or a
  `*State` built from values already known, such as the route's. Expose lists as `ImmutableList`
  (`kotlinx-collections-immutable`). UI models of list items (`NoteUi`) live next to the state.
- `*Event` is a sealed type of user input. The UI sends events only through `fun onEvent(event: *Event)`, the
  ViewModel's only public function.
- `*Action` is a sealed type of one-shot effects: navigation and messages. Send them through
  `private val _actions = Channel<*Action>(Channel.BUFFERED)`, exposed as
  `val actions: Flow<*Action> = _actions.receiveAsFlow()`. Never keep one-shot effects in the state.
- `*ViewModel` extends `androidx.lifecycle.ViewModel`. It keeps its inputs in private `MutableStateFlow`s, changed
  with `update {}`, and exposes `val state: StateFlow<*State>` built with `combine(...)` and
  `stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue)`
  (`ui/viewmodel/StateTimeout.kt`). It handles events in `viewModelScope`.
- `*UiMapper` builds the `*State` from the ViewModel's values (`combine(..., noteListUiMapper::toUiState)`) and
  resolves texts with `Dictionary.getString(Res.string.<name>.key)`, so the state holds ready-to-show strings. Error
  messages come from `ErrorMapper.map(error)` and go out in an action, e.g. `NoteListAction.ShowMessage(message)`.
- Add user-visible text to `shared/src/clientMain/composeResources/values/strings.xml` and read it through the
  injected `Dictionary`, never with Compose's `getString` or `stringResource` in a ViewModel or mapper, so tests can
  use `DictionaryFake`.
- ViewModels don't navigate and don't depend on `Navigator`: they send an action, and the screen's navigation entry
  turns it into a `NavigationEvent`. A ViewModel that needs its route takes it as a constructor parameter (see
  Testing).

## Compose UI

- Name a screen's top-level composable `*Screen` (`AuthScreen`, `ListScreen`, `DetailsScreen`). It is stateless: it
  takes `state`, `onEvent` and `modifier: Modifier = Modifier`, and never a ViewModel, `Navigator`, `NavController` or
  a Koin dependency. Parts of a screen are private composables in the same file (`ListTopAppBar`, `NoteItem`); reusable
  ones go in `ui/components`.
- `AppContent` is the only `*Content` composable: the root composable that Android (`MainActivity`) and iOS
  (`MainViewController`) both show. It applies `NotesTheme` and holds the `NavHost`, with one private `NavGraphBuilder`
  extension per destination (`auth`, `list`, `details`). Each one gets its ViewModel with `koinViewModel()`, collects
  `state` with `collectAsStateWithLifecycle()`, handles `actions` in a `LaunchedEffect` (navigation through
  `Navigator.emitDestination`, messages through `Toast`) and calls the screen with `state` and `viewModel::onEvent`.
- Routes are the `@Serializable` members of the `Destination` sealed interface (`navigation/Destination.kt`). A new
  screen needs a `Destination`, a navigation entry in `AppContent.kt` and a Koin module (see Dependency Injection).
- Define colors in `ui/theme` (`Color.kt`, `Theme.kt`); don't write `Color(0x...)` anywhere else.
- Shared element transitions: mark elements with `Modifier.withSharedBounds(key)` (`ui/components/SharedElement.kt`)
  and build the keys with the functions in `ui/sharedelement/Keys.kt`. The navigation entry of a screen that uses them
  provides `LocalAnimatedContentScope`.
- Platform-specific UI is an `expect` declaration in `clientMain` with `actual`s in `androidMain` and `iosMain`, e.g.
  `Toast` (`Toast.kt`, `Toast.android.kt`, `Toast.ios.kt`), bound in `composeAppPlatformModule`.
- detekt checks composables with the `io.nlopez.compose.rules` rule set (`Compose` in `quality/detekt.yml`).

## Domain And Data

- Code that can fail returns Arrow's `Either<Error, T>` instead of throwing: repositories, DAOs, `AuthProvider`, use
  cases and server services. Chain such calls in `either { ... .bind() }`, and handle the result with
  `when (result) { is Either.Left -> ...; is Either.Right -> ... }`, `onRight` or `getOrElse`.
- Errors are sealed hierarchies: `ClientError` on the clients (`ClientError.kt`: `NetworkError`, `DatabaseError`,
  `AuthError`, `LoginError`, `RegistrationError`, `ValidationError`) and `ServerError` on the server
  (`server/core/ServerError.kt`). Map a new error case in `ErrorMapper` (the client message) or in `respond(error)` in
  `server/core/routing/Ext.kt` (the HTTP response); the exhaustive `when` doesn't compile until it is mapped.
- Wrap every Ktor client call in `safeNetworkCall { }` (`data/NetworkCall.kt`), which returns
  `Either<NetworkError, T>`.
- Wrap every SQLDelight query in `databaseOperation(appDispatchers) { }` (`data/database/DatabaseOperation.kt` on the
  clients, `server/database/DatabaseOperation.kt` on the server). It runs the query on `appDispatchers.io` and returns
  `Either<DatabaseError, T>`. Map query flows with `mapToList(appDispatchers.io)`.
- Validate input with the value types in `core/models`: `Email(value, field)` and `NonEmptyString(value, field)` return
  `Either<InvalidField, T>`; turn that into the module's `ValidationError.IncorrectInput` with
  `errorAsIncorrectInput()`.
- Name use cases after what they do, without a suffix (`RegisterUser`, `CreateNote`, `GetNoteById`), with one
  `suspend operator fun invoke(...)` as their only public function. Interfaces have no prefix and their implementation
  adds `Impl` (`NotesRepository`/`NotesRepositoryImpl`, `NoteService`/`NoteServiceImpl`); an implementation backed by
  an external service is named after it (`FirebaseAuthProvider`).
- Notes are offline-first. `NotesRepositoryImpl` writes a change to the local database first, flagged
  `waiting_for_upload` or `waiting_for_delete`, then calls the server and clears the flag when it succeeds;
  `syncNotes()` retries the flagged notes. Screens observe the local database (`observeLocalUserNotes()`), never the
  network. Keep this order when changing note operations.
- Inject `AppDispatchers` (`commonMain`) and use its `main`, `io` and `default` contexts. Don't use `Dispatchers.*`
  anywhere else; only `AppDispatchers.kt` and the `test` module's `MainDispatcherTest` do. `viewModelScope` keeps its
  own main dispatcher.
- Generate IDs with the injected `UUIDProvider`, not `Uuid.random()`, so tests get predictable IDs from
  `UUIDProviderFake`.

## Dependency Injection

- Koin wires everything through constructors; classes don't call `get()` or `inject()`. Composables get dependencies
  with `koinInject()` or `koinViewModel()` as default parameter values or in their navigation entry, and server routes
  as default parameter values (`noteService: NoteService = get()`).
- The clients start Koin with `initKoin()` (`clientMain/di/InitKoin.kt`): Android from `App` (with `androidContext`),
  iOS from `MainViewController`. The server starts it in `configureKoin()` (`server/plugins/DI.kt`).
- Put each binding in the module of the narrowest code that needs it:
  - `sharedModule` (`commonMain/di/SharedModule.kt`): what every target needs (`UUIDProvider`, `AppDispatchers`,
    `Firebase.auth`). It includes `expect val platformModule`.
  - The clients' `platformModule` (`clientMain/di/PlatformModule.client.kt`): network, database, repositories, use
    cases and `AuthProvider`, in one private module per area. It includes `clientModule`, whose `actual`s in
    `androidMain` and `iosMain` provide the platform's `DriverFactory`. The server's `platformModule` (`serverMain`) is
    empty.
  - `composeAppSharedModule` (`clientMain/di/ComposeAppSharedModule.kt`): `Navigator`, `Dictionary`, `ErrorMapper`, and
    one private module per screen with `viewModelOf(::XViewModel)` and `factoryOf(::XUiMapper)`. It includes
    `composeAppPlatformModule`, whose `actual`s provide `Toast`.
  - Server: one private module per area in `server/plugins/DI.kt` (`systemModule`, `authModule`, `databaseModule`,
    `userModule`, `noteModule`).
- Declare bindings with the constructor DSL: `factoryOf(::NotesRepositoryImpl) bind NotesRepository::class`,
  `viewModelOf(...)`, `singleOf(...)`. Use `factory` by default, and `single` only for what must be shared:
  `NavigatorImpl`, the databases and the driver factory, and the Firebase app.

## Server

- Each feature (`note`, `user`) has these layers: `routing` (Ktor routes for the `V1` resources, inside
  `authenticate { }`) → `service` (an interface and its `*Impl`, which validate the DTOs and call the use cases) →
  `usecase` (one class per database operation) → the SQLDelight queries (`NoteQueries`, `UserQueries`).
- A route handler computes its result in `either { }` and ends with `.respond(status)` (`core/routing/Ext.kt`), which
  sends the value with that status, or the `ServerError` as `422 Unprocessable Entity` with an `ErrorResponse`. Read
  the caller with `call.tokenOrError()` and the body with `call.receiveOrError<T>()`.
- Ktor plugins are set up in `plugins/` by `Application.configure*()` functions, which `Application.module()` in
  `Application.kt` calls.
- Read environment variables through `EnvironmentProvider` (`system/EnvironmentProvider.kt`), so tests can replace
  them; only its Koin binding calls `System.getenv`.

## Toolchain

- Use JDK 21. CI uses Temurin 21. The Java/JVM bytecode target of every module and of `build-logic` comes from the
  `java` version in `gradle/libs.versions.toml` (read through `javaVersion`/`jvmTarget` in
  `build-logic/convention/src/main/kotlin/VersionCatalogExt.kt`); change it there, never hardcode it in a module.
- Use the checked-in Gradle wrapper (`./gradlew`) rather than a system Gradle installation.
- `gradle/gradle-daemon-jvm.properties` requires a JDK 21 to run the Gradle daemon; Gradle fails instead of using
  another JDK if none is installed. Regenerate it with `./gradlew updateDaemonJvm --jvm-version=<version>` when the JDK
  changes (that task needs toolchain download repositories, otherwise edit `toolchainVersion` directly).
- `gradle.properties` enables the configuration cache, build cache, and parallel execution for the whole build,
  including the included `build-logic` build, which has no `gradle.properties` of its own. Configuration-cache
  problems fail the build: keep build logic free of `Project` references in task actions or lazy filters, and read
  environment variables and files through `providers` or at execution time.
- `gradle.properties` also sets `kotlin.native.parallelThreads=0`, which links the iOS framework with one thread per CPU
  core. Keep it: with the default of 4 threads, Kotlin/Native warns on machines with fewer cores, such as GitHub's
  3-core macOS runners, and `allWarningsAsErrors` turns that warning into a build failure.
- Android builds require an installed Android SDK. iOS builds require macOS and Xcode.

## Build And Validation

Run the checks relevant to a change. Before submitting broad changes, mirror the complete PR checks CI validation
(`.github/workflows/pr_checks.yml`):

```sh
./gradlew ktlintCheck detekt xmlFormatCheck verifySqlDelightMigration :androidApp:lintProdRelease \
  --continue --stacktrace
./gradlew assembleProdRelease --stacktrace
./gradlew :server:build --stacktrace
./gradlew androidApp:test shared:jvmTest shared:testAndroidHostTest server:test konsist:test \
  :build-logic:convention:test --continue --stacktrace
./gradlew :shared:compileTestKotlinIosSimulatorArm64 --stacktrace
xcodebuild build -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'generic/platform=iOS Simulator' ARCHS=arm64 CODE_SIGNING_ALLOWED=NO
```

- In Claude Code, `/verify` (`.claude/skills/verify/SKILL.md`) runs these checks locally, with a debug build instead of
  the signed release one and the iOS checks only when the change can affect them, and reports each result. Because of
  the skill's name, Claude Code also runs it before each commit it makes, except for changes to docs or tests. When the
  commands in `pr_checks.yml` change, update the skill and the commands in this file and `README.md` in the same change.
- Every Gradle CI job (`pr_checks.yml` and `distribute_release_prod_apk_artifact.yml`) checks out the repository and
  then uses the shared `.github/actions/setup-build` composite action (Temurin JDK 21 and Gradle setup).
- The `build_ios` job compiles `shared`'s iOS test sources (`:shared:compileTestKotlinIosSimulatorArm64`; they can't
  be linked or run) and then runs that `xcodebuild` command on a macOS runner. It needs macOS with Xcode, builds only
  the arm64 simulator slice (the only simulator target Gradle configures), and needs no signing. Its build phase runs
  `:shared:embedAndSignAppleFrameworkForXcode`, so it checks both the Swift host app and the Kotlin framework. The
  `iosApp` scheme is shared (`iosApp/iosApp.xcodeproj/xcshareddata`) so CI can find it.
- `build_ios` is skipped on pushes to `develop`. If it got no macOS runner on a pull request, re-run it before merging
  (`gh run rerun --job <job-id>`).
- The static-analysis and unit-test jobs in `pr_checks.yml` upload their reports as the `static-analysis-reports` (which
  includes the console log) and `unit-test-reports` artifacts on every run, including failed ones.
- `assembleProdRelease` builds the signed production Android release and therefore needs `NOTES_STORE_PASSWORD` and
  `NOTES_KEY_PASSWORD`. Only the Android build job receives them; the other PR checks use no secrets.
- `:server:build` includes server compilation and tests. For targeted validation, run the per-module test tasks
  individually, for example `./gradlew shared:jvmTest --stacktrace`.
- Kotlin compiler warnings fail the build in every module, target and source set (`allWarningsAsErrors`, set on each
  module's `kotlin` extension by `configureKotlinCompilerOptions` in
  `build-logic/convention/src/main/kotlin/ConfigureKotlin.kt`, so it also covers the iOS compilations), in the iOS
  framework links (the same function sets it on the `KotlinNativeLink` tasks, which don't read the `kotlin`
  extension's options), and in `build-logic` itself (`build-logic/convention/build.gradle.kts`). Fix the cause. If
  that isn't possible yet, for example a deprecation from a Dependabot update, add `@Suppress("<WARNING_NAME>")` to
  the smallest declaration or expression with a comment saying why. Never suppress warnings for a whole module or
  source set.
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
- Android Lint runs on `androidApp` and, through `checkDependencies`, on the Android code of `shared`. The options
  every module shares are in `configureLint` (`build-logic/convention/src/main/kotlin/ConfigureLint.kt`): every
  warning fails the build, and the dependency-version checks are off because Dependabot handles updates. The
  Kotlin Multiplatform modules apply them to their Android and JVM lint too (`./gradlew :shared:lint :test:lint`), and
  `androidApp` adds its baseline and `checkDependencies`. CI runs the `prodRelease` variant
  (`./gradlew :androidApp:lintProdRelease`), whose reports are in
  `androidApp/build/reports/lint-results-prodRelease.*`.
- `androidApp/lint-baseline.xml` is empty, so lint reports every finding. Fix findings; never add them to the baseline.
  Keep the file even though it lists nothing: when it is missing, lint creates it and fails the run.
- Run `./gradlew ktlintFormat` only when intentionally formatting Kotlin sources, then inspect its changes before
  keeping them.

## Testing

- Every module asserts with Kotest's infix matchers (`kotest-assertions-core`): `actual shouldBe expected`,
  `value.shouldBeNull()`, `flag.shouldBeTrue()`, `list.shouldBeEmpty()`. Don't use `kotlin.test` assertions
  (`assertEquals`, ...) or other assertion libraries. The only exception is `konsist`, whose rules use Konsist's own
  `assertTrue` and `assertFalse`, because they list every violation with its file and line. Kotest assertions are
  multiplatform, so the same style works in `shared` (including the iOS compilation) and in the JVM modules.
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
  need `shared`'s client code, `jvmMain` for server helpers (the only one with MockK and `server`). It contains:
  - `test.fakes`: `UUIDProviderFake` returns predictable UUIDs (`...0001`, `...0002`, ...). Give the code under test
    its own new fake, and take a test's IDs from one test-side fake (`private val uuidProvider = UUIDProviderFake()`)
    instead of writing them out: first the IDs the code will generate, in order, then the IDs the test passes in, so
    they all differ. `DictionaryFake` (`clientMain`) returns the resource key it is asked for, so tests assert on
    keys such as `Res.string.error_network.key`.
  - `test.mocks` (`jvmMain`): `queryOf`, `queryOfList` and `executableQueryOf` mock SQLDelight queries;
    `uniqueViolation` builds the PostgreSQL error for a duplicate record.
  - `test.models`: `email()`, `nonEmpty()` and `timestamp()` build validated models; `authUser()` and `note()`
    (`clientMain`) build an `AuthUser` and a `Note`, `noteEntity()` (`jvmMain`, which depends on `server`) a server
    `NoteEntity`.
  - `test.coroutines`: `testAppDispatchers` keeps all work on the calling coroutine's dispatcher, so on `runTest`'s;
    `TestDispatcher.asAppDispatchers()` builds `AppDispatchers` on one test dispatcher, e.g.
    `StandardTestDispatcher(testScheduler).asAppDispatchers()`. `MainDispatcherTest` (`clientMain`) is the base
    class of ViewModel tests: it replaces `Dispatchers.Main` with a test dispatcher before each test and resets it
    after.
- ViewModel tests extend `MainDispatcherTest`, create `sut` (`private lateinit var sut`) in their own `@BeforeTest`,
  which runs after the base class has replaced `Dispatchers.Main`, and run in `runTest`. Never create a ViewModel in
  a property initializer: it runs before `@BeforeTest`, so `stateIn` would start on the real `Dispatchers.Main`.
  Tests that need other constructor arguments, such as another route, create their own ViewModel.
- Test a ViewModel's `state` (a `stateIn(WhileSubscribed)` flow) by collecting it with Turbine, calling
  `advanceUntilIdle()` and checking `expectMostRecentItem()`; test `actions` with `actions.test { awaitItem() }`.
- ViewModels take their navigation route as a constructor parameter (e.g. `NoteDetailsViewModel(destination:
  Destination.Details, ...)`), passed from the nav entry with `koinViewModel(parameters = { parametersOf(
  backStackEntry.toRoute<Destination.Details>()) })`. Don't read routes from `SavedStateHandle` in a ViewModel:
  `toRoute` needs `android.os.Bundle`, which Android host tests don't have.
- `server` tests (`./gradlew server:test`) use JUnit 6 (`org.junit.jupiter.api.Test`), Kotest assertions, MockK and
  Ktor's `testApplication`. Install only the plugins a test needs (see `HTTPTest`); `Application.module` needs
  Firebase credentials and a database. Use the query mocks and `testAppDispatchers` from the `test`
  module for use cases that query the database.
- Test dependency versions come from `gradle/libs.versions.toml`. `notes.jvm.library` and `build-logic` get JUnit
  Jupiter from their JVM test suite (`useJUnitJupiter(libs.versions.junit)`); the `junit-jupiter` catalog entry only
  keeps the `junit` version under Dependabot.
- Every ViewModel and use case has a test class. Name it `<ClassUnderTest>Test` (`NoteListViewModelTest`,
  `CreateNoteTest`) and put it in the same package as the class under test.
- Name the object under test `sut`.
- Name test methods `` `should RESULT when condition` ``: the expected result in capitals, then the condition, e.g.
  `` `should RETURN NoteNotFoundById when note does not exist` ``. Keep type names (`NoteNotFoundById`) as written.
  Rule-style tests (`konsist`, `build-logic`) state the rule instead, e.g. `` `wildcard imports are not used` ``.

## Konsist Rules

The tests in `konsist/src/test/kotlin/com/matijasokol/notes/konsist` enforce many of the conventions in this file. Run
them with `./gradlew konsist:test`; CI runs them in the unit-test job. They read every module's sources, which Gradle
doesn't track as their inputs, so they always rerun. `KonsistScopes.kt` holds the scopes (`productionScope` is every
source set whose name doesn't contain `test`, `projectScope` also includes the tests) and `KonsistAssertions.kt` the
shared checks. The rules:

- **Architecture:** packages are lowercase and match their file paths. No wildcard imports, tests included.
- **General:** no empty `.kt` files and no `m`-prefixed properties.
- **UI types:** in the UI packages, events and actions are sealed, and states are data or sealed classes. UI models
  (`*State`, `*Item`, `*Ui`), including the variants of a sealed state, expose `ImmutableList`, not `List`.
- **Data classes** in every module, nested ones included, have only `val` properties.
- **ViewModels** (classes that end with `ViewModel` or extend `androidx.lifecycle.ViewModel`): they end with
  `ViewModel`, have one constructor, don't depend on `Navigator`, declare the types of `state: StateFlow<...>` and
  `actions: Flow<...>`, and have `onEvent(event)` as their only public function.
- **Constructor parameters** of ViewModels and use cases are named after their types, ignoring case, nullability and
  type arguments (`noteListUiMapper: NoteListUiMapper`, `uuidProvider: UUIDProvider`), except navigation routes
  (`destination: Destination.Details`).
- **Use cases** (the server's `usecase` packages, and domain classes with an `operator fun invoke`, such as
  `RegisterUser`) have `invoke` as their only public declaration.
- **Resources and colors:** ViewModels and mappers don't import Android or Compose resources, and production code,
  previews included, uses `Color(0x...)` only in `ui/theme`.

A feature package is any package with a ViewModel, so the rules cover a new screen without listing it. The exceptions
are listed in the rules with a reason. Don't add new code to them; fix the code instead, and remove an exception once
its cause is fixed:

- `SplashViewModel` has no UI input, so the `state`, `actions` and `onEvent` rules skip it
  (`viewModelsWithoutUiInput`).
- `server/auth/VerifyToken.kt` has an `operator fun invoke` but isn't in a `usecase` package, so the use case rules
  don't cover it. It can't be tested yet: GitLive's `firebase-java-sdk`, which the server gets through `shared`, comes
  before `firebase-admin` on the classpath with its own `FirebaseAuth`.

When adding or changing a rule, break it once on purpose to see it fail, and don't repeat what ktlint or detekt check.

## Configuration And Secrets

[Configuration](README.md#configuration) in `README.md` lists every setting: the `NOTES_*` environment variables, the
client's `BASE_URL`, the local server's database, port and CORS hosts, and the app version. Add new settings there.

- Never commit credential values, populated local configuration, signing material (keystores, signing keys and their
  passwords), or machine-specific paths. `signing/debug.keystore`, whose passwords are in the build logic, and
  `signing/release.keystore` are the only exceptions: don't add or replace keystores, and never commit the release
  keystore's passwords.
- Refer to secret names only and obtain values through the project's established secure channel. Do not print secrets in
  test or build output.

## Logging

- The server logs through SLF4J and Logback (`server/src/main/resources/logback.xml`): Ktor's `CallLogging` logs every
  request (`plugins/Monitoring.kt`), and Koin logs through `slf4jLogger()`.
- The clients have no logging setup yet; debug-only network logging is planned in issue #192. Until then, inspect
  client traffic with a proxy (see Android Network Security).
- Never log tokens, credentials or the values of the `NOTES_*` variables.

## Android Network Security

- Debug builds allow cleartext traffic and trust user-installed CAs (`androidApp/src/debug/AndroidManifest.xml` +
  `androidApp/src/debug/res/xml/network_security_config.xml`, user CAs inside `<debug-overrides>` on top of system
  CAs), so the app can reach a local HTTP server and Charles Proxy, Proxyman or mitmproxy can decrypt its
  traffic. Release builds keep `android:usesCleartextTraffic="false"` and default trust, so they reject HTTP and fail
  TLS through a proxy, which is expected.
- Keep this config in the `debug` source set; never move it to `main`, and don't add certificate pinning here.

## Android Backup

- The Android app excludes all of its data from cloud backup, device-to-device transfer and cross-platform transfer to
  iOS:
  - The Firebase auth state is a credential, and credentials must never be backed up.
  - The local database (`client_database.db`) is only useful together with the auth state. Without it the user has to
    log in again, and `AuthViewModel` deletes all local notes after a successful login or registration. The uploaded
    notes then come back from the server.
  - The accepted cost is that notes that aren't uploaded yet don't move to a new device and don't come back after a
    reinstall.
- The rules are in `androidApp/src/main/res/xml`: `backup_rules.xml` for Android 11 and lower, and
  `data_extraction_rules.xml` for Android 12 and higher, with a `<cloud-backup>`, a `<device-transfer>` and a
  `<cross-platform-transfer>` section (used by Android 16 QPR2 and higher). Change all four places together.
- Exclude every domain by name: `root` doesn't cover the others, and the `device_*` domains are the device-protected
  storage. Keep every section of `data_extraction_rules.xml`, because Android can back up or transfer everything when a
  section is missing or empty.
- Don't replace the rules with `android:allowBackup="false"`: on some Android 12+ devices it doesn't stop
  device-to-device transfer.

## Style And Generated Code

- Follow `.editorconfig`: spaces, four-space indentation, a 120-character line limit, final newlines, and no trailing
  whitespace. YAML uses two-space indentation. For Kotlin it also asks for a blank line after a class header and a
  multiline class signature when a class has two or more constructor parameters. `ktlintCheck` enforces the line limit
  from `.editorconfig`; detekt's own limit (`MaxLineLength` in `quality/detekt.yml`) is looser, so don't rely on it.
- Kotlin permits trailing commas in declarations and call sites. Preserve the repository's ktlint exceptions rather
  than overriding them locally.
- Name platform-specific counterparts of shared Kotlin files `<Name>.<platform>.kt`, for example `Toast.android.kt` and
  `Toast.ios.kt` for `Toast.kt`. Do not embed the platform in the base name (`ToastAndroid.kt`).
- Keep changes focused and place code according to existing package and source-set boundaries.
- Do not edit Gradle output, generated Compose resources, or SQLDelight-generated sources. Change the source Kotlin,
  resources, or `.sq`/`.sqm` files instead.
- SQLDelight schemas: `notes.sqldelight` keeps a snapshot of every schema version (`<version>.db`) next to the `.sq`
  files, and `verifySqlDelightMigration` (part of `check`) applies the `.sqm` migrations to each snapshot and compares
  the result with the `.sq` files. SQLDelight verifies only SQLite databases, so only `shared`'s client database has
  snapshots (`shared/src/commonMain/sqldelight/databases`). To change its schema, edit the `.sq` files and add
  `<version>.sqm`, which migrates the latest snapshot's version to the next one. Then run
  `:shared:generateCommonMainClientDatabaseSchema` and commit the new snapshot. Never edit or delete a committed
  snapshot.
- The server's PostgreSQL database has no snapshots or migrations: `ServerDatabase.Schema.create` runs at startup and
  its `CREATE ... IF NOT EXISTS` statements add only missing tables and indexes. Its migration check passes without
  checking anything, so don't commit a snapshot from `:server:generateMainServerDatabaseSchema`.

## Do's And Don'ts

### Do

- ✅ Give a new screen the full MVI set: `*State`, `*Event`, `*Action`, `*ViewModel` and `*UiMapper` in its package, a
  `Destination`, a navigation entry in `AppContent.kt` and a Koin module.
- ✅ Return `Either` from code that can fail; wrap Ktor client calls in `safeNetworkCall` and queries in
  `databaseOperation`.
- ✅ Inject `AppDispatchers` and `UUIDProvider`.
- ✅ Put code in the narrowest source set, and keep Compose and other client dependencies out of `commonMain` and
  `serverMain`.
- ✅ Add dependencies to `gradle/libs.versions.toml` and build configuration to `build-logic`.
- ✅ Test new ViewModels and use cases, and reuse or extend the fakes and helpers in `test`.
- ✅ Run `./gradlew konsist:test` after changing Kotlin code, and the other checks from Build And Validation that the
  change affects.
- ✅ Update `README.md` and this file together.

### Don't

- ❌ Don't use `Dispatchers.*` directly or `GlobalScope`.
- ❌ Don't throw for expected failures; add a case to the error hierarchy instead.
- ❌ Don't navigate from a ViewModel, and don't pass a ViewModel, `Navigator` or `NavController` to a `*Screen`.
- ❌ Don't keep one-shot effects (navigation, messages) in a `*State`.
- ❌ Don't write `Color(0x...)` outside `ui/theme`.
- ❌ Don't use `kotlin.test` assertions, JUnit or MockK in `shared` tests, or keep per-module copies of fakes.
- ❌ Don't edit generated code or committed SQLDelight snapshots.
- ❌ Don't add lint findings to the baseline or suppress warnings for more than the smallest declaration.
- ❌ Don't commit credential values, populated local configuration (such as your own `BASE_URL`) or machine-specific
  paths.

## Useful Commands

- The full CI validation is in Build And Validation.
- `README.md` has the commands to install and run the apps and the server
  ([Build and Run](README.md#build-and-run)), to build, check and format the code
  ([Development Commands](README.md#development-commands)) and to change the app version
  ([Versioning](README.md#versioning)).
- To test one module or source set:

  ```sh
  ./gradlew shared:jvmTest                 # commonTest on the JVM
  ./gradlew shared:testAndroidHostTest     # commonTest and clientTest on the Android host
  ./gradlew server:test
  ./gradlew konsist:test                   # architecture and naming rules for every module
  ./gradlew :build-logic:convention:test
  ```
