# Changelog

## Versioning

Semver `MAJOR.MINOR.PATCH` for `versionName` (and the desktop package version), with the
Android `versionCode` derived from it:

    versionCode = MAJOR * 10000 + MINOR * 100 + PATCH        (0.1.0 → 100, 1.2.3 → 10203)

Both live in `gradle/libs.versions.toml` (`projectVersionName`, `projectVersionCode`); bump them
together. MINOR and PATCH must stay below 100 for the codes to stay ordered. A release is cut by
pushing a `v<versionName>` tag, which runs the CI `release` job (`docs/release.md`).

## [Unreleased]

### Added
- Play as a guest with a nickname from the login screen; Profile is hidden for guest sessions.

## [0.1.0]

First versioned build: the Kotlin Multiplatform rewrite (Android, desktop; iOS compiles only).

### Added
- CI green-build gate: unit tests, Android debug + release, iOS klib compile (`docs/ci.md`).
- `production` flavor (`-Pflavor=production`) pointing at `https://avalon.blu3berry.com/`.
- Release signing from `keystore.properties` or `AVALON_KEYSTORE_*` env vars; unsigned fallback.
- R8 minification for the release build, with `androidApp/proguard-rules.pro`.
- Tag-triggered CI job that builds the release APK, AAB and desktop package.

### Fixed
- `-Pflavor=staging` was silently ignored (BuildKonfig named configs only read
  `buildkonfig.flavor`), so every flavor shipped the dev URLs.

### Changed
- Auth contract: an invalid, expired or missing token is now `401` (was `403`), matching backend
  change `deploy-auth-gateway-k3s`; the client already treats 401 as session expiry.
