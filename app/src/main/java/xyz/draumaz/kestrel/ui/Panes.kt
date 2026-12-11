package xyz.draumaz.kestrel.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import xyz.draumaz.kestrel.app
import xyz.draumaz.kestrel.feature.feed.Haptics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.roundToInt

/*
 * Hinge-aware list-detail, after Lexeme's and TwoPane's Panes.kt. The app's own pages (feeds,
 * Explore, inbox, settings…) live in the start pane; threads open in the end pane beside them.
 * A fold or hinge splits the window right at it, so nothing straddles the crease: side by side
 * across a vertical one (the Surface Duo's two screens, a book-style foldable), stacked across a
 * horizontal one (the Duo on its side, a foldable half-open on a table). A wide enough tablet
 * gets a fixed-width start pane and gives the rest to the thread.
 *
 * Long-pressing the split handle swaps the panes ([PaneSplit.swapped]): the app moves to the
 * far side and the threads to the near one, each keeping its own size.
 */

/**
 * A two-pane split: [start] pane, [gap] (a hinge, or a crease's gutter) and [end] pane, side by
 * side or [stacked] top and bottom; sizes run along that axis. [hinge]: the gap is a physical
 * one between two screens (the Duo), so a full-window overlay would be cut in two.
 */
@Immutable
data class PaneSplit(
    val start: Dp,
    val gap: Dp,
    val end: Dp,
    val stacked: Boolean = false,
    val hinge: Boolean = false,
    val resizable: Boolean = false,
    val swapped: Boolean = false,
) {
    /** Where the end pane begins, from the window's start (or top) edge. */
    val endOffset: Dp get() = start + gap

    /** Sizes something to the start pane alone (at the window's start or top, or the far side when [swapped]). */
    val startPane: Modifier
        get() = when {
            stacked -> Modifier.fillMaxWidth().height(start)
            // Outermost, so it sees the whole window's width: inside width(start) it would be
            // told the pane is already as wide as its own slot and never move it across.
            swapped -> Modifier.placeAtEnd().fillMaxHeight().width(start)
            else -> Modifier.fillMaxHeight().width(start)
        }

    /** Places and sizes something over the end pane alone (on the far side when [swapped]). */
    val endPane: Modifier
        get() = when {
            stacked -> Modifier.padding(top = endOffset).fillMaxSize()
            swapped -> Modifier.padding(end = endOffset).fillMaxSize()
            else -> Modifier.padding(start = endOffset).fillMaxSize()
        }
}

/** Places a sized child at the window's trailing edge: the start pane of a swapped split. */
private fun Modifier.placeAtEnd(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(constraints.maxWidth, constraints.maxHeight) {
        // Relative, so the trailing edge is the left one in a right-to-left layout.
        placeable.placeRelative(constraints.maxWidth - placeable.width, 0)
    }
}

/*
 * The swap, as a card shuffle: the layout flips to its new side at once (so touches land where
 * the panes are going), and a single progress — 0 at the unswapped places, 1 at the swapped ones —
 * carries the panes there in the draw phase. Both lift off the window as they leave (a little
 * smaller, the app's 28dp corners, the wall behind dimming), the app pane passing over the
 * thread pane, and settle flat again as they land. Swapping again mid-flight retargets the same
 * spring, keeping its speed, so it turns around instead of jumping.
 */

/** Which side the panes are on, and the glide between the two. */
@Stable
class PaneSwapState {
    /** The app on the far side and the threads on the near one. */
    var swapped by mutableStateOf(false)
        private set

    /** 0 at the unswapped places, 1 at the swapped ones; read only in the draw phase. */
    internal val progress = Animatable(0f)

    /** Lift off the window, 0 at rest to 1 halfway across. */
    val lift: Float get() = swapLift(progress.value)

    internal fun toggle(scope: kotlinx.coroutines.CoroutineScope) {
        swapped = !swapped
        // Launched before the running glide is cancelled, so it picks up that glide's velocity.
        scope.launch { progress.animateTo(if (swapped) 1f else 0f, PaneSwapSpring) }
    }
}

/** The panes' swap state, and the toggle that sends them across. */
@Composable
fun rememberPaneSwap(): Pair<PaneSwapState, () -> Unit> {
    val state = remember { PaneSwapState() }
    val scope = rememberCoroutineScope()
    return state to remember(state, scope) { { state.toggle(scope) } }
}

