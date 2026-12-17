# Proposal

## Why

Board decision #33 (`openspec/changes/ship-friends-build/design.md`): keep register/login, and
add a guest login with a nickname only, so friends can join a table without creating an
account. The auth service (ForwardAuth) gains `POST /guest` in the deploy repo's
`add-guest-login` change; this change is the app side.

## What Changes

- The ForwardAuth contract in `core/data/openapi/forwardauth-api.yaml` gains `POST /guest`
  (operationId `guestLogin`), a `GuestRequest` schema and an optional `guest` flag on the token
  response. The client is regenerated.
- The login screen gets a "Play as guest" path: one nickname field and a button. The nickname is
  checked on the device with the server's rule, so an invalid one never makes a request. If the
  server still answers 400, its message is shown.
- A guest session is stored like a login session (token + username) plus a "guest" flag, which
  logout clears.
- A guest has no stored user on the server, so the Profile entry (the only screen that fetches
  `/user/{username}`) is hidden for a guest session.
- Rejoin is unchanged: a guest who reopens the app within the token's 24 h rejoins as the same
  player.

## Capabilities

### New Capabilities
- `guest-login`: starting a session with a nickname only, how a guest session is stored and
  ended, and which account-only features a guest does not see.

### Modified Capabilities
(none)

## Impact

- `core/data/openapi/forwardauth-api.yaml` and the generated `auth` client.
- `:core:domain`: `AuthRepository` gains `guestLogin(nickname)` and `isGuest()`.
- `:core:data`: `AuthRepositoryImpl`, `TokenStorage` (+ `SecureSettingsTokenStorage`, test
  double) gain the guest flag.
- `:composeApp`: login screen + `LoginViewModel` (guest path, client-side nickname rule), Home
  hides Profile for a guest (`HomeViewModel` reads the session kind).
- Depends on the deploy repo's ForwardAuth `/guest` being deployed; nothing else on the server.
