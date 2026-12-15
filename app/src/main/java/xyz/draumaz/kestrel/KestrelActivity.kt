package xyz.draumaz.kestrel

import xyz.draumaz.kestrel.feature.auth.SETUP_DONE
import xyz.draumaz.kestrel.feature.auth.needsSetup
import xyz.draumaz.kestrel.feature.auth.SetupScreen
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.Easing
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import xyz.draumaz.kestrel.feature.feed.CustomFeedsScreen
import xyz.draumaz.kestrel.feature.about.WhatsNewScreen
import android.annotation.SuppressLint
import android.view.KeyEvent
import android.view.MotionEvent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.OneShotPreDrawListener
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.graphicsLayer
import xyz.draumaz.kestrel.feature.home.FloatingNav
import xyz.draumaz.kestrel.ui.BottomFade
import xyz.draumaz.kestrel.ui.NavPillState
import androidx.navigation.toRoute
import xyz.draumaz.kestrel.auth.OAuthFlow
import xyz.draumaz.kestrel.auth.SessionState
import xyz.draumaz.kestrel.core.isRedditHost
import xyz.draumaz.kestrel.core.redditUrlInText
import xyz.draumaz.kestrel.core.LauncherShortcuts
import xyz.draumaz.kestrel.core.routeForRedditUrl
import xyz.draumaz.kestrel.core.isShareLink
import xyz.draumaz.kestrel.core.resolveShareLink
import xyz.draumaz.kestrel.core.isRedditMediaHost
import xyz.draumaz.kestrel.feature.post.VolumeKeys
import xyz.draumaz.kestrel.feature.auth.LoginScreen
import xyz.draumaz.kestrel.feature.auth.WebLoginScreen
import xyz.draumaz.kestrel.feature.compose.SubmitScreen
import xyz.draumaz.kestrel.feature.feed.HistoryScreen
import xyz.draumaz.kestrel.feature.post.SummariesScreen
import xyz.draumaz.kestrel.feature.feed.ManageMultiredditScreen
import xyz.draumaz.kestrel.feature.feed.MultiredditScreen
import xyz.draumaz.kestrel.feature.feed.OfflineScreen
import xyz.draumaz.kestrel.feature.feed.SavedScreen
import xyz.draumaz.kestrel.feature.feed.SearchScreen
import xyz.draumaz.kestrel.feature.feed.FrontpageScreen
import xyz.draumaz.kestrel.feature.feed.SubredditScreen
import xyz.draumaz.kestrel.settings.postsTabKey
import xyz.draumaz.kestrel.feature.feed.UserScreen
import xyz.draumaz.kestrel.feature.home.HomeScreen
import xyz.draumaz.kestrel.feature.home.SideBarPage
import xyz.draumaz.kestrel.nav.SIDE_BAR_PAGE
import xyz.draumaz.kestrel.feature.compose.DraftsScreen
import xyz.draumaz.kestrel.feature.inbox.NotificationActivityScreen
import xyz.draumaz.kestrel.feature.inbox.ComposeMessageScreen
import xyz.draumaz.kestrel.feature.inbox.MessageThreadScreen
import xyz.draumaz.kestrel.feature.inbox.ConversationScreen
import xyz.draumaz.kestrel.feature.media.MediaViewerHost
import xyz.draumaz.kestrel.feature.post.PostDetailScreen
import xyz.draumaz.kestrel.feature.settings.ContentFiltersScreen
import xyz.draumaz.kestrel.feature.settings.ManageForYouScreen
import xyz.draumaz.kestrel.feature.settings.PolicyScreen
import xyz.draumaz.kestrel.feature.settings.SettingsScreen
import xyz.draumaz.kestrel.feature.web.RedditWebScreen
import xyz.draumaz.kestrel.nav.AppNavigator
import xyz.draumaz.kestrel.nav.LocalNavigator
import xyz.draumaz.kestrel.nav.LocalScreenTransition
import xyz.draumaz.kestrel.nav.LocalSearchOpenedFrom
import xyz.draumaz.kestrel.nav.LocalSharedTransition
import xyz.draumaz.kestrel.nav.Route
import xyz.draumaz.kestrel.nav.ScreenTransition
import xyz.draumaz.kestrel.nav.ViewerStack
import xyz.draumaz.kestrel.ui.OverlayHost
import xyz.draumaz.kestrel.ui.theme.KestrelTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import xyz.draumaz.kestrel.core.Analytics
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.PathEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavHostController
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.compose.runtime.SideEffect
import xyz.draumaz.kestrel.core.AppIcon
import xyz.draumaz.kestrel.ui.AppIconPreview
import xyz.draumaz.kestrel.ui.LocalInEndPane
import xyz.draumaz.kestrel.ui.LocalPaneSplit
import xyz.draumaz.kestrel.ui.LocalNavDock
import xyz.draumaz.kestrel.ui.NavDock
import xyz.draumaz.kestrel.ui.LocalOpenThread
import xyz.draumaz.kestrel.ui.MorphingBlob
import xyz.draumaz.kestrel.ui.PaneSplit
import xyz.draumaz.kestrel.feature.home.LocalFloatingNav
import xyz.draumaz.kestrel.ui.SplitPaneHandle
import xyz.draumaz.kestrel.ui.PaneSwapState
import xyz.draumaz.kestrel.ui.SwapRole
import xyz.draumaz.kestrel.ui.paneSwap
import xyz.draumaz.kestrel.ui.paneSwapBackdrop
import xyz.draumaz.kestrel.ui.rememberPaneSwap
import xyz.draumaz.kestrel.ui.SplitRatioState
import xyz.draumaz.kestrel.ui.rememberPaneSplit
import xyz.draumaz.kestrel.ui.rememberSplitRatioState
import xyz.draumaz.kestrel.ui.rememberUnfold
import xyz.draumaz.kestrel.ui.unfoldEnd
import xyz.draumaz.kestrel.ui.unfoldStart

