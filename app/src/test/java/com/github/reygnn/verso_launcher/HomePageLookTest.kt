package com.github.reygnn.verso_launcher

import android.app.Activity
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

/**
 * The front page built from a [HomeLook]: the lines above the favorites, their fonts, where the
 * favorites sit. Native graphics: the legacy mode's Typeface has no weight.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomePageLookTest {

    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()

    private fun page(look: HomeLook) = HomePage(activity, look, onLaunch = {}, onAppInfo = {}, onOpenDrawer = {}, onOpenRecents = {})
        .also {
            activity.setContentView(it.view)
            shadowOf(Looper.getMainLooper()).idle()
        }

    private val punkt = HomeLook(
        clock = TextLook(20f, FontWeight.MEDIUM),
        date = TextLook(20f, FontWeight.MEDIUM),
        longDate = true,
        favorites = TextLook(32f, FontWeight.LIGHT, FontFamily.SERIF, italic = true),
        order = listOf(listOf(HomeItem.DATE), listOf(HomeItem.CLOCK), listOf(HomeItem.BATTERY)),
        vertical = VerticalAlign.BOTTOM,
        horizontal = HorizontalAlign.CENTER,
    )

    private fun HomePage.clocks() = view.collect<TextClock>()

    /** The lines above the favorites, each as the texts it holds. */
    private fun HomePage.lines(): List<List<String>> {
        val time = view.getChildAt(0) as LinearLayout
        return (0 until time.childCount).map { i ->
            (time.getChildAt(i) as LinearLayout).collect<TextView>().map { if (it is TextClock) "clock:${it.format24Hour}" else "battery" }
        }
    }

    @Test fun `Kolibri's lines are the clock, then the date beside the battery`() {
        val page = page(HomeLook())
        val lines = page.lines()
        assertEquals(2, lines.size)
        assertEquals(1, lines[0].size)
        assertEquals(listOf(true, false), lines[1].map { it.startsWith("clock:") })
        assertTrue(page.clocks()[1].text.toString().lines().size == 1)
    }

    @Test fun `order sets the lines top to bottom, the long date on two lines of its own`() {
        val page = page(punkt)
        val lines = page.lines()
        assertEquals(3, lines.size)
        assertEquals(listOf(1, 1, 1), lines.map { it.size })
        assertEquals("battery", lines[2][0])
        val date = page.clocks()[0]
        assertEquals(2, date.text.toString().lines().size)
    }

    @Test fun `an item the order leaves out is not on the page`() {
        val page = page(HomeLook(order = listOf(listOf(HomeItem.CLOCK))))
        assertEquals(1, page.clocks().size)
        assertTrue(page.view.collect<TextView>().none { it.text.toString() == BatteryInfo.UNKNOWN_LABEL })
    }

    @Test fun `each text takes its size, weight and slant`() {
        val page = page(punkt)
        val (date, clock) = page.clocks()
        val dp = activity.resources.displayMetrics.density
        assertEquals(20f * dp, clock.textSize, 0.01f)
        assertEquals(FontWeight.MEDIUM.value, clock.typeface.weight)
        assertEquals(FontWeight.MEDIUM.value, date.typeface.weight)
        page.render(listOf(testApp("a/b", "Alpha")), loaded = true)
        val favorite = page.view.collect<TextView>().first { it.text.toString() == "Alpha" }
        assertEquals(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 32f, activity.resources.displayMetrics), favorite.textSize, 0.01f)
        assertEquals(FontWeight.LIGHT.value, favorite.typeface.weight)
        assertTrue(favorite.typeface.isItalic)
    }

    @Test fun `align places the favorites, which take the rest of the page so it can`() {
        val page = page(punkt)
        val favorites = page.view.getChildAt(1) as LinearLayout
        assertEquals(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, favorites.gravity)
        assertEquals(1f, (favorites.layoutParams as LinearLayout.LayoutParams).weight)
        assertEquals(Gravity.TOP or Gravity.START, (page(HomeLook()).view.getChildAt(1) as LinearLayout).gravity)
    }

    private fun px(dp: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, activity.resources.displayMetrics).toInt()

    @Test fun `margin pads the page at the sides and the bottom, and sets the first line's text box from the top`() {
        val page = page(HomeLook(margin = PageMargin(38f, 42f, 20f)))
        page.view.requestApplyInsets()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(px(38f), page.view.paddingLeft)
        assertEquals(px(38f), page.view.paddingRight)
        assertEquals(px(20f), page.view.paddingBottom)
        val time = page.view.getChildAt(0)
        val first = page.clocks()[0]
        assertEquals(px(42f), page.view.paddingTop + (time.layoutParams as LinearLayout.LayoutParams).topMargin + first.paddingTop)
    }

    @Test fun `gap is the room between two lines, their touch padding left out, and the targets never overlap`() {
        val battery = { page: HomePage -> page.view.collect<TextView>().first { it.text.toString() == BatteryInfo.UNKNOWN_LABEL } }
        // 12 dp is two of Kolibri's touch paddings: below it they shrink, at and above it they stay.
        for (gap in listOf(0f, 5f, 10f, 11.9f, 12f, 30f)) {
            val page = page(HomeLook(gap = gap))
            val time = page.view.getChildAt(0) as LinearLayout
            val above = page.clocks()[0]  // the clock, alone on Kolibri's first line
            val below = page.clocks()[1]  // the date, first on the second line
            val margin = (time.getChildAt(1).layoutParams as LinearLayout.LayoutParams).topMargin
            assertEquals("gap $gap", px(gap), above.paddingBottom + margin + below.paddingTop)
            assertTrue("gap $gap overlaps", margin >= 0)
            val padV = minOf(px(6f), px(gap) / 2)
            for (view in listOf(above, below, battery(page))) {
                assertEquals("gap $gap", padV to padV, view.paddingTop to view.paddingBottom)
            }
        }
    }

    @Test fun `a weight by number reaches the font`() {
        val page = page(HomeLook(clock = TextLook(20f, 350)))
        assertEquals(350, page.clocks()[0].typeface.weight)
    }

    @Test fun `the favorites grow from their end, at the bottom the first is the lowest unless they do not follow align`() {
        val favs = (1..3).map { testApp("p/$it", "App $it") }
        fun shown(vertical: VerticalAlign, follow: Boolean = true): List<String> {
            val page = page(HomeLook(vertical = vertical, followAlign = follow))
            page.render(favs, loaded = true)
            return (page.view.getChildAt(1) as LinearLayout).collect<TextView>().map { it.text.toString() }
        }
        assertEquals(listOf("App 3", "App 2", "App 1"), shown(VerticalAlign.BOTTOM))
        assertEquals(listOf("App 1", "App 2", "App 3"), shown(VerticalAlign.TOP))
        assertEquals(listOf("App 1", "App 2", "App 3"), shown(VerticalAlign.BOTTOM, follow = false))
        assertEquals(listOf("App 1", "App 2", "App 3"), shown(VerticalAlign.TOP, follow = false))
    }

    /** A home-cache.txt written before the cap may hold more than the state ever does. */
    @Test fun `home draws at most eight favorites, however many it is handed`() {
        val page = page(HomeLook())
        page.render((1..12).map { testApp("p/$it", "App $it") }, loaded = true)
        val favorites = page.view.getChildAt(1) as LinearLayout
        assertEquals((1..8).map { "App $it" }, favorites.collect<TextView>().map { it.text.toString() })
    }

    @Test fun `spacing pads each favorite above and below`() {
        val page = page(HomeLook(favorites = TextLook(30f, FontWeight.BOLD), spacing = 0.2f))
        page.render(listOf(testApp("a/b", "Alpha")), loaded = true)
        val favorite = page.view.collect<TextView>().first { it.text.toString() == "Alpha" }
        val textPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 30f, activity.resources.displayMetrics)
        assertEquals((textPx * 0.2f).toInt(), favorite.paddingTop)
        assertEquals((textPx * 0.2f).toInt(), favorite.paddingBottom)
    }
}
