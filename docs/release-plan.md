# Release readiness plan

## Current release status

The project is an early development build, not a supported public release. Phase 4 establishes packaging and signing requirements; it does not claim that platform installers, automatic updates, or signed binaries are already available. The only currently validated target is the Fabric client build/test on Minecraft 1.21.1, Java 21, via CI. Launcher web/native CI is not equivalent to end-to-end installation, sign-in, or launch validation.

## Artifact and platform plan

- **Fabric mod:** CI builds the versioned JAR and verifies its packaged Fabric metadata. Release only the mod JAR and its SHA-256 checksum; publish the exact Minecraft, loader, Fabric API, and Java compatibility range. Do not bundle Mojang game files, libraries, assets, or user data.
- **Windows:** package a Tauri installer only after native install/upgrade/uninstall checks. Sign the installer and executable with an organization-controlled code-signing identity; protect signing keys in a managed signing service and never store certificates/private keys in GitHub source or repository artifacts.
- **macOS:** produce an appropriately signed app bundle and installer, notarize and staple the release, and test Gatekeeper behavior on a clean supported macOS installation.
- **Linux:** publish only explicitly supported package formats after clean-install/upgrade/uninstall tests. Provide SHA-256 checksums and clear dependency requirements. Signing metadata/repository policy must be defined for any package repository.
- **Updater:** no updater is enabled now. Before adding one, define a signed update manifest, key rotation/revocation procedure, HTTPS transport, anti-rollback policy, staged rollout/rollback behavior, and verification before installation. Never treat TLS alone as artifact authenticity. Test tampered, stale, interrupted, and downgrade update cases.

Platform signing credentials and release secrets belong in an approved CI signing service or protected environment, not in repository files, local logs, client configuration, or build artifacts. Use least privilege, required reviewer approval, and auditable key rotation.

## Release gate

A release candidate is blocked until all applicable items pass:

- [ ] CI is green for the exact release commit; no unreviewed dependency or generated-file changes.
- [ ] JAR metadata, version, supported game/loader/API versions, and checksums match the release notes.
- [ ] Launcher installation, Microsoft sign-in, keyring persistence/removal, and game launch have been exercised on each claimed OS with test accounts and clean profiles.
- [ ] Security review findings marked release-blocking are resolved or explicitly accepted by maintainers.
- [ ] Performance protocol in `performance-baseline.md` has a real hardware baseline before making performance claims.
- [ ] Install, update, rollback, uninstall, and data-retention behavior are documented and tested for each shipped package.
- [ ] Release notes list changes, known issues, tested configurations, and upgrade instructions.
- [ ] Artifacts are signed where applicable and accompanied by checksums; signatures verify from a clean machine.
- [ ] No credentials, game assets, private worlds, raw profiler recordings, or local build outputs are included.

## Release notes template

Use `CHANGELOG.md` for user-facing changes. Each release entry should include the exact supported versions, notable changes, fixes, known issues, installation/update instructions, and artifact checksums/signature-verification guidance. Never imply support for an untested Minecraft version or operating system.
