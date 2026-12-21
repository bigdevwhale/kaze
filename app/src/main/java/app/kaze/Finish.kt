package app.kaze

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt

@Composable
fun ColumnScope.Finish(s:Store) {
    val entry=s.history.first()
    val practice=entry.practice
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=12.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Art(practice.art,Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to dark.copy(.06f),.38f to dark.copy(.21f),.72f to dark.copy(.94f),1f to dark)))
            if(s.motion) Fireflies(Modifier.matchParentSize())
            Column(Space.padding(top=38.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                CompletionSeal()
                Spacer(Modifier.height(20.dp))
                Title("Практика завершена")
                Spacer(Modifier.height(6.dp))
                Text(practice.name,color=gold,fontSize=18.sp,lineHeight=24.sp,textAlign=TextAlign.Center)
            }
        }
        Row(Space.height(IntrinsicSize.Min),verticalAlignment=Alignment.CenterVertically) {
            ResultValue(Mark.Time,"Время",durationText(entry.time))
            Spacer(Modifier.width(1.dp).fillMaxHeight().background(line))
            ResultValue(Mark.Wind,if(practice.mode==Mode.BREATH)"Циклы" else "Раунды",practice.cycles.toString())
        }
        PathReward(s)
        Column(Space,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Title("Как вы себя чувствуете?",21)
            MoodPicker(entry.mood) { s.markMood(entry,if(it==entry.mood) "" else it) }
            Row(Modifier.semantics(mergeDescendants=true){liveRegion=LiveRegionMode.Polite},
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Glyph(Mark.Check,teal,18)
                Label(if(entry.mood.isBlank()) "Практика записана в дневник" else "Самочувствие сохранено в дневнике",teal,13)
            }
            FirstTip(Tip.FINISH)
        }
    }
    Action("На главную",Mark.Home,Space.padding(vertical=12.dp)) { s.page=Page.HOME }
}

@Composable
private fun CompletionSeal() {
    val amount=remember { Animatable(0f) }
    LaunchedEffect(Unit) { amount.animateTo(1f,tween(950,easing=FastOutSlowInEasing)) }
    Box(Modifier.size(84.dp),contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r=size.minDimension/2
            drawCircle(dark.copy(.76f),r*.94f)
            drawCircle(gold.copy(.55f),r,style=Stroke(1.dp.toPx()))
            val sweep=amount.value*354f
            val rect=androidx.compose.ui.geometry.Rect(center,r*.88f)
            drawArc(gold,-80f,sweep,false,rect.topLeft,rect.size,style=Stroke(2.5.dp.toPx(),cap=StrokeCap.Round))
        }
        Box(Modifier.graphicsLayer {
            alpha=(amount.value*2).coerceIn(0f,1f)
            scaleX=.7f+.3f*amount.value
            scaleY=scaleX
        }) { Glyph(Mark.Check,gold,46) }
    }
}

@Composable
private fun RowScope.ResultValue(icon:Mark,label:String,value:String) {
    Column(Modifier.weight(1f).semantics(mergeDescendants=true){},horizontalAlignment=Alignment.CenterHorizontally) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Glyph(icon,teal,17)
            Label(label,muted,14)
        }
        Title(value,23)
    }
}

