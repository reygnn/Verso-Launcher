package com.github.reygnn.verso_launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The front page's look as the file's "home" lines set it ([HomeLook]). */
class HomeLookTest {

    private fun look(text: String) = ConfigText.parse(text).look

    private fun bad(text: String) = ConfigText.parse(text).badLines.map { it.text }

    @Test fun `no home line is Kolibri's front page`() {
        val kolibri = look("fav Firefox")
        assertEquals(TextLook(60f, FontWeight.LIGHT), kolibri.clock)
        assertEquals(TextLook(20f, FontWeight.REGULAR), kolibri.date)
        assertEquals(TextLook(20f, FontWeight.REGULAR), kolibri.battery)
        assertEquals(TextLook(HomeStyle.FAVORITE_DP, FontWeight.BOLD), kolibri.favorites)
        assertEquals(false, kolibri.longDate)
        assertEquals(0.4f, kolibri.spacing)
        assertEquals(10f, kolibri.gap)
        assertEquals(PageMargin(24f, 72f, 24f), kolibri.margin)
        assertEquals(listOf(listOf(HomeItem.CLOCK), listOf(HomeItem.DATE, HomeItem.BATTERY)), kolibri.order)
        assertEquals(VerticalAlign.TOP to HorizontalAlign.LEFT, kolibri.vertical to kolibri.horizontal)
        assertEquals(true, kolibri.followAlign)
    }

    @Test fun `the Punkt block sets every part`() {
        val punkt = look(
            """
            home clock     = 20 medium
            home date      = 20 medium long
            home battery   = 20 medium
            home favorites = 32 light
            home spacing   = 0.15
            home gap       = 0
            home margin    = 38 42 24
            home order     = date, clock, battery
            home align     = bottom left
            """.trimIndent(),
        )
        assertEquals(
            HomeLook(
                clock = TextLook(20f, FontWeight.MEDIUM),
                date = TextLook(20f, FontWeight.MEDIUM),
                longDate = true,
                battery = TextLook(20f, FontWeight.MEDIUM),
                favorites = TextLook(32f, FontWeight.LIGHT),
                spacing = 0.15f,
                gap = 0f,
                margin = PageMargin(38f, 42f, 24f),
                order = listOf(listOf(HomeItem.DATE), listOf(HomeItem.CLOCK), listOf(HomeItem.BATTERY)),
                vertical = VerticalAlign.BOTTOM,
                horizontal = HorizontalAlign.LEFT,
            ),
            punkt,
        )
    }

    @Test fun `a text line takes weight, font and italic in any order, in any case`() {
        assertEquals(TextLook(26.5f, FontWeight.THIN, FontFamily.SERIF, italic = true), look("home favorites = 26.5 Italic serif THIN").favorites)
        assertEquals(TextLook(40f, FontWeight.BLACK, FontFamily.MONO), look("HOME Clock = 40 mono black").clock)
        assertEquals(TextLook(22f, FontWeight.SEMIBOLD, FontFamily.CONDENSED), look("home battery = 22 condensed semibold").battery)
    }

    @Test fun `a weight can be a number from 1 to 1000`() {
        assertEquals(TextLook(20f, 350), look("home date = 20 350 long").date)
        assertEquals(1, look("home clock = 20 1").clock.weight)
        assertEquals(1000, look("home clock = 20 1000").clock.weight)
    }

    @Test fun `what a text line leaves out is Kolibri's for that text, not an earlier line's`() {
        val look = look("home clock = 30 bold serif\nhome clock = 40\nhome favorites = 20")
        assertEquals(TextLook(40f, FontWeight.LIGHT), look.clock)
        assertEquals(TextLook(20f, FontWeight.BOLD), look.favorites)
    }

    @Test fun `the date is short unless its line says long, and the last line wins`() {
        assertEquals(true, look("home date = 20 long").longDate)
        assertEquals(false, look("home date = 20 long\nhome date = 20 short").longDate)
        assertEquals(false, look("home date = 20 long\nhome date = 20").longDate)
    }

    @Test fun `order puts a comma between lines and a space between items of one, and one left out is not shown`() {
        assertEquals(listOf(listOf(HomeItem.DATE, HomeItem.CLOCK)), look("home order = date clock").order)
        assertEquals(listOf(listOf(HomeItem.CLOCK), listOf(HomeItem.BATTERY)), look("home order = clock ,battery").order)
    }

    @Test fun `align is vertical then horizontal`() {
        val look = look("home align = bottom center")
        assertEquals(VerticalAlign.BOTTOM to HorizontalAlign.CENTER, look.vertical to look.horizontal)
    }

