package xyz.draumaz.kestrel.ui

import android.view.MotionEvent
import android.view.View
import android.view.Window
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * The system navigation handle's strip at the bottom of a window is a dead zone:
 * a long press there (Circle to Search) or a swipe that starts there must not
 * also tap whatever the app draws underneath (edge-to-edge lists, bottom
 * buttons, a sheet's last row). Nothing is drawn behind it; touches that *start*
 * there are just dropped, to the end of that gesture. Only the bottom
 * navigation-bar inset: with 3-button nav the system owns those touches anyway,
 * and a side nav bar has no handle.
 *
 * One per window: the activity's, and each bottom sheet's (a dialog window).
 */
class NavHandleDeadzone {
    private var swallowing = false

    /** True if [ev] is part of a gesture that began in [decor]'s nav strip (so drop it). */
    fun swallows(decor: View, ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            val navBottom = ViewCompat.getRootWindowInsets(decor)
                ?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
            swallowing = navBottom > 0 && ev.y >= decor.height - navBottom
        }
        if (!swallowing) return false
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) swallowing = false
        return true
    }

    companion object {
        /** Puts a dead zone in front of [window]'s touches (a dialog's: the activity does its own). */
        fun install(window: Window): () -> Unit {
            val original = window.callback
            val zone = NavHandleDeadzone()
            val filtered = object : Window.Callback by original {
                override fun dispatchTouchEvent(event: MotionEvent): Boolean =
                    zone.swallows(window.decorView, event) || original.dispatchTouchEvent(event)
            }
            window.callback = filtered
            // Only undo our own wrap (something may have wrapped it again since).
            return { if (window.callback === filtered) window.callback = original }
        }
    }
}

/**
 * The fade from the page colour at the bottom of a page: behind the floating nav on Home (so the
 * pill never sits directly on a post of the same tone), and on threads. It stays put while the
 * nav hides, a hint that the bottom edge (the [NavHandleDeadzone]) takes no touches. Align it to
 * the bottom of a box that runs under the navigation bar.
 */
@Composable
fun BottomFade(modifier: Modifier = Modifier) {
    val scrim = MaterialTheme.colorScheme.surface
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(scrim.copy(alpha = 0f), scrim.copy(alpha = 0.92f))))
            .navigationBarsPadding()
            .height(130.dp),
    )
}
