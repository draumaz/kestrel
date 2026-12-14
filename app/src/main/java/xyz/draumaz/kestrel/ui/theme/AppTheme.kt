package xyz.draumaz.kestrel.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import com.materialkolor.palettes.TonalPalette
import kotlin.math.max
import kotlin.math.min
import xyz.draumaz.kestrel.settings.PaletteStyle
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.SchemeNeutral
import com.materialkolor.scheme.SchemeRainbow
import com.materialkolor.scheme.SchemeFruitSalad
import com.materialkolor.scheme.SchemeVibrant
import com.materialkolor.scheme.SchemeExpressive
import android.app.WallpaperManager
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.draumaz.kestrel.R
import xyz.draumaz.kestrel.settings.AppFont
import xyz.draumaz.kestrel.settings.Settings
import xyz.draumaz.kestrel.settings.ThemeMode
import xyz.draumaz.kestrel.settings.colorChoice
import com.materialkolor.hct.Hct
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.scheme.SchemeTonalSpot

/** Upvote / downvote accent colors, brightness-correct. */
@Immutable
data class VoteColors(val up: Color, val down: Color)

val LocalVoteColors = staticCompositionLocalOf { AppTheme.voteLight }

/**
 * Material 3 Expressive theme — the **"Bloom"** variant (calm lavender
 * palette, framed filled cards) paired with the **"Pop"** floating pill
 * navigation (drawn by the home shell). Supports light/dark (device or
 * in-app), a custom accent, dynamic (wallpaper) color and AMOLED black.
 */
object AppTheme {
    /** Bloom primary — the default accent. */
    val seed = Color(0xFF6750A4)