/**
 * Near-critically damped, the split resize's stiffness family: a full-width move that lands with
 * barely a settle (~1% overshoot) rather than the resize's livelier bounce.
 */
private val PaneSwapSpring = spring(dampingRatio = 0.84f, stiffness = 260f, visibilityThreshold = 0.0005f)

private fun swapLift(p: Float): Float {
    val c = p.coerceIn(0f, 1f)
    return if (c == 0f || c == 1f) 0f else sin(PI.toFloat() * c).coerceAtLeast(0f)
}

/** How much each pane shrinks at the top of the lift: the one passing under shrinks more. */
private const val SwapOverShrink = 0.05f
private const val SwapUnderShrink = 0.10f

/** The under pane's dim at the top of the lift, so it reads as further away. */
private const val SwapUnderDim = 0.14f

/** The lifted panes' corners: the app's large-container radius. */
private val SwapCorner = 28.dp
private val SwapElevation = 8.dp

/** What a [paneSwap] dresses: the app pane (passes over), the thread pane (under), or something riding on the app pane. */
enum class SwapRole { App, Thread, AppOverlay }

/**
 * Carries a pane (sized and placed by [PaneSplit.startPane] or [PaneSplit.endPane], so put this
 * right after it) across to its new side as [swap] glides. Nothing moves when stacked.
 */
@Composable
fun Modifier.paneSwap(split: PaneSplit, swap: PaneSwapState, role: SwapRole): Modifier {
    if (split.stacked) return this
    val dir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val surface = MaterialTheme.colorScheme.surface
    return graphicsLayer {
        val p = swap.progress.value
        val home = if (split.swapped) 1f else 0f
        translationX = dir * when (role) {
            SwapRole.Thread -> (home - p) * (split.start + split.gap).toPx()
            else -> (p - home) * (split.end + split.gap).toPx()
        }
        val l = swapLift(p)
        if (l > 0f) {
            val s = 1f - l * if (role == SwapRole.Thread) SwapUnderShrink else SwapOverShrink
            scaleX = s
            scaleY = s
            if (role != SwapRole.AppOverlay) {
                shape = RoundedCornerShape(SwapCorner * l)
                clip = true
            }
            if (role == SwapRole.App) shadowElevation = (SwapElevation * l).toPx()
        }
    }.then(
        if (role == SwapRole.AppOverlay) Modifier else Modifier.drawWithContent {
            val l = swap.lift
            // Opaque while lifted, so the card has a face against the dimmed wall behind.
            if (l > 0f) drawRect(surface)
            drawContent()
            if (l > 0f && role == SwapRole.Thread) drawRect(Color.Black, alpha = SwapUnderDim * l)
        },
    )
}

/** The wall behind the panes, dimming as they lift during a swap. Draw it beneath both. */
@Composable
fun Modifier.paneSwapBackdrop(swap: PaneSwapState): Modifier {
    val wall = MaterialTheme.colorScheme.surfaceContainerHighest
    return drawBehind {
        val l = swap.lift
        if (l > 0f) drawRect(wall, alpha = l)
    }
}

/** The current split, or null for the single-pane phone layout. */
val LocalPaneSplit = compositionLocalOf<PaneSplit?> { null }

/** The id of the post whose thread is open in the thread pane, so the feed can mark it. */
val LocalOpenThread = androidx.compose.runtime.compositionLocalOf<String?> { null }

/** Which pane a composable is in: null on one pane, else whether it's the end (thread) pane. */
val LocalInEndPane = staticCompositionLocalOf { false }

/** Expanded width (Material's window size class): enough for two panes on a plain tablet. */
private val ExpandedWidth = 840.dp

/** Each side of a vertical fold must be at least this wide to hold a pane. */
private val MinPaneWidth = 300.dp

/** Each side of a horizontal fold must be at least this tall to hold a pane. */
private val MinPaneHeight = 280.dp

/** The least room left at a fold, so nothing sits on a crease or behind a hinge. */
private val FoldGutter = 24.dp

/** Shorter than this, two panes side by side are a phone on its side: too little height. */
private val MinSplitHeight = 400.dp

/** Spacer between two seamless side-by-side panes, holding the draggable resize handle. */
private val SplitHandleGap = 16.dp

