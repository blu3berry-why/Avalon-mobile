package hu.blu3berry.avalon.core.data.repository

import app.cash.turbine.test
import hu.blu3berry.avalon.core.data.network.AvalonJson
import hu.blu3berry.avalon.core.data.network.bodyText
import hu.blu3berry.avalon.core.data.network.jsonEngine
import hu.blu3berry.avalon.core.data.network.respondJson
import hu.blu3berry.avalon.core.data.network.useGameApiEngine
import hu.blu3berry.avalon.core.data.session.SessionManagerImpl
import hu.blu3berry.avalon.core.domain.model.LobbySettings
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result
import hu.blu3berry.avalon.core.domain.session.AuthEvent
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LobbyRepositoryImplTest {

    private val sessionManager = SessionManagerImpl()
    private val repository = LobbyRepositoryImpl(sessionManager)

    private val settings = LobbySettings(
        assassin = true,
        mordred = false,
        morgana = true,
        oberon = false,
        percival = true,
        arnold = false,
    )

    private val settingsJson = """
        {"assassin":true,"mordred":false,"morgana":true,"oberon":false,"percival":true,"arnold":false}
    """.trimIndent()

    @Test
    fun `create returns the join code`() = runTest {
        useGameApiEngine(jsonEngine("""{"code":"QWER"}"""))

        val result = repository.create()

        assertEquals("QWER", assertIs<Result.Success<String, DataError.Network>>(result).data)
    }

    @Test
    fun `getSettings maps the response onto LobbySettings`() = runTest {
        useGameApiEngine(jsonEngine(settingsJson))

        val result = repository.getSettings("ABCD")

        assertEquals(settings, assertIs<Result.Success<LobbySettings, DataError.Network>>(result).data)
    }

    @Test
    fun `updateSettings sends the same LobbySettings back`() = runTest {
        var sent: JsonObject? = null
        useGameApiEngine(
            MockEngine { request ->
                assertEquals(HttpMethod.Put, request.method)
                assertEquals("/lobby/ABCD/settings", request.url.encodedPath)
                sent = AvalonJson.parseToJsonElement(request.bodyText()).jsonObject
                respondJson("""{"message":"ok"}""")
            },
        )

        assertIs<Result.Success<Unit, DataError.Network>>(repository.updateSettings("ABCD", settings))

        val body = checkNotNull(sent)
        val roundTripped = LobbySettings(
            assassin = body.getValue("assassin").jsonPrimitive.boolean,
            mordred = body.getValue("mordred").jsonPrimitive.boolean,
            morgana = body.getValue("morgana").jsonPrimitive.boolean,
            oberon = body.getValue("oberon").jsonPrimitive.boolean,
            percival = body.getValue("percival").jsonPrimitive.boolean,
            arnold = body.getValue("arnold").jsonPrimitive.boolean,
        )
        assertEquals(settings, roundTripped)
    }

    @Test
    fun `getPlayerNames maps the list`() = runTest {
        useGameApiEngine(jsonEngine("""["arthur","merlin","mordred"]"""))

        val result = repository.getPlayerNames("ABCD")

        assertEquals(
            listOf("arthur", "merlin", "mordred"),
            assertIs<Result.Success<List<String>, DataError.Network>>(result).data,
        )
    }

    @Test
    fun `a 401 on any call raises SessionExpired exactly once`() = runTest {
        useGameApiEngine(MockEngine { respondError(HttpStatusCode.Unauthorized) })

        val calls: List<Pair<String, suspend () -> Result<*, DataError.Network>>> = listOf(
            "create" to { repository.create() },
            "getSettings" to { repository.getSettings("ABCD") },
            "updateSettings" to { repository.updateSettings("ABCD", settings) },
            "getPlayerNames" to { repository.getPlayerNames("ABCD") },
        )

        sessionManager.events.test {
            calls.forEach { (name, call) ->
                val result = call()
                assertEquals(
                    DataError.Network.UNAUTHORIZED,
                    assertIs<Result.Failure<*, DataError.Network>>(result).error,
                    name,
                )
                assertEquals(AuthEvent.SessionExpired, awaitItem(), name)
                expectNoEvents()
            }
        }
    }
}
