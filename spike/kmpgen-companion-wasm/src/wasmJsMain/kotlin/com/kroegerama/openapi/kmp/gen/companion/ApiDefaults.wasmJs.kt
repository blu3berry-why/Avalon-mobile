package com.kroegerama.openapi.kmp.gen.companion

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.js.Js
import io.ktor.utils.io.KtorDsl

// SPIKE: wasmJs actuals for the vendored companion (see README.md).
@KtorDsl
public actual fun createPlatformHttpClient(decorator: HttpClientConfig<*>.() -> Unit): HttpClient =
    HttpClient(Js) { decorator() }

public actual val platformUserAgent: String = "Browser wasmJs"