    val bloomLight = lightColorScheme(
        primary = Color(0xFF6750A4), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEADDFF), onPrimaryContainer = Color(0xFF21005D),
        secondary = Color(0xFF625B71), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8DEF8), onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Color(0xFF7D5260), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD8E4), onTertiaryContainer = Color(0xFF31111D),
        error = Color(0xFFB3261E), onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
        background = Color(0xFFFEF7FF), onBackground = Color(0xFF1D1B20),
        surface = Color(0xFFFEF7FF), onSurface = Color(0xFF1D1B20),
        surfaceVariant = Color(0xFFE7E0EC), onSurfaceVariant = Color(0xFF49454F),
        outline = Color(0xFF79747E), outlineVariant = Color(0xFFCAC4D0),
        surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF7F2FA),
        surfaceContainer = Color(0xFFF3EDF7), surfaceContainerHigh = Color(0xFFECE6F0),
        surfaceContainerHighest = Color(0xFFE6E0E9), surfaceDim = Color(0xFFDED8E1),
        surfaceBright = Color(0xFFFEF7FF), inverseSurface = Color(0xFF322F35),
        inverseOnSurface = Color(0xFFF5EFF7), inversePrimary = Color(0xFFD0BCFF),
        scrim = Color(0xFF000000), surfaceTint = Color(0xFF6750A4),
    )

    val bloomDark = darkColorScheme(
        primary = Color(0xFFD0BCFF), onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF4F378B), onPrimaryContainer = Color(0xFFEADDFF),
        secondary = Color(0xFFCCC2DC), onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458), onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Color(0xFFEFB8C8), onTertiary = Color(0xFF492532),
        tertiaryContainer = Color(0xFF633B48), onTertiaryContainer = Color(0xFFFFD8E4),
        error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
        background = Color(0xFF141218), onBackground = Color(0xFFE6E0E9),
        surface = Color(0xFF141218), onSurface = Color(0xFFE6E0E9),
        surfaceVariant = Color(0xFF49454F), onSurfaceVariant = Color(0xFFCAC4D0),
        outline = Color(0xFF938F99), outlineVariant = Color(0xFF49454F),
        surfaceContainerLowest = Color(0xFF0F0D13), surfaceContainerLow = Color(0xFF1D1B20),
        surfaceContainer = Color(0xFF211F26), surfaceContainerHigh = Color(0xFF2B2930),
        surfaceContainerHighest = Color(0xFF36343B), surfaceDim = Color(0xFF141218),
        surfaceBright = Color(0xFF3B383E), inverseSurface = Color(0xFFE6E0E9),
        inverseOnSurface = Color(0xFF322F35), inversePrimary = Color(0xFF6750A4),
        scrim = Color(0xFF000000), surfaceTint = Color(0xFFD0BCFF),
    )

    val voteLight = VoteColors(up = Color(0xFFD93900), down = Color(0xFF605BFF))
    val voteDark = VoteColors(up = Color(0xFFFF7E54), down = Color(0xFFBFC0FF))

    /**
     * Material 3 Expressive (2025 spec) ColorScheme from a seed, with vivid chroma preservation
     * (after expressive-weather's SchemeGen) so saturated seeds stay bold and punchy.
     */
    fun fromSeed(seed: Color, dark: Boolean, style: PaletteStyle = PaletteStyle.EXPRESSIVE): ColorScheme {
        val hct = Hct.fromInt(seed.toArgbInt())
        val spec = ColorSpec.SpecVersion.SPEC_2025
        val base: DynamicScheme = when (style) {
            PaletteStyle.TONAL_SPOT -> SchemeTonalSpot(hct, dark, 0.0, spec)
            PaletteStyle.EXPRESSIVE -> SchemeExpressive(hct, dark, 0.0, spec)
            PaletteStyle.VIBRANT -> SchemeVibrant(hct, dark, 0.0, spec)
            PaletteStyle.FRUIT_SALAD -> SchemeFruitSalad(hct, dark, 0.0, spec)
            PaletteStyle.RAINBOW -> SchemeRainbow(hct, dark, 0.0, spec)
            PaletteStyle.NEUTRAL -> SchemeNeutral(hct, dark, 0.0, spec)
            PaletteStyle.MONOCHROME -> SchemeMonochrome(hct, dark, 0.0, spec)
        }
        val boostedChroma = when (style) {
            PaletteStyle.TONAL_SPOT -> if (hct.chroma < 12.0) hct.chroma + 6.0 else max(36.0, min(hct.chroma, 60.0))
            PaletteStyle.EXPRESSIVE -> if (hct.chroma < 12.0) hct.chroma + 6.0 else max(54.0, min(hct.chroma, 76.0))
            PaletteStyle.VIBRANT -> if (hct.chroma < 12.0) hct.chroma + 6.0 else max(74.0, min(hct.chroma, 96.0))
            else -> null
        }
        val s = if (boostedChroma != null) {
            DynamicScheme(
                sourceColorHct = hct,
                variant = base.variant,
                isDark = dark,
                contrastLevel = 0.0,
                primaryPalette = TonalPalette.fromHueAndChroma(base.primaryPalette.hue, boostedChroma),
                secondaryPalette = base.secondaryPalette,
                tertiaryPalette = base.tertiaryPalette,
                neutralPalette = base.neutralPalette,
                neutralVariantPalette = base.neutralVariantPalette,
                platform = DynamicScheme.Platform.PHONE,
                specVersion = spec,
                errorPalette = base.errorPalette,
            )
        } else base
        fun c(argb: Int) = Color(argb)
        val built = ColorScheme(
            primary = c(s.primary), onPrimary = c(s.onPrimary),
            primaryContainer = c(s.primaryContainer), onPrimaryContainer = c(s.onPrimaryContainer),
            inversePrimary = c(s.inversePrimary),
            secondary = c(s.secondary), onSecondary = c(s.onSecondary),
            secondaryContainer = c(s.secondaryContainer), onSecondaryContainer = c(s.onSecondaryContainer),
            tertiary = c(s.tertiary), onTertiary = c(s.onTertiary),
            tertiaryContainer = c(s.tertiaryContainer), onTertiaryContainer = c(s.onTertiaryContainer),
            background = c(s.background), onBackground = c(s.onBackground),
            surface = c(s.surface), onSurface = c(s.onSurface),
            surfaceVariant = c(s.surfaceVariant), onSurfaceVariant = c(s.onSurfaceVariant),
            surfaceTint = c(s.primary),
            inverseSurface = c(s.inverseSurface), inverseOnSurface = c(s.inverseOnSurface),
            error = c(s.error), onError = c(s.onError),
            errorContainer = c(s.errorContainer), onErrorContainer = c(s.onErrorContainer),
            outline = c(s.outline), outlineVariant = c(s.outlineVariant),
            scrim = c(s.scrim),
            surfaceBright = c(s.surfaceBright), surfaceDim = c(s.surfaceDim),
            surfaceContainer = c(s.surfaceContainer), surfaceContainerHigh = c(s.surfaceContainerHigh),
            surfaceContainerHighest = c(s.surfaceContainerHighest), surfaceContainerLow = c(s.surfaceContainerLow),
            surfaceContainerLowest = c(s.surfaceContainerLowest),
            primaryFixed = c(s.primaryFixed), primaryFixedDim = c(s.primaryFixedDim),
            onPrimaryFixed = c(s.onPrimaryFixed), onPrimaryFixedVariant = c(s.onPrimaryFixedVariant),
            secondaryFixed = c(s.secondaryFixed), secondaryFixedDim = c(s.secondaryFixedDim),
            onSecondaryFixed = c(s.onSecondaryFixed), onSecondaryFixedVariant = c(s.onSecondaryFixedVariant),
            tertiaryFixed = c(s.tertiaryFixed), tertiaryFixedDim = c(s.tertiaryFixedDim),
            onTertiaryFixed = c(s.onTertiaryFixed), onTertiaryFixedVariant = c(s.onTertiaryFixedVariant),
        )
        return if (dark) built.unbrown() else built
    }

    /**
     * Dark orange/amber containers read as brown. Swap warm dark containers for their bright
     * fixed-dim tone (golden pills with dark text) so warm palettes stay punchy.
     */
    private fun ColorScheme.unbrown(): ColorScheme {
        val hsv = FloatArray(3)
        fun brownish(c: Color): Boolean {
            android.graphics.Color.colorToHSV(c.toArgb(), hsv)
            return hsv[0] in 20f..66f && hsv[1] > 0.18f && hsv[2] < 0.55f
        }
        var s = this
        if (brownish(primaryContainer)) s = s.copy(primaryContainer = primaryFixedDim, onPrimaryContainer = onPrimaryFixed)
        if (brownish(secondaryContainer)) s = s.copy(secondaryContainer = secondaryFixedDim, onSecondaryContainer = onSecondaryFixed)
        if (brownish(tertiaryContainer)) s = s.copy(tertiaryContainer = tertiaryFixedDim, onTertiaryContainer = onTertiaryFixed)
        return s
    }

    private fun Color.toArgbInt(): Int =
        ((alpha * 255).toInt() shl 24) or ((red * 255).toInt() shl 16) or ((green * 255).toInt() shl 8) or (blue * 255).toInt()

    val jakarta = FontFamily(
        Font(R.font.plus_jakarta_sans_400, FontWeight.Normal),
        Font(R.font.plus_jakarta_sans_500, FontWeight.Medium),
        Font(R.font.plus_jakarta_sans_600, FontWeight.SemiBold),
        Font(R.font.plus_jakarta_sans_700, FontWeight.Bold),
    )
    val unbounded = FontFamily(
        Font(R.font.unbounded_600, FontWeight.SemiBold),
        Font(R.font.unbounded_700, FontWeight.Bold),
    )

    /**
     * Optional bundled font: Plus Jakarta Sans for text, Unbounded for
     * display/headline. Unbounded runs wide, so those sizes step down a little.
     */
    /** Google Sans (OFL), one variable file subset to Latin/Greek/Cyrillic/Hebrew; weight axis 400–700. */
    @OptIn(ExperimentalTextApi::class)
    val googleSans = FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { w ->
            Font(R.font.google_sans, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
        },
    )

    /**
     * Full variable Google Sans Flex (OFL, opsz / wdth / wght / ROND / slnt axes), modeled after
     * expressive-weather's Chunky paradigm: wide, bold, rounded display/headline/title/label cuts
     * with optical-size matching, paired with a crisp, comfortable reading cut for body text.
     */
    private data class FlexKey(val opsz: Int, val wdth: Int, val rond: Int, val shift: Int)
    private val flexCache = HashMap<FlexKey, FontFamily>()
    private val flexWeights = (100..900 step 100).toList()

    @OptIn(ExperimentalTextApi::class)
    private fun flexFamily(key: FlexKey): FontFamily = synchronized(flexCache) {
        flexCache.getOrPut(key) {
            FontFamily(
                flexWeights.flatMap { w ->
                    listOf(FontStyle.Normal, FontStyle.Italic).map { style ->
                        Font(
                            R.font.google_sans_flex,
                            weight = FontWeight(w),
                            style = style,
                            variationSettings = FontVariation.Settings(
                                FontVariation.Setting("wght", (w + key.shift).coerceIn(1, 1000).toFloat()),
                                FontVariation.Setting("wdth", key.wdth.toFloat()),
                                FontVariation.Setting("ROND", key.rond.toFloat()),
                                FontVariation.Setting("opsz", key.opsz.toFloat()),
                                FontVariation.Setting("slnt", if (style == FontStyle.Italic) -10f else 0f),
                            ),
                        )
                    }
                },
            )
        }
    }

    private fun TextUnit.tighten(by: Float = 0.5f): TextUnit = if (isSpecified) (value - by).sp else this

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private inline fun Typography.mapAll(f: (TextStyle) -> TextStyle) = Typography(
        displayLarge = f(displayLarge), displayMedium = f(displayMedium), displaySmall = f(displaySmall),
        headlineLarge = f(headlineLarge), headlineMedium = f(headlineMedium), headlineSmall = f(headlineSmall),
        titleLarge = f(titleLarge), titleMedium = f(titleMedium), titleSmall = f(titleSmall),
        bodyLarge = f(bodyLarge), bodyMedium = f(bodyMedium), bodySmall = f(bodySmall),
        labelLarge = f(labelLarge), labelMedium = f(labelMedium), labelSmall = f(labelSmall),
        displayLargeEmphasized = f(displayLargeEmphasized), displayMediumEmphasized = f(displayMediumEmphasized),
        displaySmallEmphasized = f(displaySmallEmphasized),
        headlineLargeEmphasized = f(headlineLargeEmphasized), headlineMediumEmphasized = f(headlineMediumEmphasized),
        headlineSmallEmphasized = f(headlineSmallEmphasized),
        titleLargeEmphasized = f(titleLargeEmphasized), titleMediumEmphasized = f(titleMediumEmphasized),
        titleSmallEmphasized = f(titleSmallEmphasized),
        bodyLargeEmphasized = f(bodyLargeEmphasized), bodyMediumEmphasized = f(bodyMediumEmphasized),
        bodySmallEmphasized = f(bodySmallEmphasized),
        labelLargeEmphasized = f(labelLargeEmphasized), labelMediumEmphasized = f(labelMediumEmphasized),
        labelSmallEmphasized = f(labelSmallEmphasized),
    )

    /**
     * Each text reads in its own direction (a Hebrew title or comment right to
     * left, with its punctuation where it belongs). Compose's default follows
     * the layout direction only, so RTL text was laid out as if it were English.
     */
    fun typography(font: AppFont): Typography = baseTypography(font).mapAll { it.copy(textDirection = TextDirection.Content) }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private fun baseTypography(font: AppFont): Typography {
        val t = Typography()
        if (font == AppFont.ROBOTO) return t
        if (font == AppFont.GOOGLE_SANS_FLEX) {
            if (Build.VERSION.SDK_INT < 26) return t
            // Expressive Chunky Google Sans Flex: wide, bold, rounded display/headline/title/label
            // roles (wdth 118–125, ROND 100, +100 weight shift) paired with crisp reading body text.
            fun chunky(s: TextStyle, wdth: Int, rond: Int = 100, shift: Int = 100, tighten: Float = 0f): TextStyle {
                val sz = s.fontSize.value
                val opsz = if (sz >= 44f) 120 else sz.toInt().coerceIn(8, 144)
                return s.copy(
                    fontFamily = flexFamily(FlexKey(opsz = opsz, wdth = wdth, rond = rond, shift = shift)),
                    letterSpacing = if (tighten > 0f) s.letterSpacing.tighten(tighten) else s.letterSpacing,
                )
            }
            fun display(s: TextStyle) = chunky(s, wdth = 118, rond = 100, shift = 150, tighten = 0.6f)
            fun headline(s: TextStyle) = chunky(s, wdth = 122, rond = 100, shift = 120, tighten = 0.3f)
            fun title(s: TextStyle) = chunky(s, wdth = 120, rond = 100, shift = 100)
            fun label(s: TextStyle) = chunky(s, wdth = 116, rond = 100, shift = 80)
            fun body(s: TextStyle) = chunky(s, wdth = 106, rond = 40, shift = 0)
            return Typography(
                displayLarge = display(t.displayLarge), displayMedium = display(t.displayMedium), displaySmall = display(t.displaySmall),
                headlineLarge = headline(t.headlineLarge), headlineMedium = headline(t.headlineMedium), headlineSmall = headline(t.headlineSmall),
                titleLarge = title(t.titleLarge), titleMedium = title(t.titleMedium), titleSmall = title(t.titleSmall),
                bodyLarge = body(t.bodyLarge), bodyMedium = body(t.bodyMedium), bodySmall = body(t.bodySmall),
                labelLarge = label(t.labelLarge), labelMedium = label(t.labelMedium), labelSmall = label(t.labelSmall),
                displayLargeEmphasized = display(t.displayLargeEmphasized), displayMediumEmphasized = display(t.displayMediumEmphasized),
                displaySmallEmphasized = display(t.displaySmallEmphasized),
                headlineLargeEmphasized = headline(t.headlineLargeEmphasized), headlineMediumEmphasized = headline(t.headlineMediumEmphasized),
                headlineSmallEmphasized = headline(t.headlineSmallEmphasized),
                titleLargeEmphasized = title(t.titleLargeEmphasized), titleMediumEmphasized = title(t.titleMediumEmphasized),
                titleSmallEmphasized = title(t.titleSmallEmphasized),
                bodyLargeEmphasized = body(t.bodyLargeEmphasized), bodyMediumEmphasized = body(t.bodyMediumEmphasized),
                bodySmallEmphasized = body(t.bodySmallEmphasized),
                labelLargeEmphasized = label(t.labelLargeEmphasized), labelMediumEmphasized = label(t.labelMediumEmphasized),
                labelSmallEmphasized = label(t.labelSmallEmphasized),
            )
        }
        if (font == AppFont.GOOGLE_SANS) {
            return t.mapAll { it.copy(fontFamily = googleSans) }
        }
        fun TextStyle.j() = copy(fontFamily = jakarta)
        fun wide(s: TextStyle, w: FontWeight, size: Int, height: Int) =
            s.copy(fontFamily = unbounded, fontWeight = w, fontSize = size.sp, lineHeight = height.sp)
        return t.copy(
            displayLarge = wide(t.displayLarge, FontWeight.Bold, 52, 56),
            displayMedium = wide(t.displayMedium, FontWeight.Bold, 40, 46),
            displaySmall = wide(t.displaySmall, FontWeight.Bold, 32, 38),
            headlineLarge = wide(t.headlineLarge, FontWeight.SemiBold, 26, 32),
            headlineMedium = wide(t.headlineMedium, FontWeight.SemiBold, 22, 28),
            headlineSmall = wide(t.headlineSmall, FontWeight.SemiBold, 19, 26),
            titleLarge = t.titleLarge.j(), titleMedium = t.titleMedium.j(), titleSmall = t.titleSmall.j(),
            bodyLarge = t.bodyLarge.j(), bodyMedium = t.bodyMedium.j(), bodySmall = t.bodySmall.j(),
            labelLarge = t.labelLarge.j(), labelMedium = t.labelMedium.j(), labelSmall = t.labelSmall.j(),
        )
    }

    /** Expressive shapes: generous 32dp extra-large cards, chunky 20–28dp containers. */
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )
}

