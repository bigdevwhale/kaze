package app.kaze

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import kotlin.math.abs

/** The figure moves smoothly from one phase into the next: no full-size flash after an exhale (issue #2). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35], qualifiers="w393dp-h852dp-mdpi")
class PhaseChangeTest {
    @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()

    /** The middle of the screen, where the figure breathes, as brightness. */
    private fun frame():IntArray {
        lateinit var bitmap:Bitmap
        rule.runOnUiThread {
            val v=rule.activity.window.decorView
            bitmap=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
            v.draw(Canvas(bitmap))
        }
        val side=220
        val px=IntArray(side*side)
        bitmap.getPixels(px,0,side,(bitmap.width-side)/2,(bitmap.height-side)/2,side,side)
        return IntArray(px.size){ i -> (px[i] shr 8) and 255 }
    }
    private fun step(ms:Long) { ShadowSystemClock.advanceBy(Duration.ofMillis(ms)); rule.mainClock.advanceTimeByFrame() }

    /** The largest change between two neighbouring frames around [at] ms of the practice, on average per pixel. */
    private fun jump(at:Long):Double {
        lateinit var s:Store
        rule.runOnUiThread { s=Store(rule.activity.application); s.tips.enable(false); s.visuals="ring" }
        rule.mainClock.autoAdvance=false
        rule.setContent { App(s) }
        rule.runOnUiThread { s.begin(library.single{it.matchesSearch("478")}) }
        repeat(8){ step(0) }
        while(s.elapsed<at-200) step(100)
        var old=frame()
        var worst=0.0
        while(s.elapsed<at+200) {
            step(16)
            val now=frame()
            worst=maxOf(worst,now.indices.sumOf{abs(now[it]-old[it])}.toDouble()/now.size)
            old=now
        }
        return worst
    }

    @Test fun exhaleIntoInhale() = assertTrue(jump(19_000)<3)
    @Test fun inhaleIntoHold() = assertTrue(jump(4_000)<3)

    @Test fun everyPhaseFeelsDifferent() {
        assertEquals(3,listOf(0,1,2).map{buzzTimings(it).toList()}.distinct().size)
        // even the fastest Wim Hof breath is longer than its buzz
        assertTrue(listOf(0,1,2,3,4).all{buzzTimings(it).sum()<600})
    }
}
