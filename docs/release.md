# Release builds

## Flavors

`-Pflavor=<name>` picks the backend URLs baked into BuildKonfig (`BuildKonfigConventionPlugin`):

| Flavor | Game API | Auth API |
|---|---|---|
| `dev` (default) | `http://localhost:48080/` | `http://localhost:5000/` |
| `staging` | placeholder — same as dev, no staging deployment exists yet | |
| `production` | `https://avalon.blu3berry.com/` | `https://avalon.blu3berry.com/` (Traefik routes `/login`, `/register`) |

The release network security config denies cleartext, so only `production` works in a release
build on a real device. `dev` release builds assemble but cannot reach a server.

## Signing

The release variant signs itself when all four values are available, from the first source found:

1. `keystore.properties` at the repo root (git-ignored):
   ```properties
   storeFile=release.jks          # relative to the repo root, or absolute
   storePassword=…
   keyAlias=…
   keyPassword=…
   ```
2. Environment variables `AVALON_KEYSTORE_FILE`, `AVALON_KEYSTORE_PASSWORD`, `AVALON_KEY_ALIAS`,
   `AVALON_KEY_PASSWORD` (what CI uses).

Otherwise the release builds **unsigned** (`app-release-unsigned.apk`) — fine for checking that it
assembles, not installable on a phone. Never commit a keystore or its passwords; `*.jks`,
`*.keystore` and `keystore.properties` are git-ignored.

CI (`release` job) needs these repository secrets: `ANDROID_KEYSTORE_BASE64` (`base64 -w0 release.jks`),
`AVALON_KEYSTORE_PASSWORD`, `AVALON_KEY_ALIAS`, `AVALON_KEY_PASSWORD`.

## Cutting a release

1. Bump `projectVersionName` / `projectVersionCode` (scheme in `CHANGELOG.md`) and move the
   `[Unreleased]` notes under the new version.
2. Tag `v<versionName>` and push the tag. CI's `release` job builds
   `-Pflavor=production :androidApp:assembleRelease :androidApp:bundleRelease
   :composeApp:packageDistributionForCurrentOS` and uploads the artifacts.

Locally:

```bash
./gradlew -Pflavor=production :androidApp:assembleRelease   # APK: androidApp/build/outputs/apk/release/
./gradlew -Pflavor=production :androidApp:bundleRelease     # AAB: androidApp/build/outputs/bundle/release/
./gradlew :composeApp:packageDistributionForCurrentOS        # desktop: composeApp/build/compose/binaries/
```

## R8

Release is minified (`isMinifyEnabled = true`) with `androidApp/proguard-rules.pro`. The classic
failure is a build that assembles but crashes or gets empty bodies on the first request, because
R8 stripped a serializer. After touching the rules or adding a DTO library, install the minified
release on a device and log in against production; assembling is not evidence.
