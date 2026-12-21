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

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.saveable.rememberSaveable

@Composable
fun Stepper(label:String, value:Double, min:Double, max:Double, step:Double=1.0, unit:String=" с", zeroText:String?=null, mixed:Boolean=false, change:(Double)->Unit) {
    var input by remember { mutableStateOf<TextFieldValue?>(null) }
    Row(Modifier.fillMaxWidth().heightIn(min=56.dp),verticalAlignment=Alignment.CenterVertically) {
        Label(label,cream,16,Modifier.weight(1f))
        fun adjust(delta:Double) { change((round((value+delta)*100)/100).coerceIn(min,max)) }
        Round(Mark.Minus,"Уменьшить – $label",if(value<=min) line else gold,panel) { adjust(-step) }
        Box(Modifier.widthIn(min=62.dp).heightIn(min=48.dp).clip(cardShape).clickable { input=TextFieldValue(number(value),TextRange(0,number(value).length)) },
            contentAlignment=Alignment.Center) {
            Label(if(mixed) "—" else if(value==0.0 && zeroText!=null) zeroText else number(value)+unit,gold,16)
        }
        Round(Mark.Plus,"Увеличить – $label",if(value>=max) line else gold,panel) { adjust(step) }
    }
    input?.let { str ->
        val focus=remember { FocusRequester() }
        LaunchedEffect(Unit){focus.requestFocus()}
        val v=str.text.replace(',','.').toDoubleOrNull()
        val valid=v!=null && v in min..max && (step<1.0 || v%1.0==0.0)
        AlertDialog(onDismissRequest={input=null},title={Text(label)},text={
            Column {
            if(zeroText!=null) Label("0 оставит время в секундах. При 1 фаза равна вдоху, при 2 длится вдвое дольше.")
            OutlinedTextField(str,{if(it.text.length<=7)input=it},Modifier.focusRequester(focus),singleLine=true,
                isError=!valid,supportingText=if(valid)null else {{Text(if(step>=1.0)"Введите целое число в диапазоне" else "Проверьте диапазон")}},
                label={Text("${number(min)} – ${number(max)}$unit")},
                keyboardOptions=KeyboardOptions(keyboardType=if(step>=1.0) KeyboardType.Number else KeyboardType.Decimal))
            if(min<0) TextButton(onClick={
                val text=if(str.text.startsWith("-"))str.text.drop(1) else "-"+str.text
                input=TextFieldValue(text,TextRange(text.length))
            }){Text("±  Сменить знак")}
            }
        },confirmButton={TextButton(enabled=valid,onClick={change(round(v!!*100)/100);input=null}){Text("Готово")}},
            dismissButton={TextButton(onClick={input=null}) { Text("Отмена") }})
    }
}

@Composable
fun Toggle(name:String, active:Boolean, update:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().clip(cardShape).toggleable(active,role=Role.Switch,onValueChange=update).heightIn(min=56.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Label(name,cream,16,Modifier.weight(1f))
        Switch(checked=active,onCheckedChange=null)
    }
}