/** Resolves the effective color scheme for [settings]. */
@Composable
fun rememberColorScheme(settings: Settings, dark: Boolean): ColorScheme {
    val context = LocalContext.current
    // Light and dark mode can each have their own colours (#356).
    val choice = settings.colorChoice(dark)
    val style = choice.paletteStyle
    return remember(choice, settings.amoled, dark) {
        // Another palette style from the wallpaper: its main colour, through that style.
        val wallpaper = if (choice.useDynamicColor && style != PaletteStyle.TONAL_SPOT) {
            runCatching { WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb() }.getOrNull()
        } else null
        var scheme = when {
            wallpaper != null -> AppTheme.fromSeed(Color(wallpaper), dark, style)
            choice.useDynamicColor && Build.VERSION.SDK_INT >= 31 ->
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            choice.seedColor == Settings.DEFAULT_SEED && style == PaletteStyle.TONAL_SPOT -> if (dark) AppTheme.bloomDark else AppTheme.bloomLight
            else -> AppTheme.fromSeed(Color(choice.seedColor.toInt()), dark, style)
        }
        if (dark && settings.amoled) {
            // True-black background with slightly lifted containers so
            // cards/nav stay legible against the black.
            scheme = scheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceDim = Color.Black,
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF121214),
                surfaceContainer = Color(0xFF161618),
                surfaceContainerHigh = Color(0xFF1D1D20),
                surfaceContainerHighest = Color(0xFF242428),
            )
        }
        scheme
    }
}

