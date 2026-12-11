# Obsidian Client

Obsidian Client is a planned Minecraft ecosystem with a desktop launcher and a Fabric in-game client. The project prioritizes a polished dark interface, predictable performance, and secure account/session handling.

> **Project status:** repository foundation and architecture planning. No launcher or game client is implemented yet. Do not use this repository to store Microsoft credentials, Minecraft assets, or proprietary game files.

## Proposed stack

- **Launcher:** Rust + Tauri 2, React + TypeScript + Vite; OS-backed secret storage; official Microsoft/Xbox/Minecraft authentication and game metadata services.
- **In-game client:** Fabric mod for Minecraft Java Edition 1.21.1, Java 21, Kotlin-free Java implementation, Fabric API and Mixin. Optional Sodium/Iris compatibility; no replacement renderer or invasive patches to their pipelines.
- **Build:** Gradle Kotlin DSL for the mod; npm for the UI; Cargo/Tauri for the native shell. Toolchain versions will be pinned as implementation begins.

See [the architecture and security decisions](docs/architecture.md) and [the phased plan](docs/roadmap.md).

## Development prerequisites (planned)

- Node.js LTS and npm
- Rust stable with the platform's Tauri prerequisites
- JDK 21
- Gradle wrapper (to be checked in with the client build)

The current sandbox has Node.js/npm, Git, and GitHub CLI available. Java, Gradle, Rust, and Cargo were not installed during the initial environment check.

## Repository layout (target)

```text
launcher/       Tauri desktop application (React UI + Rust commands)
client/         Fabric mod (Java, Mixin, HUD and feature modules)
docs/           Architecture, security, build, and contribution notes
```

## Security and scope

Authentication must use the supported Microsoft/Xbox/Minecraft flow for an installed public client; never embed a client secret or commit tokens. Account secrets must be stored using the operating system's credential store, and logs must redact credentials. Game libraries and assets are downloaded from official metadata and verified against published hashes. The client is a client-side QoL/visual project and must not bypass server rules, anti-cheat, or authentication.
