package hu.blu3berry.avalon.lobby

import hu.blu3berry.avalon.core.domain.model.LobbySettings
import hu.blu3berry.avalon.ui.renderToPng
import hu.blu3berry.avalon.ui.screensDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Renders the lobby in its main states, light and dark, to `composeApp/build/screens/`. */
class LobbyScreenRenderTest {

    private val settings = LobbySettings(
        assassin = true, mordred = false, morgana = true, oberon = false, percival = true, arnold = false,
    )

    private val states = mapOf(
        "lobby-1-loading" to LobbyState(lobbyCode = "568XD7"),
        "lobby-2-too-few" to LobbyState(
            lobbyCode = "568XD7",
            players = listOf("Anna", "Bence", "Csilla"),
            playersLoaded = true,
            settings = settings,
        ),
        "lobby-3-ready" to LobbyState(
            lobbyCode = "568XD7",
            players = listOf("Anna", "Bence", "Csilla", "Dani", "Eszter", "Feri"),
            playersLoaded = true,
            settings = settings,
        ),
    )

    @Test
    fun renders_main_states() {
        for (dark in listOf(false, true)) {
            for ((name, state) in states) {
                val file = File(screensDir, "$name-${if (dark) "dark" else "light"}.png")
                renderToPng(file, dark) { LobbyContent(state = state, onAction = {}) }
                assertTrue(file.length() > 0, "rendered $file")
            }
        }
    }
}
