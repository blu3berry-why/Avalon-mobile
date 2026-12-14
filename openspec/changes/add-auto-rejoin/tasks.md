# Tasks

Gate: `export LC_ALL=C.UTF-8; ./gradlew :core:domain:desktopTest :core:data:desktopTest :composeApp:desktopTest :androidApp:assembleDebug`
(run with the sandbox disabled, see `docs/dev-env-gotchas.md`).

## 1. Domain contract

- [x] 1.1 Add `RejoinTarget` (`Lobby(code)` / `Game(code)`) and the `RejoinRepository` interface (`remember`, `forget`, `findRejoinTarget`) to `:core:domain`; verify `:core:domain:desktopTest` compiles and passes

## 2. Data layer

- [x] 2.1 Add `ActiveLobbyStorage` (interface + `Settings`-backed implementation storing code and username) and bind one shared `Settings` in Koin for it and `TokenStorage`; verify a desktop `Preferences`-node test for save / read back / replace / clear
- [x] 2.2 Implement `RejoinRepositoryImpl` per design D4 and bind it in Koin; verify `RejoinRepositoryImplTest`: stored + not started → Lobby, stored + running → Game, stored + finished → cleared, stored + not found → cleared, player not listed → cleared, other username → cleared without a request, no internet → kept, nothing stored → null without a request, remember binds the current username
- [x] 2.3 Make `AuthRepositoryImpl.logout` clear the active lobby; verify the `AuthRepositoryImplTest` logout case asserts the stored lobby is gone

## 3. App wiring

- [x] 3.1 Extend `resolveStartDestination` with the rejoin step under a 5 s timeout (design D5) and a `Rejoin(target)` destination; verify `StartDestinationTest`: stored + running → navigates into the game / lobby, nothing stored → Home, check timing out → Home, check throwing → Home, logged out → Login without a rejoin check
- [x] 3.2 `HomeViewModel` remembers the code after a successful create / join (not on failure); verify `HomeViewModelTest` cases for create, join and failed join
- [x] 3.3 `App.kt`: one-shot navigation into the rejoin target over Home (guarded by `rememberSaveable`), `forget()` on lobby leave and game exit; Koin wiring for `HomeViewModel`; verify `:composeApp:desktopTest` (including `DesignSystemConventionsTest`) and `:androidApp:assembleDebug`

## 4. Integration

- [ ] 4.1 Run the gate with the test tasks actually executed (not UP-TO-DATE / FROM-CACHE); verify `BUILD SUCCESSFUL` and the new test cases in `build/test-results`
- [ ] 4.2 Run `openspec validate add-auto-rejoin` and confirm it passes

## Workflow follow-up

- Device check (owed): join a game on a phone, kill the app mid-game, reopen → lands in the game; finish a game, kill on the end screen, reopen → lands on Home.
- Archive the change after review and merge (owner).
