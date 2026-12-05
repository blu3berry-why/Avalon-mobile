# CI

`.github/workflows/ci.yml` runs on every `push` and `pull_request`. Each job is one of the
work plan's verify commands, so a change should move the job that covers what it touched.

| Job | Gradle tasks | Covers |
|---|---|---|
| `test` | `:core:domain:desktopTest :core:data:desktopTest :composeApp:desktopTest` | All unit tests (common tests run on the desktop JVM target): repositories, mappers, ViewModels |
| `android` | `:androidApp:assembleDebug :androidApp:assembleRelease` | Android compile + packaging. The release variant is the one with the deny-all-cleartext network security config |
| `release` | `-Pflavor=production :androidApp:assembleRelease :androidApp:bundleRelease :composeApp:packageDistributionForCurrentOS` | Tags `v*` only, after the three gate jobs pass. Uploads the APK, AAB and Linux desktop package as an artifact. Signed when the keystore secrets exist (docs/release.md) |
| `ios-klib` | `:composeApp:compileKotlinIosArm64 :composeApp:compileKotlinIosSimulatorArm64` | iOS source sets compile to klibs on Linux. **No framework linking** — that needs a macOS runner, deliberately not paid for until `iosApp/` exists (work-plan Phase 5) |

All jobs: Ubuntu, Temurin JDK 17 (`projectJavaVersion`), `actions/setup-java` gradle cache.
On failure every job uploads `**/build/test-results/**/*.xml` as an artifact.

Which check a change should have moved:

- data layer, domain, ViewModels → `test`
- manifest, resources, network config, build-logic Android plugins, ProGuard rules → `android`
- `iosMain` code, expect/actual, anything new in `commonMain` that might not exist on Native → `ios-klib`