/** Once per process (the activity can be recreated). */
private var appStartTracked = false

/** Set once the first KestrelActivity of this process has been created. */
private var activityCreatedInProcess = false

class KestrelActivity : ComponentActivity() {
    /** The latest incoming deep link (VIEW or share intent), consumed by the UI. */
    private val pendingLink = MutableStateFlow<Uri?>(null)
    private var lastLink: String? = null
    private var lastLinkAt = 0L
    private var lastInboxSync = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        xyz.draumaz.kestrel.feature.digest.DigestNotifications.reschedule(this, keep = true)
        xyz.draumaz.kestrel.feature.media.Unmetered.watch(applicationContext)
        // Keep the splash up until the stored session is read (one keystore read).
        splash.setKeepOnScreenCondition { app.session.state.value == SessionState.Loading }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        // Restored after Android killed the app in the background (a swipe
        // away from Recents starts fresh, with no saved state).
        // (Only the first activity of the process: a later recreation, e.g. a
        // configuration change, also has saved state but a live process.)
        if (savedInstanceState != null && !activityCreatedInProcess) app.restoredProcess = true
        activityCreatedInProcess = true
        if (savedInstanceState == null) {
            prestartFrontpage()
            trackAppStarted()
            // Reopened from Recents after the process died: the launch intent is
            // the old one (e.g. a notification tap) — don't replay it.
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) handleIntent(intent)
        }
        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            KestrelTheme(settings) { AppRoot(pendingLink) }
            // Once Compose has drawn, its root Surface covers the whole window: the window's own
            // background would only be painted underneath it, a full screen of overdraw a frame.
            LaunchedEffect(Unit) {
                withFrameNanos { }
                withFrameNanos { }
                window.setBackgroundDrawable(null)
            }
        }
        xyz.draumaz.kestrel.feature.media.keepStatusBarSpace(findViewById(android.R.id.content))
        // Load-time stats: from the process starting to the first frame (once per process).
        OneShotPreDrawListener.add(window.decorView) { Analytics.firstFrameDrawn() }
    }

    private val navDeadzone = xyz.draumaz.kestrel.ui.NavHandleDeadzone()

    // A touch that starts on the system nav handle's strip (Circle to Search) taps nothing here.
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean =
        navDeadzone.swallows(window.decorView, ev) || super.dispatchTouchEvent(ev)

    // Settings → Volume keys move between comments: a thread on screen takes
    // volume up / down (press and release both, so the volume doesn't change),
    // unless a media viewer is open — its video keeps the volume keys.
    private fun volumeNavigation(keyCode: Int): ((Boolean) -> Boolean)? {
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) return null
        if (!app.settings.value.volumeKeyNavigation || app.navigatorOrNull?.viewers?.isOpen == true) return null
        return VolumeKeys.handler
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val h = volumeNavigation(keyCode) ?: return super.onKeyDown(keyCode, event)
        h(keyCode == KeyEvent.KEYCODE_VOLUME_UP)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        if (volumeNavigation(keyCode) != null) true else super.onKeyUp(keyCode, event)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /**
     * Anonymous: which login method this install uses. Sent from the activity,
     * not Application.onCreate — that also runs for the background inbox poll,
     * which would count as a launch every 15 minutes.
     */
    private fun trackAppStarted() {
        if (appStartTracked) return
        appStartTracked = true
        app.scope.launch {
            val username = app.secureStore.username()
            val method = when {
                username.isNullOrEmpty() -> "logged_out"
                app.secureStore.authMode() == "web" -> "website"
                else -> "api"
            }
            // Which frontpage feed this install uses (and whether Reddit Home is
            // allowed at all), to see how many actually use Home.
            val s = app.settings.value
            val feed = when {
                s.postsTabAll -> "all"
                s.redditHomeAllowed && s.redditHomeFeed -> "home"
                s.forYouFeed && s.blendHome && s.redditHomeAllowed -> "blend"
                s.forYouFeed -> "for_you"
                else -> "frontpage"
            }
            Analytics.track("app_started", mapOf("login_method" to method, "feed" to feed, "home_allowed" to s.redditHomeAllowed))
        }
    }

    /**
     * Starts loading the frontpage (For You's sources, or Reddit Home's hidden
     * browser) as soon as the stored session is read, while the splash and
     * first frame are still being set up, instead of when Home first composes.
     * Not in Application.onCreate: that also runs for the background inbox poll.
     */
    private fun prestartFrontpage() {
        app.scope.launch {
            val s = app.session.state.first { it != SessionState.Loading } as? SessionState.LoggedIn ?: return@launch
            // After the account's stores are loaded: that also resets the feeds.
            app.loadedIdentity.first { it == s.session.identity }
            app.feed.controller(app.settings.value.postsTabKey).start()
        }
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        if (app.inbox.handleLaunchIntent(intent)) return
        // The launcher's Home shortcut (#317): back to Home from wherever the app was.
        if (intent.action == LauncherShortcuts.ACTION_HOME) {
            LauncherShortcuts.report(this, "home")
            pendingLink.value = HOME_SHORTCUT
            return
        }
        // "Open in Kestrel" in another app's share sheet: the link is in the text.
        val shared = intent.action == Intent.ACTION_SEND
        val uri = (if (shared) redditUrlInText(intent.getStringExtra(Intent.EXTRA_TEXT))?.let(Uri::parse) else intent.data)
            ?: return
        if (!shared && intent.action != Intent.ACTION_VIEW || !isRedditHost(uri.host)) return
        if (intent.action == Intent.ACTION_VIEW) {
            (routeForRedditUrl(uri) as? Route.Subreddit)?.let { LauncherShortcuts.report(this, "r/${it.name.lowercase()}") }
        }
        // Dedupe: the same link can arrive twice in a row (cold start +
        // resume) — but tapping it again later must still open it.
        val now = System.currentTimeMillis()
        if (uri.toString() == lastLink && now - lastLinkAt < 2_000) return
        lastLink = uri.toString()
        lastLinkAt = now
        pendingLink.value = uri
    }

    override fun onPause() {
        super.onPause()
        OAuthFlow.onAppPaused()
    }

    override fun onStart() {
        super.onStart()
        app.forYou.redditHome.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        // The hidden Reddit Home page keeps running its scripts otherwise.
        app.forYou.redditHome.onAppBackground()
        app.forYou.flush() // For You's batched stats: Android may end the app from here
        Analytics.flushPostsOpened()
    }

    override fun onResume() {
        super.onResume()
        OAuthFlow.onAppResumed()
        // Re-read the keystore to restore auth after background/resume.
        app.session.reload()
        // Re-sync the inbox (items read elsewhere show as read), at most every 2 minutes.
        val now = System.currentTimeMillis()
        if (now - lastInboxSync > 2 * 60_000) {
            lastInboxSync = now
            app.inbox.onAppResumed()
        }
    }
}

