# Security policy and implementation checklist

## Never commit

- OAuth access/refresh, Xbox/XSTS, or Minecraft tokens; passwords; private keys; signing certificates; or machine-specific `.env` files. Only `.env.example` may be checked in.
- Game jars, libraries, assets, user worlds, logs, crash reports, or local launcher/account databases.

## Implemented in the current launcher core

- Microsoft device-code OAuth uses a public-client flow with no embedded client secret. `VITE_MICROSOFT_CLIENT_ID` is public configuration and must be an ID registered for personal Microsoft accounts/device-code flow.
- The Rust backend exchanges Microsoft credentials through Xbox Live, XSTS, and Minecraft Services, validates the Minecraft entitlement and Java profile, and returns only the account summary to the webview.
- Session material is stored through the OS keyring. The frontend never receives access/refresh tokens; sign-out removes the local keyring entry. Live login and native keyring behavior still need platform integration tests.
- Version metadata is fetched over HTTPS from the official Mojang metadata host, size-bounded, and SHA-1-checked against the official manifest. Authentication provider response bodies are streamed with a 1 MiB cap before JSON parsing. Client-artifact metadata is restricted to HTTPS `*.mojang.com` hosts. The game artifact itself is not downloaded yet.
- Tauri's webview permission set is limited to core commands plus opening the validated Microsoft device-login URL; there is no arbitrary shell or filesystem command.

## Required before download/launch support ships

- Add tested token refresh/expiry handling and account-removal tests on Windows, macOS, and Linux keyrings. Never emit secret material in logs or diagnostics.
- Normalize and constrain every install path beneath the selected game directory; reject traversal, symlink escapes, and unsafe archive entries.
- Bound download concurrency, redirects, payload sizes, retries, and cancellation. Verify every size/hash before atomic installation.
- Resolve complete official launch metadata; redact authentication arguments and validate executable paths/JVM bounds.
- Treat manifests, metadata, mod files, and UI data as untrusted input. Do not execute downloaded scripts or inject into unrelated processes.

Report security issues privately to the repository maintainer; do not publish credentials or exploit details in issue trackers.
