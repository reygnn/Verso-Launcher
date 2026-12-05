package com.github.reygnn.verso_launcher

import java.util.Locale

/**
 * The front page's look as the user's file sets it, through its "home" lines ([ConfigText.parse]).
 * With no such line it is Kolibri's, the defaults in [HomeStyle]. Pure.
 *
 *     home clock     = 60 light
 *     home date      = 20 regular short
 *     home battery   = 20 regular
 *     home favorites = 34.2 bold
 *     home spacing   = 0.4
 *     home gap       = 10
 *     home margin    = 24 72 24
 *     home order     = clock, date battery
 *     home align     = top left
 *     home favorites follow align = true
 *
 * A text's line is its size in dp (clock, date and battery from [HomeStyle.MIN_INFO_DP], the
 * favorites from [HomeStyle.MIN_TEXT_DP]), then in any order a weight (a name of [FontWeight] or a number
 * from 1 to 1000), a font
 * ([FontFamily]) and "italic"; the date's also "short" (one line) or "long" (the weekday, and the
 * date with its month and year below). What a line leaves out is Kolibri's for that text, not an
 * earlier line's. "spacing" is a favorite's padding above and again below, as a share of its text
 * size. "gap" is the room in dp between two lines above the favorites, their touch targets left
 * out. "margin" is the page's room in dp from the window's edges past the system bars: left and
 * right, then to the top of the first line, then at the bottom. "order" lists the lines above the
 * favorites from the top, a comma between two lines and a space between two items of one; an item
 * it leaves out is not shown. "align" places the favorites, vertical first: top or bottom, then
 * left, center or right as the page reads (swapped in a right-to-left language). "favorites follow
 * align", true or false, is whether they grow from there: true (the default) puts the first
 * favorite at the highest at the top and the lowest at the bottom; false keeps the file's order
 * from the top down at either end. A key given twice: the last line wins.
 *
 * Why: the look moves to the file, not to a settings screen (hard rule 4). A style is a block of
 *   these lines, and the user switches styles by commenting one block out in the editor.
 */