@Composable
private fun AppRoot(pendingLink: MutableStateFlow<Uri?>) {
    val context = LocalContext.current
    val controller = rememberNavController()
    val scope = rememberCoroutineScope()
    val viewers = rememberSaveable(saver = ViewerStack.Saver) { ViewerStack() }
    val navigator = remember(controller) { AppNavigator(context, controller, scope, viewers) }
    DisposableEffect(navigator) {
        app.navigatorOrNull = navigator
        onDispose { if (app.navigatorOrNull === navigator) app.navigatorOrNull = null }
    }
    val session by app.session.state.collectAsStateWithLifecycle()
    val link by pendingLink.collectAsStateWithLifecycle()

    if (session == SessionState.Loading) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    val loggedIn = session is SessionState.LoggedIn
    // A transient keystore read failure can momentarily read as logged out;
    // don't bounce a known account to the login screen.
    val showHome = loggedIn || app.session.hasAccount
    // A fresh install starts with the setup (#114), then sign-in.
    val start: Route = remember { if (showHome) Route.Home else if (needsSetup()) Route.Setup else Route.Login }

    LaunchedEffect(showHome) {
        val route = controller.currentDestination?.route.orEmpty()
        val atLogin = route.contains("Login") || route.contains("Setup")
        // Someone who already has an account never sees the setup, even after signing out.
        if (showHome && needsSetup()) app.prefs.setBool(SETUP_DONE, true)
        if (showHome && atLogin) navigator.resetTo(Route.Home)
        if (!showHome && !atLogin) navigator.resetTo(Route.Login)
    }
    LaunchedEffect(link, showHome) {
        val uri = link ?: return@LaunchedEffect
        if (!showHome) return@LaunchedEffect
        // Clearing the link re-keys this effect, so the work (a share link
        // resolves over the network) runs on the navigator's scope, not here.
        pendingLink.value = null
        if (uri == HOME_SHORTCUT) {
            navigator.resetTo(Route.Home)
            return@LaunchedEffect
        }
        navigator.scope.launch {
            // Share links (/r/<sub>/s/<code>) redirect to the real post first.
            val target = if (isShareLink(uri)) resolveShareLink(uri) ?: uri else uri
            when {
                // i.redd.it / v.redd.it / preview.redd.it: straight into the viewer.
                isRedditMediaHost(target.host) -> navigator.openLink(target.toString())
                else -> routeForRedditUrl(target)?.let(navigator::push)
                    // A reddit page Kestrel can't show (wiki, settings…): the browser,
                    // keeping whatever was open here.
                    ?: navigator.openInBrowser(target)
            }
        }
    }

    // The threads open in the end pane, so they can move to the main pane if it goes away.
    val detailThreads = remember { mutableStateListOf<Route.Post>() }
    val hasThread = detailThreads.isNotEmpty()
    // Two panes on tablets and across a foldable's fold or the Surface Duo's hinge: the app in
    // the start pane, threads in the end pane beside it. Signed out, one pane.
    val splitRatio = rememberSplitRatioState(hasThread = hasThread)
    // Long-pressing the split handle swaps which side the app and the threads sit on; the panes
    // lift and pass each other on the way (paneSwap), read only in the draw phase.
    val (paneSwap, togglePaneSwap) = rememberPaneSwap()
    val split = rememberPaneSplit(splitRatio.ratio).takeIf { showHome }
        ?.let { if (paneSwap.swapped && !it.stacked) it.copy(swapped = true) else it }
    val unfold = rememberUnfold(split)
    // Auto-glide the resizable split to 40/60 on every post tap (the thread reads best wide, the
    // feed keeps browsing narrow), and back to 60/40 when no threads are open. A hand-dragged
    // split wins: once the handle has been moved by hand, taps stop snapping it back until the
    // last thread closes.
    var hadThread by remember { mutableStateOf(hasThread) }
    var lastThread by remember { mutableStateOf(detailThreads.lastOrNull()?.postId) }
    var userGlide by remember { mutableIntStateOf(splitRatio.userMoves) }
    LaunchedEffect(detailThreads.lastOrNull()?.postId, split?.resizable) {
        val top = detailThreads.lastOrNull()?.postId
        if (split?.resizable == true && !splitRatio.dragging) {
            when {
                top == null -> {
                    if (hadThread) splitRatio.animateTo(SplitRatioState.EmptyThreadRatio)
                    // The next thread starts fresh: a drag since then no longer counts against it.
                    userGlide = splitRatio.userMoves
                }
                top != lastThread && (!hadThread || splitRatio.userMoves == userGlide) ->
                    splitRatio.animateTo(SplitRatioState.FirstPostRatio)
            }
        }
        hadThread = hasThread
        lastThread = top
    }

    // Tapping the floating nav pill asks for the feed's company: glide the resizable split to
    // 60/40 (wide list, thread tucked away). Hinge-pinned splits (the Duo, folded devices) can't
    // move, and a drag in flight keeps its course.
    fun pillSelected(index: Int, select: (Int) -> Unit) {
        select(index)
        if (split?.resizable == true && !splitRatio.dragging) {
            navigator.scope.launch { splitRatio.animateTo(SplitRatioState.EmptyThreadRatio) }
        }
    }
    LaunchedEffect(split != null) {
        if (split != null) {
            // Spanned (or the window widened): threads on top of the main pane move across.
            val moved = ArrayDeque<Route.Post>()
            while (controller.currentBackStackEntry?.destination?.hasRoute<Route.Post>() == true) {
                moved.addFirst(controller.currentBackStackEntry!!.toRoute<Route.Post>())
                controller.popBackStack()
            }
            val detail = snapshotFlow { navigator.detail }.first { it != null }!!
            moved.forEach { detail.controller.navigate(it) }
        } else if (detailThreads.isNotEmpty()) {
            // Back to one screen: the threads that were open beside the app come along, on top.
            detailThreads.toList().forEach { controller.navigate(it) }
            detailThreads.clear()
        }
    }

    // Back acts on the pane in use: while it's the thread pane, with a thread open, only that
    // pane's pages (and their back handlers) take it; otherwise only the main pane's. Home's
    // always takes Back (it never leaves the app), so without this a thread could only be closed
    // with its own arrow.
    val threadTakesBack = split != null && navigator.threadPaneActive && detailThreads.isNotEmpty()

    // Anchors the floating nav pill outside NavHost so it stays fixed across Home ↔ Subreddit.
    // Stacked across a hinge (laptop posture), it moves to the bottom screen instead.
    val navDock = remember { NavDock() }
    val docked = split?.takeIf { it.stacked && it.hinge }
    navDock.external = docked != null
    val currentEntry by controller.currentBackStackEntryAsState()
    val onNavPage = currentEntry?.destination?.let {
        it.hasRoute<Route.Home>() || it.hasRoute<Route.Subreddit>()
    } == true
    val pillState = navDock.state
    var lastPill by remember { mutableStateOf<NavPillState?>(null) }
    if (pillState != null) lastPill = pillState
    val showPill = onNavPage && pillState != null

    // Screen stats: the kind of screen shown ("Subreddit", "Post"), never what's on it.
    DisposableEffect(controller) {
        val listener = androidx.navigation.NavController.OnDestinationChangedListener { _, dest, _ ->
            Analytics.route(dest.route?.substringBefore('/')?.substringBefore('?')?.substringAfterLast('.'))
        }
        controller.addOnDestinationChangedListener(listener)
        onDispose { controller.removeOnDestinationChangedListener(listener) }
    }
    LaunchedEffect(viewers) {
        snapshotFlow { viewers.entries.lastOrNull { !it.closing }?.viewer?.let { it::class.simpleName + "Viewer" } }
            .distinctUntilChanged().collect { Analytics.viewer(it) }
    }

    CompositionLocalProvider(
        LocalNavigator provides navigator,
        LocalPaneSplit provides split,
        LocalNavDock provides navDock,
        LocalOpenThread provides if (split != null) detailThreads.lastOrNull()?.postId else null,
    ) {
        // A Surface (not a plain background) so content colour = onSurface everywhere.
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Box(
                Modifier.fillMaxSize().paneSwapBackdrop(paneSwap),
            ) {
            // In seamless resizable two-pane, the nav pill sits outside the clipped start pane
            // (so it is never clipped during elastic resize overshoot) while still matching
            // startPane's width so it stays centred in the left pane at every split size; on a
            // physical hinge it stays in startPane (side-by-side) or endPane (laptop posture)
            // so it never straddles the hinge.
            val pillInStartPane = split != null && split.hinge && !split.stacked
            val pillInWindow = split == null || split.resizable
            // Always this one Box, split or not, so spanning never recreates the app's pages.
            Box(
                (split?.startPane ?: Modifier.fillMaxSize())
                    .then(
                        if (split != null) {
                            Modifier.paneSwap(split, paneSwap, SwapRole.App)
                                .unfoldStart(unfold, { navigator.threadPaneActive }, split.swapped)
                                .paneInsets(split, end = false)
                        } else Modifier,
                    )
                    .notePane(navigator, end = false),
            ) {
                PaneBack(enabled = !threadTakesBack) { AppNavHost(controller, start) }
                if (pillInStartPane) {
                    AnimatedVisibility(
                        visible = showPill,
                        modifier = Modifier.fillMaxSize(),
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(120)),
                    ) {
                        val pill = pillState ?: lastPill
                        if (pill != null) {
                            Box(Modifier.fillMaxSize()) {
                                BottomFade(Modifier.align(Alignment.BottomCenter))
                                FloatingNav(
                                    selected = pill.selected,
                                    unread = pill.unread,
                                    order = pill.order,
                                    inboxInProfile = pill.inboxInProfile,
                                    showLabels = pill.showLabels,
                                    outline = pill.outline,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    onSelected = { pillSelected(it, pill.onSelected) },
                                )
                            }
                        }
                    }
                }
            }
            if (split != null) {
                val dockedPill = if (docked != null && showPill) pillState else null
                // The thread's floating buttons rise above the docked nav in laptop posture (aboveFloatingNav).
                CompositionLocalProvider(LocalFloatingNav provides (docked != null && showPill)) {
                    PaneBack(enabled = threadTakesBack) {
                        // Beneath the app pane, which passes over it when the two swap sides.
                        ThreadPane(
                            split, navigator, viewers, detailThreads,
                            Modifier.zIndex(-1f).unfoldEnd(unfold, { !navigator.threadPaneActive }, split.swapped),
                            paneSwap,
                        )
                    }
                }
                if (docked != null && dockedPill != null) {
                    // Over the thread pane; it works the main pane, so a touch makes that the one in use.
                    // Only the pill takes touches: the rest of the screen is the thread's.
                    Box(docked.endPane) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .notePane(navigator, end = false),
                        ) {
                            FloatingNav(
                                selected = dockedPill.selected,
                                unread = dockedPill.unread,
                                order = dockedPill.order,
                                inboxInProfile = dockedPill.inboxInProfile,
                                showLabels = dockedPill.showLabels,
                                outline = dockedPill.outline,
                                onSelected = dockedPill.onSelected,
                            )
                        }
                    }
                }
                if (!split.stacked) {
                    // Resizable splits drag to resize; a hinge-pinned one can't move, so its
                    // handle only swaps the panes on long-press.
                    SplitPaneHandle(
                        split = split,
                        state = splitRatio,
                        swapOnly = !split.resizable,
                        onSwap = togglePaneSwap,
                        swap = paneSwap,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                }
            }
            if (pillInWindow) {
                val fixedInTwoPane = split?.resizable == true
                AnimatedVisibility(
                    visible = showPill,
                    // Rides along with the app pane when the panes swap sides.
                    modifier = if (fixedInTwoPane) split.startPane.paneSwap(split, paneSwap, SwapRole.AppOverlay) else Modifier.fillMaxSize(),
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(120)),
                ) {
                    val pill = pillState ?: lastPill
                    if (pill != null) {
                        Box(Modifier.fillMaxSize()) {
                            BottomFade(Modifier.align(Alignment.BottomCenter))
                            FloatingNav(
                                selected = pill.selected,
                                unread = pill.unread,
                                order = pill.order,
                                inboxInProfile = pill.inboxInProfile,
                                showLabels = pill.showLabels,
                                outline = pill.outline,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .wrapContentWidth(unbounded = fixedInTwoPane)
                                    .notePane(navigator, end = false),
                                onSelected = { pillSelected(it, pill.onSelected) },
                            )
                        }
                    }
                }
            }
            // Media viewers: a transparent overlay above the current screen. Across a hinge, on
            // the thread pane's screen, so a picture is never cut in two.
            Box(if (split?.hinge == true) split.endPane else Modifier.fillMaxSize()) {
                MediaViewerHost(viewers)
            }
            // Overlays drawn in place (the top bar's ⋯ panel) cover only the pane in use, so they
            // never run across the hinge; sheets and dialogs are windows of their own, which
            // PaneOverlays moves onto the same screen.
            val overlayInEnd = split != null && navigator.threadPaneActive
            Box(
                when {
                    split == null -> Modifier.fillMaxSize()
                    overlayInEnd -> split.endPane.paneInsets(split, end = true)
                    else -> split.startPane.paneInsets(split, end = false)
                },
            ) {
                CompositionLocalProvider(LocalInEndPane provides overlayInEnd) { OverlayHost() }
            }
            // Snackbars in the main pane, above its floating nav.
            Box(split?.startPane ?: Modifier.fillMaxSize()) {
                SnackbarHost(
                    navigator.snackbar,
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = navigator.snackbarBottomPadding),
                )
            }
        } }
    }
}

