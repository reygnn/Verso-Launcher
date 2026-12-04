package com.github.reygnn.verso_launcher

import java.util.Locale

/**
 * The front page's look as the user's file sets it, through its "home" lines ([ConfigText.parse]).
 * With no such line it is Kolibri's, the defaults in [HomeStyle]. Pure.
 *
 *     home clock     = 60 light
 *     home date      = 18 regular short
 *     home battery   = 18 regular
 *     home favorites = 34.2 bold
 *     home spacing   = 0.6
 *     home order     = clock, date battery
 *     home align     = top left
 *
 * A text's line is its size in dp, then in any order a weight ([FontWeight]), a font
 * ([FontFamily]) and "italic"; the date's also "short" (one line) or "long" (the weekday, and the
 * date with its month and year below). What a line leaves out is Kolibri's for that text, not an
 * earlier line's. "spacing" is a favorite's padding above and again below, as a share of its text
 * size. "order" lists the lines above the favorites from the top, a comma between two lines and a
 * space between two items of one; an item it leaves out is not shown. "align" places the
 * favorites, vertical first: top, center or bottom, then left, center or right as the page reads
 * (swapped in a right-to-left language). A key given twice: the last line wins.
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
    val order: List<List<HomeItem>> = KOLIBRI_ORDER,
    val vertical: VerticalAlign = VerticalAlign.TOP,
    val horizontal: HorizontalAlign = HorizontalAlign.LEFT,
) {
    /** This look with [key] set to [value], or null when the two are no "home" line. */
    fun with(key: String, value: String): HomeLook? {
        val words = value.lowercase(Locale.ROOT).trim().split(WHITESPACE)
        return when (key.trim().lowercase(Locale.ROOT)) {
            CLOCK -> text(words, KOLIBRI_CLOCK)?.let { copy(clock = it) }
            DATE -> date(words)
            BATTERY -> text(words, KOLIBRI_INFO)?.let { copy(battery = it) }
            FAVORITES -> text(words, KOLIBRI_FAVORITES)?.let { copy(favorites = it) }
            SPACING -> words.singleOrNull()?.toFloatOrNull()?.takeIf { it in 0f..HomeStyle.MAX_SPACING }?.let { copy(spacing = it) }
            ORDER -> order(value)?.let { copy(order = it) }
            ALIGN -> align(words)
            else -> null
        }
    }

    private fun date(words: List<String>): HomeLook? {
        val forms = words.filter { it == SHORT || it == LONG }
        if (forms.size > 1) return null
        val text = text(words - forms.toSet(), KOLIBRI_INFO) ?: return null
        return copy(date = text, longDate = forms.firstOrNull() == LONG)
    }

    private fun align(words: List<String>): HomeLook? {
        if (words.size != 2) return null
        val vertical = VerticalAlign.entries.find { it.word == words[0] } ?: return null
        val horizontal = HorizontalAlign.entries.find { it.word == words[1] } ?: return null
        return copy(vertical = vertical, horizontal = horizontal)
    }

    companion object {
        private val KOLIBRI_CLOCK = TextLook(HomeStyle.CLOCK_DP, FontWeight.LIGHT)
        private val KOLIBRI_INFO = TextLook(HomeStyle.INFO_DP, FontWeight.REGULAR)
        private val KOLIBRI_FAVORITES = TextLook(HomeStyle.FAVORITE_DP, FontWeight.BOLD)
        private val KOLIBRI_ORDER = listOf(listOf(HomeItem.CLOCK), listOf(HomeItem.DATE, HomeItem.BATTERY))

        private const val CLOCK = "clock"
        private const val DATE = "date"
        private const val BATTERY = "battery"
        private const val FAVORITES = "favorites"
        private const val SPACING = "spacing"
        private const val ORDER = "order"
        private const val ALIGN = "align"
        private const val SHORT = "short"
        private const val LONG = "long"
        private const val ITALIC = "italic"
        private val WHITESPACE = Regex("\\s+")

        /** A text's line: its size first, then each of weight, font and "italic" at most once. */
        private fun text(words: List<String>, base: TextLook): TextLook? {
            val size = words.firstOrNull()?.toFloatOrNull()?.takeIf { it in HomeStyle.MIN_TEXT_DP..HomeStyle.MAX_TEXT_DP } ?: return null
            var weight: FontWeight? = null
            var font: FontFamily? = null
            var italic = false
            for (word in words.drop(1)) {
                val w = FontWeight.entries.find { it.name.lowercase(Locale.ROOT) == word }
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

/** One text of the front page: its size in dp, its weight and font, upright or italic. */
internal data class TextLook(
    val sizeDp: Float,
    val weight: FontWeight,
    val font: FontFamily = FontFamily.SANS,
    val italic: Boolean = false,
)

/** What "home order" can place above the favorites. */
internal enum class HomeItem(val word: String) { CLOCK("clock"), DATE("date"), BATTERY("battery") }

internal enum class VerticalAlign(val word: String) { TOP("top"), CENTER("center"), BOTTOM("bottom") }

internal enum class HorizontalAlign(val word: String) { LEFT("left"), CENTER("center"), RIGHT("right") }
