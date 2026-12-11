# Changelog

User-facing changes are recorded here. This repository is still in development; these entries do not denote a supported public release.

## Unreleased

- Added a Fabric 1.21.1 client foundation with typed events, a cached module registry, versioned HUD configuration, and a HUD editor with FPS, CPS, keystrokes, and armor widgets.
- Added launcher Microsoft device-code sign-in and OS-keyring session storage, plus official version-manifest inspection. Full game installation and launch are not yet implemented.
- Bounded authentication-provider response bodies to 1 MiB before JSON parsing and added a size-limit unit test.
- Added a reproducible performance-profiling protocol and platform release/signing plan. No gameplay performance baseline or signed installer is published yet.
- CI now builds the Fabric distributable JAR and checks for packaged Fabric metadata.
- Known limitations: live sign-in/keyring behavior has not been tested on all supported OSes; token refresh, game downloads/installation/launch, updater, signed platform packages, and Sodium/Iris compatibility validation remain future work.
