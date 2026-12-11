# Development setup

The repository's default target is a Tauri 2 launcher and a Fabric client for Minecraft Java 1.21.1. The launcher web UI can be built independently; native Tauri and Fabric builds require platform toolchains.

## Launcher web UI

Requirements: Node.js 22 LTS (at least 20.19) and npm 10 or newer.

```sh
cd launcher
npm ci
npm run lint
npm test
npm run build
npm run dev
```

`npm run dev` binds to `0.0.0.0:1420` for the hosted preview. The Vite allowlist accepts localhost and Arena preview hosts under `.e2b.app`. Fonts are bundled locally, so the UI does not need Google Fonts or another runtime font service. The desktop shell is started with `npm run tauri dev` after installing Rust and the operating-system prerequisites below.

## Native launcher prerequisites

Install the current stable Rust toolchain and the platform requirements documented by Tauri 2:

- **Windows:** Microsoft C++ Build Tools (MSVC) and the WebView2 runtime.
- **macOS:** Xcode Command Line Tools.
- **Ubuntu/Debian:** `build-essential curl wget file libxdo-dev libssl-dev libayatana-appindicator3-dev librsvg2-dev patchelf libwebkit2gtk-4.1-dev`.

From `launcher/`, run `npm ci` and then `npm run tauri dev`. Microsoft sign-in requires an Entra app registration that supports personal Microsoft accounts and public-client device-code flow. Copy `.env.example` to `.env`, set `VITE_MICROSOFT_CLIENT_ID` to that application's public client ID, then rebuild. Never add a client secret: the ID is public configuration. In the app registration, select an account type that includes personal Microsoft accounts and enable public-client/device-code flow. The device-code flow validates Microsoft, Xbox Live, Minecraft ownership, and the Java profile; session tokens are stored using the OS keyring. Tauri commands are kept behind a narrow Rust invoke boundary; the webview does not receive arbitrary shell or filesystem access.

## Fabric client

Requirements: JDK 21. The checked-in Gradle Wrapper pins Gradle 8.12.1 and downloads the distribution on first use.

```sh
cd client
./gradlew check
./gradlew build
```

The initial `check` suite compiles the Fabric mod and verifies its packaged metadata/entrypoint. Run the mod in a development client with `./gradlew runClient` after game dependencies have been resolved. Do not distribute Minecraft game files or user data with artifacts.

## CI

`.github/workflows/ci.yml` runs the launcher lint, unit tests, and production UI build, runs the Tauri Rust unit tests and compile check on Ubuntu, and builds/tests the Fabric JAR on Java 21, including a check that the archive contains `fabric.mod.json`. Platform packaging and signing plans are documented in `release-plan.md`; signed platform installers are not implemented.
