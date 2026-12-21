package app.kaze

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.*

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import android.os.Bundle
import java.time.*
import androidx.compose.ui.res.imageResource
import androidx.compose.animation.core.animateFloatAsState
import java.time.format.DateTimeFormatter

class MainActivity: ComponentActivity() {
    private val store:Store by viewModels()
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle=androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle=androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { App(store) }
    }
}

private val tabs = listOf(Page.HOME,Page.CATALOG,Page.EDITOR,Page.JOURNEY,Page.JOURNAL)
@Composable
fun App(s:Store) {
    CompositionLocalProvider(LocalWoodblock provides s.woodblock,LocalTips provides s.tips) { KazeContent(s) }
}

@Composable
private fun KazeContent(s:Store) {
    MaterialTheme(colorScheme=darkColorScheme(primary=gold,secondary=teal,onPrimary=dark,background=dark,surface=panel,surfaceContainerHigh=panel,onSurface=cream)) {
        BackHandler(s.page!=Page.HOME && s.page!=Page.SESSION) { s.back() }
        val state = rememberSaveableStateHolder()
        Box(Modifier.fillMaxSize().background(dark).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),contentAlignment=Alignment.TopCenter) {
            Column(Modifier.widthIn(max=600.dp).fillMaxSize().imePadding()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if(s.page==Page.HOME) Home(s)
                    else Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        when(s.page) {
                            Page.CATALOG -> state.SaveableStateProvider("catalog") { Catalog(s) }
                            Page.EDITOR -> key(s.sourceName,s.draft.mode) { Editor(s) }
                            Page.JOURNEY -> Journey(s)
                            Page.JOURNAL -> state.SaveableStateProvider("journal") { Journal(s) }
                            Page.SETTINGS -> Settings(s)
                            Page.DETAILS -> Details(s)
                            Page.SESSION -> Session(s)
                            Page.FINISH -> Finish(s)
                            else -> Unit
                        }
                    }
                }
                if(s.page in tabs && s.page!=Page.EDITOR) Dock(s)
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}

@Composable
private fun Dock(s:Store) {
    val icons=ImageBitmap.imageResource(R.drawable.tab_art)
    val labels=listOf("Дом","Практики","Создать","Сад","Дневник")
    val measure=androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF142D40),dark)))) {
        // Keep the five touch targets equal at normal scale. Give longer labels
        // more room when necessary and fit all five together at one type size.
        val density=LocalDensity.current
        val available=constraints.maxWidth-with(density){10.dp.roundToPx()}
        val (widths,font)=remember(available,density,measure) {
            val minTab=with(density){52.dp.toPx()}
            val space=with(density){6.dp.toPx()}
            val natural=labels.map {
                measure.measure(it,androidx.compose.ui.text.TextStyle(fontSize=13.sp,fontWeight=FontWeight.Bold),
                    softWrap=false).size.width.toFloat()
            }
            val equal=available/labels.size.toFloat()
            var scale=1f
            fun required()=natural.map {maxOf(minTab,it*scale+space)}
            while(required().sum()>available && scale>.5f) scale-=.025f
            val needed=required()
            val extra=(available-needed.sum()).coerceAtLeast(0f)/labels.size
            val weights=if(needed.max()<=equal) List(labels.size){1f} else needed.map {it+extra}
            weights to (13f*scale).sp
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(clear,gold.copy(.42f),clear))))
        Row(Modifier.fillMaxWidth().padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically) {
            tabs.forEachIndexed { i,tab ->
                val selected=s.page==tab
                val highlight by animateFloatAsState(if(selected) 1f else 0f,label="Вкладка")
                Column(Modifier.weight(widths[i]).clip(cardShape).clickable(role=Role.Tab) {
                    if(i==2) s.edit() else {
                        if(tab==Page.JOURNEY) s.gardenTab=true
                        s.page=tab
                    }
                }.semantics { this.selected=selected }.padding(bottom=6.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Box(Modifier.width(34.dp).height(3.dp).background(gold.copy(highlight),CircleShape))
                    Box(Modifier.height(46.dp).fillMaxWidth(),contentAlignment=Alignment.Center) {
                        Canvas(Modifier.size(if(i==2) 53.dp else 42.dp)) {
                            val w=icons.width/3
                            val h=icons.height/2
                            val side=size.minDimension
                            drawCircle(Brush.radialGradient(listOf(gold.copy(.2f*highlight),clear),center,side*.8f),side*.8f)
                            scale(if(i==2) 1.16f else .92f+highlight*.16f) {
                                drawImage(icons,IntOffset(i%3*w,i/3*h),IntSize(w,h),
                                    IntOffset.Zero,IntSize(size.width.roundToInt(),size.height.roundToInt()),
                                    alpha=if(i==2) 1f else .72f+highlight*.28f,filterQuality=FilterQuality.Medium)
                            }
                        }
                    }
                    Text(labels[i],color=if(selected) gold else cream,
                        fontSize=font,lineHeight=font*1.35f,textAlign=TextAlign.Center,fontWeight=if(selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}
