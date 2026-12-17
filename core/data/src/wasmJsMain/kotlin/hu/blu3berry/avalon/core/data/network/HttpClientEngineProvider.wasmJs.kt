package hu.blu3berry.avalon.core.data.network

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.js.Js

// SPIKE (spike/web-target): browser fetch engine. Requests are subject to CORS.
actual fun provideHttpClientEngineFactory(): HttpClientEngineFactory<*> = Js
