<picture>
  <source media="(prefers-color-scheme: dark)" srcset="app/src/main/res/drawable-nodpi/buildose_wordmark_dark.png">
  <source media="(prefers-color-scheme: light)" srcset="app/src/main/res/drawable-nodpi/buildose_wordmark_light.png">
  <img alt="Buildose" src="app/src/main/res/drawable-nodpi/buildose_wordmark_light.png" height="44">
</picture>

# Buildose Android

[![License: FSL-1.1-Apache-2.0](https://img.shields.io/badge/License-FSL--1.1--Apache--2.0-orange.svg)](LICENSE)

Native Android application for **Buildose** — an architectural and construction materials discovery, specification, and procurement marketplace built with **Jetpack Compose**, **Material 3 Expressive**, **Navigation 3**, and **Apollo Kotlin**.

---

## Features

- **Home & Discovery Launchpad** — Editorial lookbook hero, PIN/city selector, 2-level architectural trade drilldown (`Category -> childCategories`), verified brands spotlight, featured material rail, saved shortlist shortcut, and live search.
- **Material Catalog & Compare** — Debounced `productsSearch` across specifications, brands, and SKUs with sort options (`Relevance`, `Featured`, `Newest`, `Price`), `In Stock` and `Saved` filters, real SKU color swatches, technical spec chips, side-by-side Material Comparison modal, and 1-tap `+ BOQ` project pinning.
- **Product Detail (PDP)** — Shared-element hero transition, SKU-specific swipeable gallery with zoom preview, swatch & variant selector with per-SKU technical specification overrides, downloadable specification sheets, dealer coverage, persistent bookmarks, and Add-to-BOQ modal sheet.
- **Projects & BOQ Workspace** — Project overview, space-scoped documents/drawings, Bill of Quantities (BOQ) line-item quantity steppers (`+` / `-`), takeoff notes, and direct RFQ creation.
- **Quotations (RFQs) & Orders Hub** — Unified Procurement Hub with dealer quote comparison, RFQ award tracking, order approval/rejection (`SplitButtonLayout`), and site dispatch/POD tracking.
- **Security & Auth** — Doorkeeper OAuth 2.1 (Authorization Code + PKCE) via **AppAuth-Android** and **Chrome Custom Tabs**, automatic `401` token refresh via OkHttp `Authenticator`, and **DataStore + Google Tink (`AES256_GCM`)** encrypted token storage backed by Android Keystore.

---

## Tech Stack & Requirements

| Component | Details |
|---|---|
| **Application ID / Package** | `com.buildose.android` |
| **Compile / Target SDK** | Android 37 (`platforms/android-37.0`) |
| **Min SDK** | Android 24 |
| **JDK** | Java 17 |
| **Gradle / AGP** | Gradle `9.5.0` · AGP `9.1.0` |
| **Kotlin / Compose** | Kotlin `2.2.20` · Compose BOM `2026.12.00` · Material 3 Expressive |
| **Navigation** | Jetpack Navigation 3 (`androidx.navigation3`) |
| **GraphQL / Networking** | Apollo Kotlin `4.4.4` (`https://buildose.com/graphql`) · OkHttp `4.12.0` · `kotlinx.serialization` `1.7.3` · Timber `5.0.1` |
| **Auth & Security** | AppAuth `0.11.1` · AndroidX Browser (Custom Tabs) `1.8.0` · Google Tink `1.16.0` · DataStore `1.1.1` |
| **Images** | Coil `2.6.0` |

---

## Project Structure

```text
app/
├── build.gradle.kts                         # :app module config, BuildConfig URLs, Apollo setup
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── graphql/
    │   │   ├── schema/buildose.graphqls     # GraphQL SDL synced with Rails backend
    │   │   └── queries/*.graphql            # Typed GraphQL queries & mutations
    │   ├── res/
    │   │   ├── drawable-nodpi/              # Brand mark & light/dark horizontal wordmarks
    │   │   ├── font/                        # Bundled Red Hat Display & Commissioner fonts
    │   │   └── mipmap-*/                    # Adaptive & legacy Buildose launcher icons
    │   └── kotlin/com/buildose/android/
    │       ├── MainActivity.kt
    │       ├── Navigation.kt                # SharedTransitionLayout + NavDisplay
    │       ├── NavigationKeys.kt            # @Serializable NavKey routes
    │       ├── auth/                        # AppAuth + Custom Tabs OAuth 2.1 PKCE repository
    │       ├── data/                        # Catalog, Projects, RFQs, Orders, Saved & Tink Token repositories
    │       ├── di/                          # AppContainer + Coil ImageLoaderFactory
    │       ├── navigation/                  # Back-stack state & navigator
    │       └── ui/                          # home, catalog, projects, orders, rfqs, account, auth, components, theme
    ├── test/                                # Local JUnit 4 unit tests
    └── androidTest/                         # Compose UI instrumented tests
```

---

## Getting Started

### Prerequisites

- **JDK 17**
- **Android SDK** with `platforms/android-37.0`, `build-tools/37.0.0`, and `platform-tools`
- Optional: **[Android CLI](https://developer.android.com/tools/agents/android-cli)** (`android`) for terminal-first SDK setup, deployment, UI inspection, APK analysis, and Compose preview rendering

### Gradle Commands

```bash
# Generate Apollo GraphQL Kotlin models
./gradlew generateServiceApolloSources

# Build debug APK
./gradlew assembleDebug

# Run local unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Install debug APK on connected device/emulator
./gradlew installDebug

# Run instrumented UI tests (requires device/emulator)
./gradlew connectedDebugAndroidTest
```

> **Schema note:** Keep `app/src/main/graphql/schema/buildose.graphqls` aligned with the Rails backend schema, then run `./gradlew generateServiceApolloSources`.

---

## Android CLI (`android`) Workflow

This repository supports the official Google **`android` CLI** for local development, agentic workflows, and CI verification.

### Install & Initialize

```bash
# macOS (Apple Silicon)
curl -fsSL https://dl.google.com/android/cli/latest/darwin_arm64/install.sh | bash

# macOS (Intel)
curl -fsSL https://dl.google.com/android/cli/latest/darwin_x86_64/install.sh | bash

# Linux (x86-64)
curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh | bash

# Initialize Android CLI and skills
android init
```

### Common Commands for This Repo

```bash
# Check SDK path, CLI version, and connected targets
android info

# Install required SDK packages for Buildose (API 37)
android sdk install platforms/android-37.0 build-tools/37.0.0 platform-tools

# Inspect project targets and APK artifact metadata
android describe --project_dir=.

# Build, install, and launch :app on an emulator or device
android build :app
android install :app
android run :app --activity=com.buildose.android.MainActivity

# Inspect Compose @Preview functions without launching an emulator
android preview list :app
android preview render :app

# Analyze built APK size, optimization metrics, and declared permissions
android analyze app/build/outputs/apk/debug/app-debug.apk --analysis=basic,permissions

# Inspect live UI hierarchy & capture annotated screenshots from a device/emulator
android layout --pretty
android screen capture -o screen.png
```

---

## GitHub Actions CI/CD

Workflows live under [`.github/workflows/`](.github/workflows/):

1. **[`android-ci.yml`](.github/workflows/android-ci.yml)** — Runs on every push and pull request to `main` / `master` (and manual `workflow_dispatch`):
   - Sets up **JDK 17** and **Gradle** caching.
   - Installs **`android` CLI**, provisions `platforms/android-37.0` and `build-tools/37.0.0`, and verifies metadata with `android info` and `android describe`.
   - Runs `./gradlew generateServiceApolloSources`, `./gradlew testDebugUnitTest`, `./gradlew lintDebug`, and `./gradlew assembleDebug`.
   - Runs `android analyze` on the built debug APK and lists Compose previews with `android preview list :app`.
   - Uploads unit test reports, lint HTML report, and `buildose-debug-apk` artifacts.

2. **[`android-emulator.yml`](.github/workflows/android-emulator.yml)** — Runs on manual `workflow_dispatch` and weekly schedule (`Monday 03:00 UTC`):
   - Boots a headless Android emulator (`API 35`, `x86_64`) via `reactivecircus/android-emulator-runner@v2` and executes `./gradlew connectedDebugAndroidTest`, uploading connected test reports.

---

## Security

See [SECURITY.md](SECURITY.md) for private vulnerability reporting and security architecture details.

---

## License

This repository is licensed under the **Functional Source License, Version 1.1, Apache 2.0 Future License** (`FSL-1.1-Apache-2.0`). See [LICENSE](LICENSE) for full terms.

- You may view, copy, modify, and use the software for internal use, non-commercial research/education, and contributions to the project.
- Competing commercial products or services are prohibited until the Change Date (two years from each version's release date), at which point that version converts to **Apache License, Version 2.0**.