@Composable
fun Settings(s:Store) {
    SceneHeading("Настройки",3,s::back)
    Column(Space.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        FirstTip(Tip.SETTINGS)
        Label("Стиль иллюстраций",cream,17,Modifier.padding(top=10.dp))
        Row(Modifier.fillMaxWidth().selectableGroup().padding(bottom=8.dp),
            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            for (print in listOf(true,false)) {
                val active = s.woodblock == print
                Column(Modifier.weight(1f).clip(cardShape).background(panel)
                    .border(if(active) 2.dp else 1.dp,if(active) gold else line,cardShape)
                    .selectable(active,role=Role.RadioButton) {
                        s.woodblock=print
                        s.persist()
                    }.padding(4.dp)) {
                    Art(-1,Modifier.fillMaxWidth().aspectRatio(1.05f).clip(RoundedCornerShape(18.dp)),print)
                    Row(Modifier.fillMaxWidth().padding(horizontal=6.dp,vertical=8.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
                        if(active) {
                            Glyph(Mark.Check,gold,17)
                            Spacer(Modifier.width(6.dp))
                        }
                        Label(if(print) "Гравюра" else "Живопись",if(active) gold else cream,15)
                    }
                }
            }
        }
        HorizontalDivider(color=line)
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Label("Цель  ·  "+(s.intention?.label ?: "По времени дня"),cream,15,Modifier.weight(1f))
            if(s.intention!=null) TextButton(onClick={s.intention=null;s.persist()}) { Text("Сбросить") }
        }
        Label("На главной учитываются выбранная цель, время, избранное и ваши отметки в дневнике.")
        HorizontalDivider(color=line)
        Toggle("Звук переходов",s.sounds) { s.sounds=it;s.persist() }
        Toggle("Вибрация при смене фаз",s.haptic) { s.haptic=it;s.persist() }
        Toggle("Метроном",s.bpm>0) { if(!it) s.previousTempo=s.bpm
            s.bpm=if(it) s.previousTempo else 0;s.persist() }
        if(s.bpm>0) Stepper("Ударов в минуту",s.bpm.toDouble(),30.0,160.0,5.0,"") { s.bpm=it.toInt();s.persist() }
        Label("Метроном отсчитывает доли внутри фазы. Длительность самой фазы задаётся в секундах.")
        HorizontalDivider(color=line)
        Toggle("Светлячки на фоне",s.motion) { s.motion=it;s.persist() }
        Label("Анимация дыхания",cream,16)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("auto" to "По практике","lotus" to "Лотос","ring" to "Кольцо").forEach { (key,title) ->
                Option(title,s.visuals==key){s.visuals=key;s.persist()}
            }
        }
        Label("В режиме «По практике» у каждой техники свой рисунок. Свой узор можно нарисовать в разделе «Создать».")
        HorizontalDivider(color=line)
        TipSettings()
        HorizontalDivider(color=line)
        CommunitySettings()
        HorizontalDivider(color=line)
        Label("Занимайтесь в удобной позе, без усилия. При головокружении или дискомфорте остановитесь и дышите свободно. Не практикуйте за рулём или в воде.",cream,15)
        Label("При сворачивании приложения таймер встаёт на паузу. Данные хранятся на этом устройстве.")
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun ColumnScope.Editor(s:Store) {
    val r=s.draft
    var extra by rememberSaveable { mutableStateOf(false) }
    val hof=r.mode==Mode.HOF
    SceneHeading(when {hof->"Вим Хоф";r.table->"Моя таблица";else->"Свой ритм"},3,s::back)
    if(s.confirmDiscard) AlertDialog(onDismissRequest={s.confirmDiscard=false},
        title={Text("Выйти без сохранения?")},text={Text("Изменения в этой практике будут потеряны.")},
        confirmButton={TextButton(onClick={s.confirmDiscard=false;s.page=s.beforeEdit}){Text("Выйти")}},
        dismissButton={TextButton(onClick={s.confirmDiscard=false}){Text("Продолжить настройку")}})
    var replace by remember { mutableStateOf(false) }
    if(replace) AlertDialog(onDismissRequest={replace=false},
        title={Text("Сменить основу?")},text={Text("Выбор другой практики заменит ваши изменения, включая рисунок.")},
        confirmButton={TextButton(onClick={replace=false;s.templatePicker=true}){Text("Выбрать основу")}},
        dismissButton={TextButton(onClick={replace=false}){Text("Отмена")}})
    if(s.templatePicker) TemplatePicker(s)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        FirstTip(when { r.table->Tip.TABLE_EDITOR; hof->Tip.HOF_SETUP; else->Tip.EDITOR })
        if(hof) HofEditor(s,r)
        if(r.id.isEmpty() && !hof) Row(Modifier.fillMaxWidth().clip(cardShape).background(panel).clickable {if(s.modified) replace=true else s.templatePicker=true}
            .padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
            Glyph(Mark.Copy,gold,23)
            Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
                if(s.sourceName.isNotBlank()) Label("Основа · "+s.sourceName,muted,13)
                Label(if(s.sourceName.isBlank()) "Взять за основу" else "Сменить шаблон",gold,16)
            }
            Glyph(Mark.Next,gold)
        }
        if(!hof) DraftName(s,r)
        Row(Modifier.fillMaxWidth().clip(cardShape).clickable{extra=!extra}.padding(vertical=5.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Art(r.art,Modifier.size(48.dp).clip(CircleShape))
            Column(Modifier.weight(1f).padding(horizontal=12.dp)){
                Label(if(hof) "Название, оформление и звук" else "Оформление и звук",cream,16)
                Label(if(hof)r.name else r.animation.motif.title+" · "+s.draftMix.caption,muted,13)
            }
            Box(Modifier.rotate(if(extra)180f else 0f)){Glyph(Mark.Down,gold)}
        }
        if(extra) {
            if(hof) DraftName(s,r)
            CoverPicker(r.art){s.draft=r.copy(art=it)}
            AnimationPicker(r,s)
            MixButton(r,s.draftMix){s.draftMix=it}
        }
        if(r.guide!=Guide.SIMPLE) Label(r.description)
        if(r.mode!=Mode.HOF) Stepper(if(r.mode==Mode.BREATH) "Циклы" else "Раунды",r.cycles.toDouble(),1.0,if(r.table) 12.0 else 60.0,unit="") {
            s.draft=r.copy(cycles=it.toInt(),rows=if(!r.table) r.rows else List(it.toInt()*2) { k ->
                r.rows.getOrNull(k) ?: if(k%2==if(r.mode==Mode.CO2) 1 else 0) r.rows.getOrElse(k%2){0} else 0
            })
        }
        if(!hof) {
            HorizontalDivider(color=line)
            if(r.table) TableEditor(s,r) else Sequence(s,r)
        } else if(r.id.isEmpty()) TextButton(onClick={if(s.modified) replace=true else s.templatePicker=true}) {
            Text("Выбрать другую практику")
        }
        Spacer(Modifier.height(16.dp))
    }
    if(r.problem()!=null) Label(r.problem()!!,gold,14,Space)
    Action(if(r.problem()==null) "Сохранить  ·  "+r.duration() else "Сохранить",Mark.Check,Space.padding(vertical=10.dp),enabled=r.problem()==null) { s.save() }
}

