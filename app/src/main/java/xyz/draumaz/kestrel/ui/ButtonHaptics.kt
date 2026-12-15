package xyz.draumaz.kestrel.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.Window
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.DialogWindowProvider
import xyz.draumaz.kestrel.app

/**
 * Settings → Button haptics: a key tap when a button, chip, switch or nav-pill
 * tab is tapped, anywhere in the app — sheets and dialogs included.
 *
 * Material 3 components hard-wire their click handling, and there are a few
 * hundred buttons, so rather than touching every call site this watches taps
 * at each window (the activity's, and every Compose dialog / bottom sheet's)
 * and asks the Compose root's semantics tree what is under the finger. Only
 * nodes with a click action and a button-like [Role] (or [KeyTap], such as
 * post cards and custom action buttons) count, so tapping a comment or a link
 * stays silent.
 *
 * Why the window and not the view: AndroidComposeView overrides
 * dispatchTouchEvent without calling super, so a View.OnTouchListener on it
 * never fires. Window.Callback.dispatchTouchEvent sees every touch first.
 * Popups (dropdown menus) are added straight to the WindowManager with no
 * Window, so they stay silent.
 *
 * Intensity matches the draumaz apps (Sustenance, Nickel): the system's
 * VIRTUAL_KEY tap for all presses and toggles. All go through
 * [View.performHapticFeedback], so the phone's own "Touch feedback"
 * setting still has the last word.
 */
@SuppressLint("VisibleForTests") // Compose exposes view-root creation only through this compose-ui hook; R8 keeps it.
object ButtonHaptics {
    /**
     * Marks a custom clickable (the post action row's vote arrows, comment
     * chip, share / save ghosts) as a button for haptics, whatever its Role:
     * the vote arrows are Role.Switch for screen readers, but should feel like
     * the nav bar's key tap, not a switch's toggle.
     */
    val KeyTap = SemanticsPropertyKey<Unit>("KeyTapHaptic")

    private val ROLES = setOf(Role.Button, Role.Tab, Role.Checkbox, Role.Switch, Role.RadioButton, Role.DropdownList)

    /** Call once, before the first Compose view exists (Application.onCreate). */
    fun install() {
        // onViewCreatedCallback is the compose-test hook for "a Compose root was
        // created"; nothing else in the app uses it, but chain whatever was there.
        val previous = ViewRootForTest.onViewCreatedCallback
        ViewRootForTest.onViewCreatedCallback = { root ->
            previous?.invoke(root)
            root.view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                var watcher: TapWatcher? = null
                override fun onViewAttachedToWindow(v: View) {
                    val window = windowOf(v) ?: return
                    val cb = window.callback
                    val w = cb as? TapWatcher ?: TapWatcher(cb).also { window.callback = it }
                    w.roots += root
                    watcher = w
                }
                override fun onViewDetachedFromWindow(v: View) {
                    watcher?.roots?.remove(root)
                    watcher = null
                }
            })
        }
    }

    /** A Compose dialog/sheet's own window (its layout is a DialogWindowProvider), else the activity's. */
    private fun windowOf(v: View): Window? {
        var p = v.parent
        while (p != null) {
            if (p is DialogWindowProvider) return p.window
            p = p.parent
        }
        var c: Context? = v.context
        while (c is ContextWrapper) {
            if (c is Activity) return c.window
            c = c.baseContext
        }
        return null
    }

    /** Sees every touch on its window without consuming it; on a clean tap, plays the haptic for what was tapped. */
    @SuppressLint("VisibleForTests")
    private class TapWatcher(private val inner: Window.Callback) : Window.Callback by inner {
        val roots = mutableListOf<ViewRootForTest>()
        private var downX = 0f
        private var downY = 0f
        private var tap = false

        override fun dispatchTouchEvent(e: MotionEvent): Boolean {
            runCatching { watch(e) }
            return inner.dispatchTouchEvent(e)
        }

        private fun watch(e: MotionEvent) {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    tap = app.settings.value.buttonHaptics && roots.isNotEmpty()
                }
                MotionEvent.ACTION_MOVE -> if (tap) {
                    val slop = ViewConfiguration.get(roots.first().view.context).scaledTouchSlop
                    if (Math.abs(e.rawX - downX) > slop || Math.abs(e.rawY - downY) > slop) tap = false
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> tap = false
                MotionEvent.ACTION_UP -> {
                    // A long press is the button's own business (and usually has its own buzz).
                    if (tap && e.eventTime - e.downTime < ViewConfiguration.getLongPressTimeout()) {
                        // The tap reaches Compose right after this, so state (a switch's) is still the old one.
                        for (root in roots.asReversed()) {
                            val view = root.view
                            if (!view.isAttachedToWindow || !view.isShown) continue
                            val at = IntArray(2).also(view::getLocationOnScreen)
                            val x = e.rawX - at[0]
                            val y = e.rawY - at[1]
                            if (x < 0 || y < 0 || x > view.width || y > view.height) continue
                            feedbackFor(root, x, y)?.let(view::performHapticFeedback)
                            break
                        }
                    }
                    tap = false
                }
            }
        }

        /** The haptic for the topmost clickable under (x, y), or null when it isn't a button. */
        private fun feedbackFor(root: ViewRootForTest, x: Float, y: Float): Int? {
            val (node, inheritedKeyTap) = topmostClickable(root.semanticsOwner.unmergedRootSemanticsNode, Offset(x, y)) ?: return null
            val c = node.config
            if (SemanticsProperties.Disabled in c) return null
            if (inheritedKeyTap || KeyTap in c) return HapticFeedbackConstants.VIRTUAL_KEY
            val role = c.getOrNull(SemanticsProperties.Role) ?: return null
            if (role !in ROLES) return null
            return HapticFeedbackConstants.VIRTUAL_KEY
        }

        /**
         * Pre-order walk keeping the last *placed, visible* clickable node whose touch bounds hold
         * the point: later nodes draw on top, and a button inside a clickable card comes after the
         * card, so the button wins. Unplaced subtrees (e.g. inactive tabs in KeepAliveTabs or
         * exiting NavHost screens) are skipped so their stale bounds can't occlude the active UI.
         */
        private fun topmostClickable(
            node: SemanticsNode,
            at: Offset,
            inheritedKeyTap: Boolean = false,
        ): Pair<SemanticsNode, Boolean>? {
            if (!node.layoutInfo.isPlaced) return null
            val keyTap = inheritedKeyTap || KeyTap in node.config
            var hit: Pair<SemanticsNode, Boolean>? =
                if (SemanticsActions.OnClick in node.config && node.touchBoundsInRoot.contains(at)) node to keyTap else null
            for (child in node.children) topmostClickable(child, at, keyTap)?.let { hit = it }
            return hit
        }
    }
}

/** Put after the clickable/toggleable: this tap buzzes like any other button ([ButtonHaptics.KeyTap]). */
fun Modifier.keyTapHaptic(): Modifier = semantics { this[ButtonHaptics.KeyTap] = Unit }
