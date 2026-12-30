# SPIKE ONLY — vendored kmpgen companion for wasmJs

`com.kroegerama.openapi-kmp-gen:companion` (Apache-2.0) publishes no `js`/`wasmJs` variant in
any release up to 1.7.0-rc04. Its `commonMain` sources (1.3.0 sources jar, unmodified) are
copied here with a wasmJs `actual` for the two platform expects, and the root build substitutes
this project for the Maven artifact **on wasmJs configurations only**. Android, desktop and
iOS keep resolving the real artifact.

Not for merge. The real fix is upstream wasm publishing in kmpgen, or a fork.
