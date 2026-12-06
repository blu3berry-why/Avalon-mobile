package hu.blu3berry.avalon.core.data.network

import hu.blu3berry.avalon.core.data.storage.InMemoryTokenStorage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.url
import io.ktor.http.HttpHeaders
import io.ktor.client.utils.EmptyContent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Calls [createHttpClient] directly with its own [InMemoryTokenStorage] — not through
 * `useGameApiEngine`, whose hardcoded storage would hide exactly what is asserted here.
 */
class HttpClientFactoryTest {

    private val sentAuthHeaders = mutableListOf<List<String>?>()
    private val engine = MockEngine { request ->
        sentAuthHeaders += request.headers.getAll(HttpHeaders.Authorization)
        respondOk()
    }

    @Test
    fun `appends a bearer header when a token is stored`() = runTest {
        val storage = InMemoryTokenStorage().apply { saveToken("jwt-123") }

        createHttpClient(engine, storage).get("http://avalon.test/game/ABCD")

        assertEquals<List<List<String>?>>(listOf(listOf("Bearer jwt-123")), sentAuthHeaders)
    }

    @Test
    fun `sends no Authorization header without a token`() = runTest {
        createHttpClient(engine, InMemoryTokenStorage()).get("http://avalon.test/game/ABCD")

        assertEquals(1, sentAuthHeaders.size)
        assertNull(sentAuthHeaders.single())
    }

    @Test
    fun `the same request builder run through the pipeline twice carries one Authorization header`() = runTest {
        val storage = InMemoryTokenStorage().apply { saveToken("jwt-123") }
        val client = createHttpClient(engine, storage)
        val builder = HttpRequestBuilder().apply { url("http://avalon.test/game/ABCD") }

        // HttpClient.request() copies the builder, so to re-run the *same* builder (what a
        // retry does) the request pipeline is executed on it directly.
        client.requestPipeline.execute(builder, EmptyContent)
        client.requestPipeline.execute(builder, EmptyContent)

        assertEquals(listOf("Bearer jwt-123"), builder.headers.getAll(HttpHeaders.Authorization))
        assertEquals<List<List<String>?>>(listOf(listOf("Bearer jwt-123"), listOf("Bearer jwt-123")), sentAuthHeaders)
    }
}
