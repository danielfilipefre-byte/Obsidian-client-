# Security review — Phase 4 baseline

**Review scope:** launcher Rust command boundary, Microsoft device-code flow, OS keyring, official version metadata, Tauri capabilities/CSP, and repository release practices. This is a source-level review, not a penetration test, external audit, or multi-platform integration test. Revisit before every release and after expanding download/launch/update functionality.

## Findings and disposition

| Area | Review result | Status / action |
| --- | --- | --- |
| Webview privileges | Tauri grants core defaults and only the validated URL opener; no arbitrary filesystem or shell command is exposed. CSP restricts sources and object embedding. | No release-blocking issue found in reviewed configuration; retain least privilege. |
| Microsoft sign-in | Public-client device code; no client secret in source. Device-code URL is constrained to HTTPS `microsoft.com` paths; credentials stay in Rust and are persisted in the OS keyring. | Flow and keyring have unit/source coverage, but live sign-in and platform keyring tests remain open. No refresh-token operation is implemented. |
| Network responses | TLS clients have timeouts and redirects disabled. Metadata bodies are size-bounded; auth responses are now streamed with a 1 MiB cap before JSON parsing. | Bounded response parsing covered by Rust unit test; run CI and add provider-mock integration tests before release. |
| Metadata and artifacts | Version IDs, SHA-1 fields, metadata host, artifact scheme/host, metadata size, and client-artifact size are validated. Client game binary download is not implemented. | Source-level checks exist; add path-safe installer/archive validation before any download/installation support. |
| Logging and secret exposure | Auth errors intentionally avoid response bodies and tokens; no telemetry pipeline is implemented. | Add tests that assert sensitive values never appear in logs when logging is introduced; manually test error paths before live sign-in release. |
| Packaging and updates | No public signed launcher packages or updater are implemented. | Release blocked until platform packaging, signing, update integrity, and clean-machine tests meet `release-plan.md`. |

## Remaining release-blocking work

1. Add deterministic provider-mock tests for authorization pending/slow-down/expiry/decline, entitlement/profile failures, keyring errors, account removal, and log redaction.
2. Exercise login, secure storage, and sign-out on Windows, macOS, and Linux, including behavior when a platform keyring is unavailable or locked.
3. Before implementing downloads, enforce canonical installation-root containment, reject symlink/path traversal and unsafe archive entries, cap concurrency/retries/redirects/bytes, and verify all official hashes and sizes before atomic install.
4. Before implementing launch, validate Java executable and memory bounds, resolve all trusted arguments, avoid logging authentication arguments, and test process lifecycle/argument quoting per OS.
5. Before implementing updates, define signature verification, key rotation/revocation, anti-rollback, interruption recovery, and downgrade tests.

## Threat boundary

The launcher treats webview input, network responses, manifests, and mod metadata as untrusted. The client is a normal Fabric mod and must not bypass authentication, server rules, anti-cheat, or take over another renderer/process. This review does not certify third-party dependencies, Microsoft/Mojang service behavior, operating-system keyring implementations, or the security of the developer's device.
