# Project info

Notes is in progress KMP application which targets are:
* Android
* iOS
* JVM (server)
* *JVM (desktop) - plan for the future*

# Tech stack & Open-source libraries
- Static analysis ([Ktlint](https://github.com/pinterest/ktlint) and [Detekt](https://github.com/detekt/detekt))
- CI/CD: [GitHub Actions](https://github.com/MatijaSokol/Notes/actions)
- [Arrow](https://arrow-kt.io/) for error handling
- [Firebase](https://firebase.google.com/docs/auth) for authentication
- [SQLDelight](https://sqldelight.github.io/sqldelight/2.0.2/): Typesafe Kotlin APIs for SQL database
- [Coroutines](https://github.com/Kotlin/kotlinx.coroutines) + [Flow](https://kotlinlang.org/docs/flow.html) for asynchronous
- [Koin](https://insert-koin.io/) for dependency injection
- [Ktor](https://ktor.io/) for networking (server + client)
- [Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization) for data serialization

## Client (Android & iOS)
- Minimum SDK level 24 (Android)
- [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/) for building shared UI
- [Multiplatform Navigation](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-navigation-routing.html)
- [Shared Element Transition](https://developer.android.com/develop/ui/compose/animation/shared-elements)
- [Splash Screen](https://developer.android.com/develop/ui/views/launch/splash-screen)

## How to run
- Android - Find generated .apk file through [workflow](https://github.com/MatijaSokol/Notes/actions/workflows/distribute_release_prod_apk_artifact.yml) or trigger it to create new .apk
- iOS - Open project in Xcode and run it
- Server - Open project in IntelliJ IDEA and run it locally
  - Firebase credentials (retrieved from Firebase console) needs to be set up as environment variable `NOTES_FIREBASE_CREDENTIALS`
  - For client apps to communicate with server, `BASE_URL` should be configured correctly
    - For local server, `BASE_URL` should be in format `http://192.xxx.xxx.xx:[port]` (on macOS can be found via `ifconfig | grep 192`)
    - On Android, HTTP (cleartext) is allowed only in debug builds, so use a debug build with a local server; release builds require HTTPS
  - Hosts allowed by CORS are listed under `cors.allowedHosts` in `server/src/main/resources/application.yaml` (none by default, only same-origin requests are allowed)
    - Can be overridden with environment variable `NOTES_CORS_ALLOWED_HOSTS`, a comma-separated list of `[scheme://]host[:port]` values, e.g. `localhost:3000,https://notes.example.com` (both `http` and `https` are allowed when scheme is omitted)
- Client app could be run without server in offline mode, only login should be done online
  - Test credentials: `test@mail.com`/`test123`

## Inspecting network traffic
Debug builds trust user-installed CA certificates, so HTTPS traffic can be inspected with Charles Proxy, Proxyman or
mitmproxy. Install the proxy's root CA on the device or emulator, point its proxy setting at your machine, and run any
debug variant. Release builds keep Android's default trust, so they fail TLS through a proxy.

## Claude Code workflows
- [Claude Code review](.github/workflows/claude-code-review.yml) reviews pull requests when they are opened or updated, following `AGENTS.md`
- [Claude Code](.github/workflows/claude.yml) responds when `@claude` is mentioned in issues, PR comments or reviews
- Both workflows need the `CLAUDE_CODE_OAUTH_TOKEN` repository secret (Settings → Secrets and variables → Actions)
  and the [Claude GitHub App](https://github.com/apps/claude) installed on the repository
- Fork and Dependabot pull requests are skipped, since they don't receive secrets

## Known issues
- iOS - Incorrect splash icon size
- iOS - Note update not working

## Screenshots
<table>
   <tr>
       <td> <img src="previews/screenshot_login.jpg" alt="1"> </td>
       <td> <img src="previews/screenshot_registration.jpg" alt="1"> </td>
   </tr> 
   <tr>
       <td> <img src="previews/screenshot_list.jpg" alt="1"> </td>
       <td> <img src="previews/screenshot_list2.jpg" alt="1"> </td>
   </tr> 
   <tr>
       <td> <img src="previews/screenshot_details.jpg" alt="1"> </td>
   </tr> 
</table>