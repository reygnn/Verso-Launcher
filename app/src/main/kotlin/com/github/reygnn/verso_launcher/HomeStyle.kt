package com.github.reygnn.verso_launcher

import java.text.NumberFormat
import java.util.Locale

import kotlin.math.pow

/**
 * The front page's look: Kolibri Launcher's home screen with its default settings, which the
 * user's file may change line by line ([HomeLook]). Sources: LayoutCalculator + AppConstants
 * (sizes), dimens.xml (spacing), ObserveUiColorsUseCase.calculateTonalShadowColor (outline),
 * ClockDelegate (battery).
 */
internal object HomeStyle {

    // ---- Kolibri dimens (dp / sp) ---------------------------------------------
    const val PAGE_PADDING_DP = 24
    const val CLOCK_TOP_MARGIN_DP = 48
    const val INFO_ROW_TOP_MARGIN_DP = 4
    const val FAVORITES_TOP_MARGIN_DP = 8
    /** Enlarges the date and battery double-tap targets. */
    const val INFO_TOUCH_PADDING_DP = 6
    const val INFO_GAP_DP = 8
    const val FAVORITE_PADDING_H_DP = 6
    const val ICON_SIZE_DP = 28
    const val ICON_PADDING_DP = 4

    // dp, not sp: at the largest font scale a 60sp clock wraps its AM/PM. The drawer keeps sp.
    const val CLOCK_DP = 60f
    /** Kolibri's date and battery: the smallest a favorite of Kolibri's can be, and the empty hint. */
    const val INFO_DP = 18f

    // ---- What the file's "home" lines may set (HomeLook) ----------------------
    /** The favorites' smallest. */
    const val MIN_TEXT_DP = 8f
    /**
     * The smallest clock, date and battery, and Verso's date and battery: the charge icons' glyph.
     * Why: the small text is never smaller than the icons beside it.
     */
    const val MIN_INFO_DP = (ICON_SIZE_DP - 2 * ICON_PADDING_DP).toFloat()
    const val MAX_TEXT_DP = 200f
    /** At 2 a favorite's padding above and below is four times its text. */
    const val MAX_SPACING = 2f
    /** Typeface.create takes weights from 1 to 1000. */
    const val MAX_WEIGHT = 1000
    const val MAX_GAP_DP = 100f
    const val MAX_MARGIN_DP = 200f
    /** Kolibri's room between the clock and the date line: the margin and the date's touch padding. */
    const val LINE_GAP_DP = (INFO_ROW_TOP_MARGIN_DP + INFO_TOUCH_PADDING_DP).toFloat()
    /** Kolibri's page from the window's edge (past the system bars) to the clock's top. */
    const val TOP_MARGIN_DP = (PAGE_PADDING_DP + CLOCK_TOP_MARGIN_DP).toFloat()

    // ---- The drawer (Sigil's sizes, sp: they follow the system font size) -----
    const val DRAWER_ROW_SP = 20f
    const val DRAWER_PROMPT_SP = 20f
    /** The hint of an empty list, a step below the rows. */
    const val DRAWER_HINT_SP = 18f
    const val DRAWER_CLEAR_SP = 24f

    // ---- Kolibri defaults -----------------------------------------------------
    /** Kolibri's size slider (0..2) at its default, baked in: Verso has no slider. */
    const val LAYOUT_SCALE = 0.6f
    const val MAX_FAVORITE_RELATIVE_TO_CLOCK = 0.75f
    /**
     * A favorite's padding above and below as a share of its text. Kolibri had 0.6; at 0.4 eight
     * favorites fit a phone (a Galaxy A17: seven at 0.6, the eighth cut, December 2026).
     */
    const val VERTICAL_PADDING_FACTOR = 0.4f
    const val OUTLINE_DP = 2f
    const val PRESSED_ALPHA = 180
    const val TEXT_COLOR = 0xFFFFFFFF.toInt()

    /** Unity Kolibri's "smart contrast", keyed on WallpaperColors.HINT_SUPPORTS_DARK_TEXT. */
    fun palette(lightWallpaper: Boolean): Palette =
        if (lightWallpaper) {
            Palette(text = 0xFF000000.toInt(), darkBarIcons = true)
        } else {
            Palette(text = TEXT_COLOR, darkBarIcons = false)
        }

    const val UNAVAILABLE_ALPHA = 0.45f

    fun rowAlpha(status: AppStatus): Float = if (status == AppStatus.READY) 1f else UNAVAILABLE_ALPHA

    const val DOUBLE_TAP_MS = 300L

    /**
     * [LAYOUT_SCALE] of the way from [min] to [max], in any one unit; a max below the min is
     * lifted to it.
     */
    fun favoriteTextSize(min: Float, max: Float): Float {
        val safeMin = min.coerceAtLeast(1f)
        return safeMin + (max.coerceAtLeast(safeMin) - safeMin) * LAYOUT_SCALE
    }

