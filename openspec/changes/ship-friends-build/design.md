# ship-friends-build — design (draft)

Goal: friends can install the game and play a full round against the live server.

## Decisions from the board

- Decision: Vegyes, legyen böngészős változat ("Kotlin multiplaformot írunk szóval IOS android és web is lehet támogatni. Ha adaptive designnal készülünk mint a chirpben és a re-claw ban akkor telefonon tableten weben mindenhol lehetne játszani") — Matyi, 2026-12-05, project-board #29
- Decision: Google Play zárt tesztelés ("szerintem el kell kezdenem ezt hogy ténylegesen lehessen appom az app storeban, ez egy új lépés nekem") — Matyi, 2026-12-05, project-board #30
- Decision: Mindkettő: vendég belépés is ("A vendégbelépés az szerintem sokat könnyít a dolgon") — Matyi, 2026-12-05, project-board #33
- Decision: Újranyitáskor automatikusan visszakerül a játékba ("Androidon és iOS-en jó lenne ha megjegyezné a kódot és lehetőség lenne visszacsatlakozni ha még fut a játék. Szintén weben is de lobby code alapján is lehessen visszacsatlakozni mert akkor ha a böngésző záródik be akkor is működik. A Guest visszacsatlakozás izgalmas de szerintem ott pedig név alapján lehetne megoldani ugyanezt") — Matyi, 2026-12-05, project-board #34
- Decision: SSE for game state, actions stay HTTP (follow-up to #37) — Matyi, 2026-12-05, project-board #39

## What this means for the plan

- Targets: Android, iOS **and a web (wasm/js) target**, with an adaptive layout (as in chirp and Re-Claw). Web is new work: no web target exists today.
- Distribution: Google Play closed testing for Android (needs a Play developer account, signed release build, store listing). iOS needs a Mac + Apple developer account. Web is reachable by link.
- Auth: keep register/login, add guest login (nickname only). Backend change: guest identity issued by the auth service.
- Rejoin: Android/iOS persist the lobby code and auto-rejoin a running game; web rejoins by lobby code; guests rejoin by nickname + lobby code.
- Live updates: replace the 2 s polling with an SSE stream of game state (Spring `SseEmitter`/Flux; Ktor client SSE on Android/iOS/web). Actions stay HTTP. One game pod, so no cross-pod broadcast yet. On reconnect the client re-fetches full state.