@Composable
private fun DraftName(s:Store,r:Rhythm) {
    OutlinedTextField(r.name,{ s.draft=r.copy(name=it.take(38)) },Modifier.fillMaxWidth(),singleLine=true,
        shape=RoundedCornerShape(16.dp),label={Text("Название")})
}

@Composable
private fun TableEditor(s:Store,r:Rhythm) {
    val same=if(r.mode==Mode.CO2) 1 else 0
    YukiNote(r.description)
    Label("Заполнено полей   "+((0 until r.cycles).count { (r.rows.getOrNull(it*2+1-same) ?: 0)>0 }+
        if((r.rows.getOrNull(same) ?: 0)>0)1 else 0)+" из "+(r.cycles+1),gold)
    if(r.cycles>1) RampEditor(s,r)
    for (i in -1 until r.cycles) {
        val fixed=i<0
        val index=if(fixed) same else i*2+1-same
        val name=if(index%2==0) "Отдых" else "Задержка"
        Stepper(if(fixed) "$name для всех" else "${i+1}. $name",r.rows.getOrElse(index){0}.toDouble(),0.0,300.0,5.0) { seconds ->
            s.draft=r.copy(rows=List(r.cycles*2) { k ->
                if(k==index || fixed && k%2==same) seconds.toInt() else r.rows.getOrElse(k){0}
            })
        }
    }
}

@Composable
fun Preview(r:Rhythm) {
    Column(Modifier.fillMaxWidth().clip(cardShape).background(panel).padding(12.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf("№","Вдох","Зад.","Выдох","Пауза","Всего").forEachIndexed { i,label ->
                Label(label,muted,12,Modifier.weight(if(i==0) .55f else 1f))
            }
        }
        for(i in 0 until r.cycles) {
            val row=r.values(i)
            Row(Modifier.fillMaxWidth().padding(top=6.dp)) {
                Label((i+1).toString(),gold,13,Modifier.weight(.55f))
                (row+row.sum()).forEach { t -> Label(if(t==0.0) "–" else number(t),cream,13,Modifier.weight(1f)) }
            }
        }
    }
}
