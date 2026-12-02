# EasyPay

Single-module Android wallet demo (`:app`, `com.sethy.easypay`) using Kotlin, Jetpack Compose, and Hilt.

## Working in this repo

- Keep responses concise and lead with the result.
- Before the first edit to a file each turn, read only the target lines. Treat the current file as authoritative and preserve user changes and adjacent code.
- Use clear names. Add comments only for non-obvious constraints or reasoning. Link the issue for workarounds and edit comments only where you change code.
- Keep commit messages free of author trailers, including `Co-authored-by` and `Signed-off-by`. Keep `AGENTS.md` tracked even though it is ignored.

## Build and test

Set `sdk.dir` in the ignored `local.properties` to your Android SDK. See `app/build.gradle.kts` for
SDK levels and check dependency requirements before lowering the minimum.

```sh
./gradlew app:build
./gradlew app:lint
./gradlew app:installDebug
./gradlew app:testDebugUnitTest
./gradlew app:testDebugUnitTest --tests '*AuthViewModelTest.login_*'
```

- Put dependency versions and aliases in `gradle/libs.versions.toml`. Use existing plugin aliases and the Compose BOM. The serialization plugin version is pinned in `app/build.gradle.kts`.
- Keep JVM tests in `app/src/test/java/` independent of devices and live services. Use JUnit 4, `runTest`, Turbine, and Mockito-Kotlin. Name test methods in snake_case and mock ViewModel dependencies.
- For tests that launch work in `viewModelScope`, install a test main dispatcher in `@Before` and reset it in `@After`. See `ProfileViewModelTest` and `AppSessionViewModelTest`.
- In `BaseRepository` tests that collect session expiry, launch the collector and call `advanceUntilIdle()` before invoking the repository. The notifier has zero replay, so the collector must already be subscribed.

## Where to work

- **UI** lives in `ui/<feature>/` alongside ViewModels and UI contracts. Name entry files
  `*Screen.kt`, `*Dialog.kt`, or `*Sheet.kt` according to how they open. Keep shared wallet
  composables in `ui/components/`. Scope `hiltViewModel()` to feature entry points. Mirror feature
  packages under `app/src/test/java/`.
- **Navigation** starts at `MainActivity.kt`, then `navigation/AuthGate.kt` and
  `navigation/EasyPayNavGraph.kt`. Onboarding, Login, Sign up, and Home are regular screens.
  Open flows from Home as full-screen dialogs or bottom sheets.
- **Networking** uses Retrofit, OkHttp, and Kotlinx Serialization. Inject APIs through `di/NetworkModule.kt`.
- **Backend configuration** lives in `app/build.gradle.kts`. Debug uses `10.0.2.2` for the API and
  store. `di/DataSourceModule.kt` selects mock wallet data during offline review. Review profile
  fixtures live in `app/src/debug/assets/data/`. Local cleartext exceptions live in
  `app/src/main/res/xml/network_security_config.xml`.
- **Store and WebView bridge** start in `ui/bridge/BridgeStoreDialog.kt` and
  `bridge/StoreEntryBridge.kt`. Check `bridge/BridgeContract.kt`, `bridge/BridgeController.kt`, and
  the tests under `app/src/test/java/com/sethy/easypay/bridge/` when changing bridge messages or
  payment callbacks.

## Auth and session

- Better Auth issues a single opaque session token. Persist it only through `data/local/AuthTokenManager.kt`, backed by `EncryptedSharedPreferences`. Never log tokens, passwords, or session cookies or include real credentials in fixtures. Keep passwords in form state only and clear them after submission.
- `data/api/AuthInterceptor.kt` skips bearer injection for email sign-in and sign-up. It adds the stored token, when available, to other requests, including sign-out and get-session.
- On startup, `navigation/AppSessionViewModel.kt` calls `AuthRepository.refreshSession()`, which probes `GET auth/get-session` with the existing session. The backend owns session renewal.
- During a session, `BaseRepository.safeApiCall` signals an `UNAUTHORIZED` response envelope through `AuthSessionNotifier`. Both a failed startup probe and that signal clear the token and mark the app unauthenticated. `AuthGate` then handles routing.