/** The least-wide list pane of a resizable split, so its narrowest detent stays readable. */
private val MinListPaneWidth = 300.dp

/** A resizable two-pane split at [ratio] of the usable width ([total] less the handle's gap). */
private fun resizableSplit(total: Dp, ratio: Float): PaneSplit {
    val gap = SplitHandleGap
    val usable = (total - gap).coerceAtLeast(0.dp)
    val wanted = usable * ratio
    // Floor only when both panes can still be given room; a narrower window uses the raw ratio.
    val start = if (usable >= MinListPaneWidth * 2) wanted.coerceAtLeast(MinListPaneWidth) else wanted
    return PaneSplit(start, gap, usable - start, resizable = true)
}

/** Two-pane split proportion snapped strictly to 40/60, 50/50, and 60/40 detents. */
class SplitRatioState(
    initialRatio: Float,
) {
    var rawRatio by mutableFloatStateOf(nearestDetent(initialRatio))
        private set
    var ratio by mutableFloatStateOf(nearestDetent(initialRatio))
        private set
    var dragging by mutableStateOf(false)

    /**
     * Bumped whenever the split moves by hand — a drag's release, a fling's settle, or an
     * accessibility set — but never by [animateTo]. KestrelActivity compares it across post taps:
     * a hand-moved split is respected until the last thread closes.
     */
    var userMoves by mutableIntStateOf(0)
        private set

    fun startDrag() {
        rawRatio = ratio
        dragging = true
    }

    /** Updates the live drag position; returns true when crossing a sticky detent (40/50/60). */
    fun dragBy(deltaFraction: Float): Boolean {
        val prev = rawRatio
        val next = (prev + deltaFraction).coerceIn(SplitRatioMin, SplitRatioMax)
        rawRatio = next
        ratio = next
        return Detents.any { d -> (prev < d && next >= d) || (prev > d && next <= d) }
    }

    fun endDrag() {
        val settled = nearestDetent(rawRatio)
        rawRatio = settled
        ratio = settled
        dragging = false
        userMoves++
    }

    fun setAndPersist(value: Float) {
        val settled = nearestDetent(value.coerceIn(SplitRatioMin, SplitRatioMax))
        rawRatio = settled
        ratio = settled
        userMoves++
    }

    /** Smoothly glides the split handle to [target] (cancels if the user starts dragging). */
    suspend fun animateTo(target: Float) {
        val clamped = nearestDetent(target)
        rawRatio = clamped
        animate(
            initialValue = ratio,
            targetValue = clamped,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = 360f,
                visibilityThreshold = 0.0005f,
            ),
        ) { value, _ ->
            if (!dragging) ratio = value
        }
    }

    /**
     * Kinetic release: always snaps to one of the sticky detents (40/60, 50/50, 60/40) with a
     * bouncy spring carrying the finger's release velocity.
     */
    suspend fun flingAndSettle(ratioVelocity: Float, onSnap: () -> Unit) {
        val target = flingTarget(rawRatio, ratioVelocity)
        rawRatio = target
        dragging = false
        userMoves++
        if (abs(ratio - target) > 0.01f) onSnap()
        animate(
            initialValue = ratio,
            targetValue = target,
            initialVelocity = (ratioVelocity * 0.7f).coerceIn(-3.0f, 3.0f),
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = 360f,
                visibilityThreshold = 0.0005f,
            ),
        ) { value, _ ->
            if (!dragging) ratio = value
        }
    }

    companion object {
        const val SplitRatioMin = 0.40f
        const val SplitRatioCenter = 0.50f
        const val SplitRatioMax = 0.60f
        /** Elastic overshoot bounds while the bouncy spring settles at 40% or 60%. */
        const val ElasticMin = 0.35f
        const val ElasticMax = 0.65f
        const val DefaultSplitRatio = 0.60f
        const val FirstPostRatio = 0.40f
        const val EmptyThreadRatio = 0.60f
        private const val FlingVelocityThreshold = 0.7f
        private const val StrongFlingVelocity = 3.2f
        val Detents = floatArrayOf(SplitRatioMin, SplitRatioCenter, SplitRatioMax)

        fun nearestDetent(value: Float): Float =
            Detents.minBy { abs(it - value) }

        fun flingTarget(current: Float, velocity: Float): Float {
            if (abs(velocity) < FlingVelocityThreshold) return nearestDetent(current)
            // Only a very fast flick jumps across two detents; a normal/small flick steps one.
            if (abs(velocity) >= StrongFlingVelocity) {
                return if (velocity > 0f) SplitRatioMax else SplitRatioMin
            }
            return if (velocity > 0f) {
                Detents.firstOrNull { it > current + 0.03f } ?: SplitRatioMax
            } else {
                Detents.lastOrNull { it < current - 0.03f } ?: SplitRatioMin
            }
        }
    }
}

