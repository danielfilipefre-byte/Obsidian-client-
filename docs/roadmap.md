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
- [x] Add CI checks for UI, Rust, and client builds; document prerequisites per OS. Verified by GitHub Actions run `48683738592` after repairing the icon asset and Gradle repository configuration.

## Phase 2 — launcher fundamentals

- [x] Fetch the official version manifest, bound response size, validate IDs and official metadata hosts, and SHA-1-check version metadata.
- [ ] Resolve install paths safely and implement bounded artifact downloads, retries, SHA-1/size checks, atomic installation, and cancellation.
- [x] Implement Microsoft device-code OAuth, Xbox/Minecraft token exchange, entitlement/profile validation, account removal, and OS-keyring persistence. Live sign-in still requires a registered public client ID and platform keyring integration tests.
- [ ] Add token refresh and integration coverage for log redaction, keyring failures, entitlement failures, and account removal.
- [ ] Resolve all official launch metadata, construct JVM arguments, validate Java/memory settings, and start/monitor a profile.
- [x] Add account/profile UI with reduced-motion support; login is gated until a public client ID is configured.

## Phase 3 — client foundation and features

- [x] Add typed tick/input/render events and a registration/dispatch test suite; verified by CI run `48687553090`.
- [x] Implement versioned HUD configuration, validation/atomic persistence, and a cached module registry.
- [x] Deliver a drag/snap HUD editor and FPS/CPS/keystrokes/armor widgets with color settings and layout persistence.
- [ ] Add sprint, zoom, and perspective features with explicit keybinds and compatibility checks.
- [ ] Test supported Fabric API and optional Sodium/Iris combinations.

## Phase 4 — measured optimization and release readiness

- [ ] Capture actual reproducible gameplay baselines and profiles; no measurements are published yet because no game runtime/profile is available in CI or this sandbox.
- [ ] Test startup, frame-time percentiles, allocation rate, and memory under representative profiles; use the procedure in `performance-baseline.md`.
- [x] Add platform packaging/updater/signing plan, release notes, and source-level security review (`release-plan.md`, `CHANGELOG.md`, `security-review.md`). Actual installers, updater, and cross-platform integration testing remain blocked future work.
- [x] Bound and unit-test authentication response parsing at 1 MiB as a security-review hardening.
- [ ] Expand game-version support only with version-specific builds and compatibility tests; current target remains 1.21.1.
