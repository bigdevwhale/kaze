package app.kaze

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt

@Composable
fun Yuki(frame:Int,modifier:Modifier) {
    val sheet=sheetResource(R.drawable.yuki)
    Canvas(modifier) {
        val w=sheet.width/2
        val h=sheet.height/2
        drawImage(sheet,IntOffset((frame%2)*w,(frame/2)*h),IntSize(w,h),
            IntOffset.Zero,IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=androidx.compose.ui.graphics.FilterQuality.Medium)
    }
}

@Composable
fun YukiNote(message:String,frame:Int=0) {
    Row(Modifier.fillMaxWidth().clip(cardShape)
        .background(Brush.horizontalGradient(listOf(teal.copy(.13f),panel.copy(.45f))))
        .padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
        Yuki(frame,Modifier.size(62.dp))
        Label(message,cream,15,Modifier.padding(start=10.dp).weight(1f))
    }
}

@Composable
fun RhythmGuide(r:Rhythm) {
    val row=r.values(0)
    val steps=r.plan().takeWhile{it.round==0}
    Column(Modifier.fillMaxWidth().clip(cardShape).background(panel).padding(14.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),horizontalArrangement=Arrangement.spacedBy(2.dp)){
            steps.forEach {part->
                Spacer(Modifier.weight(part.ms.toFloat().coerceAtLeast(.1f)).fillMaxHeight().background(segmentColors[part.phase]))
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            steps.forEach {part->
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Label(number(part.ms/1000.0)+" с",segmentColors[part.phase],17)
                    Label(part.label,cream,13)
                }
            }
        }
    }
    val message=r.description.ifBlank {
        if(r.step!=0.0) "Сравните первый и последний циклы на графике ниже."
        else if(row[2]>row[0]) "Плавно выдыхайте чуть дольше вдоха. Следите за движением узора."
        else "На вдохе узор раскрывается, на выдохе плавно сжимается."
    }
    YukiNote(message,when {
        r.matches(Intention.SLEEP)->3
        r.matches(Intention.ENERGY)->2
        r.matches(Intention.CALM)->1
        else->0
    })
}

@Composable
fun TableGuide(r:Rhythm) {
    YukiNote(r.description)
    if(r.problem()!=null) return
    val scale=r.rows.maxOrNull()?.coerceAtLeast(1) ?: 1
    Column(Modifier.fillMaxWidth().clip(cardShape).background(panel).padding(14.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row {
            Spacer(Modifier.width(32.dp))
            Label("Отдых",teal,15,Modifier.weight(1f))
            Label("Задержка",gold,15,Modifier.weight(1f))
        }
        repeat(r.cycles) { i ->
            Row(verticalAlignment=Alignment.CenterVertically) {
                Label((i+1).toString(),muted,15,Modifier.width(32.dp))
                repeat(2){k->
                    val seconds=r.rows[i*2+k]
                    Column(Modifier.weight(1f).padding(end=10.dp)) {
                        Label("$seconds с",cream,14)
                        Box(Modifier.fillMaxWidth().height(5.dp).background(line,CircleShape)) {
                            Spacer(Modifier.fillMaxWidth(seconds.toFloat()/scale).fillMaxHeight()
                                .background(if(k==0)teal else gold,CircleShape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BeforeStart(cancel:()->Unit,start:()->Unit) {
    AlertDialog(onDismissRequest=cancel,title={
        Row(verticalAlignment=Alignment.CenterVertically) {
            Yuki(0,Modifier.size(54.dp))
            Label("Перед началом",cream,21,Modifier.padding(start=10.dp))
        }
    },text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Label("При интенсивном дыхании и задержках возможна потеря сознания.",gold,16)
            Label("Сядьте или лягте в безопасном месте вдали от воды. Никогда не практикуйте за рулём или перед нырянием.",cream,15)
            HorizontalDivider(color=line)
            Label("Вдохните при первом желании. Если кружится голова или стало некомфортно, остановитесь и дышите свободно.",cream,15)
            Label("При сомнениях по здоровью сначала обсудите практику с врачом.")
        }
    },confirmButton={TextButton(onClick=start){Text("Начать")}},
        dismissButton={TextButton(onClick=cancel){Text("Отмена")}})
}

@Composable
fun YukiScene(art:Int,frame:Int) {
    Box(Modifier.fillMaxWidth().height(140.dp).clip(cardShape)) {
        Art(art,Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(clear,dark.copy(.46f)))))
        Yuki(frame,Modifier.size(106.dp).align(Alignment.BottomCenter).padding(bottom=4.dp))
    }
}