/** Remembers the sticky two-pane split state, defaulting to 60/40 when no post is open. */
@Composable
fun rememberSplitRatioState(hasThread: Boolean = false): SplitRatioState {
    val size = LocalWindowInfo.current.containerSize
    val landscape = size.width > size.height
    return remember(landscape) {
        SplitRatioState(if (hasThread) SplitRatioState.FirstPostRatio else SplitRatioState.EmptyThreadRatio)
    }
}

/**
 * Center pill handle for resizing two seamless side-by-side panes, modeled after Harmonic-HN's
 * SplitPaneViewport grip: 4×32dp at rest, expanding to 8×42dp in primary on touch/drag, with
 * a 48×64dp touch target centered over the divider gap.
 */
@Composable
fun SplitPaneHandle(
    split: PaneSplit,
    state: SplitRatioState,
    modifier: Modifier = Modifier,
    /** A hinge-pinned split can't resize: the handle only swaps the panes on long-press. */
    swapOnly: Boolean = false,
    /** Called on long-press: swaps which side the app and the threads sit on. */
    onSwap: (() -> Unit)? = null,
    /** The panes' swap, so the handle glides across with the gap. */
    swap: PaneSwapState? = null,
) {
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var flingJob by remember { mutableStateOf<Job?>(null) }
    val usablePx = with(density) { (split.start + split.end).toPx() }
    var pressed by remember { mutableStateOf(false) }
    val active = pressed || state.dragging
    val handleWidth by animateDpAsState(
        if (active) 8.dp else 4.dp,
        tween(150, easing = FastOutSlowInEasing),
        label = "splitHandleWidth",
    )
    val handleHeight by animateDpAsState(
        if (active) 42.dp else 32.dp,
        tween(150, easing = FastOutSlowInEasing),
        label = "splitHandleHeight",
    )
    val handleColor by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        tween(150, easing = FastOutSlowInEasing),
        label = "splitHandleColor",
    )
    val pct = (state.ratio * 100).roundToInt()
    // The handle sits in the middle of the gap between the panes. A swapped resizable split
    // mirrors the panes, so the gap — and the handle with it — moves to the far side; over a
    // physical hinge the gap never moves, and the handle stays on the hinge.
    val nearX = split.start + split.gap / 2
    val farX = split.end + split.gap / 2
    val gapX = if (split.swapped && !split.hinge) farX else nearX
    val dir = if (rtl) -1f else 1f
    Box(
        modifier = modifier
            .offset(x = gapX - 24.dp)
            .graphicsLayer {
                if (swap != null) {
                    if (!split.hinge) {
                        translationX = dir * (lerp(nearX, farX, swap.progress.value) - gapX).toPx()
                    }
                    // Step out of the way while the two lifted panes cross over the divider, then
                    // reappear in the new gap as they settle.
                    val l = swap.lift
                    if (l > 0f) {
                        alpha = (1f - l * 1.4f).coerceIn(0f, 1f)
                        scaleY = 1f - l * 0.25f
                    }
                }
            }
            .size(48.dp, 64.dp)
            .semantics {
                contentDescription = "Adjust split ratio"
                stateDescription = "$pct% list, ${100 - pct}% thread"
                progressBarRangeInfo = ProgressBarRangeInfo(state.ratio, SplitRatioState.SplitRatioMin..SplitRatioState.SplitRatioMax)
                setProgress { state.setAndPersist(it); true }
                if (onSwap != null) onClick(label = "Swap panes") { onSwap(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = true
                    try {
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                        } while (event.changes.any { it.pressed })
                    } finally {
                        pressed = false
                    }
                }
            }
            .draggable(
                orientation = Orientation.Horizontal,
                reverseDirection = rtl,
                enabled = !swapOnly,
                state = rememberDraggableState { delta ->
                    // Swapped, the panes are mirrored: the boundary still follows the finger,
                    // which feeds the split the opposite ratio change.
                    val drag = if (split.swapped) -delta else delta
                    if (usablePx > 0f && state.dragBy(drag / usablePx)) Haptics.tap(view)
                },
                onDragStarted = {
                    flingJob?.cancel()
                    state.startDrag()
                },
                onDragStopped = { velocity ->
                    val signed = if (rtl) -velocity else velocity
                    val ratioVelocity = if (usablePx > 0f) (if (split.swapped) -signed else signed) / usablePx else 0f
                    flingJob?.cancel()
                    flingJob = scope.launch {
                        state.flingAndSettle(ratioVelocity) { Haptics.tap(view) }
                    }
                },
            )
            .then(
                // Long-press (held without moving) swaps the panes; a drag still resizes, and
                // moving past the slop cancels the long-press.
                if (onSwap != null) Modifier.pointerInput(onSwap) {
                    detectTapGestures(
                        onLongPress = {
                            Haptics.tap(view)
                            onSwap()
                        },
                    )
                } else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(handleWidth, handleHeight)
                .background(handleColor, RoundedCornerShape(percent = 50)),
        )
    }
}

