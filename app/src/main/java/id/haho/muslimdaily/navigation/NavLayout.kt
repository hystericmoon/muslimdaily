package id.haho.muslimdaily.navigation

import android.os.Bundle

/**
 * Version of the set of top-level graphs. Restoring a saved back stack that names a graph the
 * app no longer has makes the NavController throw, so the activity drops saved state written
 * for another layout (1.30.0 removed the Alat graph). Bump it whenever a graph is removed or renamed.
 */
const val NAV_LAYOUT = 2
const val NAV_LAYOUT_KEY = "adwam.nav_layout"

/** The saved state to restore, or null (start fresh) when it was written for another layout. */
fun Bundle?.forCurrentNavLayout(): Bundle? = this?.takeIf { it.getInt(NAV_LAYOUT_KEY, 0) == NAV_LAYOUT }

fun Bundle.markNavLayout() = putInt(NAV_LAYOUT_KEY, NAV_LAYOUT)
