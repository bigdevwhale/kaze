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

import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.saveable.rememberSaveable
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ru=Locale.forLanguageTag("ru")
val moods=listOf("Спокойнее","Без изменений","Неуютно")
val moodColors=listOf(teal,gold,Color(0xFFFFABB1))

fun Entry.localDay(zone:ZoneId)=Instant.ofEpochMilli(date).atZone(zone).toLocalDate()
data class DayLog(val day:LocalDate,val entries:List<Entry>) {
    val total=entries.sumOf { it.time }
}
fun List<Entry>.daysEnding(today:LocalDate,length:Int,zone:ZoneId):List<DayLog> {
    val byDate=groupBy {it.localDay(zone)}
    return List(length){i->
        val day=today.minusDays((length-1-i).toLong())
        DayLog(day,byDate[day].orEmpty())
    }
}
fun monthCells(month:YearMonth):List<LocalDate?> {
    val offset=month.atDay(1).dayOfWeek.value-1
    return List(((month.lengthOfMonth()+offset+6)/7)*7){i->
        (i-offset+1).takeIf {it in 1..month.lengthOfMonth()}?.let {month.atDay(it)}
    }
}

@Composable
private fun JournalTabs(selected:Int,choose:(Int)->Unit) {
    val icons=sheetResource(R.drawable.journal_charms)
    val shape=RoundedCornerShape(16.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=8.dp)) {
        val stacked=maxWidth.value/LocalDensity.current.fontScale<338f
        Row(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("История","Календарь","Итоги").forEachIndexed { index,name ->
                val active=selected==index
                val weight=when(index){1->1.18f;2->.84f;else->1f}
                val cell=Modifier.weight(weight).clip(shape).background(if(active) gold.copy(.14f) else panel)
                    .border(1.dp,if(active) gold else line,shape)
                    .selectable(active,role=Role.Tab){choose(index)}.heightIn(min=50.dp).padding(vertical=5.dp)
                val icon:@Composable ()->Unit={
                    Canvas(Modifier.size(if(stacked)34.dp else 30.dp)) {
                        val w=icons.width/3
                        drawImage(icons,IntOffset(index*w,0),IntSize(w,icons.height),IntOffset.Zero,
                            IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=FilterQuality.Medium)
                    }
                }
                val label:@Composable ()->Unit={
                    Text(name,color=if(active) gold else cream,textAlign=TextAlign.Center,fontSize=15.sp,
                        fontWeight=if(active) FontWeight.SemiBold else FontWeight.Medium,lineHeight=20.sp)
                }
                if(stacked) Column(cell,horizontalAlignment=Alignment.CenterHorizontally){icon();label()}
                else Row(cell,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
                    icon()
                    Spacer(Modifier.width(3.dp))
                    label()
                }
            }
        }
    }
}

@Composable
fun ColumnScope.Journal(s:Store) {
    var tab by rememberSaveable {mutableIntStateOf(0)}
    val zone=ZoneId.systemDefault()
    val today=LocalDate.now(zone)
    val days=remember(s.history,zone){s.history.groupBy {it.localDay(zone)}}
    SceneHeading("Дневник",2)
    JournalTabs(tab){tab=it}
    FirstTip(when(tab){1->Tip.CALENDAR;2->Tip.STATS;else->Tip.HISTORY},Space.padding(bottom=8.dp))
    when(tab) {
        0 -> LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(start=20.dp,end=20.dp,bottom=20.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            if(days.isEmpty()) item {
                YukiScene(14,0)
                Spacer(Modifier.height(12.dp))
                Title("Первое занятие",23)
                Label("Здесь появятся длительность практики и отметка о самочувствии.",muted,15,Modifier.padding(vertical=12.dp))
                Action("Выбрать практику",Mark.Lotus){s.catalog()}
            } else item {
                val week=s.history.daysEnding(today,7,zone)
                Row(Modifier.fillMaxWidth().background(panel,cardShape).padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Label("Всего занятий  ·  ${s.history.size}",cream,16)
                        Title(durationText(s.history.sumOf {it.time}))
                        Label("За 7 дней  ·  ${week.sumOf {it.entries.size}} зан.  ·  "+durationText(week.sumOf {it.total}),teal,14)
                    }
                    Yuki(if(week.last().entries.isEmpty()) 3 else 1,Modifier.size(76.dp))
                }
            }
            days.toSortedMap(reverseOrder()).forEach { (day,itemsOnDay) ->
                item {Label(when(day){
                    today->"Сегодня"
                    today.minusDays(1)->"Вчера"
                    else->day.format(DateTimeFormatter.ofPattern("d MMMM yyyy",ru))
                },gold,16,Modifier.padding(top=6.dp))}
                items(itemsOnDay){ LogCard(s,it,zone) }
            }
        }
        1 -> MonthView(s,today,zone,days)
        else -> Overview(s.history,today,zone)
    }
}

