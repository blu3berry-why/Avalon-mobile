# Tasks

## 1. Contract and data layer

- [ ] 1.1 Add `POST /guest` (operationId `guestLogin`), `GuestRequest` and optional `guest` on `TokenResponse` to `core/data/openapi/forwardauth-api.yaml`; verify `./gradlew :core:data:kmpgenGenerateAll` generates `DefaultApi.guestLogin`
- [ ] 1.2 Add `isGuest`/`saveGuest` to `TokenStorage`, `SecureSettingsTokenStorage` and `InMemoryTokenStorage`; `clear()` resets it; verify with a `SecureSettingsTokenStorageTest` case
- [ ] 1.3 Add `guestLogin(nickname)` and `isGuest()` to `AuthRepository` and implement them in `AuthRepositoryImpl` (login writes guest = false); verify with `AuthRepositoryImplTest` cases (guest persists token/username/flag, 400 → BAD_REQUEST with nothing stored, login after guest is not a guest, logout clears the flag)

## 2. Login screen

- [ ] 2.1 Add the client nickname rule (`GuestNickname.kt`) mirroring the server's, and its message constant; verify with unit tests (accents, digits, `_`/`-`/space, trim, 20/21 chars, `#`, emoji, empty)
- [ ] 2.2 Add the guest path to `LoginViewModel` (nickname field, `canPlayAsGuest`, submit guard, `guestError`) and `LoginScreen` (field, hint, button, error message); verify with `AuthViewModelsTest` cases: valid nickname logs in, invalid nickname makes no request, server 400 shows the server message

## 3. Guest limits

- [ ] 3.1 Hide the Profile entry on Home for a guest session (`HomeViewModel` reads `isGuest()`); grep confirms Profile is the only `UserRepository` consumer; verify with `HomeViewModelTest` cases for guest and account

## 4. Integration

- [ ] 4.1 Gate: `./gradlew :core:domain:desktopTest :core:data:desktopTest :composeApp:desktopTest :androidApp:assembleDebug --rerun-tasks` passes
