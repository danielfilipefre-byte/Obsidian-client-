# Security policy and implementation checklist

## Never commit

- OAuth access, refresh, Xbox/XSTS, or Minecraft tokens; passwords; private keys; signing certificates; or machine-specific `.env` files.
- Game jars, libraries, assets, user worlds, logs, crash reports, or local launcher/account databases.

## Required safeguards before account support ships

- Use the registered Microsoft public-client flow and least-privilege scopes; no embedded client secret.
- Keep credentials in the OS credential store, never in browser local storage, plain configuration, command logs, crash reports, or analytics.
- Redact secrets from diagnostic output and minimize token lifetime/exposure. Make logout revoke/clear local credentials where the service supports it.
- Use HTTPS to documented service endpoints; verify downloaded content according to official metadata. Bound redirects, size, concurrency, and retry behavior.
- Normalize and constrain every install path beneath the chosen game directory; reject traversal, symlink escapes, and unsafe archive entries.
- Apply Tauri capability allowlists and a strict command boundary; do not expose arbitrary shell execution to the web UI.
- Treat manifests, metadata, mod files, and UI data as untrusted input. Do not execute downloaded scripts or inject into unrelated processes.

Report security issues privately to the repository maintainer; do not publish credentials or exploit details in issue trackers.