/**
 * The split for this window, or null for one pane. Recomputed as the window or its folds change
 * (spanning the Duo, unfolding, rotating) without recreating the activity: KestrelActivity
 * handles those configuration changes itself.
 */
@Composable
fun rememberPaneSplit(customRatio: Float? = null): PaneSplit? {
    val activity = LocalActivity.current
    val layoutFlow = remember(activity) {
        activity?.let { WindowInfoTracker.getOrCreate(it).windowLayoutInfo(it) }
    }
    val layoutInfo = layoutFlow?.collectAsStateWithLifecycle(initialValue = null)?.value
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    // The last fold seen, and the window size it was seen at. Spanning, the window widens a beat
    // before the hinge is reported; until it is, a window that size still has that hinge, so the
    // panes don't flash a tablet split first and then jump to the hinge.
    // The Surface Duo's hinge, which its newer (community) builds report as a zero-width,
    // seamless fold through the middle: really 84px between two separate screens.
    val duoHinge = with(density) { if (IsSurfaceDuo) DuoHingePx.toDp() else 0.dp }
    val known = remember { arrayOfNulls<Pair<androidx.compose.ui.unit.IntSize, FoldingFeature>>(1) }
    return remember(layoutInfo, size, density, customRatio) {
        with(density) {
            val width = size.width.toDp()
            val height = size.height.toDp()
            val reported = layoutInfo?.displayFeatures?.filterIsInstance<FoldingFeature>()
            reported?.firstOrNull()?.let { known[0] = size to it }
            val folds = reported?.takeIf { it.isNotEmpty() }
                ?: listOfNotNull(known[0]?.takeIf { it.first == size }?.second)
            val spannedSize = known[0]?.first == size || (IsSurfaceDuo && maxOf(size.width, size.height) > DuoSpannedPx)
            val vertical = folds.firstOrNull {
                it.orientation == FoldingFeature.Orientation.VERTICAL &&
                    it.bounds.left.toDp() >= MinPaneWidth && width - it.bounds.right.toDp() >= MinPaneWidth
            }
            // A flat, seamless horizontal fold across a wide screen reads better side by side;
            // a hinge, a half-open fold, or a narrow window (the rotated Duo) stacks at it.
            val horizontal = folds.firstOrNull {
                it.orientation == FoldingFeature.Orientation.HORIZONTAL &&
                    it.bounds.top.toDp() >= MinPaneHeight && height - it.bounds.bottom.toDp() >= MinPaneHeight &&
                    (it.isSeparating || it.state == FoldingFeature.State.HALF_OPENED || width < ExpandedWidth)
            }
            // On the Duo the fold is reported a moment after the first frame: spanned (a window
            // across both screens), start at the hinge rather than flash a tablet split first.
            if (layoutInfo == null && IsSurfaceDuo && maxOf(size.width, size.height) > DuoSpannedPx) {
                val stacked = size.height > size.width
                val (start, gap) = gutter((if (stacked) height else width) / 2, (if (stacked) height else width) / 2, duoHinge)
                return@with PaneSplit(start, gap, (if (stacked) height else width) - start - gap, stacked = stacked, hinge = true)
            }
            when {
                vertical != null && height >= MinSplitHeight -> {
                    val isHinge = vertical.isHinge()
                    if (isHinge) {
                        val (start, gap) = gutter(vertical.bounds.left.toDp(), vertical.bounds.right.toDp(), duoHinge)
                        PaneSplit(start, gap, width - start - gap, hinge = true)
                    } else {
                        resizableSplit(width, (customRatio ?: 0.5f).coerceIn(SplitRatioState.ElasticMin, SplitRatioState.ElasticMax))
                    }
                }
                horizontal != null -> {
                    val (start, gap) = gutter(horizontal.bounds.top.toDp(), horizontal.bounds.bottom.toDp(), duoHinge)
                    PaneSplit(start, gap, height - start - gap, stacked = true, hinge = horizontal.isHinge())
                }
                // Wide seamless window (tablet, or single-screen Duo in landscape): resizable two panes.
                !spannedSize && width >= ExpandedWidth && height >= MinSplitHeight -> {
                    resizableSplit(width, (customRatio ?: SplitRatioState.DefaultSplitRatio)
                        .coerceIn(SplitRatioState.ElasticMin, SplitRatioState.ElasticMax))
                }
                else -> null
            }
        }
    }
}

