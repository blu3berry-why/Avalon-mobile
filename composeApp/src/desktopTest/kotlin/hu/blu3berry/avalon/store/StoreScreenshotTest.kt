package hu.blu3berry.avalon.store

import hu.blu3berry.avalon.core.domain.model.Character
import hu.blu3berry.avalon.core.domain.model.GameInfo
import hu.blu3berry.avalon.core.domain.model.LobbySettings
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.core.domain.model.Score
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.game.GameContent
import hu.blu3berry.avalon.game.GameState
import hu.blu3berry.avalon.lobby.LobbyContent
import hu.blu3berry.avalon.lobby.LobbyState
import hu.blu3berry.avalon.ui.renderToPng
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Google Play phone screenshots: 1080 x 2160 PNGs (2:1, the longest Play accepts) in `composeApp/build/store/`, in listing
 * order. Re-run after a UI change and upload the new files (docs/play/listing.md).
 */
class StoreScreenshotTest {

    private val players = listOf("Anna", "Bence", "Csilla", "Dani", "Eszter", "Feri", "Gergő")
    private val played = listOf(Score.GOOD, Score.EVIL, Score.UNDECIDED, Score.UNDECIDED, Score.UNDECIDED)

    private fun info(
        scores: List<Score> = played,
        selected: List<String> = emptyList(),
        isAdventure: Boolean = false,
        winner: Winner = Winner.NOT_DECIDED,
        assassinHasGuessed: Boolean = false,
    ) = GameInfo(
        started = true, winner = winner, scores = scores,
        currentRound = scores.count { it != Score.UNDECIDED } + 1, isAdventure = isAdventure,
        currentAdventure = 3, king = "Anna", failCounter = 1, selectedForAdventure = selected,
        players = players, assassinHasGuessed = assassinHasGuessed, playerSelectNum = 3,
    )

    private val merlin = Character(Role.MERLIN, sees = listOf("Dani", "Gergő"))
    private val assassin = Character(Role.ASSASSIN, sees = listOf("Dani"))
    private fun game(info: GameInfo, character: Character = merlin, username: String = "Anna") =
        GameState(lobbyCode = "K7Q2XD", username = username, info = info, character = character)

    @Test
    fun renders_store_screenshots() {
        val out = File("build/store").apply { mkdirs() }
        val shots: List<Pair<String, @androidx.compose.runtime.Composable () -> Unit>> = listOf(
            "1-lobby" to {
                LobbyContent(
                    LobbyState(
                        lobbyCode = "K7Q2XD", players = players, playersLoaded = true,
                        settings = LobbySettings(true, false, true, false, true, false),
                    ),
                ) {}
            },
            "2-your-role" to { GameContent(game(info()).copy(roleVisible = true), {}, {}) },
            "3-king-picks" to {
                GameContent(game(info()).copy(selectedTeam = setOf("Anna", "Csilla", "Eszter")), {}, {})
            },
            "4-team-vote" to {
                GameContent(game(info(selected = listOf("Anna", "Csilla", "Eszter")), username = "Bence"), {}, {})
            },
            "5-quest" to {
                GameContent(
                    game(info(selected = listOf("Anna", "Csilla", "Dani"), isAdventure = true), assassin, "Dani"),
                    {}, {},
                )
            },
            "6-assassin" to {
                GameContent(
                    game(info(scores = listOf(Score.GOOD, Score.EVIL, Score.GOOD, Score.GOOD, Score.UNDECIDED)), assassin, "Dani")
                        .copy(guessTarget = "Csilla"),
                    {}, {},
                )
            },
            "7-game-over" to {
                GameContent(
                    game(
                        info(
                            scores = listOf(Score.GOOD, Score.EVIL, Score.GOOD, Score.GOOD, Score.UNDECIDED),
                            winner = Winner.GOOD, assassinHasGuessed = true,
                        ),
                    ),
                    {}, {},
                )
            },
        )
        for ((name, content) in shots) {
            val file = File(out, "$name.png")
            renderToPng(file, dark = true, widthPx = 1080, heightPx = 2160, density = 3f, content = content)
            assertTrue(file.length() > 0, "rendered $file")
        }
    }
}
