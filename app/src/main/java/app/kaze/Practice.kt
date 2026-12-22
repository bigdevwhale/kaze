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

import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import android.media.*
import android.os.SystemClock
import android.os.VibrationEffect
import android.content.Context

@Composable
fun ColumnScope.Details(s:Store) {
    val r=s.selected
    val needsSetup=r.problem()!=null
    val personal=r.id.isNotBlank() && r in s.saved
    var deleting by remember { mutableStateOf(false) }
    Top("Практика",s::back) {
        if(personal || r.id.isBlank()) {
            val fav=r.key() in s.hearts
            IconButton(onClick={s.toggleHeart(r)},modifier=Modifier.semantics{
                contentDescription=if(fav) "Убрать из избранного" else "В избранное"
            }) { Glyph(Mark.Heart,if(fav) gold else cream,23,fav) }
        }
    }
    if(deleting) AlertDialog(onDismissRequest={deleting=false},
        title={Text("Удалить практику?")},text={Text("«${r.name}» исчезнет из ваших практик и закладок. Записи в дневнике останутся.")},
        confirmButton={TextButton(onClick={deleting=false;s.removeSelected()}){Text("Удалить")}},
        dismissButton={TextButton(onClick={deleting=false}){Text("Отмена")}})
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=20.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)) {
        if(!s.warning) FirstTip(when { needsSetup->Tip.TABLE_DETAILS; r.mode==Mode.HOF->Tip.HOF_DETAILS; else->Tip.DETAILS })
        var preview by remember { mutableStateOf(false) }
        val mix=s.mix(r)
        Box(Modifier.fillMaxWidth().height(if(r.mode==Mode.HOF) 116.dp else 170.dp).clip(cardShape).clickable {preview=!preview}) {
            if(preview && mix.usesNightLake(r)) NightLake(Modifier.matchParentSize())
            else Art(if(preview)mix.art(r) else r.art,Modifier.matchParentSize(),
                if(preview)mix.print(LocalWoodblock.current) else LocalWoodblock.current)
            if(preview) {
                Box(Modifier.matchParentSize().background(dark.copy(.43f)))
                MotionPreview(r.animation.effective(s.visuals),r,labels=true)
            }
            Row(Modifier.align(Alignment.BottomEnd).padding(8.dp).background(dark.copy(.82f),CircleShape)
                .padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                Glyph(if(preview) Mark.Close else Mark.Play,gold,14)
                Label(if(preview)" Закрыть" else " Анимация",cream,13)
            }
        }
        Title(r.name)
        Label("${if(r.mode==Mode.BREATH) "Циклы" else "Раунды"}   ${r.cycles}   ·   ${r.duration()}",gold,16)
        if(r.mode==Mode.HOF) {
            if(r.id.isBlank()) HofLevels(r){s.selected=r.withLevel(it)}
            else Label(r.pattern(),teal,16)
            HofSummary(r)
            Action("Настроить раунды",Mark.Tune,primary=false) { s.edit(r,!personal) }
            YukiNote("Чтобы завершить задержку раньше, коснитесь рисунка или кнопки внизу.")
        } else if(r.table) TableGuide(r)
        else {
            RhythmGuide(r)
            if(r.step!=0.0) RhythmChart(r)
        }
        MixButton(r,mix){s.setMix(r,it)}
        BuzzToggle(s)
        if(personal && r.mode!=Mode.HOF) Action("Изменить практику",Mark.Tune,primary=false) { s.edit(r) }
        if(!needsSetup && (personal || r.mode!=Mode.HOF)) Action("Создать копию",Mark.Copy,primary=false) { s.edit(r,true) }
        Label(if(!r.needsWarning()) "Дышите без усилия. Прервитесь при дискомфорте." else if(r.mode==Mode.BREATH) "Дышите без усилия. Прервитесь при дискомфорте. Задержку можно пропустить в любой момент."
            else "Только для опытных пользователей на суше. Не используйте в воде, за рулём или стоя.")
        if(personal) TextButton(onClick={deleting=true}) {Text("Удалить практику",color=Color(0xFFFFB8AB))}
        Spacer(Modifier.height(6.dp))
    }
    Action(if(needsSetup) "Заполнить таблицу" else "Начать",if(needsSetup) Mark.Edit else Mark.Play,Space.padding(vertical=10.dp)) {
        when {
            needsSetup -> s.edit(r,true)
            r.needsWarning() -> s.warning=true
            else -> s.begin(r)
        }
    }
    if(s.warning) BeforeStart({s.warning=false;s.resumeRequested=false}) {
        s.begin(r,s.bookmark?.takeIf{it.practice==r && s.resumeRequested})
    }
}