/**
 * Clips a pane (its pages slide in and out) and, stacked, drops the system bar it doesn't touch:
 * the top pane has no navigation bar beneath it, the bottom one no status bar above.
 */
@Composable
private fun Modifier.paneInsets(split: PaneSplit, end: Boolean) = clipToBounds().then(
    when {
        !split.stacked -> Modifier
        end -> Modifier.consumeWindowInsets(WindowInsets.statusBars)
        else -> Modifier.consumeWindowInsets(WindowInsets.navigationBars)
    },
)

/**
 * The back handlers of [content] (a pane's pages) as a branch that can be switched off as one,
 * so Back goes to the pane in use. Switched in the same frame the panes' NavHosts update their
 * own handlers, never a frame later.
 */
@Composable
private fun PaneBack(enabled: Boolean, content: @Composable () -> Unit) {
    val parent = checkNotNull(LocalNavigationEventDispatcherOwner.current)
    val owner = remember(parent) {
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = NavigationEventDispatcher(parent.navigationEventDispatcher)
        }
    }
    SideEffect { owner.navigationEventDispatcher.isEnabled = enabled }
    DisposableEffect(owner) { onDispose { owner.navigationEventDispatcher.dispose() } }
    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = content)
}

/** Notes which pane is in use (see AppNavigator.threadPaneActive) as soon as it's touched. */
private fun Modifier.notePane(navigator: AppNavigator, end: Boolean) = pointerInput(navigator, end) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (navigator.threadPaneActive != end) navigator.threadPaneActive = end
    }
}

