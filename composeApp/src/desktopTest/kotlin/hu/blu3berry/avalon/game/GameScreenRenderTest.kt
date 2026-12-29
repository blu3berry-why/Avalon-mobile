package hu.blu3berry.avalon.game

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import hu.blu3berry.avalon.core.domain.model.Character
import hu.blu3berry.avalon.core.domain.model.GameInfo
import hu.blu3berry.avalon.core.domain.model.Role
import hu.blu3berry.avalon.core.domain.model.Score
import hu.blu3berry.avalon.core.domain.model.Winner
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonTheme
import hu.blu3berry.avalon.designsystem.foundation.theme.AvalonWidthClass
import hu.blu3berry.avalon.designsystem.foundation.theme.LocalWidthClass
import androidx.compose.runtime.CompositionLocalProvider
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Renders the game screen in every phase, light and dark, at phone size, and writes PNGs to
 * `composeApp/build/screens/`. It asserts only that each phase renders; the images are for
 * reviewing layout changes (before/after shots in PRs).
 */
class GameScreenRenderTest {

    private val players = listOf("Anna", "Bence", "Csilla", "Dani", "Eszter", "Feri")

    private fun info(
        scores: List<Score> = listOf(Score.GOOD, Score.EVIL, Score.UNDECIDED, Score.UNDECIDED, Score.UNDECIDED),
        isAdventure: Boolean = false,
        selected: List<String> = emptyList(),
        winner: Winner = Winner.NOT_DECIDED,
        assassinHasGuessed: Boolean = false,
    ) = GameInfo(
        started = true,
        winner = winner,
        scores = scores,
        currentRound = scores.count { it != Score.UNDECIDED } + 1,
        isAdventure = isAdventure,
        currentAdventure = 3,
        king = "Anna",
        failCounter = 1,
        selectedForAdventure = selected,
        players = players,
        assassinHasGuessed = assassinHasGuessed,
        playerSelectNum = 3,
    )

    private val merlin = Character(Role.MERLIN, sees = listOf("Dani", "Feri"))
    private val assassin = Character(Role.ASSASSIN, sees = listOf("Dani"))

    private fun base(info: GameInfo?, character: Character? = merlin, username: String = "Anna") =
        GameState(lobbyCode = "568XD7", username = username, info = info, character = character)

    private val states: Map<String, GameState> = mapOf(
        "01-loading" to base(info = null, character = null),
        "02-king-picks" to base(info()).copy(selectedTeam = setOf("Anna", "Csilla")),
        "03-king-picks-role-shown" to base(info()).copy(selectedTeam = setOf("Anna"), roleVisible = true),
        "04-waiting-for-king" to base(info(), username = "Bence"),
        "05-team-vote" to base(info(selected = listOf("Anna", "Csilla", "Eszter")), username = "Bence"),
        "06-team-vote-cast" to base(info(selected = listOf("Anna", "Csilla", "Eszter"))).copy(teamVoteCast = true),
        "07-adventure-play" to base(info(selected = listOf("Anna", "Csilla", "Eszter"), isAdventure = true)),
        "08-adventure-evil" to base(
            info(selected = listOf("Anna", "Csilla", "Eszter"), isAdventure = true),
            character = assassin,
        ),
        "09-adventure-watching" to base(
            info(selected = listOf("Csilla", "Eszter", "Feri"), isAdventure = true),
            username = "Bence",
        ),
        "10-assassin-guess" to base(
            info(scores = listOf(Score.GOOD, Score.EVIL, Score.GOOD, Score.GOOD, Score.UNDECIDED)),
            character = assassin,
        ).copy(guessTarget = "Csilla"),
        "11-outcome-evil" to base(
            info(
                scores = listOf(Score.GOOD, Score.EVIL, Score.GOOD, Score.GOOD, Score.UNDECIDED),
                winner = Winner.EVIL,
                assassinHasGuessed = true,
            ),
        ),
        "12-leave-dialog" to base(info()).copy(confirmingLeave = true),
    )

    @Test
    fun renders_every_phase() {
        val out = File("build/screens").apply { mkdirs() }
        for (dark in listOf(false, true)) {
            for ((name, state) in states) {
                val file = File(out, "$name-${if (dark) "dark" else "light"}.png")
                render(file, dark) { GameContent(state = state, onAction = {}, onExit = {}) }
                assertTrue(file.length() > 0, "rendered $file")
            }
        }
    }

    private fun render(file: File, dark: Boolean, content: @Composable () -> Unit) {
        // 360 x 800 dp phone at 2x.
        ImageComposeScene(width = 720, height = 1600, density = Density(2f)) {
            AvalonTheme(darkTheme = dark) { content() }
        }.use { scene ->
            scene.render() // first frame lays out; the second draws settled content
            val image = scene.render(500_000_000L)
            file.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }

    /** Renders [state] in a window [widthDp] wide with the given width class. */
    private fun renderAt(widthDp: Int, widthClass: AvalonWidthClass, state: GameState, file: File?): Bitmap {
        val heightDp = 700
        ImageComposeScene(width = widthDp * 2, height = heightDp * 2, density = Density(2f)) {
            AvalonTheme(darkTheme = false) {
                CompositionLocalProvider(LocalWidthClass provides widthClass) {
                    GameContent(state = state, onAction = {}, onExit = {})
                }
            }
        }.use { scene ->
            scene.render()
            val image = scene.render(500_000_000L)
            file?.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            return Bitmap.makeFromImage(image)
        }
    }

    /** Pixels in the right-hand fifth of the content area that differ from the page background. */
    private fun inkRight(bitmap: Bitmap, widthDp: Int): Int {
        val background = bitmap.getColor(2, 700) // left edge, mid-screen: page background
        var count = 0
        for (y in 200 until 1000 step 4) {
            for (x in (widthDp * 2 * 8 / 10) until (widthDp * 2 - 8) step 4) {
                if (bitmap.getColor(x, y) != background) count++
            }
        }
        return count
    }

    @Test
    fun wide_window_shows_two_panes_phone_and_tablet_one_column() {
        val out = File("build/screens").apply { mkdirs() }
        val state = states.getValue("02-king-picks")
        val compact = renderAt(390, AvalonWidthClass.COMPACT, state, File(out, "20-width-compact.png"))
        val medium = renderAt(720, AvalonWidthClass.MEDIUM, state, File(out, "21-width-medium.png"))
        val expanded = renderAt(1100, AvalonWidthClass.EXPANDED, state, File(out, "22-width-expanded.png"))
        // One column is centred at <= 360 dp, so nothing but the bars sits in the right 20 percent
        // of a 720 dp window; two panes put the phase card there.
        assertEquals(0, inkRight(medium, 720), "tablet portrait keeps a single column")
        assertTrue(inkRight(expanded, 1100) > 0, "wide window shows a second pane")
        assertTrue(compact.width > 0)
    }
}
