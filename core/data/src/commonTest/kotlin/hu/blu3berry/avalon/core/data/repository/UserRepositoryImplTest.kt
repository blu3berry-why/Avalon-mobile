package hu.blu3berry.avalon.core.data.repository

import hu.blu3berry.avalon.core.data.network.AvalonJson
import hu.blu3berry.avalon.core.data.network.bodyText
import hu.blu3berry.avalon.core.data.network.respondJson
import hu.blu3berry.avalon.core.data.network.useGameApiEngine
import hu.blu3berry.avalon.core.data.session.SessionManagerImpl
import hu.blu3berry.avalon.core.domain.model.User
import hu.blu3berry.avalon.core.domain.result.DataError
import hu.blu3berry.avalon.core.domain.result.Result
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

class UserRepositoryImplTest {

    private val repository = UserRepositoryImpl(SessionManagerImpl())

    private val userJson = """
        {"username":"arthur","email":"arthur@camelot.test","friends":[{"username":"merlin"}]}
    """.trimIndent()

    private val expectedUser = User(
        username = "arthur",
        email = "arthur@camelot.test",
        friends = listOf(User(username = "merlin", email = null, friends = emptyList())),
    )

    private val requests = mutableListOf<HttpRequestData>()
    private val sentBodies = mutableListOf<String>()

    private fun respondingWithUser() = useGameApiEngine(
        MockEngine { request ->
            requests += request
            sentBodies += request.bodyText()
            respondJson(userJson)
        },
    )

    private fun lastBody(): JsonObject = AvalonJson.parseToJsonElement(sentBodies.last()).jsonObject

    @Test
    fun `get fetches the user by name`() = runTest {
        respondingWithUser()

        val result = repository.get("arthur")

        assertEquals(expectedUser, assertIs<Result.Success<User, DataError.Network>>(result).data)
        assertEquals(HttpMethod.Get, requests.single().method)
        assertEquals("/user/arthur", requests.single().url.encodedPath)
    }

    @Test
    fun `update sends the new password and email`() = runTest {
        respondingWithUser()

        val result = repository.update("arthur", password = "excalibur", email = "new@camelot.test")

        assertEquals(expectedUser, assertIs<Result.Success<User, DataError.Network>>(result).data)
        assertEquals(HttpMethod.Put, requests.single().method)
        val body = lastBody()
        assertEquals("excalibur", body.getValue("password").jsonPrimitive.content)
        assertEquals("new@camelot.test", body.getValue("email").jsonPrimitive.content)
    }

    @Test
    fun `update without a password omits the field instead of sending null`() = runTest {
        respondingWithUser()

        // ProfileViewModel turns a blank password field into null before calling update; the
        // server reads an absent `password` as "unchanged" but a `null` one differently.
        // `explicitNulls = false` in AvalonJson is what keeps it off the wire.
        repository.update("arthur", password = null, email = null)

        val body = lastBody()
        assertFalse("password" in body, "body was ${sentBodies.last()}")
        assertFalse("email" in body, "body was ${sentBodies.last()}")
        assertEquals("arthur", body.getValue("username").jsonPrimitive.content)
    }

    @Test
    fun `delete returns the deleted user`() = runTest {
        respondingWithUser()

        val result = repository.delete()

        assertEquals(expectedUser, assertIs<Result.Success<User, DataError.Network>>(result).data)
        assertEquals(HttpMethod.Delete, requests.single().method)
        assertEquals("/user", requests.single().url.encodedPath)
    }
}