    /** Kolibri's favorites: 34.2 dp, the way from the date's size to three quarters of the clock's. */
    val FAVORITE_DP = favoriteTextSize(INFO_DP, CLOCK_DP * MAX_FAVORITE_RELATIVE_TO_CLOCK)

    /** [spacing] of the text's size above a favorite and again below it. */
    fun favoriteVerticalPaddingPx(textSizePx: Float, spacing: Float = VERTICAL_PADDING_FACTOR): Int =
        (textSizePx * spacing).toInt()

    /** WCAG relative luminance; alpha is ignored. */
    fun luminance(argb: Int): Double {
        fun linear(c: Int): Double {
            val v = c / 255.0
            return if (v < 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear((argb shr 16) and 0xFF) +
            0.7152 * linear((argb shr 8) and 0xFF) +
            0.0722 * linear(argb and 0xFF)
    }

    /** A translucent rim — white for dark text, black for light, weaker towards mid-tones. */
    fun tonalOutlineColor(textColor: Int): Int {
        val l = luminance(textColor)
        fun lerp(a: Double, b: Double, f: Double) = (a + f.coerceIn(0.0, 1.0) * (b - a)).coerceIn(0.0, 1.0)
        fun alpha(a: Double) = (a * 255).toInt().coerceIn(0, 255)
        return when {
            l < 0.1 -> argb(204, 255, 255, 255)
            l < 0.5 -> argb(alpha(lerp(0.75, 0.4, (l - 0.1) / 0.4)), 255, 255, 255)
            l < 0.9 -> argb(alpha(lerp(0.3, 0.6, (l - 0.5) / 0.4)), 0, 0, 0)
            else -> argb(153, 0, 0, 0)
        }
    }

    fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    fun argb(a: Int, r: Int, g: Int, b: Int): Int = (a shl 24) or (r shl 16) or (g shl 8) or b
}

/** A font's weight as a "home" line names it ([HomeLook]): its name in lower case. */
internal enum class FontWeight(val value: Int) {
    THIN(100), EXTRALIGHT(200), LIGHT(300), REGULAR(400), MEDIUM(500), SEMIBOLD(600), BOLD(700), EXTRABOLD(800), BLACK(900)
}

/**
 * A system font as a "home" line names it ([HomeLook]), and the family the system knows it by.
 * Why: system fonts only, no font in the APK. [SANS] is the device's own font, on a Samsung the one
 *   chosen in its settings.
 */
internal enum class FontFamily(val system: String) {
    SANS("sans-serif"), SERIF("serif"), MONO("monospace"), CONDENSED("sans-serif-condensed")
}

internal enum class ChargeState { NONE, CHARGING, PROTECTED }

/** The sticky ACTION_BATTERY_CHANGED extras, read as Kolibri's ClockDelegate does. */
internal object BatteryInfo {
    // android.os.BatteryManager.BATTERY_STATUS_* (stable platform API values).
    const val STATUS_CHARGING = 2
    const val STATUS_NOT_CHARGING = 4
    const val STATUS_FULL = 5

    const val UNKNOWN_LABEL = "---%"

    /** Capped at 100: a level above its scale is a misreport. */
    fun percent(level: Int, scale: Int): Int? =
        if (level < 0 || scale <= 0) null else (level.toLong() * 100 / scale).toInt().coerceAtMost(100)

    fun label(percent: Int?, locale: Locale = Locale.getDefault()): String =
        percent?.let { NumberFormat.getPercentInstance(locale).format(it / 100.0) } ?: UNKNOWN_LABEL

    /** Plugged in but not charging: the system holds the charge back (battery protection). */
    fun chargeState(status: Int, plugged: Int): ChargeState = when {
        status == STATUS_CHARGING || status == STATUS_FULL -> ChargeState.CHARGING
        plugged != 0 && status == STATUS_NOT_CHARGING -> ChargeState.PROTECTED
        else -> ChargeState.NONE
    }
}

/** [tap] is true on the second tap within [windowMs]; a third quick tap starts over. */
internal class DoubleTapGate(private val windowMs: Long = HomeStyle.DOUBLE_TAP_MS) {
    private var lastTap = NONE

    fun tap(nowMs: Long): Boolean {
        val isDouble = lastTap != NONE && nowMs - lastTap in 0..windowMs
        lastTap = if (isDouble) NONE else nowMs
        return isDouble
    }

    private companion object {
        const val NONE = Long.MIN_VALUE
    }
}

/** One text colour for home and drawer alike, and what follows from it. */
internal data class Palette(
    val text: Int,
    val darkBarIcons: Boolean,
) {
    // Computed once, not a getter: every drawer row asks for it on each bind. A body val, so it
    // stays out of equals/hashCode/copy (it follows from text anyway).
    val outline: Int = HomeStyle.tonalOutlineColor(text)
    val selection: Int get() = (text and 0xFFFFFF) or 0x66000000
}