@Composable
private fun LogCard(s:Store,e:Entry,zone:ZoneId) {
    var edit by remember(e){mutableStateOf(false)}
    val time=Instant.ofEpochMilli(e.date).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"))
    Row(Modifier.fillMaxWidth().clip(cardShape).background(panel).clickable {s.open(e.practice)}.padding(10.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Art(e.practice.art,Modifier.size(54.dp).clip(CircleShape))
        Column(Modifier.weight(1f).padding(horizontal=10.dp)) {
            Label(e.practice.name,cream,16)
            Label("$time  ·  "+durationText(e.time),muted,13)
            Label(e.mood.ifEmpty {"Как вы себя чувствовали?"},if(e.mood.isEmpty())gold else teal,13)
        }
        Round(Mark.Edit,"Изменить отметку",gold){edit=true}
    }
    if(edit) AlertDialog(onDismissRequest={edit=false},title={
        Row(verticalAlignment=Alignment.CenterVertically) {
            Yuki(0,Modifier.size(52.dp))
            Label("После занятия",cream,20,Modifier.padding(start=10.dp))
        }
    },text={
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Label(e.practice.name+"  ·  "+time)
            (moods+"").forEach { mood->
                Option(mood.ifEmpty{"Без отметки"},mood==e.mood){s.markMood(e,mood);edit=false}
            }
        }
    },confirmButton={TextButton(onClick={edit=false}){Text("Отмена")}})
}

