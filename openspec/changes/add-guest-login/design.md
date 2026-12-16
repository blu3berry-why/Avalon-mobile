# Design

## Decisions from the board

- Decision: Mindkettő: vendég belépés is ("A vendégbelépés az szerintem sokat könnyít a dolgon") — Matyi, 2026-12-05, project-board #33

## Contract

`POST /guest` on the auth service, JSON `{"nickname": "<string>"}`. Nickname trimmed, 1–20
characters, each a Unicode letter or digit, a space, `_` or `-`. 200 response:
`{"username": "<nickname>#<4 digits>", "token": "<jwt, 24 h>", "guest": true}`. 400 on an
invalid nickname. The token works on every game route exactly like a login token.

### As shipped by the server session (deploy repo, `add-guest-login`, commit `5413683`)

Refinements reported by the ForwardAuth side, which the client follows:

- The server trims (`str.strip()`), then NFC-normalises, then counts code points.
- "Letter" = Python `isalpha()` (Unicode categories L*), "digit" = `isdecimal()` (Nd). "Space"
  is U+0020 only.
- The 400 body is `{"message": "nickname must be 1-20 letters, digits, spaces, _ or -"}`.
- `/register` now rejects a username containing `#` with 400
  `{"message": "username must not contain #"}`, so a guest name can never collide with an
  account name.

## Context

Auth goes through `AuthRepository` (domain) → `AuthRepositoryImpl` (data), which calls the
kmpgen-generated ForwardAuth client and persists the token and username in `TokenStorage`.
Errors cross the data layer as `DataError.Network` enums (`EitherToResult.kt`); response bodies
of failed calls are not carried. `Result`/`DataError` are mirrored infra (CLAUDE.md) and are not
changed here. Profile is the only `UserRepository` consumer and is reachable only from Home.

## Goals / Non-Goals

**Goals:**
- A guest can start a session from the login screen with one field.
- The client never sends a nickname the server would reject (in the common case).
- Guest sessions never hit `/user/{username}`.

**Non-Goals:**
- Guest rejoin after the 24 h token expires (needs a server-side nickname → player mapping).
- Upgrading a guest to an account.
- Client-side check for `#` on the register screen (the server now rejects it; the message shown
  is the generic one).

## Decisions

- **Session kind lives in `TokenStorage` as an `isGuest` flag**, written by `guestLogin` and
  cleared by `clear()`. `login` writes `false` explicitly, so a stale flag can never survive an
  account login. Alternative — decode the JWT's `guest` claim on the device — rejected: it adds a
  JWT parser for one boolean the response already gives us.
- **`AuthRepository.isGuest()`** exposes it to the UI. Home asks it once on creation and shows
  Profile only when it is false (default hidden until known, so a guest never sees it flash).
  Alternative — keep Profile and show the username without a fetch — rejected by the task: less
  code, nothing to show.
- **Client nickname rule in common Kotlin**: `trim()`, 1–20 chars, each `Char.isLetter()`
  (categories Lu/Ll/Lt/Lm/Lo, same as `isalpha`) or `Char.isDigit()` (Nd only, same as
  `isdecimal`) or `' '`, `'_'`, `'-'`. No NFC step: common Kotlin has no normaliser, and phone
  keyboards produce precomposed accents. The client is therefore *stricter* than the server
  only for decomposed accents and for letters outside the BMP (surrogate pairs) — both are
  blocked locally with the rule hint, never sent. It is never looser.
- **Showing the server's 400 message**: the data layer carries no error bodies, and widening
  `DataError` would diverge mirrored infra. A 400 on the guest path is shown as the server's
  message text, held as a constant next to the client rule (the same sentence the server sends).
  Alternative — parse the error body in `AuthRepositoryImpl` — rejected for this change; revisit
  if the server message starts varying.
- **Guest errors use their own state field** (`guestError`) so the login path keeps its
  "Invalid username or password" wording and a 400 on one path is never worded as the other.

## Risks / Trade-offs

- [Server's `ő`/`ű` header bug — gunicorn writes the username header as latin-1, so a guest named
  `Kőműves` gets a token but every game call fails] → server-side fix, reported by the deploy
  repo session; the client keeps the contract and does not block those letters.
- [Server message text duplicated in the client] → if the server wording changes, the client
  shows the old sentence; both describe the same rule.
- [A guest whose token expires loses their seat] → accepted for the friends build; owed as a
  server mapping.