@Composable
fun isAppInDarkTheme(settings: Settings): Boolean = when (settings.themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * The app theme. Also applies the global text-size setting, which (as in the
 * Flutter build) replaces the system font scale.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KestrelTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = isAppInDarkTheme(settings)
    val scheme = animateColorScheme(rememberColorScheme(settings, dark))
    // The bars' icons follow the app's theme, not the phone's: with the two
    // different they'd be dark on dark, or light on light (#71).
    val view = LocalView.current
    SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val density = LocalDensity.current
    MaterialExpressiveTheme(
        colorScheme = scheme,
        typography = remember(settings.appFont) { AppTheme.typography(settings.appFont) },
        shapes = AppTheme.shapes,
        motionScheme = MotionScheme.expressive(),
    ) {
        CompositionLocalProvider(
            LocalVoteColors provides if (dark) AppTheme.voteDark else AppTheme.voteLight,
            LocalDensity provides Density(density.density, settings.textScale.toFloat()),
            LocalTextScales provides TextScales(settings.titleTextScale.toFloat(), settings.postTextScale.toFloat(), settings.commentTextScale.toFloat()),
            LocalCornerScale provides settings.cornerRoundness.factor,
            LocalCommentCornerScale provides settings.commentCornerRoundness.factor,
            content = content,
        )
    }
}