@Composable
private fun PathReward(s:Store) {
    val count=s.history.size
    val scene=sceneSteps.indexOf(count)
    val gift=ornaments.indexOfFirst {it.cost==count}
    val nextScene=sceneSteps.indexOfFirst {it>count}
    val nextGift=ornaments.indexOfFirst {it.cost>count}
    val showGarden=gift>=0 || (scene<0 && (nextScene<0 || (nextGift>=0 && ornaments[nextGift].cost<sceneSteps[nextScene])))
    val unlocked=gift>=0 || scene>=0
    val target=if(showGarden) ornaments.getOrNull(nextGift)?.cost else sceneSteps.getOrNull(nextScene)
    val item=if(unlocked) gift else nextGift
    val place=if(unlocked) scene else nextScene
    val name=when {
        showGarden && item>=0 -> ornaments[item].name
        place>=0 -> places[place]
        else -> "Открыть сад"
    }
    val caption=when {
        gift>=0 && scene>=0 -> "Новый предмет и пейзаж"
        gift>=0 -> "Новое в саду"
        scene>=0 -> "Новый пейзаж"
        target!=null -> "Следующая награда  ·  $count из $target"
        else -> "Все награды открыты"
    }
    Row(Space.clip(cardShape).background(Brush.horizontalGradient(listOf(gold.copy(.14f),panel)))
        .border(1.dp,gold.copy(.27f),cardShape)
        .clickable(role=Role.Button,onClickLabel=if(showGarden)"Открыть сад" else "Открыть пейзажи") {
            s.gardenTab=showGarden
            s.page=Page.JOURNEY
        }.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        when {
            showGarden && item>=0 -> Ornament(item,Modifier.size(62.dp))
            place>=0 -> Art(place,Modifier.size(62.dp).clip(CircleShape))
            else -> Yuki(2,Modifier.size(62.dp))
        }
        Column(Modifier.weight(1f)) {
            Label(caption,gold,13)
            Text(if(gift>=0 && scene>=0) "$name и ${places[scene]}" else name,color=cream,fontSize=19.sp,lineHeight=25.sp,fontFamily=serif)
            if(!unlocked && target!=null) {
                Spacer(Modifier.height(7.dp))
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(line)) {
                    Box(Modifier.fillMaxWidth(count.toFloat()/target).fillMaxHeight().background(gold))
                }
            }
        }
        Glyph(Mark.Next,gold,22)
    }
}

@Composable
private fun MoodPicker(current:String,choose:(String)->Unit) {
    val faces=sheetResource(R.drawable.yuki_moods)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact=maxWidth.value/LocalDensity.current.fontScale<318f
        val tile:@Composable (Int,Modifier)->Unit={i,mod->
            val chosen=current==moods[i]
            val color=moodColors[i]
            val emphasis by animateFloatAsState(if(chosen)1f else 0f,label="Самочувствие")
            val shape=RoundedCornerShape(18.dp)
            val button=mod.clip(shape).background(if(chosen) color.copy(.16f) else panel)
                .border(if(chosen)2.dp else 1.dp,if(chosen)color else line,shape)
                .selectable(chosen,role=Role.Button){choose(moods[i])}
            val face:@Composable ()->Unit={
                Canvas(Modifier.size(if(compact)40.dp else 52.dp)) {
                    val w=faces.width/3
                    val side=(size.width*(.85f+.15f*emphasis)).roundToInt()
                    val offset=((size.width-side)/2).roundToInt()
                    drawImage(faces,IntOffset(i*w,0),IntSize(w,faces.height),IntOffset(offset,offset),
                        IntSize(side,side),filterQuality=FilterQuality.Medium)
                }
            }
            val label:@Composable ()->Unit={
                Text(moods[i],fontWeight=FontWeight.Medium,color=if(chosen)color else cream,
                    fontSize=15.sp,lineHeight=19.sp,textAlign=TextAlign.Center)
            }
            if(compact) Row(button.padding(horizontal=16.dp,vertical=7.dp),horizontalArrangement=Arrangement.spacedBy(14.dp),
                verticalAlignment=Alignment.CenterVertically) {
                face()
                Box(Modifier.weight(1f)){label()}
                if(chosen) Glyph(Mark.Check,color,18)
            } else Box(button,contentAlignment=Alignment.Center) {
                Column(Modifier.padding(horizontal=3.dp,vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    face()
                    Box(Modifier.heightIn(min=42.dp),contentAlignment=Alignment.Center){label()}
                }
                if(chosen) Box(Modifier.align(Alignment.TopEnd).padding(6.dp)){Glyph(Mark.Check,color,16)}
            }
        }
        if(compact) Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            moods.indices.forEach {tile(it,Modifier.fillMaxWidth())}
        } else Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            moods.indices.forEach {tile(it,Modifier.weight(1f).fillMaxHeight())}
        }
    }
}
