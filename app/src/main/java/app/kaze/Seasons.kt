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
import java.time.LocalDateTime

enum class Season(val title:String,val find:String,val reward:String,val tint:Color) {
    SPRING("Весна","лепестки","Ветка сакуры",Color(0xFFFFB8CC)),
    SUMMER("Лето","светлячков","Солнечная искра",Color(0xFFFFE997)),
    AUTUMN("Осень","листья","Алый клён",Color(0xFFFF9867)),
    WINTER("Зима","снежинки","Снежная звезда",Color(0xFFCAECFF))
}

fun seasonFor(month:Int)=when(month){
    in 3..5 -> Season.SPRING
    in 6..8 -> Season.SUMMER
    in 9..11 -> Season.AUTUMN
    else -> Season.WINTER
}
enum class Light(val title:String,val wash:Color) {
    DAWN("Утро",Color(0x36FFBC9C)),DAY("День",Color(0x24FFE6A5)),
    SUNSET("Вечер",Color(0x47D87554)),NIGHT("Ночь",Color(0x77062053))
}
fun lighting(hour:Int)=when(hour) {
    in 5..8 -> Light.DAWN
    in 9..16 -> Light.DAY
    in 17..20 -> Light.SUNSET
    else -> Light.NIGHT
}
@Composable
fun gardenClock():LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit){while(true){kotlinx.coroutines.delay(30000);now=LocalDateTime.now()}}
    return now
}
private fun DrawScope.token(season:Season,p:Offset,r:Float) {
    val c=season.tint
    when(season) {
        Season.WINTER -> repeat(6) { k->
            rotate(k*60f,p){
                drawLine(c,p,p+Offset(0f,-r),r*.12f,StrokeCap.Round)
                for(i in listOf(-1,1))drawLine(c,p-Offset(0f,r*.45f),p+Offset(r*i*.24f,-r*.73f),r*.1f)
            }
        }
        Season.SPRING -> repeat(5) { k->
            rotate(k*72f,p) {drawOval(c,p+Offset(-r*.31f,-r),Size(r*.62f,r))}
            drawCircle(gold,r*.2f,p)
        }
        Season.SUMMER -> {
            drawCircle(Brush.radialGradient(listOf(c,clear),p,r*1.6f),r*1.6f,p)
            drawCircle(cream,.35f*r,p)
            for(i in listOf(-1,1))drawCircle(c.copy(.76f),.31f*r,p+Offset(i*.55f*r,-.36f*r))
        }
        Season.AUTUMN -> {
            repeat(5) { k->
                rotate((k-2)*42f,p){
                    drawPath(Path().apply {
                        moveTo(p.x,p.y);lineTo(p.x-r*.24f,p.y-r*.5f)
                        lineTo(p.x,p.y-r);lineTo(p.x+r*.24f,p.y-r*.5f);close()
                    },c)
                }
            }
            drawLine(c,p,p+Offset(0f,r*.6f),r*.1f)
        }
    }
}

@Composable
fun SeasonMark(season:Season,modifier:Modifier) {
    Canvas(modifier){token(season,center,size.minDimension*.42f)}
}

@Composable
fun Weather(season:Season,light:Light,modifier:Modifier) {
    val t by rememberInfiniteTransition(label="Сад").animateFloat(0f,1f,
        infiniteRepeatable(tween(19000,easing=LinearEasing)),label="Ветер")
    Canvas(modifier.graphicsLayer()){
        drawRect(Brush.verticalGradient(listOf(light.wash,light.wash.copy(light.wash.alpha*.55f),clear)))
        if(light==Light.NIGHT) repeat(23) { i->
            drawCircle(cream.copy(.62f+.3f*sin(i+t*6.283f)),1.dp.toPx(),Offset(size.width*(i*.613f%1),size.height*(i*.736f%1)*.41f))
        }
        repeat(15){i->
            val phase=(t*(1+i%2)+i*.633f)%1
            val x=size.width*((i*.374f+.07f*sin(i+6.283f*t)+1)%1)
            val y=if(season==Season.SUMMER) (.56f+.26f*sin(phase*6.283f+i)) else phase
            val p=Offset(x,size.height*y)
            rotate(t*360f+i*47,p){token(season,p,(1.6f+i%4*.71f).dp.toPx())}
        }
    }
}

@Composable
fun Souvenirs(s:Store,close:()->Unit) {
    AlertDialog(onDismissRequest=close,title={Text("Подарки Юки")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Label("Найдите три светящихся знака в саду. У каждого времени года свой подарок.")
            Season.entries.forEach { season->
                val won=season.name in s.festivals
                Row(verticalAlignment=Alignment.CenterVertically) {
                    SeasonMark(season,Modifier.size(45.dp).alpha(if(won)1f else .4f))
                    Column(Modifier.weight(1f).padding(horizontal=10.dp)){
                        Label(season.title,muted,13)
                        Label(season.reward,if(won)gold else cream,16)
                    }
                    Glyph(if(won)Mark.Check else Mark.Lock,if(won)gold else muted,18)
                }
            }
        }
    },confirmButton={TextButton(onClick=close){Text("Готово")}})
}