/** Settings › Appearance › the three text sizes on top of the app's (#234). */
@androidx.compose.runtime.Immutable
data class TextScales(val title: Float = 1f, val postText: Float = 1f, val comment: Float = 1f)

val LocalTextScales = androidx.compose.runtime.staticCompositionLocalOf { TextScales() }

/**
 * Settings › Appearance › Corner roundness (#283), as a factor on feed posts' corners.
 * Not static: changing it recomposes only the corners that read it.
 */
val LocalCornerScale = androidx.compose.runtime.compositionLocalOf { 1f }

/** [r] at [factor]: as is at 1, none at 0, otherwise scaled but not under 4dp (or [r] if smaller). */
fun scaleCorner(r: androidx.compose.ui.unit.Dp, factor: Float): androidx.compose.ui.unit.Dp = when {
    factor >= 1f -> r
    factor <= 0f -> 0.dp
    else -> maxOf(r * factor, minOf(r, 4.dp))
}

/** A feed post's corner [r] (its cards and media) at the chosen roundness (#283). */
@Composable
@androidx.compose.runtime.ReadOnlyComposable
fun corner(r: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp = scaleCorner(r, LocalCornerScale.current)

/** Settings › Appearance › Comment corner roundness (#331): the same, for comments' containers. */
val LocalCommentCornerScale = androidx.compose.runtime.compositionLocalOf { 1f }

/** A comment container's corner [r] (its style's own radius) at the chosen roundness (#331). */
@Composable
@androidx.compose.runtime.ReadOnlyComposable
fun commentCorner(r: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp = scaleCorner(r, LocalCommentCornerScale.current)

enum class TextKind { TITLE, POST_TEXT, COMMENT }

/** [content]'s text at [kind]'s size (its sp scaled, nothing else). */
@Composable
fun ScaledText(kind: TextKind, content: @Composable () -> Unit) {
    val scales = LocalTextScales.current
    val scale = when (kind) {
        TextKind.TITLE -> scales.title
        TextKind.POST_TEXT -> scales.postText
        TextKind.COMMENT -> scales.comment
    }
    if (scale == 1f) return content()
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * scale), content = content)
}

