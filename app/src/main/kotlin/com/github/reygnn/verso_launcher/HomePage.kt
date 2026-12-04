package com.github.reygnn.verso_launcher

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * The front page: clock, date and battery (each a double-tap target) in the lines [look] orders,
 * the favorites below them. Kolibri Launcher's home layout unless the user's file says otherwise
 * ([HomeLook]); the numbers live in [HomeStyle], the battery is [BatteryLine]'s, what a double-tap
 * opens [HomeTargets]'.
 *
 * @param look fixed for the page's life: the file is read again only by a "~restart", which
 *   recreates the window.
 */
internal class HomePage(
    private val activity: Activity,
    private val look: HomeLook,
    private val onLaunch: (AppEntry) -> Unit,
    /** A long press: the system's App info, where the app's package is. */
    private val onAppInfo: (AppEntry) -> Unit,
    private val onOpenDrawer: () -> Unit,
    onOpenRecents: () -> Unit,
) {
    private val density get() = activity.resources.displayMetrics.density
    private val outlinePx get() = HomeStyle.OUTLINE_DP * density
    private var textColor = HomeStyle.TEXT_COLOR
    private var outlineColor = HomeStyle.tonalOutlineColor(textColor)

    private var pressableText = pressable(textColor)

    private fun pressable(color: Int) = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()),
        intArrayOf(HomeStyle.withAlpha(color, HomeStyle.PRESSED_ALPHA), color),
    )

    /**
     * The favorites, at most [ConfigText.MAX_FAVORITES], with no scrolling: a swipe on them is
     * always a page turn. The rest of the page is theirs, so "home align" can place them.
     */
    private val favorites = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        gravity = gravityOf(look.vertical, look.horizontal)
        clipToPadding = false  // the outline reaches past the glyphs
    }

    private val targets = HomeTargets(activity)
    private val clock: OutlinedTextClock
    private val date: OutlinedTextClock
    /**
     * The touch padding above and below clock, date and battery: Kolibri's, or half of "home gap"
     * where that is less.
     * Why: two lines' targets then meet at most and never overlap, and the gap stays the gap.
     */
    private val padV = minOf(activity.dp(HomeStyle.INFO_TOUCH_PADDING_DP), px(look.gap) / 2)

    private val battery = BatteryLine(activity, look.battery, padV, textColor, outlinePx, outlineColor, onOpen = targets::openBatteryUsage)

    val view: LinearLayout

    // Skips the per-keystroke re-render from the drawer; whole entries, so a status change rebuilds.
    private var rendered: List<AppEntry>? = null
    // What is on screen, for a colour change to redraw: only a render that drew. A not-loaded call
    // draws nothing and must not replace it — the cold start's cached favorites would keep the old colour.
    private var lastRender: Pair<List<AppEntry>, Boolean>? = null

    fun applyPalette(p: Palette) {
        if (p.text == textColor) return
        textColor = p.text
        outlineColor = p.outline
        pressableText = pressable(textColor)
        clock.outlined()
        date.outlined()
        battery.applyPalette(textColor, outlinePx, outlineColor)
        rendered = null
        lastRender?.let { (favs, loaded) -> render(favs, loaded) }
    }

    init {
        val infoPad = activity.dp(HomeStyle.INFO_TOUCH_PADDING_DP)
        clock = OutlinedTextClock(activity).apply {
            format12Hour = localPattern("hmm")
            format24Hour = localPattern("Hmm")
            typeface = look.clock.typeface()
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, look.clock.sizeDp)
            outlined()
            // The date's and the battery's, so the three start on one edge in any order and
            // "home gap" is the same between any two lines.
            setPadding(infoPad, padV, infoPad, padV)
            onDoubleTap(activity.getString(R.string.a11y_open_alarms), targets::openAlarms)
        }
        date = OutlinedTextClock(activity).apply {
            val pattern = if (look.longDate) localPattern("EEEE") + "\n" + localPattern("ddMMMMyy") else localPattern("EEEdMMM")
            format12Hour = pattern
            format24Hour = pattern
            typeface = look.date.typeface()
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, look.date.sizeDp)
            outlined()
            setPadding(infoPad, padV, infoPad, padV)
            onDoubleTap(activity.getString(R.string.a11y_open_calendar), targets::openCalendar)
        }

        val timeContainer = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            // Never negative: padV is at most half the gap.
            val lineMargin = px(look.gap) - 2 * padV
            look.order.forEachIndexed { i, items ->
                addView(line(items), LinearLayout.LayoutParams(WRAP, WRAP).apply {
                    if (i > 0) topMargin = lineMargin
                })
            }
        }

        view = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = false
            // To the first line's text box: its touch padding reaches into the margin.
            addView(timeContainer, LinearLayout.LayoutParams(WRAP, WRAP).apply {
                topMargin = px(look.margin.top) - padV
            })
            addView(favorites, LinearLayout.LayoutParams(MATCH, 0, 1f).apply {
                topMargin = activity.dp(HomeStyle.FAVORITES_TOP_MARGIN_DP)
            })
            // Cutout too: Android 16 ignores the portrait lock on large screens. IgnoringVisibility
            // (hard rule 12), or the page would jump with every page turn.
            val sides = px(look.margin.sides)
            val bottom = px(look.margin.bottom)
            setOnApplyWindowInsetsListener { v, insets ->
                val i = insets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                v.setPadding(i.left + sides, i.top, i.right + sides, i.bottom + bottom)
                insets
            }
            // The swipes are invisible to a screen reader: the page itself is a stop (a touch on an
            // empty spot lands on it) and carries them as actions. Seen on the A17: without it TalkBack
            // found nothing there to focus, and the actions could not be reached.
            contentDescription = activity.getString(R.string.a11y_home)
            isScreenReaderFocusable = true
            accessibilityDelegate = PageActions(activity, onOpenDrawer, onOpenRecents)
        }
    }

    /** One line of "home order": its items side by side, centred on each other. */
    private fun line(items: List<HomeItem>) = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        for (item in items) {
            val gap = if (childCount > 0) activity.dp(HomeStyle.INFO_GAP_DP) else 0
            when (item) {
                HomeItem.CLOCK -> addView(clock, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = gap })
                HomeItem.DATE -> addView(date, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = gap })
                HomeItem.BATTERY -> battery.addTo(this)
            }
        }
    }

    /**
     * [loaded] false draws nothing, rather than flashing the "no favorites" hint on a cold start.
     * Listeners close over the entry, not a position, so a reload cannot redirect a tap.
     */
    fun render(favs: List<AppEntry>, loaded: Boolean) {
        if (!loaded) return
        // The state never holds more; a home-cache.txt written before the cap may.
        val shown = favs.take(ConfigText.MAX_FAVORITES)
        lastRender = shown to loaded
        if (shown == rendered) return
        rendered = shown
        favorites.removeAllViews()

        if (shown.isEmpty()) {
            val pad = activity.dp(HomeStyle.INFO_TOUCH_PADDING_DP)
            favorites.addView(OutlinedTextView(activity).apply {
                text = activity.getString(R.string.home_hint)
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, HomeStyle.INFO_DP)
                outlined()
                setPadding(pad, pad, pad, pad)
                setOnClickListener { onOpenDrawer() }
            }, LinearLayout.LayoutParams(WRAP, WRAP))
        }

        // With no favorites the loop below adds nothing: the hint is all there is.
        val textPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, look.favorites.sizeDp, activity.resources.displayMetrics)
        val padV = HomeStyle.favoriteVerticalPaddingPx(textPx, look.spacing)
        val padH = activity.dp(HomeStyle.FAVORITE_PADDING_H_DP)
        val face = look.favorites.typeface()
        // The favorites follow "home align": at the bottom the first one is the lowest.
        for (entry in if (look.vertical == VerticalAlign.BOTTOM) shown.asReversed() else shown) {
            favorites.addView(OutlinedTextView(activity).apply {
                text = entry.label
                setTextSize(TypedValue.COMPLEX_UNIT_PX, textPx)
                typeface = face
                includeFontPadding = false
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.END
                setPadding(padH, padV, padH, padV)
                outlined()
                alpha = HomeStyle.rowAlpha(entry.status)
                stateDescription = statusState(activity, entry.status)
                statusAction(activity, entry.status)?.let { accessibilityDelegate = labeledClick(it) }
                setOnClickListener { onLaunch(entry) }
                setOnLongClickListener { onAppInfo(entry); true }
            }, LinearLayout.LayoutParams(WRAP, WRAP))
        }
    }

    private fun px(dp: Float): Int = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, activity.resources.displayMetrics).toInt()

    /** From here to [stopBattery] the battery line follows the system ([BatteryLine.start]). */
    fun startBattery() = battery.start()

    fun stopBattery() = battery.stop()

    private fun OutlinedTextView.outlined() {
        setTextColor(pressableText)
        setOutline(outlinePx, outlineColor)
    }

    private fun OutlinedTextClock.outlined() {
        setTextColor(textColor)
        setOutline(outlinePx, outlineColor)
    }

    private fun localPattern(skeleton: String): String =
        android.text.format.DateFormat.getBestDateTimePattern(java.util.Locale.getDefault(), skeleton)

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

        /** Left and right as the page reads: start and end, swapped in a right-to-left language. */
        fun gravityOf(vertical: VerticalAlign, horizontal: HorizontalAlign): Int =
            when (vertical) {
                VerticalAlign.TOP -> Gravity.TOP
                VerticalAlign.CENTER -> Gravity.CENTER_VERTICAL
                VerticalAlign.BOTTOM -> Gravity.BOTTOM
            } or when (horizontal) {
                HorizontalAlign.LEFT -> Gravity.START
                HorizontalAlign.CENTER -> Gravity.CENTER_HORIZONTAL
                HorizontalAlign.RIGHT -> Gravity.END
            }
    }
}

/** The system font [TextLook] names, at its weight. */
internal fun TextLook.typeface(): Typeface =
    Typeface.create(Typeface.create(font.system, Typeface.NORMAL), weight, italic)
