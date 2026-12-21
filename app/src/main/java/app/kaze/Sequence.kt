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

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.RoundedCornerShape

val segmentColors=listOf(teal,Color(0xFFA9BDF8),gold,Color(0xFFE6A5B5))

fun Rhythm.withRatio(phase:Int,multiple:Double):Rhythm {
    require(phase in 1..3 && multiple in 0.0..4.0)
    return copy(ratios=ratios.mapIndexed { i,x->if(i==phase) multiple else x })
}

fun Rhythm.tableRamp(start:Int,delta:Int):Rhythm? {
    if(!table)return null
    val varying=if(mode==Mode.CO2)0 else 1
    val values=List(cycles){start+it*delta}
    if(values.any {it !in 1..300})return null
    return copy(rows=List(cycles*2){if(it%2==varying)values[it/2] else rows.getOrNull(it) ?: 0})
}

@Composable
private fun PhaseTrack(values:List<Double>,maxTime:Double,choose:(Int)->Unit) {
    Row(Modifier.fillMaxWidth().height(20.dp).clip(CircleShape).background(line)) {
        values.forEachIndexed { k,v->
            if(v>0.0) Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(segmentColors[k])
                .clickable { choose(k) }.semantics {contentDescription=phases[k]+" "+number(v)+" с"})
        }
        val empty=maxTime-values.sum()
        if(empty>.00001) Spacer(Modifier.weight(empty.toFloat()))
    }
}

@Composable
fun Sequence(s:Store,r:Rhythm) {
    var phase by rememberSaveable {mutableIntStateOf(0)}
    var showChart by rememberSaveable {mutableStateOf(false)}
    var showTable by rememberSaveable {mutableStateOf(false)}
    var cycle by rememberSaveable {mutableIntStateOf(0)}
    var play by rememberSaveable {mutableStateOf(false)}
    val last=r.cycles-1
    val active=cycle.coerceIn(0,last)
    val first=r.values(0)
    val end=r.values(last)
    val selected=r.values(active)
    val valid=r.problem()==null
    val highest=max(first.sum(),end.sum())
    LaunchedEffect(play,r) {
        if(play && valid) {
            if(cycle>=last)cycle=0
            while(cycle<last) {
                kotlinx.coroutines.delay((4200L/r.cycles).coerceIn(130,650))
                cycle++
            }
        }
        play=false
    }
    Column(Modifier.fillMaxWidth().background(panel,cardShape).padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Label("Цикл ${active+1} из ${r.cycles}",cream,16)
            Label(number(selected.sum())+" с",gold,17)
        }
        if(valid) PhaseTrack(selected,highest){phase=it}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            phases.forEachIndexed { i,title->
                val shape=RoundedCornerShape(13.dp)
                val color=segmentColors[i]
                Column(Modifier.weight(1f).clip(shape).background(if(phase==i) color.copy(.18f) else dark.copy(.5f))
                    .border(1.dp,if(phase==i)color else clear,shape).clickable{phase=i}
                    .semantics{ this.selected=phase==i }.padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Label(title,color,12)
                    Label(if(selected[i]==0.0)"Выкл." else number(selected[i])+" с",cream,14)
                }
            }
        }
        if(valid && r.step!=0.0 && last>0) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Round(if(play)Mark.Pause else Mark.Play,if(play)"Остановить обзор" else "Показать изменения",gold){play=!play}
                Slider(active.toFloat(),{play=false;cycle=it.roundToInt()},Modifier.weight(1f).semantics{contentDescription="Номер цикла"},
                    valueRange=0f..last.toFloat(),steps=last-1)
            }
            Label("От первого к последнему циклу",muted,13)
            for(i in listOf(0,last)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)){PhaseTrack(r.values(i),highest){phase=it}}
                    Label(number(r.values(i).sum())+" с",cream,13,Modifier.width(75.dp).padding(start=8.dp))
                }
            }
            Label(phases[phase]+"   "+number(first[phase])+" с  →  "+number(end[phase])+" с",segmentColors[phase],15)
        }
    }
    val linked=phase>0 && r.ratios[phase]>0
    if(!linked) {
        Stepper(phases[phase]+if(r.step==0.0)"" else " в начале",r.seconds[phase],if(phase%2==0)1.0 else 0.0,60.0,.5) { v->
            s.draft=r.copy(seconds=r.seconds.mapIndexed{ i,x->if(i==phase)v else x })
        }
    }
    if(phase!=0) {
        QuickRatio(r,phase){s.draft=r.withRatio(phase,it)}
        Label(if(r.scaleAll) "Здесь задаются пропорции первого цикла. Далее меняются все фазы."
            else if(linked) "Время меняется вместе со вдохом. «Сек.» вернёт фиксированное значение."
            else "«Сек.» сохраняет длительность. ×2 делает фазу вдвое длиннее вдоха.",muted,13)
    } else if(phase==0) Label("Коснитесь фазы, чтобы настроить её. Ноль отключает задержку или паузу.",muted,13)
    HorizontalDivider(color=line)
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Option("Шаг вдоха",!r.scaleAll){ if(r.scaleAll) s.draft=r.copy(scaleAll=false) }
        Option("Шаг цикла",r.scaleAll){ if(!r.scaleAll) s.draft=r.copy(scaleAll=true) }
    }
    Stepper(if(r.scaleAll)"К циклу" else "К вдоху",r.step,-5.0,5.0,.5){s.draft=r.copy(step=it)}
    Label(when {
        r.cycles==1 -> "Для изменения ритма нужно хотя бы два цикла."
        r.scaleAll -> "Меняется общее время цикла. Все фазы растут или сокращаются пропорционально."
        r.step==0.0 -> "Ритм постоянный. Задайте шаг, чтобы увидеть изменения между циклами."
        else -> "Меняются вдох и связанные с ним фазы. Остальные сохраняют длительность."
    })
    if(valid) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton(onClick={showChart=!showChart}) {Text(if(showChart)"Скрыть график" else "График")}
            TextButton(onClick={showTable=!showTable}) {Text(if(showTable)"Скрыть таблицу" else "Таблица по циклам")}
        }
        if(showChart) RhythmChart(r)
        if(showTable) Preview(r)
    }
}

@Composable
fun RampEditor(s:Store,r:Rhythm) {
    var expand by rememberSaveable {mutableStateOf(false)}
    var start by rememberSaveable {mutableIntStateOf(r.rows.getOrNull(if(r.mode==Mode.CO2)0 else 1) ?: 0)}
    var step by rememberSaveable {mutableIntStateOf(0)}
    TextButton(onClick={expand=!expand}){ Text(if(expand)"Скрыть автозаполнение" else "Заполнить раунды с шагом") }
    if(expand) {
        val result=r.tableRamp(start,step)
        Stepper(if(r.mode==Mode.CO2)"Первый отдых" else "Первая задержка",start.toDouble(),0.0,300.0,5.0){start=it.toInt()}
        Stepper("Шаг",step.toDouble(),-60.0,60.0,5.0){step=it.toInt()}
        Label(if(result==null)"Все значения должны быть от 1 до 300 с" else "От $start до ${start+(r.cycles-1)*step} с")
        Action("Заполнить",Mark.Check,primary=false,enabled=result!=null){s.draft=result!!;expand=false}
    }
}
