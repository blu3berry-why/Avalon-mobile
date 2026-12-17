# Spec Delta

## Purpose

Lets a player start a session with only a nickname, without an account, and defines how such a
guest session is stored, ended and limited compared with an account session.

## ADDED Requirements

### Requirement: Play as guest from the login screen
The login screen SHALL offer a "Play as guest" path with a single nickname field and a button,
next to the existing username/password login and the link to registration.

#### Scenario: Valid nickname starts a session
- **WHEN** the player enters a valid nickname and taps "Play as guest"
- **THEN** the app requests a guest session from the auth service with the trimmed nickname
- **AND** on success the player lands on Home, as after a login

### Requirement: Nickname rule checked before any request
The app SHALL check the nickname with the auth service's rule before sending it: after trimming
leading and trailing whitespace, it has 1 to 20 characters, and each is a Unicode letter, a
decimal digit, a space, `_` or `-`. An invalid nickname SHALL NOT produce a request.

#### Scenario: Invalid nickname is blocked locally
- **WHEN** the nickname is empty, only spaces, longer than 20 characters, or contains another
  character such as `#`, `.` or an emoji
- **THEN** the "Play as guest" button is disabled and submitting sends no request
- **AND** a non-empty invalid nickname shows the rule as a hint

#### Scenario: Accented letters are accepted
- **WHEN** the nickname is `Árvíztűrő 2`
- **THEN** it is valid

### Requirement: Server rejection is shown
If the auth service rejects the nickname anyway (HTTP 400), the app SHALL show the service's
nickname rule message and stay on the login screen.

#### Scenario: Server answers 400
- **WHEN** a guest request returns 400
- **THEN** the login screen shows "nickname must be 1-20 letters, digits, spaces, _ or -"
- **AND** no session is stored

### Requirement: Guest session storage
A successful guest login SHALL store the returned token and username exactly as a login does,
and SHALL remember that the session is a guest session. Logging out SHALL forget all three.
A login with username and password SHALL store a non-guest session.

#### Scenario: Guest login stores the session
- **WHEN** the auth service answers `{"username":"Merlin#0042","token":"<jwt>","guest":true}`
- **THEN** the app is logged in as `Merlin#0042` and the session is a guest session

#### Scenario: Logout forgets the guest flag
- **WHEN** a guest logs out and someone logs in with an account on the same device
- **THEN** the session is not a guest session

### Requirement: Account-only features are hidden for a guest
A guest has no stored user on the server. The app SHALL NOT show the Profile entry on Home for a
guest session, so it never requests the guest's user record.

#### Scenario: Guest on Home
- **WHEN** a guest session reaches Home
- **THEN** Home shows create/join lobby and log out, but no Profile entry

#### Scenario: Account on Home
- **WHEN** an account session reaches Home
- **THEN** the Profile entry is shown as before

### Requirement: Guest rejoin within the token lifetime
A guest session SHALL use the same remembered-lobby rejoin as an account session, keyed by the
stored username.

#### Scenario: Guest reopens the app within 24 hours
- **WHEN** a guest in a running game reopens the app while the token is still valid
- **THEN** the app returns them to that game as the same player
