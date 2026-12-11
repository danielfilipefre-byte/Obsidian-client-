# Obsidian Client

Obsidian Client is a planned Minecraft ecosystem with a desktop launcher and a Fabric in-game client. The project prioritizes a polished dark interface, predictable performance, and secure account/session handling.

> **Project status:** Phase 2 is in progress. The launcher now has official version-manifest inspection and a Microsoft/Xbox/Minecraft device-login flow with OS-keyring storage. Sign-in needs a public Microsoft app ID in local configuration. Full game installation/launch and in-game modules are not implemented yet. Do not use this repository to store Microsoft credentials, Minecraft assets, or proprietary game files.

## Stack

- **Launcher:** Rust + Tauri 2, React + TypeScript + Vite; OS-backed secret storage and official Microsoft/Xbox/Minecraft services are planned.
- **In-game client:** Fabric mod for Minecraft Java Edition 1.21.1, Java 21, Java implementation, Fabric API and Mixin. Optional Sodium/Iris compatibility; no replacement renderer or invasive patches to their pipelines.
- **Build:** npm lockfile for the UI; Gradle Kotlin DSL and checked-in Gradle 8.12.1 Wrapper for the mod; Cargo/Tauri for the native shell.

See [the architecture](docs/architecture.md), [security policy](docs/security.md), [development guide](docs/development.md), and [phased plan](docs/roadmap.md).

## Development prerequisites

- Node.js 22 LTS (minimum 20.19) and npm 10+
- Rust stable and the platform-specific Tauri prerequisites
- JDK 21 (the client uses its checked-in Gradle Wrapper)

The current sandbox has Node.js/npm, Git, and GitHub CLI available. Java/JDK, Gradle, Rust, and Cargo were not installed during the environment check. The web UI builds and tests locally; native Tauri and Fabric compilation are configured in CI but have not yet been run in this sandbox. The Cargo lockfile should be generated and committed after the first successful Rust build.

## Repository layout

```text
launcher/       Tauri desktop application (React UI + Rust commands)
client/         Fabric mod, Gradle Wrapper, and metadata smoke test
.github/        CI workflows
docs/           Architecture, security, development, and roadmap
```

## Security and scope

Authentication must use the supported Microsoft/Xbox/Minecraft flow for an installed public client; never embed a client secret or commit tokens. Account secrets must be stored using the operating system's credential store, and logs must redact credentials. Game libraries and assets are downloaded from official metadata and verified against published hashes. The client is a client-side QoL/visual project and must not bypass server rules, anti-cheat, or authentication.