/** A Surface Duo (or Duo 2): two screens either side of a hinge, whatever its fold reports. */
private val IsSurfaceDuo = android.os.Build.MANUFACTURER.equals("Microsoft", ignoreCase = true) &&
    android.os.Build.DEVICE.startsWith("duo")

/** The Duo's hinge, in pixels: what Microsoft's own builds reported as the fold's bounds. */
private const val DuoHingePx = 84

/** Longer than one Duo screen (1800px): the window spans both. */
private const val DuoSpannedPx = 2400

/** A gap between two separate screens, not a crease: a dialog across it is cut in two. */
private fun FoldingFeature.isHinge() = isSeparating || bounds.width() > 0 && bounds.height() > 0 || IsSurfaceDuo

/**
 * The start pane's size and the gap for a fold spanning [from] to [to]: a gutter at least
 * FoldGutter across, centred on the fold, since some devices report a hinge (or a crease) as a
 * zero-width line; at least [least] across, for a hinge we know is wider.
 */
private fun gutter(from: Dp, to: Dp, least: Dp): Pair<Dp, Dp> {
    val gap = maxOf(to - from, FoldGutter, least)
    return ((from + to) / 2 - gap / 2) to gap
}

/*
 * The unfold, after TwoPane's: when the window goes from one screen to two (the Duo opened out,
 * the app spanned), both panes swing open from the hinge like a book's covers, on a spring that
 * carries them a touch past flat before they settle. Progress runs 0 (shut) to 1 (open flat) and
 * is read only in the draw phase, so it costs redraws, never recomposition.
 */

/** Unfold progress for [split], which starts from shut whenever the window spans a hinge. */
@Composable
fun rememberUnfold(split: PaneSplit?): () -> Float {
    val spanned = split != null && split.hinge && !split.stacked
    val was = remember { mutableStateOf(spanned) }
    val unfold = remember(spanned) { Animatable(if (spanned && !was.value) 0f else 1f) }
    SideEffect { was.value = spanned }
    LaunchedEffect(unfold) {
        if (unfold.value < 1f) {
            // The second screen is still lighting up as the window spans: wait until it's on,
            // so the swing plays out where it can be seen.
            delay(250)
            unfold.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 90f))
        }
    }
    return remember(unfold) { { unfold.value } }
}

/*
 * Compose draws the whole window as one View, so every frame of one pane (a scroll, a ripple)
 * redraws the other as well. The pane not in use is kept as an offscreen layer instead: drawn
 * once into a texture and then just copied, until something in it changes. On the Duo that's
 * half of a 2784×1800 window that no longer paints its backgrounds, cards and text every frame.
 */

/** The start pane, hinged on its edge at the fold: tips back a little. [cached]: not in use. */
fun Modifier.unfoldStart(unfold: () -> Float, cached: () -> Boolean, swapped: Boolean = false): Modifier = graphicsLayer {
    compositingStrategy = if (cached()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    val p = unfold()
    if (p != 1f) {
        // Swapped, the pane sits on the far side: the fold is at its leading edge instead.
        rotationY = if (swapped) (1f - p) * 28f else -(1f - p) * 28f
        transformOrigin = if (swapped) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)
        cameraDistance = 30f * density
        alpha = (0.35f + p).coerceIn(0f, 1f)
    }
}