/**
 * The thread pane: its own back stack of threads, over a resting page when none is open. Threads
 * opened from the main pane replace what's here; one linked from a thread stacks on it.
 */
@SuppressLint("RestrictedApi") // currentBackStack is the only full-stack API; public flows expose only the top entry.
@Composable
private fun ThreadPane(
    split: PaneSplit,
    main: AppNavigator,
    viewers: ViewerStack,
    threads: SnapshotStateList<Route.Post>,
    modifier: Modifier,
    swap: PaneSwapState,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = rememberNavController()
    val navigator = remember(controller) { AppNavigator(context, controller, scope, viewers, parent = main) }
    DisposableEffect(navigator) {
        main.detail = navigator
        onDispose { if (main.detail === navigator) main.detail = null }
    }
    // Mirrors the threads open here, so they can move to the main pane if this one goes away.
    LaunchedEffect(controller) {
        controller.currentBackStack.collect { stack ->
            val open = stack.filter { it.destination.hasRoute<Route.Post>() }.map { it.toRoute<Route.Post>() }
            threads.clear()
            threads.addAll(open)
        }
    }
    val navOffsetPx = with(LocalDensity.current) { NAV_OFFSET.roundToPx() }
    CompositionLocalProvider(LocalNavigator provides navigator, LocalInEndPane provides true) {
        Box(
            split.endPane.paneSwap(split, swap, SwapRole.Thread).then(modifier).paneInsets(split, end = true)
                .notePane(main, end = true),
        ) {
            NavHost(
                navController = controller,
                startDestination = Route.NoThread,
                enterTransition = { navEnter(navOffsetPx) },
                exitTransition = { navExit(navOffsetPx) },
                popEnterTransition = { navPopEnter(navOffsetPx) },
                popExitTransition = { navPopExit(navOffsetPx) },
                predictivePopEnterTransition = { predictivePopEnter() },
                predictivePopExitTransition = { predictivePopExit() },
            ) {
                screen<Route.NoThread> { NoThreadPage() }
                screen<Route.Post> {
                    val r = it.toRoute<Route.Post>(); PostDetailScreen(r.subreddit, r.postId, r.focusCommentId)
                }
            }
        }
    }
}

