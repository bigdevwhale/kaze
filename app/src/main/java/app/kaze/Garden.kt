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

import androidx.compose.animation.core.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.imageResource

import kotlinx.coroutines.delay

data class Treasure(val name:String,val cost:Int)
val sceneSteps=listOf(1,3,5,8,12,16)
val ornaments=listOf(Treasure("Фонарь",0),Treasure("Бонсай",1),Treasure("Родник",2),
    Treasure("Лотосы",4),Treasure("Пагода",7),Treasure("Журавль",11))

fun arrange(slots:List<Int>,spot:Int,item:Int,completed:Int):List<Int> {
    if(item !in ornaments.indices || ornaments[item].cost>completed || spot !in slots.indices) return slots
    return slots.mapIndexed { i,current -> when {
        i==spot -> if(current==item) -1 else item
        current==item -> slots[spot]
        else -> current
    } }
}

@Composable
fun Ornament(index:Int,modifier:Modifier) {
    val sheet=sheetResource(R.drawable.ornaments)
    Canvas(modifier) {
        val w=sheet.width/3
        val h=sheet.height/2
        drawImage(sheet,IntOffset(index%3*w+1,index/3*h+1),IntSize(w-2,h-2),IntOffset.Zero,
            IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=FilterQuality.Medium)
    }
}

@Composable
private fun Fox(pats:Int,happy:Boolean,modifier:Modifier,stroke:()->Unit) {
    val sheet=ImageBitmap.imageResource(R.drawable.yuki)
    var resting by remember { mutableStateOf(false) }
    var smiling by remember { mutableStateOf(false) }
    LaunchedEffect(pats) {
        resting=false
        smiling=false
        repeat(3) {
            delay(5500)
            smiling=true
            delay(380)
            smiling=false
        }
        resting=true
    }
    val frame=when {
        happy -> if(pats%2==1) 1 else 2
        resting -> 3
        smiling -> 1
        else -> 0
    }
    Canvas(modifier.clickable(onClick=stroke,role=Role.Button)
        .semantics{contentDescription=if(resting) "Разбудить Юки" else "Погладить лисёнка Юки"}) {
        val w=sheet.width/2
        val h=sheet.height/2
        drawOval(dark.copy(.32f),Offset(size.width*.08f,size.height*.9f),Size(size.width*.84f,size.height*.095f))
        drawImage(sheet,IntOffset(frame%2*w,frame/2*h),IntSize(w,h),IntOffset.Zero,
            IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=FilterQuality.Medium)
    }
}

