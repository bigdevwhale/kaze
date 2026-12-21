package app.kaze

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

// QA-only contact sheet using the same Canvas renderer and images as the player.
class MotionReview: ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        if(intent.getBooleanExtra("finish",false)) {
            val store=Store(application)
            if(store.history.isNotEmpty()) {
                store.page=Page.FINISH
                val count=intent.getIntExtra("steps",0)
                if(count in 1..20) store.history=List(count){store.history.first()}
                setContent {
                    val density=androidx.compose.ui.platform.LocalDensity
                    val scale=intent.getFloatExtra("font",density.current.fontScale)
                    CompositionLocalProvider(density provides androidx.compose.ui.unit.Density(density.current.density,scale)) {
                        App(store)
                    }
                }
                return
            }
        }
        setContent {
            var step by remember { mutableIntStateOf(0) }
            val scale=listOf(1f,.56f,.0f)[step]
            Column(Modifier.fillMaxSize().background(dark).safeDrawingPadding().padding(6.dp)
                .clickable { step=(step+1)%3 },verticalArrangement=Arrangement.SpaceEvenly) {
                Title("Kaze  ·  Узоры",22,Modifier.fillMaxWidth())
                Motif.entries.chunked(4).forEach { group ->
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        group.forEach { motif ->
                            val art=library.firstOrNull{it.animation.motif==motif}?.art ?: 1
                            val style=AnimationStyle(motif,ink=listOf(500,500,680,320,605,240,760,120,805,265,685,365,820,460))
                            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(cardShape)) {
                                    if(motif==Motif.MOON) NightLake(Modifier.matchParentSize())
                                    else Art(art,Modifier.matchParentSize())
                                    Box(Modifier.matchParentSize().background(dark.copy(.61f)))
                                    MovingArt(style,{0},{scale},true,Modifier.fillMaxSize()){step*37f+20f}
                                }
                                Label(motif.title,cream,12)
                            }
                        }
                    }
                }
            }
        }
    }
}
