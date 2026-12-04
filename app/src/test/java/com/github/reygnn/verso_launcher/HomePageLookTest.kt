package com.github.reygnn.verso_launcher

import android.app.Activity
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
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

    @Test fun `align places the favorites, and a short list fills the page so it can`() {
        val page = page(punkt)
        val favorites = page.scroller.getChildAt(0) as LinearLayout
        assertEquals(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, favorites.gravity)
        assertTrue((page.scroller as ScrollView).isFillViewport)
        assertEquals(Gravity.TOP or Gravity.START, (page(HomeLook()).scroller.getChildAt(0) as LinearLayout).gravity)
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
