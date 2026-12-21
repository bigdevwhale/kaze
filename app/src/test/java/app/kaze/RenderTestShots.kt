package app.kaze

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.enableEdgeToEdge
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35], qualifiers="w393dp-h852dp-xhdpi")
class RenderTestShots {
    @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()
    private lateinit var s:Store
    @Before fun init(){
        rule.runOnUiThread {
            s=Store(rule.activity.application); rule.activity.enableEdgeToEdge(); s.tips.enable(false)
            val day=86_400_000L; val now=System.currentTimeMillis()
            s.history=listOf(Entry(now-3_600_000,lake,108_000,"Спокойнее"),Entry(now-day,library[2],76_000),
                Entry(now-2*day,library[0],120_000),Entry(now-4*day,library[10],96_000),Entry(now-5*day,lake,108_000))
        }
        rule.mainClock.autoAdvance=false
        rule.setContent { App(s) }
    }
    fun shot(name:String) {
        repeat(4){ rule.mainClock.advanceTimeBy(400); rule.waitForIdle() }
        rule.runOnUiThread {
            val v=rule.activity.window.decorView
            val b=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            val d=File("build/art/shots/$name.png"); d.parentFile?.mkdirs()
            d.outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    @Test fun shots(){
        shot("1-home")
        rule.runOnUiThread { s.catalog() }
        shot("2-catalog")
        rule.runOnUiThread { s.open(library[10]) }
        shot("3-details")
        rule.runOnUiThread { s.page=Page.JOURNEY }
        shot("5-garden")
        rule.runOnUiThread { s.page=Page.JOURNAL }
        shot("6-journal")
        rule.runOnUiThread { s.begin(library[10]) }
        repeat(4){ rule.mainClock.advanceTimeBy(400); rule.waitForIdle() }
        repeat(25) { ShadowSystemClock.advanceBy(Duration.ofMillis(100)); rule.mainClock.advanceTimeBy(100) }
        shot("4-session")
    }
}
