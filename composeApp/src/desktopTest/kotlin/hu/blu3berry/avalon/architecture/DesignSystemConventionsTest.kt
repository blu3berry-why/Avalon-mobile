package hu.blu3berry.avalon.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Enforces the design-system layering (board decision #35): style values live in
 * `core/designsystem/foundation`, controls in `atoms`/`molecules`, and screen code uses only
 * those. Modelled on Re-Claw's Konsist `SourceConventionsTest` rule 4, but dependency-free:
 * a regex scan over production `.kt` sources with comments stripped.
 *
 * Layer *direction* (atoms cannot see molecules) is enforced by Gradle module dependencies,
 * not here. **Failure messages are instructions** — they say which token or atom to use.
 */
class DesignSystemConventionsTest {

    private val repoRoot: File = File(
        System.getProperty("avalon.repoRoot")
            ?: error("avalon.repoRoot not set — run via Gradle (:composeApp:desktopTest)"),
    )

    /** Production sources outside the design system, legacy app and build logic. */
    private val files: List<SourceFile> by lazy {
        repoRoot.walkTopDown()
            .onEnter { dir -> dir.name !in SKIPPED_DIR_NAMES }
            .filter { it.isFile && it.extension == "kt" }
            .map { SourceFile(it.relativeTo(repoRoot).invariantSeparatorsPath, it.readText()) }
            .filter { PRODUCTION_SOURCE_SET.containsMatchIn(it.path) }
            .filterNot { file -> EXCLUDED_PREFIXES.any { file.path.startsWith(it) } }
            .toList()
    }

    @Test
    fun `scan covers the screens`() {
        assertTrue(
            files.any { it.path.endsWith("/home/HomeScreen.kt") },
            "The convention scan found no screen files under ${repoRoot.path} — the path " +
                "filter is broken, so every other rule here would pass vacuously.",
        )
    }

    @Test
    fun `no colour literals outside the design system`() = assertNoMatches(
        rule = "Colour literal",
        patterns = COLOUR_LITERALS,
        fix = "Use MaterialTheme.colorScheme.<role> or MaterialTheme.colorScheme.extended.<role>. " +
            "If no role fits, add the colour to core/designsystem/foundation (Color.kt + Theme.kt) first.",
    )

    @Test
    fun `no shape literals outside the design system`() = assertNoMatches(
        rule = "Shape literal",
        patterns = listOf(SHAPE_LITERAL),
        fix = "Use MaterialTheme.shapes.<size>. New radii go in core/designsystem/foundation/Shape.kt.",
    )

    @Test
    fun `no dp or sp literals outside the design system`() = assertNoMatches(
        rule = "dp/sp literal",
        patterns = listOf(DIMENSION_LITERAL),
        fix = "Use MaterialTheme.spacing.<size> / MaterialTheme.sizes.<name> / MaterialTheme.typography, " +
            "or a molecule that owns the layout (ScreenContent, LabeledSwitchRow, …). New values go " +
            "in core/designsystem/foundation (Spacing.kt / Sizes.kt).",
    )

    @Test
    fun `screens use design-system controls, not raw Material ones`() = assertNoMatches(
        rule = "Raw Material control import",
        patterns = listOf(RAW_MATERIAL_CONTROL_IMPORT),
        fix = "Use the design-system wrapper: AvalonButton / AvalonOutlinedButton / AvalonTextButton, " +
            "AvalonTextField, AvalonSwitch / AvalonCheckbox (or LabeledSwitchRow / LabeledCheckboxRow), " +
            "AvalonProgress, AvalonDivider, ConfirmDialog, AvalonScreenScaffold. If none fits, add an " +
            "atom or molecule in core/designsystem first.",
    )

    @Test
    fun `patterns catch known violations`() {
        val samples = mapOf(
            "Color(0xFF2D4E8A)" to COLOUR_LITERALS,
            "color = Color.Red" to COLOUR_LITERALS,
            "RoundedCornerShape(12.dp)" to listOf(SHAPE_LITERAL),
            "Modifier.padding(24.dp)" to listOf(DIMENSION_LITERAL),
            "fontSize = 14.sp" to listOf(DIMENSION_LITERAL),
            "Modifier.size(1.5.dp)" to listOf(DIMENSION_LITERAL),
            "import androidx.compose.material3.Button" to listOf(RAW_MATERIAL_CONTROL_IMPORT),
            "import androidx.compose.material3.OutlinedTextField" to listOf(RAW_MATERIAL_CONTROL_IMPORT),
        )
        samples.forEach { (code, patterns) ->
            assertTrue(patterns.any { it.containsMatchIn(code) }, "Rule pattern misses `$code`")
        }
        val allowed = listOf(
            "import androidx.compose.material3.MaterialTheme",
            "import androidx.compose.material3.Text",
            "import androidx.compose.material3.SnackbarHostState",
            "Modifier.padding(MaterialTheme.spacing.lg)",
            "Color.Transparent",
        )
        val all = COLOUR_LITERALS + SHAPE_LITERAL + DIMENSION_LITERAL + RAW_MATERIAL_CONTROL_IMPORT
        allowed.forEach { code ->
            assertTrue(all.none { it.containsMatchIn(code) }, "Rule pattern wrongly flags `$code`")
        }
    }

    private fun assertNoMatches(rule: String, patterns: List<Regex>, fix: String) {
        val offenders = files.flatMap { file ->
            patterns.flatMap { pattern ->
                pattern.findAll(file.codeWithoutComments).map { "${file.path}: ${it.value.trim()}" }.toList()
            }
        }
        assertTrue(
            offenders.isEmpty(),
            "$rule outside core/designsystem:\n${offenders.joinToString("\n") { "  - $it" }}\n$fix",
        )
    }

    private class SourceFile(val path: String, text: String) {
        val codeWithoutComments: String = text.replace(BLOCK_COMMENT, "").replace(LINE_COMMENT, "")
    }

    private companion object {
        val SKIPPED_DIR_NAMES = setOf("build", ".gradle", ".git", ".idea", ".kotlin", "node_modules")

        /** `<module>/src/<sourceSet>Main/…` — tests and generated code are out of scope. */
        val PRODUCTION_SOURCE_SET = Regex("""(^|/)src/[A-Za-z]*[Mm]ain/""")

        val EXCLUDED_PREFIXES = listOf(
            "core/designsystem/", // the design system itself owns the literals
            "app/", // legacy pre-KMP app, not built (CLAUDE.md)
            "testing/", // legacy scripts
            "build-logic/",
        )

        val BLOCK_COMMENT = Regex("""/\*[\s\S]*?\*/""")
        val LINE_COMMENT = Regex("""//[^\n]*""")

        val COLOUR_LITERALS = listOf(
            Regex("""\bColor\(\s*0x"""),
            Regex("""\bColor\.(Black|White|Red|Green|Blue|Yellow|Cyan|Magenta|Gray|DarkGray|LightGray)\b"""),
        )
        val SHAPE_LITERAL = Regex("""\b(RoundedCornerShape|CutCornerShape)\(\s*\d""")
        val DIMENSION_LITERAL = Regex("""\b\d+(\.\d+)?\.(dp|sp)\b""")
        val RAW_MATERIAL_CONTROL_IMPORT = Regex(
            """import\s+androidx\.compose\.material3\.(Button|OutlinedButton|TextButton|FilledTonalButton|""" +
                """ElevatedButton|IconButton|OutlinedTextField|TextField|Switch|Checkbox|RadioButton|""" +
                """CircularProgressIndicator|LinearProgressIndicator|AlertDialog|HorizontalDivider|""" +
                """VerticalDivider|Scaffold|SnackbarHost|Snackbar|Card|ElevatedCard|OutlinedCard)\b""",
        )
    }
}