/** The end pane, hinged on its edge at the fold: swings in from edge-on. [cached]: not in use. */
fun Modifier.unfoldEnd(unfold: () -> Float, cached: () -> Boolean, swapped: Boolean = false): Modifier = graphicsLayer {
    compositingStrategy = if (cached()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    val p = unfold()
    if (p != 1f) {
        rotationY = if (swapped) -(1f - p) * 92f else (1f - p) * 92f
        transformOrigin = if (swapped) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
        cameraDistance = 30f * density
        alpha = (p * 2.5f).coerceIn(0f, 1f)
    }
}

/**
 * Moves a window-centred overlay (a dialog, a bottom sheet) into one pane when the split has a
 * hinge, so it isn't cut in two by it: into the end pane from a thread, else the start pane.
 * Centred over [windowWidth], an overlay shifts by the distance between the window's centre and
 * the pane's.
 */
@Composable
fun Modifier.clearOfHinge(): Modifier {
    val split = LocalPaneSplit.current?.takeIf { it.hinge } ?: return this
    val inEnd = LocalInEndPane.current
    val total = split.start + split.gap + split.end
    val paneCentre = if (split.swapped) {
        // Mirrored: the end pane is on the near side, the start pane on the far one.
        if (inEnd) split.end / 2 else total - split.start / 2
    } else {
        if (inEnd) split.endOffset + split.end / 2 else split.start / 2
    }
    val shift = paneCentre - total / 2
    return if (split.stacked) this.offset(y = shift) else this.offset(x = shift)
}

/**
 * The size of the pane this is composed in, for things sized as a share of the screen (a swipe's
 * reach, a sheet's height, how wide to decode a feed image). On one pane it's the configuration's
 * screen size, as before; on two, the pane's own.
 */
@Composable
fun paneSize(): androidx.compose.ui.unit.DpSize {
    val split = LocalPaneSplit.current
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    if (split == null) return androidx.compose.ui.unit.DpSize(config.screenWidthDp.dp, config.screenHeightDp.dp)
    val window = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.let { androidx.compose.ui.unit.DpSize(it.width.toDp(), it.height.toDp()) } }
    val along = if (LocalInEndPane.current) split.end else split.start
    return if (split.stacked) window.copy(height = along) else window.copy(width = along)
}

/**
 * A page's own fill: [color], or transparent when it's the root Surface's colour, already painted
 * underneath (KestrelActivity). Painting it again is a whole screen of overdraw every frame.
 */
@Composable
fun pageFill(color: androidx.compose.ui.graphics.Color = androidx.compose.material3.MaterialTheme.colorScheme.background): androidx.compose.ui.graphics.Color =
    if (color == androidx.compose.material3.MaterialTheme.colorScheme.surface) androidx.compose.ui.graphics.Color.Transparent else color

/** The floating nav pill's live state, handed up to [NavDock] by the active page. */
data class NavPillState(
    val selected: Int,
    val unread: Int,
    val order: List<Int>,
    val inboxInProfile: Boolean,
    val showLabels: Boolean,
    val outline: Boolean,
    val onSelected: (Int) -> Unit,
)

/**
 * Anchors the floating nav pill outside the NavHost so it never duplicates or animates
 * in/out when navigating between Home and a subreddit. In laptop posture (panes stacked
 * across a hinge), [external] is true and the pill is drawn on the bottom screen instead
 * of the main pane's bottom edge.
 */
class NavDock {
    private val entries = mutableStateListOf<Pair<Any, NavPillState>>()

    /** True when the pill lives on the bottom screen (laptop posture), not in the main pane. */
    var external by mutableStateOf(false)

    /** The active nav pill state (topmost registered page), or null when none. */
    val state: NavPillState? get() = entries.lastOrNull()?.second

    fun put(owner: Any, state: NavPillState) {
        val i = entries.indexOfFirst { it.first === owner }
        if (i >= 0) entries[i] = owner to state else entries.add(owner to state)
    }

    fun remove(owner: Any) {
        entries.removeAll { it.first === owner }
    }
}

/** The app's anchored [NavDock], hosted outside the NavHost by KestrelActivity. */
val LocalNavDock = staticCompositionLocalOf<NavDock?> { null }