internal data class HomeLook(
    val clock: TextLook = KOLIBRI_CLOCK,
    val date: TextLook = KOLIBRI_INFO,
    val longDate: Boolean = false,
    val battery: TextLook = KOLIBRI_INFO,
    val favorites: TextLook = KOLIBRI_FAVORITES,
    val spacing: Float = HomeStyle.VERTICAL_PADDING_FACTOR,
    val gap: Float = HomeStyle.LINE_GAP_DP,
    val margin: PageMargin = KOLIBRI_MARGIN,
    val order: List<List<HomeItem>> = KOLIBRI_ORDER,
    val vertical: VerticalAlign = VerticalAlign.TOP,
    val horizontal: HorizontalAlign = HorizontalAlign.LEFT,
    val followAlign: Boolean = true,
) {
    /** Whether the first favorite is the lowest: at the bottom, when they follow "align". */
    val firstAtBottom: Boolean get() = followAlign && vertical == VerticalAlign.BOTTOM

    /** This look with [key] set to [value], or null when the two are no "home" line. */
    fun with(key: String, value: String): HomeLook? {
        val words = value.lowercase(Locale.ROOT).trim().split(WHITESPACE)
        return KEYS[key.trim().lowercase(Locale.ROOT).replace(WHITESPACE, " ")]?.invoke(this, words, value)
    }

    private fun date(words: List<String>): HomeLook? {
        val forms = words.filter { it == SHORT || it == LONG }
        if (forms.size > 1) return null
        val text = text(words - forms.toSet(), KOLIBRI_INFO, HomeStyle.MIN_INFO_DP) ?: return null
        return copy(date = text, longDate = forms.firstOrNull() == LONG)
    }

    private fun margin(words: List<String>): HomeLook? {
        val dps = words.map { number(it, HomeStyle.MAX_MARGIN_DP) ?: return null }
        val (sides, top, bottom) = dps.takeIf { it.size == PageMargin.WORDS } ?: return null
        return copy(margin = PageMargin(sides, top, bottom))
    }

    private fun align(words: List<String>): HomeLook? {
        if (words.size != 2) return null
        val vertical = VerticalAlign.entries.find { it.word == words[0] } ?: return null
        val horizontal = HorizontalAlign.entries.find { it.word == words[1] } ?: return null
        return copy(vertical = vertical, horizontal = horizontal)
    }

    companion object {
        private val KOLIBRI_CLOCK = TextLook(HomeStyle.CLOCK_DP, FontWeight.LIGHT)
        private val KOLIBRI_INFO = TextLook(HomeStyle.MIN_INFO_DP, FontWeight.REGULAR)
        private val KOLIBRI_FAVORITES = TextLook(HomeStyle.FAVORITE_DP, FontWeight.BOLD)
        private val KOLIBRI_MARGIN = PageMargin(HomeStyle.PAGE_PADDING_DP.toFloat(), HomeStyle.TOP_MARGIN_DP, HomeStyle.PAGE_PADDING_DP.toFloat())
        private val KOLIBRI_ORDER = listOf(listOf(HomeItem.CLOCK), listOf(HomeItem.DATE, HomeItem.BATTERY))

        /** Each key of a "home" line, and what it makes of the line's words (and its whole value). */
        private val KEYS: Map<String, HomeLook.(words: List<String>, value: String) -> HomeLook?> = mapOf(
            "clock" to { words, _ -> text(words, KOLIBRI_CLOCK, HomeStyle.MIN_INFO_DP)?.let { copy(clock = it) } },
            "date" to { words, _ -> date(words) },
            "battery" to { words, _ -> text(words, KOLIBRI_INFO, HomeStyle.MIN_INFO_DP)?.let { copy(battery = it) } },
            "favorites" to { words, _ -> text(words, KOLIBRI_FAVORITES, HomeStyle.MIN_TEXT_DP)?.let { copy(favorites = it) } },
            "spacing" to { words, _ -> number(words, HomeStyle.MAX_SPACING)?.let { copy(spacing = it) } },
            "gap" to { words, _ -> number(words, HomeStyle.MAX_GAP_DP)?.let { copy(gap = it) } },
            "margin" to { words, _ -> margin(words) },
            "order" to { _, value -> order(value)?.let { copy(order = it) } },
            "align" to { words, _ -> align(words) },
            "favorites follow align" to { words, _ -> bool(words)?.let { copy(followAlign = it) } },
        )
        private const val SHORT = "short"
        private const val LONG = "long"
        private const val ITALIC = "italic"
        private val WHITESPACE = Regex("\\s+")

        /**
         * A number as the file may write it: ASCII digits, and for a decimal one point between
         * digits ("34.2", never "34.", ".5", "1e1", "60f" or "+20").
         * Why: Kotlin's own parse takes all of those and other scripts' digits too, and whatever a
         *   file may write once it must always be able to (hard rule 8).
         */
        private val DECIMAL = Regex("[0-9]+(\\.[0-9]+)?")
        private val INTEGER = Regex("[0-9]+")

        private fun decimal(word: String): Float? = word.takeIf { DECIMAL.matches(it) }?.toFloat()

        /** [word] as a number from 0 to [max], or null. */
        private fun number(word: String, max: Float): Float? = decimal(word)?.takeIf { it in 0f..max }

        /** The one word of [words] as a number from 0 to [max], or null. */
        private fun number(words: List<String>, max: Float): Float? = words.singleOrNull()?.let { number(it, max) }

        /** The one word of [words] as "true" or "false", or null. */
        private fun bool(words: List<String>): Boolean? = when (words.singleOrNull()) {
            "true" -> true
            "false" -> false
            else -> null
        }

        /** A text's line: its size first, from [min], then each of weight, font and "italic" at most once. */
        private fun text(words: List<String>, base: TextLook, min: Float): TextLook? {
            val size = words.firstOrNull()?.let(::decimal)?.takeIf { it in min..HomeStyle.MAX_TEXT_DP } ?: return null
            var weight: Int? = null
            var font: FontFamily? = null
            var italic = false
            for (word in words.drop(1)) {
                val w = FontWeight.entries.find { it.name.lowercase(Locale.ROOT) == word }?.value
                    ?: word.takeIf { INTEGER.matches(it) }?.toIntOrNull()?.takeIf { it in 1..HomeStyle.MAX_WEIGHT }
                val f = FontFamily.entries.find { it.name.lowercase(Locale.ROOT) == word }
                when {
                    w != null && weight == null -> weight = w
                    f != null && font == null -> font = f
                    word == ITALIC && !italic -> italic = true
                    else -> return null
                }
            }
            return TextLook(size, weight ?: base.weight, font ?: base.font, italic)
        }

        /** The lines of "order", or null when one is empty, an item is unknown or comes twice. */
        private fun order(value: String): List<List<HomeItem>>? {
            val lines = value.lowercase(Locale.ROOT).split(',').map { line ->
                val words = line.trim().split(WHITESPACE)
                words.map { word -> HomeItem.entries.find { it.word == word } ?: return null }
            }
            val items = lines.flatten()
            return lines.takeIf { items.size == items.toSet().size }
        }
    }
}

/** One text of the front page: its size in dp, its weight (1 to 1000) and font, upright or italic. */
internal data class TextLook(
    val sizeDp: Float,
    val weight: Int,
    val font: FontFamily = FontFamily.SANS,
    val italic: Boolean = false,
) {
    constructor(sizeDp: Float, weight: FontWeight, font: FontFamily = FontFamily.SANS, italic: Boolean = false) :
        this(sizeDp, weight.value, font, italic)
}

/** The page's room in dp past the system bars: left and right, above the first line, at the bottom. */
internal data class PageMargin(val sides: Float, val top: Float, val bottom: Float) {
    companion object {
        /** "home margin" gives all three. */
        const val WORDS = 3
    }
}

/** What "home order" can place above the favorites. */
internal enum class HomeItem(val word: String) { CLOCK("clock"), DATE("date"), BATTERY("battery") }

/**
 * Where the favorites sit, and the end they grow from.
 * Why: no center; it would have no end to grow from.
 */
internal enum class VerticalAlign(val word: String) { TOP("top"), BOTTOM("bottom") }

internal enum class HorizontalAlign(val word: String) { LEFT("left"), CENTER("center"), RIGHT("right") }