@Composable
private fun GardenView(s:Store) {
    val backdrop=ImageBitmap.imageResource(R.drawable.garden)
    val print=LocalWoodblock.current
    var pats by remember { mutableIntStateOf(0) }
    var happy by remember { mutableStateOf(false) }
    LaunchedEffect(pats) {
        if(pats>0){happy=true;delay(2400);happy=false}
    }
    val now=gardenClock()
    val season=seasonFor(now.monthValue)
    val light=lighting(now.hour)
    var found by remember(season){mutableIntStateOf(-1)}
    var gifts by remember {mutableStateOf(false)}
    val positions=remember(found<0,season){
        listOf(.06f to .06f,.41f to .04f,.78f to .08f,.18f to .30f,.65f to .30f).shuffled().take(3)
    }
    if(gifts) Souvenirs(s){gifts=false}
    val count=s.history.size
    val next=ornaments.firstOrNull{it.cost>count}
    Column(Space.verticalScroll(rememberScrollState()).padding(bottom=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        FirstTip(Tip.GARDEN)
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(2f).clip(cardShape)) {
            Canvas(Modifier.matchParentSize()) {
                val h=backdrop.height/2
                drawImage(backdrop,IntOffset(0,if(print) 3 else h+3),IntSize(backdrop.width,h-6),
                    IntOffset.Zero,IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=FilterQuality.Medium)
            }
            Weather(season,light,Modifier.matchParentSize())
            val scale=maxWidth
            val height=maxHeight
            repeat(2) { i ->
                val item=s.garden[i]
                Box(Modifier.align(if(i==0) Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(horizontal=scale*.055f,vertical=scale*.037f).size(scale*.214f)
                    .clip(CircleShape).clickable {s.spot=i}
                    .semantics {contentDescription=if(i==0)"Левая сторона" else "Правая сторона"}) {
                    if(item>=0) Ornament(item,Modifier.matchParentSize())
                    else if(s.spot==i) Box(Modifier.size(34.dp).align(Alignment.Center).background(dark.copy(.72f),CircleShape),
                        contentAlignment=Alignment.Center){Glyph(Mark.Plus,gold,19)}
                }
            }
            Fox(pats,happy,Modifier.align(Alignment.BottomCenter).padding(bottom=6.dp).size(scale*.31f)) {pats++}
            if(found in 0..2) {
                val point=positions[found]
                Box(Modifier.offset(x=scale*point.first,y=height*point.second).size(52.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(season.tint.copy(.74f),dark.copy(.44f),clear)))
                    .clickable {
                        if(found in 0..2) {
                            found++
                            pats++
                            if(found==3)s.markFestival(season)
                        }
                    }.semantics {contentDescription="Найти знак Юки"},contentAlignment=Alignment.Center) {
                    SeasonMark(season,Modifier.size(36.dp))
                }
            }
            if(happy) Box(Modifier.align(Alignment.Center).offset(x=scale*.112f,y=-scale*.092f)) {Glyph(Mark.Heart,gold,19,true)}
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label(season.title+"  ·  "+light.title,gold,14)
                Label(when{
                    found==3 -> "Юки дарит «${season.reward}»"
                    found>=0 -> "Найдите ${season.find}  ·  $found / 3"
                    happy -> "Юки радуется вам!"
                    else -> "Коснитесь Юки, чтобы погладить"
                },cream,14)
            }
            Option(when(found){-1->"Играть";3->"Ещё раз";else->"Закончить"},found in 0..2){
                found=if(found in 0..2)-1 else 0
            }
        }
        Row(Modifier.fillMaxWidth().clip(cardShape).background(panel).clickable{gifts=true}.padding(8.dp),
            verticalAlignment=Alignment.CenterVertically) {
            SeasonMark(season,Modifier.size(34.dp))
            Label("Подарки Юки",cream,15,Modifier.weight(1f).padding(horizontal=8.dp))
            Label("${s.festivals.size} из 4",gold,14)
            Glyph(Mark.Next,gold,19)
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Title("Коллекция",22)
            Spacer(Modifier.weight(1f))
            Label("${ornaments.count{it.cost<=count}} из ${ornaments.size}",gold,16)
        }
        Label(if(next==null) "Вся коллекция открыта." else "Следующая награда – ${next.name.lowercase()}   ·   $count / ${next.cost}")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("Слева","Справа").forEachIndexed { i,label->Option(label,s.spot==i){s.spot=i} }
        }
        Label("Выберите украшение. Повторное нажатие уберёт его.",muted,13)
        ornaments.indices.chunked(3).forEach { group ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                group.forEach { id ->
                    val o=ornaments[id]
                    val locked=count<o.cost
                    val position=s.garden.indexOf(id)
                    Column(Modifier.weight(1f).clip(cardShape).background(panel)
                        .border(1.dp,if(position==s.spot) gold else line,cardShape)
                        .clickable(enabled=!locked) {
                            s.garden=arrange(s.garden,s.spot,id,count)
                            s.persist()
                        }.padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Ornament(id,Modifier.size(66.dp).alpha(if(locked) .45f else 1f))
                        Label(o.name,cream,14)
                        Label(when {
                            locked -> "Шаг ${o.cost}"
                            position==0 -> "Слева"
                            position==1 -> "Справа"
                            else -> "Поставить"
                        },if(locked) muted else gold,12)
                    }
                }
            }
        }
    }
}

@Composable
fun Journey(s:Store) {
    SceneHeading("Путь ветра",1)
    Row(Space.padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Option("Сад",s.gardenTab){s.gardenTab=true}
        Option("Пейзажи",!s.gardenTab){s.gardenTab=false}
    }
    if(s.gardenTab) GardenView(s) else {
        LazyColumn(Modifier.fillMaxWidth(),contentPadding=PaddingValues(start=20.dp,end=20.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item { FirstTip(Tip.SCENES) }
            items(7) { i ->
                val n=sceneSteps.getOrNull(i-1) ?: 0
                val active=s.scene==i-1
                val locked=s.history.size<n
                Box(Modifier.fillMaxWidth().height(142.dp).clip(cardShape).clickable(enabled=!locked) { s.scene=i-1;s.persist();s.page=Page.HOME }) {
                    Art(i-1,Modifier.matchParentSize())
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(dark.copy(.88f),dark.copy(if(locked) .56f else .08f)))))
                    Column(Modifier.align(Alignment.CenterStart).padding(18.dp)) {
                        Glyph(if(locked) Mark.Lock else if(active) Mark.Check else Mark.Pathway,gold)
                        Title(if(i==0) "Тихое озеро" else places[i-1],21)
                        Label(if(locked) "Шаги   ${s.history.size} / $n" else if(active) "На главном экране" else "Выбрать пейзаж",cream)
                    }
                }
            }
        }
    }
}