/**
 * A post title's weight with Settings › Appearance › Post titles (#378): [own] (the
 * style's: bold on cards, regular on the Calm post page), or Bold or Regular in every
 * place alike. Bold keeps a style's own bold, at least semibold.
 */
fun postTitleWeight(choice: Int, own: FontWeight): FontWeight = when (choice) {
    1 -> if (own >= FontWeight.SemiBold) own else FontWeight.SemiBold
    2 -> FontWeight.Normal
    else -> own
}

private val SchemeSpec: AnimationSpec<Color> = tween(500, easing = FastOutSlowInEasing)

@Composable
private fun Color.animatedRole(): Color = animateColorAsState(this, SchemeSpec, label = "role").value

/** Animates every color role so theme / palette switches sweep smoothly through the UI. */
@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme = ColorScheme(
    primary = target.primary.animatedRole(),
    onPrimary = target.onPrimary.animatedRole(),
    primaryContainer = target.primaryContainer.animatedRole(),
    onPrimaryContainer = target.onPrimaryContainer.animatedRole(),
    inversePrimary = target.inversePrimary.animatedRole(),
    secondary = target.secondary.animatedRole(),
    onSecondary = target.onSecondary.animatedRole(),
    secondaryContainer = target.secondaryContainer.animatedRole(),
    onSecondaryContainer = target.onSecondaryContainer.animatedRole(),
    tertiary = target.tertiary.animatedRole(),
    onTertiary = target.onTertiary.animatedRole(),
    tertiaryContainer = target.tertiaryContainer.animatedRole(),
    onTertiaryContainer = target.onTertiaryContainer.animatedRole(),
    background = target.background.animatedRole(),
    onBackground = target.onBackground.animatedRole(),
    surface = target.surface.animatedRole(),
    onSurface = target.onSurface.animatedRole(),
    surfaceVariant = target.surfaceVariant.animatedRole(),
    onSurfaceVariant = target.onSurfaceVariant.animatedRole(),
    surfaceTint = target.surfaceTint.animatedRole(),
    inverseSurface = target.inverseSurface.animatedRole(),
    inverseOnSurface = target.inverseOnSurface.animatedRole(),
    error = target.error.animatedRole(),
    onError = target.onError.animatedRole(),
    errorContainer = target.errorContainer.animatedRole(),
    onErrorContainer = target.onErrorContainer.animatedRole(),
    outline = target.outline.animatedRole(),
    outlineVariant = target.outlineVariant.animatedRole(),
    scrim = target.scrim.animatedRole(),
    surfaceBright = target.surfaceBright.animatedRole(),
    surfaceDim = target.surfaceDim.animatedRole(),
    surfaceContainer = target.surfaceContainer.animatedRole(),
    surfaceContainerHigh = target.surfaceContainerHigh.animatedRole(),
    surfaceContainerHighest = target.surfaceContainerHighest.animatedRole(),
    surfaceContainerLow = target.surfaceContainerLow.animatedRole(),
    surfaceContainerLowest = target.surfaceContainerLowest.animatedRole(),
    primaryFixed = target.primaryFixed.animatedRole(),
    primaryFixedDim = target.primaryFixedDim.animatedRole(),
    onPrimaryFixed = target.onPrimaryFixed.animatedRole(),
    onPrimaryFixedVariant = target.onPrimaryFixedVariant.animatedRole(),
    secondaryFixed = target.secondaryFixed.animatedRole(),
    secondaryFixedDim = target.secondaryFixedDim.animatedRole(),
    onSecondaryFixed = target.onSecondaryFixed.animatedRole(),
    onSecondaryFixedVariant = target.onSecondaryFixedVariant.animatedRole(),
    tertiaryFixed = target.tertiaryFixed.animatedRole(),
    tertiaryFixedDim = target.tertiaryFixedDim.animatedRole(),
    onTertiaryFixed = target.onTertiaryFixed.animatedRole(),
    onTertiaryFixedVariant = target.onTertiaryFixedVariant.animatedRole(),
)