/** Told apart with the eyes closed (#1): one long buzz to inhale, two short ones to exhale, one short to hold or rest. */
internal fun buzzTimings(phase:Int)=when(phase) { 0 -> longArrayOf(0,220); 2 -> longArrayOf(0,70,110,70); else -> longArrayOf(0,70) }
private fun buzzFor(phase:Int)=VibrationEffect.createWaveform(buzzTimings(phase),-1)

/** The phase buzz, switched right at the practice; turning it on plays the inhale. */
@Composable
private fun BuzzToggle(s:Store) {
    val vibrator=LocalContext.current.getSystemService(android.os.Vibrator::class.java)
    Column(Modifier.fillMaxWidth().clip(cardShape).background(panel).padding(start=14.dp,end=14.dp,bottom=10.dp)) {
        Toggle("Вибрация при смене фаз",s.haptic) {
            s.haptic=it;s.persist()
            if(it) vibrator?.vibrate(buzzFor(0))
        }
        Label("Чтобы заниматься с закрытыми глазами: на вдох – одна длинная, на выдох – две короткие, на задержку – одна короткая.",muted,13)
    }
}

private class Chimes(context: Context) {
    private val vibrator=context.getSystemService(android.os.Vibrator::class.java)
    // Soft pitched strokes for phase boundaries and a shorter wooden click for each beat.
    private val tones = listOf(659.25, 493.88, 392.0, 880.0).mapIndexed { i,f ->
        runCatching {
            val rate=22050
            val wave=ShortArray(if(i==3) 1500 else 7700) { sample ->
                val t=sample.toDouble()/rate
                val angle=2*PI*f*t
                val tone=sin(angle)+.28*sin(angle*2.005)+.12*sin(angle*3.13)
                val envelope=min(1.0,t*320)*exp(-t*(if(i==3) 85.0 else 15.0))
                (tone*envelope*(if(i==3) 4500 else 9500)).toInt().toShort()
            }
            AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(wave.size*2).build()
                .also { it.write(wave,0,wave.size) }
        }.getOrNull()
    }
    private fun play(i:Int) {
        runCatching { tones[i]?.apply { stop(); setPlaybackHeadPosition(0); play() } }
    }
    fun phase(p:Int, sound:Boolean, buzz:Boolean) {
        if(sound) play(when(p){ 0 -> 0; 2 -> 2; else -> 1 })
        if(buzz) vibrator?.vibrate(buzzFor(p))
    }
    fun tick() = play(3)
    fun release() { tones.forEach { it?.release() } }
}