    @Test fun `favorites follow align is true or false, in any case and spacing, and the last line wins`() {
        assertEquals(false, look("home favorites follow align = false").followAlign)
        assertEquals(true, look("home favorites follow align = false\nhome favorites follow align = true").followAlign)
        assertEquals(false, look("HOME Favorites  Follow\tAlign = FALSE").followAlign)
        val lines = listOf(
            "home favorites follow align = yes",
            "home favorites follow align = 1",
            "home favorites follow align = true false",
            "home favorites follow align =",
            "home favorites follow = false",
            "home follow align = false",
        )
        for (line in lines) {
            val text = ConfigText.parse(line)
            assertEquals(line, listOf(line), text.badLines.map { it.text })
            assertEquals(line, true, text.look.followAlign)
        }
    }

    @Test fun `the first favorite is the lowest only at the bottom, when the favorites follow align`() {
        assertEquals(true, HomeLook(vertical = VerticalAlign.BOTTOM).firstAtBottom)
        assertEquals(false, HomeLook(vertical = VerticalAlign.BOTTOM, followAlign = false).firstAtBottom)
        assertEquals(false, HomeLook(vertical = VerticalAlign.TOP).firstAtBottom)
        assertEquals(false, HomeLook(vertical = VerticalAlign.TOP, followAlign = false).firstAtBottom)
    }

    @Test fun `a home line that sets nothing is a bad line, and the look stays as it was`() {
        val lines = listOf(
            "home clock = big",
            "home clock = 19.9",  // below the charge icons
            "home date = 19 long",
            "home battery = 18",
            "home clock = 201",
            "home clock = NaN",
            "home clock = 20 bold light",  // two weights
            "home clock = 20 350 light",
            "home clock = 20 0",
            "home clock = 20 1001",
            "home clock = 20 350.5",
            "home clock = 20 +400",
            "home clock = 20 ٤٠٠",  // Arabic-Indic digits
            "home clock = 20 ４００",  // fullwidth digits
            "home clock = 60f",
            "home clock = 1e2",
            "home clock = +20",
            "home clock = .5e2",
            "home clock = 34.",
            "home clock = 0x1p4",
            "home clock = 34,2",
            "home gap = 10d",
            "home clock = 20 italic italic",
            "home clock = 20 comic",
            "home clock = 20 long",  // only the date has a form
            "home date = long",  // no size
            "home date = 20 long short",
            "home favorites",
            "home favorites =",
            "home = 20",
            "home colour = white",
            "home spacing = -0.1",
            "home spacing = 2.5",
            "home spacing = 0.5 0.5",
            "home gap = -1",
            "home gap = 100.5",
            "home gap = 4 4",
            "home margin = 24 72",
            "home margin = 24 72 24 24",
            "home margin = 24 201 24",
            "home margin = 24 -1 24",
            "home order = clock, clock",
            "home order = clock,, date",
            "home order = clock, weather",
            "home align = bottom",
            "home align = center left",  // center is horizontal only
            "home align = left bottom",
            "home align = bottom left now",
        )
        for (line in lines) {
            val text = ConfigText.parse("home clock = 30\n$line")
            assertEquals(line, listOf(line), text.badLines.map { it.text })
            assertEquals(line, TextLook(30f, FontWeight.LIGHT), text.look.clock)
        }
    }

    @Test fun `the edges of size and spacing count`() {
        assertEquals(20f, look("home clock = 20").clock.sizeDp)
        assertEquals(20f, look("home date = 20").date.sizeDp)
        assertEquals(20f, look("home battery = 20").battery.sizeDp)
        assertEquals(8f, look("home favorites = 8").favorites.sizeDp)
        assertEquals(listOf("home favorites = 7.9"), bad("home favorites = 7.9"))
        assertEquals(200f, look("home clock = 200").clock.sizeDp)
        assertEquals(0f, look("home spacing = 0").spacing)
        assertEquals(2f, look("home spacing = 2").spacing)
        assertTrue(bad("home spacing = 0\nhome spacing = 2").isEmpty())
        assertEquals(PageMargin(0f, 200f, 12.5f), look("home margin = 0 200 12.5").margin)
        assertEquals(100f, look("home gap = 100").gap)
    }

    @Test fun `a home line names no app`() {
        val text = ConfigText.parse("home favorites = 30\nfav Firefox")
        assertEquals(listOf("Firefox"), text.refs.map { it.ref })
        assertTrue(ConfigText.unresolved(text, emptyList()).none { it.text.startsWith("home") })
    }
}
