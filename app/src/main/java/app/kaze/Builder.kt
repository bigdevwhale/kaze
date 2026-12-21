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

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.window.Dialog

@Composable
fun TemplatePicker(s:Store) {
    var search by remember { mutableStateOf("") }
    Dialog(onDismissRequest={s.templatePicker=false}) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.85f).clip(cardShape).background(dark).padding(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Title("Выбрать основу",21,Modifier.weight(1f))
                Round(Mark.Close,"Закрыть"){s.templatePicker=false}
            }
            FirstTip(Tip.TEMPLATE)
            OutlinedTextField(search,{search=it},Modifier.fillMaxWidth().padding(vertical=10.dp),
                singleLine=true,shape=cardShape,placeholder={Label("Найти практику")})
            LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                if(search.isBlank()) item { Action("Начать с нуля",Mark.Plus,primary=false) {s.edit()} }
                val results=(s.saved+library).filter { it.matchesSearch(search) }
                if(results.isEmpty()) item { YukiNote("Нет совпадений. Попробуйте название или ритм, например 478.") }
                items(results) { r ->
                    Row(Modifier.fillMaxWidth().clip(cardShape).background(panel).clickable {s.edit(r,true)}
                        .padding(9.dp),verticalAlignment=Alignment.CenterVertically) {
                        Art(r.art,Modifier.size(44.dp).clip(CircleShape))
                        Column(Modifier.weight(1f).padding(start=10.dp)) {
                            Label(r.name,cream,15)
                            val info=if(r.mode==Mode.BREATH) r.values(0).mapIndexedNotNull { i,t->
                                if(t>0) phases[i]+" "+number(t)+" с" else null
                            }.joinToString(" · ") else r.pattern()
                            Label((if(r.id.isNotBlank()) "Моя  ·  " else "")+info,gold,12)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickRatio(r:Rhythm,i:Int,onRatio:(Double)->Unit) {
    val value=r.ratios[i]
    Stepper(phases[i]+" × вдох",value,0.0,4.0,.25,"×",zeroText="Фикс.",change=onRatio)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        listOf(0.0,.5,1.0,1.5,2.0).forEach { x ->
            val selected=value==x
            Box(Modifier.weight(if(x==0.0)1.3f else 1f).heightIn(min=48.dp).clip(cardShape)
                .clickable(role=Role.Button) {onRatio(x)}
                .semantics {this.selected=selected;contentDescription=phases[i]+if(x==0.0)" в секундах" else " в ${number(x)} раза от вдоха"},
                contentAlignment=Alignment.Center) {
                Text(if(x==0.0) "Сек." else "×"+number(x),
                    Modifier.fillMaxWidth().background(if(selected) gold else panel,CircleShape).padding(vertical=8.dp),
                    fontSize=14.sp,color=if(selected) dark else cream,textAlign=TextAlign.Center)
            }
        }
    }
}

@Composable
fun RhythmChart(r:Rhythm) {
    val rows=remember(r) { List(r.cycles){r.values(it)} }
    val maxDuration=rows.maxOf {it.sum()}
    var cycle by rememberSaveable { mutableIntStateOf(0) }
    val selected=cycle.coerceIn(rows.indices)
    val colors=listOf(teal,Color(0xFFA9BDF8),gold,Color(0xFFE6A5B5))
    Column(Modifier.fillMaxWidth().background(panel,cardShape).padding(12.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
            Round(Mark.Back,"Предыдущий цикл",if(selected==0) muted else gold) {cycle=(selected-1).coerceAtLeast(0)}
            Label("Цикл ${selected+1}  ·  ${number(rows[selected].sum())} с",cream,16)
            Round(Mark.Next,"Следующий цикл",if(selected==rows.lastIndex) muted else gold) {cycle=(selected+1).coerceAtMost(rows.lastIndex)}
        }
        Canvas(Modifier.fillMaxWidth().height(100.dp).padding(vertical=6.dp)
            .pointerInput(r.cycles){ detectTapGestures { cycle=(it.x*r.cycles/size.width).toInt().coerceIn(0,r.cycles-1) } }
            .pointerInput(r.cycles){ detectHorizontalDragGestures { event,_ ->
                event.consume()
                cycle=(event.position.x*r.cycles/size.width).toInt().coerceIn(0,r.cycles-1)
            } }) {
            val pitch=size.width/rows.size
            val width=min(pitch*.79f,52.dp.toPx())
            rows.forEachIndexed { index,row ->
                val x=(index+.5f)*pitch-width/2
                var bottom=size.height
                row.forEachIndexed { k,v ->
                    if(v>0) {
                        val h=(size.height*v/maxDuration).toFloat()
                        drawRect(colors[k].copy(if(index==selected) 1f else .44f),Offset(x,bottom-h),Size(width,h))
                        bottom-=h
                    }
                }
                if(index==selected) drawRect(cream,Offset(x,bottom),Size(width,size.height-bottom),style=Stroke(1.dp.toPx()))
            }
        }
        rows[selected].chunked(2).forEachIndexed { n,pair ->
            Row(Modifier.fillMaxWidth()) {
                pair.forEachIndexed { j,seconds ->
                    val k=2*n+j
                    Label(phases[k]+"  "+number(seconds)+" с",colors[k],13,Modifier.weight(1f))
                }
            }
        }
        if(r.cycles>1) Label("Коснитесь столбца или проведите по графику.",muted,12,Modifier.padding(top=6.dp))
    }
}

@Composable
fun CoverPicker(current:Int,title:String="Обложка",nightLake:Boolean=false,choose:(Int)->Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clip(cardShape).clickable{open=true}.padding(vertical=6.dp),
        verticalAlignment=Alignment.CenterVertically) {
        if(nightLake) NightLake(Modifier.size(54.dp).clip(CircleShape))
        else Art(current,Modifier.size(54.dp).clip(CircleShape))
        Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
            Label(title+" · "+if(nightLake)"Ночное озеро" else coverNames[current],cream,16)
            Label("Выбрать из ${coverNames.size}",gold,13)
        }
        Glyph(Mark.Next,gold)
    }
    if(open) Dialog(onDismissRequest={open=false}) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.82f).clip(cardShape).background(dark).padding(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Title(if(title=="Фон") "Выбрать фон" else "Выбрать обложку",21,Modifier.weight(1f))
                Round(Mark.Close,"Закрыть"){open=false}
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                FirstTip(Tip.COVER)
                coverNames.indices.chunked(3).forEach { group ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        group.forEach { id ->
                            Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(15.dp))
                                .clickable { choose(id);open=false }
                                .semantics{ contentDescription=coverNames[id];selected=!nightLake && id==current }) {
                                Art(id,Modifier.matchParentSize())
                                if(!nightLake && id==current) Box(Modifier.matchParentSize().background(dark.copy(.4f))
                                    .border(2.dp,gold,RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center) {
                                    Glyph(Mark.Check,gold,28)
                                }
                            }
                        }
                        repeat(3-group.size){Spacer(Modifier.weight(1f))}
                    }
                }
            }
        }
    }
}
