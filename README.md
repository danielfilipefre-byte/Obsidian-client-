# Obsidian Client

Obsidian Client is a planned Minecraft ecosystem with a desktop launcher and a Fabric in-game client. The project prioritizes a polished dark interface, predictable performance, and secure account/session handling.

> **Project status:** Phase 3 is implemented and validated by CI; Phase 4 release-readiness work is in progress. The launcher has official version-manifest inspection and a Microsoft/Xbox/Minecraft device-login flow with OS-keyring storage. The Fabric 1.21.1 client includes an event/module foundation and configurable HUD widgets/editor. Sign-in needs a public Microsoft app ID in local configuration. Full game installation/launch, real gameplay performance measurements, signed platform packages, and optional Sodium/Iris compatibility tests are not yet available. Do not use this repository to store Microsoft credentials, Minecraft assets, or proprietary game files.

## Stack

- **Launcher:** Rust + Tauri 2, React + TypeScript + Vite; Microsoft device-code sign-in through Xbox/Minecraft Services and OS-keyring session storage are implemented in the Phase 2 core.
- **In-game client:** Fabric mod for Minecraft Java Edition 1.21.1, Java 21, Java implementation, Fabric API and Mixin. Optional Sodium/Iris compatibility; no replacement renderer or invasive patches to their pipelines.
- **Build:** npm lockfile for the UI; Gradle Kotlin DSL and checked-in Gradle 8.12.1 Wrapper for the mod; Cargo/Tauri for the native shell.

See [the architecture](docs/architecture.md), [security policy](docs/security.md), [security review](docs/security-review.md), [performance protocol](docs/performance-baseline.md), [release plan](docs/release-plan.md), [development guide](docs/development.md), and [phased plan](docs/roadmap.md).

## Development prerequisites

- Node.js 22 LTS (minimum 20.19) and npm 10+
- Rust stable and the platform-specific Tauri prerequisites
- JDK 21 (the client uses its checked-in Gradle Wrapper)

The current sandbox has Node.js/npm, Git, and GitHub CLI available; Java/JDK, Gradle, Rust, and Cargo are not installed locally. The web checks pass locally, and the native Tauri/Fabric builds have now passed in GitHub Actions. CI generates `Cargo.lock` when resolving Rust dependencies, but it is not yet checked in; add it when a Rust toolchain is available in the development environment.

## Repository layout

```text
launcher/       Tauri desktop application (React UI + Rust commands)
client/         Fabric mod, Gradle Wrapper, and metadata smoke test
.github/        CI workflows
docs/           Architecture, security, development, and roadmap
```

## Security and scope

Authentication must use the supported Microsoft/Xbox/Minecraft flow for an installed public client; never embed a client secret or commit tokens. Account secrets must be stored using the operating system's credential store, and logs must redact credentials. Game libraries and assets are downloaded from official metadata and verified against published hashes. The client is a client-side QoL/visual project and must not bypass server rules, anti-cheat, or authentication.
