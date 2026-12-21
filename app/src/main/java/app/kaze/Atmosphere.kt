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

import android.media.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

private val scores=listOf("Нет","Лунные струны","Колокольчики")
private val beds=listOf("Нет","Дождь","Прибой","Сосны")
private val illustrations=listOf("Как везде","Гравюра","Живопись")

data class Mix(val song:Int=0,val ambient:Int=0,val musicLevel:Int=35,val natureLevel:Int=25,
               val look:Int=0,val scene:Int=-1,val glow:Boolean=false) {
    val audible get()=(song>0 && musicLevel>0)||(ambient>0 && natureLevel>0)
    val caption get()=listOfNotNull(scores[song].takeIf { song>0 },beds[ambient].takeIf { ambient>0 })
        .joinToString("  ·  ").ifBlank { "Без сопровождения" }
    fun print(default:Boolean)=if(look==0)default else look==1
    fun art(r:Rhythm)=if(scene<0)r.art else scene
    fun usesNightLake(r:Rhythm)=scene<0 && look==0 && r.art==2 && r.animation.motif==Motif.MOON
    fun encode()=listOf(song,ambient,musicLevel,natureLevel,look,scene,if(glow)1 else 0).joinToString(",")
    companion object {
        fun read(raw:String?):Mix {
            val a=raw?.split(",")?.map { it.toIntOrNull() ?: return Mix() } ?: return Mix()
            if(a.size!=7) return Mix()
            return Mix(a[0].coerceIn(scores.indices),a[1].coerceIn(beds.indices),a[2].coerceIn(0,100),
                a[3].coerceIn(0,100),a[4].coerceIn(illustrations.indices),a[5].coerceIn(-1,coverNames.lastIndex),a[6]==1)
        }
    }
}

@Composable
private fun Loop(res:Int,level:Int,play:Boolean) {
    if(res==0) return
    val context=LocalContext.current
    val player=remember(res){runCatching { MediaPlayer.create(context,res)?.apply{ isLooping=true } }.getOrNull()}
    DisposableEffect(player){onDispose { player?.release() }}
    LaunchedEffect(player,level,play) {
        if(player!=null) {
            val v=.68f*level/100f
            player.setVolume(v,v)
            if(play && !player.isPlaying) player.start()
            if(!play && player.isPlaying) player.pause()
        }
    }
}

@Composable
fun Soundscape(mix:Mix,playing:Boolean,onInterrupt:()->Unit) {
    if(!mix.audible) return
    val focus=LocalContext.current.getSystemService(AudioManager::class.java)
    var granted by remember { mutableStateOf(false) }
    val interrupt by rememberUpdatedState(onInterrupt)
    DisposableEffect(playing) {
        val request=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setOnAudioFocusChangeListener { change ->
                if(change<0) { granted=false;interrupt() }
            }.build()
        granted=playing && focus.requestAudioFocus(request)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        onDispose {if(playing) focus.abandonAudioFocusRequest(request)}
    }
    Loop(when(mix.song){1->R.raw.moon_strings;2->R.raw.cedar_bells;else->0},mix.musicLevel,playing && granted)
    Loop(when(mix.ambient){1->R.raw.soft_rain;2->R.raw.sea_wash;3->R.raw.pine_wind;else->0},mix.natureLevel,playing && granted)
}

@Composable
private fun Choices(names:List<String>,selected:Int,update:(Int)->Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        names.forEachIndexed { i,name-> Option(name,selected==i){update(i)} }
    }
}

@Composable
private fun Level(title:String,level:Int,set:(Int)->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Slider(level.toFloat(),{set(it.roundToInt())},Modifier.weight(1f).semantics{contentDescription=title},valueRange=0f..100f)
        Label("$level %",gold,14,Modifier.width(58.dp).padding(start=8.dp))
    }
}

@Composable
fun MixButton(r:Rhythm,current:Mix,save:(Mix)->Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clip(cardShape).background(panel).clickable { open=true }
        .padding(horizontal=14.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        CharmIcon(Charm.BELL,34)
        Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
            Label("Звук и фон",cream,16)
            Label(current.caption,muted,13)
        }
        Glyph(Mark.Next,gold,21)
    }
    if(!open)return
    var mix by remember { mutableStateOf(current) }
    var preview by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { preview=false }
    if(!mix.audible) LaunchedEffect(Unit){preview=false}
    Soundscape(mix,preview){preview=false}
    Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.widthIn(max=550.dp).fillMaxSize().background(dark).safeDrawingPadding().padding(horizontal=18.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Title("Звук и фон",24,Modifier.weight(1f))
                Round(Mark.Close,"Отмена"){open=false}
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                FirstTip(Tip.MIX)
                Label(r.name,gold,16)
                Box(Modifier.fillMaxWidth().height(132.dp).clip(cardShape)) {
                    if(mix.usesNightLake(r)) NightLake(Modifier.matchParentSize())
                    else Art(mix.art(r),Modifier.matchParentSize(),mix.print(LocalWoodblock.current))
                    if(mix.glow) Fireflies(Modifier.matchParentSize())
                }
                Label("Музыка",cream,17)
                Choices(scores,mix.song){mix=mix.copy(song=it)}
                if(mix.song!=0) Level("Громкость музыки",mix.musicLevel){mix=mix.copy(musicLevel=it)}
                Label("Звуки природы",cream,17)
                Choices(beds,mix.ambient){mix=mix.copy(ambient=it)}
                if(mix.ambient!=0) Level("Громкость природы",mix.natureLevel){mix=mix.copy(natureLevel=it)}
                if(mix.audible) Action(if(preview)"Остановить" else "Послушать",if(preview)Mark.Pause else Mark.Play,primary=false){preview=!preview}
                HorizontalDivider(color=line)
                Label("Оформление занятия",cream,17)
                Choices(illustrations,mix.look){mix=mix.copy(look=it)}
                CompositionLocalProvider(LocalWoodblock provides mix.print(LocalWoodblock.current)) {
                    CoverPicker(mix.art(r),"Фон",nightLake=mix.usesNightLake(r)){mix=mix.copy(scene=it)}
                }
                if(mix.scene>=0) TextButton(onClick={mix=mix.copy(scene=-1)}) {Text("Вернуть фон практики")}
                Toggle("Светлячки во время занятия",mix.glow){mix=mix.copy(glow=it)}
                TextButton(onClick={mix=Mix()}){Text("Сбросить звук и фон")}
            }
            Action("Применить",Mark.Check,Modifier.fillMaxWidth().padding(vertical=10.dp)){save(mix);open=false}
        }
    }
}
