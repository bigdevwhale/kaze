package app.kaze

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35], qualifiers="w393dp-h852dp-xhdpi")
class RenderTest {
    @get:Rule val rule=createAndroidComposeRule<ComponentActivity>()
    private lateinit var s:Store
    @Before fun init(){
        rule.runOnUiThread {
            s=Store(rule.activity.application)
            rule.activity.enableEdgeToEdge()
        }
        rule.mainClock.autoAdvance=false
        rule.setContent { App(s) }
    }
    fun shot(name:String) {
        rule.mainClock.advanceTimeBy(300)
        rule.waitForIdle()
        rule.runOnUiThread {
            val view=rule.activity.window.decorView
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val dest=File("build/art/$name.png")
            dest.parentFile?.mkdirs()
            dest.outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
        }
    }
    @Test fun tour(){
        shot("home")
        rule.onAllNodesWithText("Практики").onLast().performClick()
        shot("library")
        rule.onNodeWithText("Квадрат").performClick()
        shot("details")
        rule.onNodeWithText("Создать копию").performScrollTo().performClick()
        shot("editor")
        rule.onNodeWithText("Сохранить",substring=true).performClick()
        rule.mainClock.advanceTimeBy(250)
        Assert.assertEquals(1,Store(rule.activity.application).saved.size)
        rule.runOnUiThread { s.page=Page.JOURNEY }
        shot("journey")
        rule.runOnUiThread { s.begin(lake); s.paused=true }
        shot("practice")
    }
    @Test @Config(qualifiers="w320dp-h640dp-mdpi") fun compact(){
        shot("small")
        rule.onNodeWithText("Начать  ·",substring=true).assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeBy(100)
        shot("player")
        rule.onNodeWithText("Пауза").assertIsDisplayed()
    }
}