@Composable
fun Session(s:Store) {
    val r=s.selected
    val plan=remember(r){ r.plan() }
    val hasHolds=remember(r){r.needsWarning()}
    val timeline=remember(plan){plan.timeline()}
    val style=remember(r,s.visuals){r.animation.effective(s.visuals)}
    val view=LocalView.current
    val audio=remember { Chimes(view.context) }
    var index by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(s.startIndex) }
    var time by androidx.compose.runtime.saveable.rememberSaveable { mutableLongStateOf(0) }
    val mix=s.mix(r)
    var mutedHere by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(!s.sounds && s.bpm==0 && !mix.audible) }
    val sound=s.sounds || (s.bpm==0 && !mix.audible)
    Soundscape(mix,!s.paused && !mutedHere) { s.paused=true }
    var confirm by remember { mutableStateOf(false) }
    val current=plan[index]
    var beforeCycle by androidx.compose.runtime.saveable.rememberSaveable { mutableLongStateOf(s.elapsed) }
    val hold=current.phase==1 || current.phase==3
    val rest=r.guidedHof && current.phase==4
    val shownIndex=index
    fun advance(carry:Long=0) {
        if(index==plan.lastIndex) { s.elapsed=(s.elapsed-carry).coerceAtLeast(0);s.finish() } else {
            if(plan[index+1].round!=plan[index].round) beforeCycle=(s.elapsed-carry).coerceAtLeast(0)
            index++
            time=carry
        }
    }
    fun skip() {
        // A tap on an expiring timer must never skip the next breath.
        if(index==shownIndex && s.page==Page.SESSION) advance()
    }
    fun close() { s.paused=true;confirm=true }
    BackHandler { close() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { s.paused=true }
    DisposableEffect(Unit) {
        view.keepScreenOn=true
        onDispose { view.keepScreenOn=false;audio.release() }
    }
    LaunchedEffect(s.paused) {
        if(s.paused) {
            // Return from an interruption with free breathing, never resume a hold mid-way.
            if(r.guidedHof && hold) skip()
            return@LaunchedEffect
        }
        if(time==0L) audio.phase(plan[index].phase,sound && !mutedHere,s.haptic)
        var last=SystemClock.elapsedRealtime()
        var observed=index
        while(true) {
            withFrameNanos { }
            if(s.page!=Page.SESSION || s.paused) break
            val now=SystemClock.elapsedRealtime()
            if(observed!=index) {
                last=now
                observed=index
                audio.phase(plan[index].phase,sound && !mutedHere,s.haptic)
            }
            val old=time
            time+=now-last
            last=now
            s.elapsed+=time-old
            // After a slow frame, carry the overshoot through every expired phase.
            if(plan[index].ms>0 && time>=plan[index].ms) {
                while(plan[index].ms>0 && time>=plan[index].ms) {
                    advance(time-plan[index].ms)
                    if(s.page!=Page.SESSION) return@LaunchedEffect
                }
                observed=index
                audio.phase(plan[index].phase,sound && !mutedHere,s.haptic)
                continue
            }
            if(s.bpm>0 && !mutedHere && time*s.bpm/60000>old*s.bpm/60000) audio.tick()
        }
    }
    val timedBreath = r.mode == Mode.BREATH
    val quiet=mutedHere
    val remaining by remember(plan,index) { derivedStateOf {
        ((timeline.last()-timeline[index]-time+999)/1000).coerceAtLeast(0)*1000
    }}
    val count by remember(current) { derivedStateOf {
        if(current.ms<0) time/1000 else ((current.ms-time+999)/1000).coerceAtLeast(0)
    }}
    Column(Modifier.fillMaxSize().padding(bottom=12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
            Round(Mark.Close,"Остановить") { close() }
            Text(r.name,Modifier.weight(1f),fontFamily=serif,fontSize=20.sp,color=cream,textAlign=TextAlign.Center,maxLines=1,overflow=TextOverflow.Ellipsis)
            Round(if(quiet) Mark.Mute else Mark.Sound,if(quiet) "Включить звук" else "Выключить звук",gold) {
                mutedHere=!quiet
            }
        }
        LinearProgressIndicator(progress={ if(r.manual) index.toFloat()/plan.size else ((timeline[index]+if(current.ms<0) 0L else time).toFloat()/timeline.last()).coerceIn(0f,1f) },modifier=Space.height(4.dp).clip(CircleShape),color=gold,trackColor=line)
        Spacer(Modifier.height(8.dp))
        val roundInfo=when {
            r.manual -> ""
            r.guidedHof && current.breath>0 -> "    ·    Цикл ${current.breath} из ${r.hof[current.round].breaths}"
            r.guidedHof -> "    ·    "+current.hint
            else -> "    ·    Осталось "+durationText(remaining)
        }
        Text("${if(r.mode==Mode.BREATH) "Цикл" else "Раунд"} ${current.round+1} из ${r.cycles}"+roundInfo,
            Space,color=gold,fontSize=16.sp,lineHeight=22.sp,textAlign=TextAlign.Center)
        val phaseName = if(s.paused) "Пауза" else if(current.label=="Пауза") "После выдоха" else current.label
        Row(Modifier.fillMaxWidth().padding(top=12.dp),horizontalArrangement=Arrangement.Center,
            verticalAlignment=Alignment.CenterVertically) {
            val font=if(phaseName.length>10) 25.sp else 32.sp
            Text(phaseName,fontFamily=serif,fontSize=font,color=cream,modifier=Modifier.weight(1f,fill=false).alignByBaseline())
            if(!r.guidedHof || (current.breath==0 && !s.paused)) {
                Spacer(Modifier.width(14.dp))
                Text("$count с",fontWeight=FontWeight.Medium,fontSize=font,color=gold,modifier=Modifier.alignByBaseline(),
                    style=androidx.compose.ui.text.TextStyle(fontFeatureSettings="tnum"))
            }
        }
        if(timedBreath && r.guide!=Guide.SIMPLE) Label(if(s.paused) "" else current.hint,teal,16)
        val tap=if(r.mode==Mode.HOF && hold && !s.paused) Modifier.clickable(onClickLabel="Завершить задержку"){skip()} else Modifier
        Box(Modifier.weight(1f).fillMaxWidth().then(tap),contentAlignment=Alignment.Center) {
          if(mix.usesNightLake(r)) NightLake(Modifier.matchParentSize())
          else Art(mix.art(r),Modifier.matchParentSize(),mix.print(LocalWoodblock.current))
          if(mix.glow && !s.paused) Fireflies(Modifier.matchParentSize())
          val shade=if(mix.usesNightLake(r)) .20f else .43f
          Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to dark,.22f to dark.copy(shade),
              .55f to dark.copy(shade),.8f to dark.copy(shade),1f to dark)))
          Box(Modifier.sizeIn(maxWidth=465.dp,maxHeight=465.dp).aspectRatio(1f),contentAlignment=Alignment.Center) {
            // Read the phase together with its time: on the first frame of a phase [current] is still the last one,
            // and its zero time drew a full-size figure at the end of an exhale (#2).
            MovingArt(style,{plan[index].phase},{
                val now=plan[index]
                val part=if(now.ms<=0) 0f else (time.toFloat()/now.ms).coerceIn(0f,1f)
                now.from+part*(now.to-now.from)
            },timedBreath || (r.guidedHof && !rest),Modifier.fillMaxSize()){s.elapsed*.012f}
          }
          FirstTip(when { r.manual->Tip.MANUAL_SESSION; r.guidedHof->Tip.HOF_SESSION; r.table->Tip.TABLE_SESSION; else->Tip.SESSION },
              Space.align(Alignment.TopCenter),brief=true)
        }
        val upcoming=plan.getOrNull(index+1)
        Label(when {
            s.paused -> "Дышите свободно"
            r.guidedHof && current.phase==3 -> "Хочется вдохнуть? Вдохните сразу"
            r.guidedHof && current.phase==1 -> "Выдыхайте, когда удобно"
            r.guidedHof && current.breath>0 && upcoming?.phase!=3 -> "Дышите без усилия"
            r.guidedHof && upcoming!=null && upcoming.round!=current.round -> "Далее   ·   Раунд ${upcoming.round+1}"
            r.manual && !hold -> "Переключайте этапы вручную"
            upcoming==null -> "Затем завершение"
            else -> "Далее   ·   "+upcoming.label+if(upcoming.ms>0) "   "+durationText(upcoming.ms) else ""
        },cream,16)
        Spacer(Modifier.height(12.dp))
        if(!r.manual && hasHolds && !hold && !rest) Spacer(Modifier.height(66.dp))
        if(hold || r.manual || rest) {
            val nextAction=when {
                r.guidedHof && current.phase==3 -> "Вдохнуть сейчас"
                r.guidedHof && current.phase==1 -> "Выдохнуть сейчас"
                hold -> "Завершить задержку"
                upcoming==null -> "Готово"
                rest -> "Следующий раунд"
                else -> "Далее  ·  "+upcoming.label
            }
            Action(nextAction,Mark.Next,Space) { skip() }
            Spacer(Modifier.height(10.dp))
        }
        Action(if(s.paused) "Продолжить" else "Пауза",if(s.paused) Mark.Play else Mark.Pause,Space,primary=!hold && !r.manual && !rest) { s.paused=!s.paused }
    }
    if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text("Выйти из практики?")},
        text={Text(if(timedBreath) "Продолжение начнётся с начала цикла ${current.round+1}. В дневник войдут только завершённые циклы."
            else "Незавершённое занятие не попадёт в дневник.")},
        confirmButton={
            if(timedBreath) TextButton(onClick={
                s.checkpoint(current.round,beforeCycle)
                s.page=Page.HOME
            }){Text("Продолжить позже")}
            else TextButton(onClick={s.back()}){Text("Выйти")}
        },
        dismissButton={
            Row {
                TextButton(onClick={confirm=false}){Text("Остаться")}
                if(timedBreath) TextButton(onClick={
                    if(s.bookmark?.practice==r)s.forgetBookmark()
                    s.back()
                }){Text("Выйти")}
            }
        })
}
