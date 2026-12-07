package id.haho.design.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * How far a glass header covers the top of the screen. `ExpressiveScreen` draws its header as glass
 * over the scrolling content (the content runs under it), so the top-most scrolling list pads its
 * start by this. Zero where there is no such header.
 */
val LocalHeaderCover = staticCompositionLocalOf { 0.dp }

/** The top padding for the screen's scrolling content: [LocalHeaderCover]. Add it to the top of the list's `contentPadding`. */
@Composable
fun headerTop(): Dp = LocalHeaderCover.current
