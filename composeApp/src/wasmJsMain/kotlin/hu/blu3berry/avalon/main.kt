package hu.blu3berry.avalon

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import hu.blu3berry.avalon.di.initKoin
import kotlinx.browser.document

// SPIKE (spike/web-target): browser entry point. Mirrors desktop main.kt — Koin first, then App().
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()
    ComposeViewport(document.body!!) {
        App()
    }
}
