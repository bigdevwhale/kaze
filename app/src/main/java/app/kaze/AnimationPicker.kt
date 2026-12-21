package app.kaze

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.*

import androidx.compose.animation.core.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun AnimationPicker(r:Rhythm,s:Store) {
    var open by remember { mutableStateOf(false) }
    val current=r.animation
    Row(Modifier.fillMaxWidth().clip(cardShape).background(panel).clickable {open=true}.padding(8.dp),
        verticalAlignment=Alignment.CenterVertically) {
        BreathArt(current,1,0f,true,Modifier.size(46.dp))
        Column(Modifier.weight(1f).padding(horizontal=10.dp)) {
            Label("Анимация · "+current.motif.title,cream,16)
            Label("Выбрать или нарисовать",gold,13)
        }
        Glyph(Mark.Next,gold)
    }
    if(!open) return
    var style by remember { mutableStateOf(current) }
    val custom=style.motif==Motif.INK
    Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.widthIn(max=530.dp).fillMaxSize().background(dark).safeDrawingPadding()
            .padding(horizontal=16.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Title("Анимация",23,Modifier.weight(1f))
                Round(Mark.Close,"Отмена"){open=false}
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val available=maxHeight
                Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally) {
                    if(available>340.dp) {
                        Box(Modifier.fillMaxWidth().height((available*.32f).coerceIn(118.dp,240.dp)).clip(cardShape),
                            contentAlignment=Alignment.Center) {
                            if(r.art==2 && style.motif==Motif.MOON) NightLake(Modifier.matchParentSize())
                            else Art(r.art,Modifier.matchParentSize())
                            Box(Modifier.matchParentSize().background(dark.copy(.45f)))
                            MotionPreview(style,r)
                        }
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=10.dp),
                        verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            Option("Узоры",!custom) { if(custom)style=style.copy(motif=motifFor(r.art)) }
                            Option("Нарисовать",custom) {style=style.copy(motif=Motif.INK)}
                        }
                        FirstTip(if(custom) Tip.DRAW else Tip.ANIMATION)
                        if(s.visuals!="auto") Label("В настройках выбран общий рисунок. Для своих анимаций выберите «По практике».",gold)
                        if(custom) {
                            DrawStroke(style.ink) { style=style.copy(ink=it) }
                            Stepper("Повторы",style.petals.toDouble(),3.0,16.0,unit=""){style=style.copy(petals=it.toInt())}
                        }
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.SpaceEvenly) {
                            palettes.forEachIndexed { i,p ->
                                Box(Modifier.size(48.dp).clip(CircleShape).clickable {style=style.copy(palette=i)}
                                    .semantics{selected=style.palette==i;contentDescription=listOf("Золото","Сакура","Бирюза","Сирень","Янтарь")[i]},
                                    contentAlignment=Alignment.Center) {
                                    Box(Modifier.size(36.dp).background(Brush.linearGradient(listOf(p.first,p.second)),CircleShape))
                                    if(i==style.palette) Glyph(Mark.Check,dark,20)
                                }
                            }
                        }
                        if(style.motif !in listOf(Motif.CIRCLE,Motif.WINGS)) {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                Label("Поворот",cream,16,Modifier.weight(1f))
                                listOf(-1,0,1).forEach { n ->
                                    Option(listOf("Влево","Нет","Вправо")[n+1],style.turn==n){style=style.copy(turn=n)}
                                }
                            }
                        }
                        if(!custom) Motif.entries.dropLast(1).chunked(3).forEach { group ->
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                group.forEach { m ->
                                    val chosen=style.motif==m
                                    val shape=RoundedCornerShape(16.dp)
                                    Column(Modifier.weight(1f).clip(shape).background(panel)
                                        .border(1.dp,if(chosen) gold else line,shape)
                                        .clickable {style=style.copy(motif=m)}.semantics {selected=chosen}.padding(vertical=6.dp),
                                        horizontalAlignment=Alignment.CenterHorizontally) {
                                        BreathArt(style.copy(motif=m),1,0f,true,Modifier.size(58.dp))
                                        Label(m.title,if(chosen) gold else cream,13)
                                    }
                                }
                                repeat(3-group.size){Spacer(Modifier.weight(1f))}
                            }
                        }
                    }
                }
            }
            Action("Применить · "+style.motif.title,Mark.Check,Modifier.fillMaxWidth().padding(vertical=8.dp),
                enabled=!custom || style.ink.size>=4){s.draft=r.copy(animation=style);open=false}
        }
    }
}

@Composable
fun MotionPreview(style:AnimationStyle,r:Rhythm,labels:Boolean=false) {
    val cycle=remember(r,labels) {
        MotionCycle(if(labels) r.previewCycle() else listOf(Segment("Вдох",2600,0,0),Segment("Выдох",3000,0,2)))
    }
    var ms by remember(cycle,style){ mutableLongStateOf(0) }
    LaunchedEffect(cycle,style) {
        val start=withFrameNanos{it}
        while(true) withFrameNanos { ms=(it-start)/1_000_000 }
    }
    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
        MovingArt(style,{cycle.phases.getOrNull(cycle.at(ms))?.phase ?: 4},
            {cycle.fraction(ms)},cycle.phases.isNotEmpty(),Modifier.fillMaxSize()){ms*.012f}
        if(labels && cycle.phases.isNotEmpty()) {
            val label by remember(cycle,style){derivedStateOf{cycle.phases[cycle.at(ms)].label}}
            Label(label,cream,14,Modifier.align(Alignment.TopStart).padding(8.dp)
                .background(dark.copy(.88f),CircleShape).padding(horizontal=12.dp,vertical=5.dp))
        }
    }
}

@Composable
private fun DrawStroke(points:List<Int>,update:(List<Int>)->Unit) {
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
        Canvas(Modifier.size(180.dp).background(panel,cardShape).semantics{contentDescription="Поле для рисования узора"}
            .pointerInput(Unit) {
                val path=mutableListOf<Int>()
                fun add(p:Offset) {
                    val x=(1000*p.x/size.width).roundToInt().coerceIn(0,1000)
                    val y=(1000*p.y/size.height).roundToInt().coerceIn(0,1000)
                    if(path.size>=4 && abs(x-path[path.size-2])+abs(y-path.last())<10) return
                    if(path.size>=192) {
                        val fewer=path.chunked(2).filterIndexed { i,_ -> i%2==0 }.flatten()
                        path.clear()
                        path.addAll(fewer)
                    }
                    path.add(x)
                    path.add(y)
                    update(path.toList())
                }
                detectDragGestures(onDragStart={path.clear();add(it)}){event,_-> event.consume();add(event.position)}
            }) {
            drawCircle(line,size.width*.42f,style=Stroke(1.dp.toPx()))
            drawCircle(teal,5.dp.toPx())
            fun point(i:Int)=Offset(points[i]*size.width/1000,points[i+1]*size.height/1000)
            for(i in 2 until points.size-1 step 2) drawLine(gold,point(i-2),point(i),3.dp.toPx(),StrokeCap.Round)
        }
    }
}
