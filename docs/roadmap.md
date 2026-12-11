# Implementation roadmap

This roadmap is incremental; each phase should leave the branch buildable and tested. Never check in credentials, Minecraft binaries/assets, or generated build output.

## Phase 0 — environment and repository foundation

- [x] Verify workspace read/write, Git, remote, and GitHub CLI authentication.
- [x] Confirm the active Arena branch and test a remote push with `git push --dry-run`.
- [x] Document stack, trust boundaries, security policy, and performance measurement approach.
- [x] Commit and push this repository foundation to the active branch (confirmed in this bootstrap cycle).

## Phase 1 — reproducible project setup

- [x] Scaffold Tauri 2 + React/TypeScript launcher, lint/test scripts, and a minimal Rust command boundary.
- [x] Scaffold the Fabric 1.21.1 mod with pinned dependencies, Gradle 8.12.1 wrapper, metadata, and a metadata/entrypoint smoke test.
- [x] Add CI checks for UI, Rust, and client builds; document prerequisites per OS. Native builds still require CI/toolchains and were not executable in the current sandbox.

## Phase 2 — launcher fundamentals

- [ ] Implement strict version-manifest parsing and safe path resolution.
- [ ] Implement bounded concurrent downloads, hash/size verification, retries, atomic installation, and cancellation.
- [ ] Add secure account flow and OS credential storage; test log redaction and account removal.
- [ ] Resolve official launch metadata, construct JVM arguments, validate Java/memory settings, and start/monitor a profile.
- [ ] Build accessible account/profile UI with reduced-motion support.

## Phase 3 — client foundation and features

- [ ] Add typed lifecycle/input/render events and a registration/dispatch test suite.
- [ ] Implement configuration schema/versioning and a basic module registry.
- [ ] Deliver HUD editor and FPS/CPS/keystrokes/armor widgets with settings and layout persistence.
- [ ] Add sprint, zoom, and perspective features with explicit keybinds and compatibility checks.
- [ ] Test supported Fabric API and optional Sodium/Iris combinations.

## Phase 4 — measured optimization and release readiness

- [ ] Capture reproducible baselines and profiles; prioritize measured bottlenecks.
- [ ] Test startup, frame-time percentiles, allocation rate, and memory under representative profiles.
- [ ] Add platform packaging, updater/signing plan, release notes, and security review.
- [ ] Expand game-version support only with version-specific builds and compatibility tests.