/** The thread pane at rest: the mark over a morphing expressive shape, and where threads will open. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NoThreadPage() {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
            MorphingBlob(cs.primaryContainer.copy(alpha = 0.65f), Modifier.fillMaxSize())
            AppIconPreview(AppIcon.parse(settings.appIcon), 72.dp, Modifier.alpha(0.95f))
        }
        Spacer(Modifier.height(22.dp))
        Text("No thread open", style = MaterialTheme.typography.headlineSmallEmphasized)
        Spacer(Modifier.height(6.dp))
        Text(
            "Posts you open will show up here.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The app's pages, in the main pane (or the only one). */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppNavHost(controller: NavHostController, start: Route) {
    val navOffsetPx = with(LocalDensity.current) { NAV_OFFSET.roundToPx() }
    // Around the NavHost for the search field's morph (#271, nav/SearchMorph.kt).
    SharedTransitionLayout { CompositionLocalProvider(LocalSharedTransition provides this) {
    NavHost(
        navController = controller,
        startDestination = start,
        // Android's native M3 Emphasized activity motion (96dp glide + crisp fade, 450ms),
        // matching Harmonic-HN's ActivityNavigationTransition. Predictive back uses AOSP's
        // BackGestureInterpolator with gentle scale-down and rounded corners.
        // Search instead fades in over the page, from the top, like Gmail's (#77).
        // The side bar's pages switch in place, as its tabs do (#118).
        enterTransition = {
            if (targetState.isSideBarPage()) EnterTransition.None
            else if (targetState.destination.hasRoute<Route.Search>()) searchIn(ActivityEmphasized)
            else navEnter(navOffsetPx)
        },
        exitTransition = {
            if (targetState.isSideBarPage()) ExitTransition.None
            else if (targetState.destination.hasRoute<Route.Search>()) ExitTransition.KeepUntilTransitionsFinished
            else navExit(navOffsetPx)
        },
        popEnterTransition = {
            if (initialState.isSideBarPage() || initialState.destination.hasRoute<Route.Search>()) EnterTransition.None
            else navPopEnter(navOffsetPx)
        },
        popExitTransition = {
            if (initialState.isSideBarPage()) ExitTransition.None
            else if (initialState.destination.hasRoute<Route.Search>()) searchOut(ActivityEmphasized)
            else navPopExit(navOffsetPx)
        },
        predictivePopEnterTransition = {
            if (initialState.destination.hasRoute<Route.Search>()) EnterTransition.None
            else predictivePopEnter()
        },
        predictivePopExitTransition = {
            if (initialState.destination.hasRoute<Route.Search>()) searchOut(BackGestureEasing)
            else predictivePopExit()
        },
    ) {
        screen<Route.Login> { LoginScreen() }
        screen<Route.Setup> { SetupScreen() }
        screen<Route.WebLogin> { WebLoginScreen(it.toRoute<Route.WebLogin>().clearFirst) }
        screen<Route.Home> { HomeScreen() }
        screen<Route.Settings> { SettingsScreen() }
        screen<Route.ThemeColors> { xyz.draumaz.kestrel.feature.settings.ThemeColorsScreen() }
        screen<Route.SettingsSection> { SettingsScreen(it.toRoute<Route.SettingsSection>().title) }
        screen<Route.ManageForYou> { ManageForYouScreen() }
        screen<Route.ContentFilters> { ContentFiltersScreen() }
        screen<Route.Policy> { PolicyScreen() }
        screen<Route.WhatsNew> { WhatsNewScreen() }
        screen<Route.CustomFeeds> { CustomFeedsScreen() }
        screen<Route.History> { HistoryScreen() }
        screen<Route.Summaries> { SummariesScreen() }
        screen<Route.Inbox> {
            // Runs under the status bar, with its own fade (#246).
            xyz.draumaz.kestrel.feature.inbox.InboxScreen(reselect = 0, pushed = true)
        }
        screen<Route.Digest> { xyz.draumaz.kestrel.feature.digest.DigestScreen() }
        screen<Route.Saved> { SavedScreen() }
        screen<Route.Offline> { OfflineScreen() }
        screen<Route.NotificationActivity> { NotificationActivityScreen() }
        screen<Route.Drafts> { DraftsScreen() }
        screen<Route.RedditWeb> { val r = it.toRoute<Route.RedditWeb>(); RedditWebScreen(r.url, r.title) }
        screen<Route.Search> {
            val r = it.toRoute<Route.Search>()
            // Remembered: popping Search changes the controller's "previous" mid-transition.
            val from = remember { controller.previousBackStackEntry?.id }
            CompositionLocalProvider(LocalSearchOpenedFrom provides from) { SearchScreen(r.subreddit, r.query, r.sort, r.time) }
        }
        screen<Route.Submit> { SubmitScreen(it.toRoute<Route.Submit>().subreddit) }
        screen<Route.MessageThread> { MessageThreadScreen(it.toRoute<Route.MessageThread>().fullname) }
        screen<Route.Conversation> { ConversationScreen(it.toRoute<Route.Conversation>().key) }
        screen<Route.ComposeMessage> { ComposeMessageScreen(it.toRoute<Route.ComposeMessage>().to) }
        screen<Route.Subreddit> { SubredditScreen(it.toRoute<Route.Subreddit>().name) }
        screen<Route.Frontpage> { FrontpageScreen() }
        screen<Route.User> { UserScreen(it.toRoute<Route.User>().username) }
        screen<Route.Multireddit> { val r = it.toRoute<Route.Multireddit>(); MultiredditScreen(r.username, r.name) }
        screen<Route.ManageMultireddit> {
            val r = it.toRoute<Route.ManageMultireddit>(); ManageMultiredditScreen(r.username, r.name)
        }
        screen<Route.Post> {
            val r = it.toRoute<Route.Post>(); PostDetailScreen(r.subreddit, r.postId, r.focusCommentId)
        }
    }
    } }
}