@Composable
private fun MonthView(s:Store,today:LocalDate,zone:ZoneId,days:Map<LocalDate,List<Entry>>) {
    var epoch by rememberSaveable {mutableLongStateOf(today.toEpochDay())}
    val date=LocalDate.ofEpochDay(epoch)
    val month=YearMonth.from(date)
    val cells=monthCells(month)
    val occupied=cells.filterNotNull().count { it in days }
    val entries=days[date].orEmpty()
    LazyColumn(contentPadding=PaddingValues(start=16.dp,end=16.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        item {
            Column(Modifier.fillMaxWidth().background(panel,cardShape).padding(8.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Round(Mark.Back,"Предыдущий месяц"){epoch=month.minusMonths(1).atDay(1).toEpochDay()}
                    Title(date.format(DateTimeFormatter.ofPattern("LLLL yyyy",ru)).replaceFirstChar {it.uppercase()},20,Modifier.weight(1f))
                    if(month<YearMonth.from(today)) Round(Mark.Next,"Следующий месяц"){
                        epoch=month.plusMonths(1).atDay(1).toEpochDay()
                    } else Spacer(Modifier.size(48.dp))
                }
                Row {listOf("Пн","Вт","Ср","Чт","Пт","Сб","Вс").forEach { Text(it,Modifier.weight(1f),color=muted,textAlign=TextAlign.Center,fontSize=13.sp) }}
                cells.chunked(7).forEach { week->
                    Row {
                        week.forEach {day->
                            val n=days[day]?.size ?: 0
                            val on=day==date
                            Box(Modifier.weight(1f).heightIn(min=46.dp).clip(CircleShape)
                                .background(if(on) gold else clear)
                                .clickable(enabled=day!=null && day<=today){ epoch=day!!.toEpochDay() }
                                .semantics{selected=on;if(day!=null)contentDescription="$day, занятий $n"},
                                contentAlignment=Alignment.Center) {
                                if(day!=null) {
                                    Label(day.dayOfMonth.toString(),when{on->dark;day>today->muted.copy(.4f);day==today->gold;else->cream},15)
                                    if(n>0) Box(Modifier.align(Alignment.BottomCenter).padding(bottom=4.dp).size(5.dp)
                                        .background(if(on)dark else teal,CircleShape))
                                }
                            }
                        }
                    }
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically) {
                Label("Дней с практикой  ·  $occupied",teal,14,Modifier.weight(1f))
                TextButton(onClick={epoch=today.toEpochDay()}){Text("Сегодня")}
            }
            Label(date.format(DateTimeFormatter.ofPattern("d MMMM",ru))+"  ·  "+
                if(entries.isEmpty()) "Нет занятий" else durationText(entries.sumOf{it.time}),cream,17)
        }
        items(entries){LogCard(s,it,zone)}
    }
}

@Composable
private fun Overview(entries:List<Entry>,today:LocalDate,zone:ZoneId) {
    var length by rememberSaveable {mutableIntStateOf(7)}
    val days=remember(entries,length,today,zone){entries.daysEnding(today,length,zone)}
    var pointed by remember(length) {mutableIntStateOf(-1)}
    val values=days.flatMap { it.entries }
    val peak=days.maxOf{it.total}.coerceAtLeast(1)
    val counts=moods.map {mood->values.count {it.mood==mood}}
    val total=counts.sum()
    Column(Space.verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf(7,30).forEach {n->Option("$n дней",length==n){length=n}}
        }
        Column(Modifier.fillMaxWidth().background(panel,cardShape).padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Label("Дней с практикой   ${days.count{it.entries.isNotEmpty()}} из $length",cream,17)
            Label("${values.size} зан.  ·  "+durationText(days.sumOf{it.total}),teal,16)
            Row(Modifier.fillMaxWidth().height(100.dp)
                .pointerInput(length) {detectTapGestures {pointed=(it.x*length/size.width).toInt().coerceIn(days.indices)}}
                .pointerInput(length) {detectHorizontalDragGestures {event,_->
                    event.consume()
                    pointed=(event.position.x*length/size.width).toInt().coerceIn(days.indices)
                }},verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                days.forEachIndexed { index,d->
                    val f=d.total.toFloat()/peak
                    Box(Modifier.weight(1f).fillMaxHeight().clip(cardShape)
                        .border(1.dp,if(pointed==index)gold else clear,cardShape).background(line.copy(.54f))
                        .semantics{contentDescription="${d.day}, "+durationText(d.total)},contentAlignment=Alignment.BottomCenter){
                        if(d.total>0)Box(Modifier.fillMaxWidth().fillMaxHeight(max(f,.04f))
                            .background(Brush.verticalGradient(listOf(teal,Color(0xFF3B8E91))),cardShape))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Label(days.first().day.format(DateTimeFormatter.ofPattern("d MMM",ru)))
                Label("Время по дням")
                Label("Сегодня")
            }
            val detail=days.getOrNull(pointed)
            if(detail==null) Label("Проведите по графику, чтобы посмотреть день.",muted,13)
            else Label(detail.day.format(DateTimeFormatter.ofPattern("d MMMM",ru))+"  ·  ${detail.entries.size} зан.  ·  "+durationText(detail.total),gold)
        }
        Column(Modifier.fillMaxWidth().background(panel,cardShape).padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Label("Самочувствие после занятия",cream,17)
            if(total==0) Label("Отметьте самочувствие после занятия или нажмите карандаш в истории.")
            else {
                Row(Modifier.fillMaxWidth().height(16.dp).clip(CircleShape)) {
                    counts.forEachIndexed {i,n->if(n>0)Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(moodColors[i]))}
                }
                moods.forEachIndexed {i,mood->
                    Row {Label(mood,moodColors[i],15,Modifier.weight(1f)); Label(counts[i].toString(),cream,15)}
                }
                Label("Без отметки   ${values.size-total}")
            }
        }
    }
}
