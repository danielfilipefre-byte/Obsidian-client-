# Architecture and engineering decisions

**Status:** proposed baseline; revisit versions against official compatibility matrices when implementation starts.

## 1. Product boundaries

The repository has two separately built products:

1. `launcher/`: desktop shell and UI for account management, installation, version profiles, and game launch.
2. `client/`: an ordinary Fabric mod loaded by the user-selected Minecraft installation. It does not inject into other processes, tamper with server state, or replace the user's renderer.

Shared contracts should be versioned and kept small (profile metadata and configuration formats); the launcher must remain useful even when the mod is absent or disabled.

## 2. Launcher

- **UI:** React + TypeScript + Vite in Tauri 2, with a restrained Obsidian palette and accessible keyboard/focus states. Motion must respect reduced-motion settings and avoid unnecessary continuous animation.
- **Native layer:** Rust owns filesystem access, manifest resolution, downloads, process creation, and credential-store integration. The webview receives narrow typed commands rather than unrestricted filesystem or shell access.
- **Accounts:** use Microsoft's documented public-client OAuth flow and the corresponding Xbox Live, XSTS, and Minecraft Services exchange. Do not ship a client secret. Keep short-lived credentials in the OS keyring/credential vault, use refresh tokens only as required by the supported flow, redact logs, and support account removal. Any required application registration/client ID is public configuration, not a secret.
- **Install/update:** fetch version metadata from official endpoints; validate paths and sizes; download concurrently with bounded worker count and per-host limits; verify SHA-1 where the official manifest specifies SHA-1, and use stronger hashes when supplied. Write to temporary files, verify, then atomically rename. Never trust archive paths or server-provided filesystem paths.
- **Launch:** resolve a complete version/profile, validate the Java runtime and memory bounds, construct the official argument model, and spawn the JVM as a child process. Do not log auth arguments. On Windows, macOS, and Linux, test process cleanup and argument quoting separately.
- **Memory tuning:** choose conservative heap bounds from detected physical memory and profile settings. Offer collector flags only when the detected JVM supports them; do not force ZGC/Shenandoah on every machine or claim they always improve frame pacing. Preserve user overrides and report effective flags.

## 3. In-game client

- **Baseline:** Fabric Loader + Fabric API + Mixin, Java 21, targeting Minecraft Java Edition 1.21.1 initially. Loader `0.16.10`, Fabric API `0.116.6+1.21.1`, Yarn `1.21.1+build.3`, Loom `1.9.2`, and Gradle `8.12.1` are pinned in the client build files/wrapper; validate that baseline in CI before expanding support.
- **Compatibility:** add optional integrations through capability checks and documented APIs. Sodium/Iris remain responsible for world rendering. Avoid replacing their render pipeline, globally patching OpenGL, or relying on private implementation details unless a version-gated mixin is justified and tested.
- **Features:** start with HUD editor, FPS/CPS, keystrokes, armor status, toggle sprint, smooth zoom, and perspective/free-look only where game/server rules permit. User-facing toggles must be clear; feature defaults must not create competitive or server-side advantages.
- **Events:** the initial client now uses typed tick, HUD-render, and mouse events with cached subscriber arrays. Mutable event carriers are reused only on the client thread and cleared after render dispatch; listener snapshots are rebuilt only when registration changes. Keep mutation outside dispatch and avoid per-frame temporary collections.
- **Modules/HUD:** the initial module registry caches its render snapshot. FPS, CPS, keystrokes, and armor widgets draw through the supported `DrawContext` API. The editor supports drag, 8-pixel snap, widget visibility, color presets, and live preview; FPS/armor strings refresh at bounded tick intervals rather than every frame.
- **Configuration:** schema-versioned JSON is validated, clamped to safe GUI coordinates, and saved by same-directory temporary file plus atomic rename where supported. Credentials never enter mod configuration.
- **Performance boundary:** this is an allocation-conscious baseline, not a zero-allocation claim. Renderer compatibility and gameplay correctness take priority; measure before optimizing further.

## 4. Performance and verification

Performance claims require measurements on named hardware, game version, resolution, and mod set. Establish baseline and compare p50/p95/p99 frame time, allocation rate, startup time, and memory after warmup. Use a profiler (for example Java Flight Recorder or an allocation profiler) before optimizing. Avoid unbounded async work and main-thread disk/network I/O. Maintain a clean shutdown path for worker pools.

Initial quality gates: formatting, compilation, unit tests for manifest/path/hash/config logic, and a smoke test that launches a test profile without exposing tokens in logs. Add compatibility tests for each explicitly supported Minecraft/Fabric version and optional renderer integration.

## 5. Initial decisions / constraints

| Area | Decision | Rationale |
| --- | --- | --- |
| Client mod loader | Fabric | Lightweight, modern loader and Mixin ecosystem; aligns with optional Sodium/Iris use. |
| Initial MC target | 1.21.1 | A deliberately fixed baseline for first build and tests; compatibility expansion is explicit, not assumed. |
| Launcher | Tauri 2 + Rust + React/TypeScript | Native operations remain outside the webview, with a familiar UI stack and a small shell. |
| Download verification | Official manifest hashes + atomic install | Integrity checks and interruption-safe installation without inventing trust roots. |
| Rendering strategy | Integrate with existing game APIs | Lower compatibility risk than a custom OpenGL/NanoVG pipeline and renderer takeover. |
| Optimization policy | Measure first; conditional JVM flags | GC and render performance are hardware/game dependent; no universal zero-GC or instant-start guarantees. |
