# EasyPay

An Android wallet demo built with **Jetpack Compose** and **Material 3**. See [DESIGN.md](DESIGN.md) for the visual system based on Home.

## Features

- **Onboarding** — animated welcome flow with step indicator
- **Authentication** — email/password login and multi-step registration with password strength meter
- **Home** — balance visibility toggle, dotted shortcut grid, and promotions
- **Send Money** — decimal amount entry and transfer confirmation
- **Transaction Details** — receipt bottom sheet with a signed amount, avatar or initials, status, fee, and reference
- **Notifications** — grouped by date and category, with receipts that open Transaction Details
- **Profile** — user info, logout with confirmation

## Architecture

- **UI** uses Jetpack Compose and Navigation Compose. Each feature package contains its screens,
  ViewModels, and UI contracts.
- **State** flows from screen ViewModels to composables. Screens send events back to their
  ViewModels.
- **DI**: Hilt (`@HiltViewModel`, `@Inject`)
- **Networking**: Retrofit + OkHttp + Kotlinx Serialization
- **Auth**: better-auth session token (opaque, 7-day, auto-extended) stored via AndroidX Security Crypto
- **Mock data**: JSON assets loaded when offline review opens in Debug.

## Configuration

Production endpoints are wired in via two build-time values:

- `BASE_URL` — `data/api/ApiProvider.kt`, `https://easypay-backend-production-9162.up.railway.app/api/`. Single Kotlin constant; both debug and release hit the same backend.
- `GLITCH_HOST` — `app/build.gradle.kts`. Demo and Release use `https://glitch.sethyrung.com`. Debug
  uses `http://10.0.2.2:3000`.

Cleartext is whitelisted only for `10.0.2.2` / `localhost` / `127.0.0.1` in `res/xml/network_security_config.xml`; production traffic is HTTPS.

## Build

```bash
./gradlew app:build              # assemble + unit tests
./gradlew app:testDebugUnitTest  # unit tests only
./gradlew app:lint               # lint
./gradlew app:installDebug       # install to device/emulator
```

### Offline Home review

Run `./gradlew app:installDebug` and choose **Use offline account** on the EasyPay sign-in screen.
Home uses a seeded wallet that works offline. **Messages** → **Reset offline wallet** restores the
starting balance and activity. **Settings** → **Log out** returns to sign-in. **Mini Apps** opens
the app directory. Select **Glitch Store** to open the hosted store, which requires internet access.

## Design System

The app uses a custom design token system (`com.sethy.easypay.design`) built on top of Material 3:
- Warm neutral canvas (`#f6f3f2`), raspberry primary (`#aa2340`), and dark plum surfaces (`#251c2c`)
- Geist for controls and body text, with Geist Pixel Circle for Wallet headings and its balance
- M3 wrappers for all standard components, custom composables for design gaps

## Key Files

| Path              | Purpose                                                             |
|-------------------|---------------------------------------------------------------------|
| `design/`         | Design tokens, theme, M3 wrappers, custom composables               |
| `data/`           | Models, DTOs, source abstraction, repositories                      |
| `domain/usecase/` | Business logic use cases                                            |
| `di/`             | Hilt modules                                                        |
| `navigation/`     | Route definitions, NavGraph, AuthGate                               |
| `ui/<feature>/`   | Screens, ViewModels, UI contracts, and feature-specific composables |
| `ui/components/`  | Shared wallet composables                                           |