/** M3 two-segment Emphasized easing (Android's native activity open/close curve). */
private val ActivityEmphasized: Easing = PathEasing(
    Path().apply {
        moveTo(0f, 0f)
        cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
        cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
    },
)

/** AOSP BackGestureInterpolator curve for smooth finger-following predictive back. */
private val BackGestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

private val NAV_OFFSET = 96.dp
private const val NAV_DURATION_MS = 450
private const val NAV_FADE_MS = 83
private const val NAV_OPEN_FADE_DELAY_MS = 50
private const val NAV_CLOSE_FADE_DELAY_MS = 35
private const val PREDICTIVE_MS = 300
private const val PREDICTIVE_FADE_MS = 120
private const val PREDICTIVE_FADE_DELAY_MS = 180
private val TRANSITION_CORNER_SHAPE = RoundedCornerShape(16.dp)

private fun navEnter(offsetPx: Int): EnterTransition =
    slideInHorizontally(tween(NAV_DURATION_MS, easing = ActivityEmphasized)) { offsetPx } +
        fadeIn(tween(NAV_FADE_MS, delayMillis = NAV_OPEN_FADE_DELAY_MS, easing = LinearEasing))

private fun navExit(offsetPx: Int): ExitTransition =
    slideOutHorizontally(tween(NAV_DURATION_MS, easing = ActivityEmphasized)) { -offsetPx }

