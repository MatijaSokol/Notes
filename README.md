# Notes

[![PR checks](https://github.com/MatijaSokol/Notes/actions/workflows/pr_checks.yml/badge.svg?branch=develop)](https://github.com/MatijaSokol/Notes/actions/workflows/pr_checks.yml?query=branch%3Adevelop)
[![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2FMatijaSokol%2FNotes%2Fdevelop%2Fgradle%2Flibs.versions.toml&query=%24.versions.kotlin&label=Kotlin&color=7F52FF&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Min SDK](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2FMatijaSokol%2FNotes%2Fdevelop%2Fgradle%2Flibs.versions.toml&query=%24.versions.minSdk&label=Min%20SDK&color=3DDC84&logo=android&logoColor=white)](gradle/libs.versions.toml)
[![Target SDK](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2FMatijaSokol%2FNotes%2Fdevelop%2Fgradle%2Flibs.versions.toml&query=%24.versions.targetSdk&label=Target%20SDK&color=3DDC84&logo=android&logoColor=white)](gradle/libs.versions.toml)

Notes is a Kotlin Multiplatform note-taking app, still in progress. One codebase targets:

- **Android**: Compose Multiplatform UI in the `androidApp` application.
- **iOS**: the same Compose UI, embedded in the SwiftUI `iosApp` host.
- **JVM server**: a Ktor backend that stores the notes in PostgreSQL.
- *JVM desktop: planned ([#162](https://github.com/MatijaSokol/Notes/issues/162)).*

Users sign in with Firebase Authentication. Notes are saved to a local database first and synced with the server,
so the apps keep working offline.

## Contents

- [Features](#features)
- [Screenshots](#screenshots)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Requirements](#requirements)
- [Build and Run](#build-and-run)
- [Configuration](#configuration)
- [Development Commands](#development-commands)
- [Gradle Configuration](#gradle-configuration)
- [GitHub Actions](#github-actions)
- [Contributing](#contributing)

## Features

- Registration and login with email and password (Firebase Authentication).
- Note list, note details, and creating, editing and deleting notes (swipe to delete).
- Offline-first storage: changes go to a local SQLDelight database and are marked as unsynced until the server
  accepts them. A sync indicator in the list retries failed uploads and deletes.
- Shared element transitions between the list and the details screen.
- Splash screen on Android while the login state is read.

## Screenshots

<table>
  <tr>
    <td align="center"><b>Login</b></td>
    <td align="center"><b>Registration</b></td>
    <td align="center"><b>Note list</b></td>
  </tr>
  <tr>
    <td align="center"><img src="previews/screenshot_login.jpg" width="240" alt="Login screen"/></td>
    <td align="center"><img src="previews/screenshot_registration.jpg" width="240" alt="Registration screen"/></td>
    <td align="center"><img src="previews/screenshot_list.jpg" width="240" alt="Note list screen"/></td>
  </tr>
  <tr>
    <td align="center"><b>Note list</b></td>
    <td align="center"><b>Note details</b></td>
    <td></td>
  </tr>
  <tr>
    <td align="center"><img src="previews/screenshot_list2.jpg" width="240" alt="Note list screen with more notes"/></td>
    <td align="center"><img src="previews/screenshot_details.jpg" width="240" alt="Note details screen"/></td>
    <td></td>
  </tr>
</table>

## Architecture

```text
androidApp/    Android application: App and MainActivity, manifest, resources, flavors, build types, signing
shared/        Kotlin Multiplatform library: models, API contract, client data/domain/UI, the Shared iOS framework
server/        Ktor/Netty backend: routes, services, use cases, Firebase token checks, PostgreSQL via SQLDelight
iosApp/        SwiftUI host app (Xcode project) that initializes Firebase and embeds the Shared framework
test/          Test-only Kotlin Multiplatform library: fakes, mocks, model builders, coroutine helpers
konsist/       Konsist tests for the architecture and naming rules of every module
quality/       detekt.yml, and the project that runs ktlint and detekt on build-logic and the root scripts
build-logic/   Gradle convention plugins (included build)
release/       version.properties, the app version
signing/       Android debug and release keystores
previews/      README screenshots
```

### Modules and Source Sets

`shared` holds almost all of the code. Its source sets follow the default Kotlin hierarchy, extended with
`clientMain` for the mobile targets and `serverMain` for the server (JVM) target, so the server never compiles
against Compose. Arrows point from the consumer to what it depends on. `test` and `konsist` are left out: they hold
only test code.

```mermaid
flowchart TD
    androidApp(["androidApp<br/>Android application"])
    iosApp(["iosApp<br/>SwiftUI host app"])
    server(["server<br/>Ktor/Netty backend"])

    subgraph shared["shared · Kotlin Multiplatform library"]
        androidMain["androidMain<br/>OkHttp engine, Android SQLite driver"]
        iosMain["iosMain<br/>Darwin engine, native SQLite driver,<br/>MainViewController"]
        clientMain["clientMain · Android + iOS<br/>Compose UI, ViewModels, repositories,<br/>Ktor client, SQLDelight ClientDatabase"]
        serverMain["serverMain · JVM<br/>server platform module"]
        commonMain["commonMain · all targets<br/>validated models, API routes and DTOs,<br/>AppDispatchers, Koin sharedModule"]

        androidMain --> clientMain
        iosMain --> clientMain
        clientMain --> commonMain
        serverMain --> commonMain
    end

    androidApp -- "android target" --> androidMain
    iosApp -- "Shared framework" --> iosMain
    server -- "jvm target" --> serverMain
```

### Layers

The clients and the server share one API contract: the type-safe Ktor routes (`V1` in
[`Routes.kt`](shared/src/commonMain/kotlin/com/matijasokol/notes/data/api/Routes.kt)) and the `@Serializable` DTOs in
`shared/src/commonMain`. Each client request carries the user's Firebase ID token, which the server verifies with the
Firebase Admin SDK.

```mermaid
flowchart LR
    subgraph client["Client · shared/clientMain"]
        screen["*Screen<br/>Compose"]
        vm["*ViewModel"]
        domain["Domain<br/>NotesRepository · UserRepository<br/>AuthProvider · RegisterUser"]
        data["Data<br/>NotesRepositoryImpl · UserRepositoryImpl<br/>FirebaseAuthProvider · NoteDao"]
        localDb[("ClientDatabase<br/>SQLDelight · SQLite")]
    end

    subgraph contract["API contract · shared/commonMain"]
        api["V1 routes · NoteDto · UserDto"]
    end

    subgraph backend["server"]
        routes["Routes<br/>noteRoutes · userRoutes"]
        services["Services<br/>NoteService · UserService"]
        useCases["Use cases<br/>CreateNote · GetUserNotes · ..."]
        serverDb[("ServerDatabase<br/>SQLDelight · PostgreSQL")]
    end

    screen -- "*Event" --> vm
    vm --> domain
    data -. implements .-> domain
    data --> localDb
    data -- "Ktor client + ID token" --> routes
    data -. uses .-> api
    routes -. uses .-> api
    routes --> services
    services --> useCases
    useCases --> serverDb
```

Fallible operations on both sides return Arrow's `Either` instead of throwing: `ClientError` on the clients,
`ServerError` on the server.

### Presentation Pattern

Each screen (`auth`, `list`, `details` in `shared/src/clientMain`) follows MVI: a stateless `*Screen` composable sends
`*Event`s to a `*ViewModel`, which exposes a `*State` built by a `*UiMapper` and one-shot `*Action`s such as navigation
or messages. The navigation entries in [`AppContent.kt`](shared/src/clientMain/kotlin/com/matijasokol/notes/AppContent.kt)
connect them; `AppContent` is the root composable of both apps.

```mermaid
flowchart LR
    subgraph appContent["AppContent.kt"]
        entry["Nav entry<br/>e.g. NavGraphBuilder.list"]
    end

    subgraph feature["Feature package, e.g. list"]
        screen["*Screen<br/>e.g. ListScreen"]
        vm["*ViewModel<br/>onEvent(event)"]
        mapper["*UiMapper<br/>builds *State,<br/>texts from Dictionary"]
        state["state: StateFlow of *State"]
        actions["actions: Flow of *Action<br/>Channel.receiveAsFlow()"]
    end

    repos["Repositories and use cases<br/>e.g. NotesRepository"]

    screen -- "*Event" --> vm
    vm -- calls --> repos
    repos -- "Either · Flow" --> vm
    vm -- "combine(...)" --> mapper
    mapper --> state
    vm -- "send(*Action)" --> actions
    state -- "collectAsStateWithLifecycle()" --> entry
    actions -- "collected in LaunchedEffect" --> entry
    entry -- "state + onEvent" --> screen
```

The rules behind these diagrams (naming, error handling, dispatchers, Koin modules, tests) are in
[AGENTS.md](AGENTS.md). The `konsist` tests enforce many of them ([Konsist Rules](AGENTS.md#konsist-rules)).

## Tech Stack

| Category             | Technology                                                                                    |
|----------------------|-----------------------------------------------------------------------------------------------|
| Language             | Kotlin Multiplatform (Android, iOS, JVM)                                                      |
| Asynchronous work    | [Coroutines](https://github.com/Kotlin/kotlinx.coroutines), [Flow](https://kotlinlang.org/docs/flow.html) |
| UI                   | [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/), Material 3, [shared element transitions](https://developer.android.com/develop/ui/compose/animation/shared-elements), Android [SplashScreen](https://developer.android.com/develop/ui/views/launch/splash-screen) |
| Navigation           | [Compose Multiplatform navigation](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-navigation-routing.html) with type-safe routes |
| Networking           | [Ktor](https://ktor.io/) client and server, Ktor Resources, [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) |
| Persistence          | [SQLDelight](https://sqldelight.github.io/sqldelight/): SQLite on the clients, PostgreSQL with HikariCP on the server |
| Authentication       | [Firebase Authentication](https://firebase.google.com/docs/auth) (GitLive SDK on the clients, Firebase Admin on the server) |
| Dependency injection | [Koin](https://insert-koin.io/)                                                               |
| Error handling       | [Arrow](https://arrow-kt.io/) `Either`                                                        |
| Testing              | kotlin-test, JUnit 6, Kotest assertions, Turbine, Mokkery, MockK, kotlinx-coroutines-test     |
| Quality              | [ktlint](https://github.com/pinterest/ktlint), [detekt](https://github.com/detekt/detekt) with Compose rules, [Konsist](https://github.com/LemonAppDev/konsist) architecture tests, Android Lint, XML format check |
| Build                | Gradle convention plugins, version catalog, type-safe project accessors                       |
| CI                   | [GitHub Actions](https://github.com/MatijaSokol/Notes/actions), Dependabot                    |

Library versions are in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Requirements

- **JDK 21.** The Gradle daemon requires it ([`gradle/gradle-daemon-jvm.properties`](gradle/gradle-daemon-jvm.properties))
  and fails if no JDK 21 is installed. Use the checked-in wrapper, `./gradlew`.
- **Android SDK** with the `Android SDK Platform 37.2` package: the app compiles against API 37 with minor API level 2.
  Minimum SDK 24, target SDK 37. Android Studio installs the SDK.
- **macOS with Xcode** for the iOS app. Gradle configures only the `iosArm64` (device) and `iosSimulatorArm64`
  targets, so the simulator needs an Apple silicon Mac.
- **For the server:** a PostgreSQL database and a service account key of the Firebase project.

## Build and Run

```bash
git clone https://github.com/MatijaSokol/Notes.git
cd Notes
```

### Android

The Firebase configuration ([`androidApp/google-services.json`](androidApp/google-services.json)) is committed for
both application IDs, so debug builds need no setup. Open the project in Android Studio and run the `androidApp`
configuration, or install a debug build from the command line:

```bash
./gradlew :androidApp:installDevDebug
```

| Flavor | Application ID              | App name    | Version name suffix |
|--------|-----------------------------|-------------|---------------------|
| `dev`  | `com.matijasokol.notes.dev` | `Notes Dev` | `-dev`              |
| `prod` | `com.matijasokol.notes`     | `Notes`     |                     |

Each flavor has a `debug` and a `release` build type. Release builds are minified and shrunk with R8 and signed with
[`signing/release.keystore`](signing). The keystore is committed, but it can't sign anything without its passwords,
which are never committed: `assembleProdRelease` reads them from the `NOTES_STORE_PASSWORD` and `NOTES_KEY_PASSWORD`
environment variables, and only the maintainer has them. Without them, use a debug build, or download a release APK
from the
[Distribute release prod APK workflow](https://github.com/MatijaSokol/Notes/actions/workflows/distribute_release_prod_apk_artifact.yml)
(or run it to build a new one).

### iOS

Open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme. A build phase runs
`./gradlew :shared:embedAndSignAppleFrameworkForXcode`, which builds the Kotlin `Shared` framework, so the first build
takes a while. The Firebase configuration (`iosApp/iosApp/GoogleService-Info.plist`) is committed. Running on a
device needs your own signing team in Xcode.

To build for the simulator from the command line, as CI does:

```bash
xcodebuild build -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'generic/platform=iOS Simulator' ARCHS=arm64 CODE_SIGNING_ALLOWED=NO
```

### Server

1. Start PostgreSQL with the settings from the `database` block of
   [`server/src/main/resources/application.yaml`](server/src/main/resources/application.yaml): `localhost:5431`,
   database `notes`, user `postgres` and an empty password. For example, with Docker:

   ```bash
   docker run --name notes-postgres -d -p 5431:5432 -e POSTGRES_DB=notes -e POSTGRES_HOST_AUTH_METHOD=trust postgres
   ```

   The server creates missing tables and indexes when it starts.

2. Download a service account key from the Firebase console (Project settings → Service accounts) and export it,
   Base64-encoded, as `NOTES_FIREBASE_CREDENTIALS`. Keep the key out of the repository.

   ```bash
   export NOTES_FIREBASE_CREDENTIALS="$(base64 < /path/to/service-account.json | tr -d '\n')"
   ```

3. Run the server. It listens on port 8888 (`ktor.deployment.port`).

   ```bash
   ./gradlew :server:run
   ```

   Add `-Pdevelopment` to run Ktor in development mode. You can also run `main` in
   [`Application.kt`](server/src/main/kotlin/com/matijasokol/notes/server/Application.kt) from IntelliJ IDEA with the
   same environment variable.

### Connecting the Apps to a Local Server

The server URL is the `BASE_URL` constant in
[`HttpClient.kt`](shared/src/clientMain/kotlin/com/matijasokol/notes/data/client/HttpClient.kt). It is empty in the
repository; set it locally and don't commit it.

- Use your machine's address on the local network, for example `http://192.168.1.10:8888`. On macOS,
  `ipconfig getifaddr en0` prints it. The Android emulator also reaches the host machine at `http://10.0.2.2:8888`.
- Android allows plain HTTP (cleartext) only in debug builds, so use a debug build with a local server. Release builds
  require HTTPS.
- Without a server, the apps run offline on their local database. Login needs a network connection, since it goes to
  Firebase. Registration also creates the user on the server, so it fails without one; log in with the test account
  instead: `test@mail.com` / `test123`. The account is public and shared, so don't use it for personal data.

### Inspecting Network Traffic

Debug builds trust user-installed CA certificates, so HTTPS traffic can be inspected with Charles Proxy, Proxyman or
mitmproxy. Install the proxy's root CA on the device or emulator, point its proxy setting at your machine, and run any
debug variant. Release builds keep Android's default trust, so they fail TLS through a proxy.

## Configuration

Never commit credential values, signing passwords or machine-specific settings such as your own `BASE_URL`.

| Setting                                        | Where                                        | Used by                     | Purpose                                                                                                   |
|------------------------------------------------|----------------------------------------------|-----------------------------|-----------------------------------------------------------------------------------------------------------|
| `NOTES_FIREBASE_CREDENTIALS`                   | Environment variable                         | Server (required)           | Base64-encoded Firebase service account key, used to verify ID tokens                                      |
| `NOTES_CORS_ALLOWED_HOSTS`                     | Environment variable                         | Server (optional)           | Overrides `cors.allowedHosts`, see below                                                                   |
| `NOTES_STORE_PASSWORD`, `NOTES_KEY_PASSWORD`   | Environment variables                        | Android release builds      | Release keystore passwords                                                                                |
| `BASE_URL`                                     | `HttpClient.kt` (source constant)            | Android and iOS apps        | Server URL                                                                                                |
| `database.*`                                   | `server/src/main/resources/application.yaml` | Server                      | PostgreSQL connection, user, password and pool size                                                       |
| `ktor.deployment.port`                         | `server/src/main/resources/application.yaml` | Server                      | Port, 8888                                                                                                |
| `cors.allowedHosts`                            | `server/src/main/resources/application.yaml` | Server                      | Hosts allowed by CORS                                                                                     |
| `release/version.properties`                   | File                                         | Android app                 | Version name and code, see [Versioning](#versioning)                                                      |

CORS allows no other hosts by default, so only same-origin requests are allowed. `NOTES_CORS_ALLOWED_HOSTS` takes a
comma-separated list of `[scheme://]host[:port]` values, e.g. `localhost:3000,https://notes.example.com`; both `http`
and `https` are allowed when the scheme is omitted.

## Development Commands

```bash
# Debug builds of both flavors
./gradlew :androidApp:assembleDebug

# Release build of the prod flavor (needs NOTES_STORE_PASSWORD and NOTES_KEY_PASSWORD)
./gradlew assembleProdRelease

# Server build, including its tests
./gradlew :server:build

# Unit tests: Android app, shared (JVM and Android host), server, Konsist and build-logic
./gradlew androidApp:test shared:jvmTest shared:testAndroidHostTest server:test konsist:test :build-logic:convention:test --continue

# Only the Konsist architecture and naming rules
./gradlew konsist:test

# Compile shared's iOS test sources (they can't be linked or run without the Xcode app)
./gradlew :shared:compileTestKotlinIosSimulatorArm64

# Static analysis: ktlint, detekt, XML format, SQLDelight migrations and Android Lint (as in CI)
./gradlew ktlintCheck detekt xmlFormatCheck verifySqlDelightMigration :androidApp:lintProdRelease --continue

# Format Kotlin sources with ktlint (review the changes before keeping them)
./gradlew ktlintFormat

# Snapshot the client database schema after adding a migration
./gradlew :shared:generateCommonMainClientDatabaseSchema
```

ktlint, detekt and the XML format check cover every module, plus `build-logic` and the root Gradle scripts through
the `quality` project. Android Lint fails on any finding; fix it instead of adding it to the baseline, which is empty
([`androidApp/lint-baseline.xml`](androidApp/lint-baseline.xml)). Kotlin compiler warnings fail the build in every
module.

### Versioning

The app version lives in [`release/version.properties`](release/version.properties) and is read by the
`notes.versioning` convention plugin. The build fails if the file or one of its values is missing or invalid. The
version name is part of the APK name, e.g. `androidApp/build/outputs/apk/prod/release/Notes-1.0.0.1-prod-release.apk`.

```bash
./gradlew printVersion       # version name and version code
./gradlew printVersionName   # version name only (used by CI)
./gradlew incrementMajor     # X+1.0.0.1
./gradlew incrementMinor     # X.Y+1.0.1
./gradlew incrementPatch     # X.Y.Z+1.1
./gradlew incrementBuild     # X.Y.Z.B+1
```

## Gradle Configuration

Module build scripts stay short: shared setup lives in convention plugins in
[`build-logic/convention`](build-logic/convention/src/main/kotlin), versions in the version catalog, and modules depend
on each other through type-safe project accessors (`projects.shared`, `projects.test`). `build-logic` is an included
build (`pluginManagement { includeBuild("build-logic") }` in [`settings.gradle.kts`](settings.gradle.kts)), and its
plugins are registered in [`build-logic/convention/build.gradle.kts`](build-logic/convention/build.gradle.kts).

```mermaid
flowchart LR
    application(["notes.android.application<br/>androidApp"]) --> versioning["notes.versioning"]
    application --> quality["notes.quality"]
    kmp(["notes.kmp.library<br/>shared, test"]) --> quality
    jvm(["notes.jvm.library<br/>server, konsist"]) --> quality
    sqldelight(["notes.sqldelight<br/>shared, server"])
    qualityProject(["quality project<br/>build-logic, root scripts"]) --> quality
```

| Plugin                      | What it applies                                                                                                                                   |
|-----------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------|
| `notes.android.application` | SDK levels, Java target and desugaring, Kotlin compiler options, the `dev`/`prod` flavors, build types and signing, lint with the baseline, the APK name, Koin and Ktor BOMs |
| `notes.kmp.library`         | The `jvm`, `android`, `iosArm64` and `iosSimulatorArm64` targets, the `clientMain`/`serverMain` hierarchy, Android SDK levels, lint, compiler options, BOMs and the `commonTest` libraries |
| `notes.jvm.library`         | Java target, compiler options, BOMs, and JUnit Jupiter with Kotest assertions and `kotlinx-coroutines-test` for tests                              |
| `notes.sqldelight`          | SQLDelight, with schema snapshots and migration verification for every database                                                                   |
| `notes.quality`             | `ktlintCheck`/`ktlintFormat` (ktlint CLI), detekt with [`quality/detekt.yml`](quality/detekt.yml) and the Compose rules, and `xmlFormatCheck`     |
| `notes.versioning`          | The [versioning](#versioning) tasks                                                                                                               |

Every Kotlin module gets the JVM target from the `java` version in the catalog, `allWarningsAsErrors`, and the
project's opt-ins. The root [`gradle.properties`](gradle.properties) enables the configuration cache, the build cache
and parallel execution, and links the iOS framework with one thread per CPU core; configuration cache problems fail
the build.

## GitHub Actions

| Workflow                                                                                         | Runs on                                           | What it does                                                                                  |
|--------------------------------------------------------------------------------------------------|---------------------------------------------------|-----------------------------------------------------------------------------------------------|
| [`pr_checks.yml`](.github/workflows/pr_checks.yml)                                                | PRs and pushes to `master`, `develop`, `release*` | Static analysis, Android, server and iOS builds, and unit and Konsist tests (see below)       |
| [`distribute_release_prod_apk_artifact.yml`](.github/workflows/distribute_release_prod_apk_artifact.yml) | Manual                                    | Builds the prod release APK with the version in its name and uploads it with its R8 mapping files |
| [`claude-code-review.yml`](.github/workflows/claude-code-review.yml)                              | PR opened or updated                              | Claude Code reviews the pull request, following `AGENTS.md`                                    |
| [`claude.yml`](.github/workflows/claude.yml)                                                      | `@claude` mention in an issue, PR comment or review | Claude Code responds to the mention                                                         |

`pr_checks.yml` runs these jobs in parallel. A new push to a pull request cancels its older run.

| Job               | Runner           | Command                                                                                                        | Artifact                  |
|-------------------|------------------|----------------------------------------------------------------------------------------------------------------|---------------------------|
| `static_analysis` | Ubuntu           | `./gradlew ktlintCheck detekt xmlFormatCheck verifySqlDelightMigration :androidApp:lintProdRelease --continue` | `static-analysis-reports` |
| `build_android`   | Ubuntu           | `./gradlew assembleProdRelease`                                                                                | –                         |
| `build_server`    | Ubuntu           | `./gradlew :server:build`                                                                                      | –                         |
| `build_ios`       | macOS            | `./gradlew :shared:compileTestKotlinIosSimulatorArm64`, then `xcodebuild` for the simulator                    | –                         |
| `unit_tests`      | Ubuntu           | `./gradlew androidApp:test shared:jvmTest shared:testAndroidHostTest server:test konsist:test :build-logic:convention:test` | `unit-test-reports`       |

`build_ios` is skipped on pushes to `develop`, because GitHub often has no free macOS runner and cancels it. If that
happens on a pull request, re-run the job before merging.

The report artifacts are uploaded even when a job fails. Every Gradle job uses the shared JDK 21 and Gradle setup in
[`.github/actions/setup-build`](.github/actions/setup-build/action.yml).

Repository secrets:

- `NOTES_STORE_PASSWORD`, `NOTES_KEY_PASSWORD`: release signing, used by `build_android` and the APK workflow.
- `CLAUDE_CODE_OAUTH_TOKEN`: both Claude workflows, which also need the [Claude GitHub App](https://github.com/apps/claude)
  installed on the repository. Fork and Dependabot pull requests don't receive secrets, so the Claude workflows skip
  them.

Dependabot proposes Gradle and GitHub Actions updates monthly, only for versions released at least 7 days earlier,
and groups Compose Multiplatform, Ktor, Koin and Kotlin updates into one pull request each.

## Contributing

The project rules for contributors and coding agents (project structure, architecture, MVI, error handling, testing,
style and validation) are in [AGENTS.md](AGENTS.md); [CLAUDE.md](CLAUDE.md) only imports it. Before opening a pull
request into `develop`, run the checks in [Development Commands](#development-commands), fill in the
[pull request template](.github/pull_request_template.md) and link the issue. When a change affects what this README
or `AGENTS.md` describes, update both in the same pull request.

In [Claude Code](https://claude.com/claude-code), `/verify`
([`.claude/skills/verify/SKILL.md`](.claude/skills/verify/SKILL.md)) runs the `pr_checks.yml` checks locally and reports
each result. It uses a debug build instead of the signed release one, and runs the iOS checks only when the change can
affect them. Because of the skill's name, Claude Code also runs it before each commit it makes, except for changes to
docs or tests, and uses it instead of its built-in `/verify`.