private fun navPopEnter(offsetPx: Int): EnterTransition =
    slideInHorizontally(tween(NAV_DURATION_MS, easing = ActivityEmphasized)) { -offsetPx }

private fun navPopExit(offsetPx: Int): ExitTransition =
    slideOutHorizontally(tween(NAV_DURATION_MS, easing = ActivityEmphasized)) { offsetPx } +
        fadeOut(tween(NAV_FADE_MS, delayMillis = NAV_CLOSE_FADE_DELAY_MS, easing = LinearEasing))

private fun predictivePopEnter(): EnterTransition =
    slideInHorizontally(tween(PREDICTIVE_MS, easing = BackGestureEasing)) { -it / 5 } +
        fadeIn(tween(PREDICTIVE_MS, easing = BackGestureEasing), initialAlpha = 0.75f)

private fun predictivePopExit(): ExitTransition =
    scaleOut(tween(PREDICTIVE_MS, easing = BackGestureEasing), targetScale = 0.85f) +
        slideOutHorizontally(tween(PREDICTIVE_MS, easing = BackGestureEasing)) { it / 5 } +
        fadeOut(tween(PREDICTIVE_FADE_MS, delayMillis = PREDICTIVE_FADE_DELAY_MS, easing = LinearEasing))

/** Opened from the side bar (AppNavigator.openFromSideBar). */
private fun NavBackStackEntry.isSideBarPage() = savedStateHandle.get<Boolean>(SIDE_BAR_PAGE) == true

private fun searchIn(easing: Easing) =
    fadeIn(tween(200)) + expandVertically(tween(300, easing = easing), Alignment.Top) { it / 6 }

private fun searchOut(easing: Easing) =
    fadeOut(tween(200)) + shrinkVertically(tween(300, easing = easing), Alignment.Top) { it / 6 }

/** A destination drawn on an opaque surface, so sliding pages never show through. */
private inline fun <reified T : Route> NavGraphBuilder.screen(
    noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable<T> { entry ->
    // For the search field's morph (#271): this screen's transition, and which entry it is.
    val screen = remember(this, entry) { ScreenTransition(this, entry.id) }
    CompositionLocalProvider(LocalScreenTransition provides screen) {
        // Opaque only while sliding in or out (or scrubbed by a back gesture): at rest the root
        // Surface beneath is the same colour, and painting it twice is a screen of overdraw a frame.
        val surface = MaterialTheme.colorScheme.surface
        val transition = transition
        val transitioning = transition.isRunning || transition.currentState != transition.targetState
        Box(
            Modifier
                .fillMaxSize()
                .clip(if (transitioning) TRANSITION_CORNER_SHAPE else RectangleShape)
                .drawBehind { if (transitioning) drawRect(surface) },
        ) {
            // Opened from the side bar (#111): one of its destinations, with the side bar over it.
            val sideBarRoute = remember(entry) { if (entry.savedStateHandle.get<Boolean>(SIDE_BAR_PAGE) == true) entry.toRoute<T>() else null }
            if (sideBarRoute != null) SideBarPage(sideBarRoute) { content(entry) } else content(entry)
        }
    }
}

/** [KestrelActivity.pendingLink]'s stand-in for the launcher's Home shortcut. */
private val HOME_SHORTCUT: Uri = Uri.parse("kestrel-shortcut://home")
