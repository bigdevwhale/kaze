package app.kaze

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
fun HofLevels(r:Rhythm, choose:(HofLevel)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        HofLevel.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                pair.forEach { level ->
                    val active=r.hofLevel==level
                    val shape=RoundedCornerShape(16.dp)
                    val rows=level.rounds
                    Column(Modifier.weight(1f).clip(shape).background(if(active) gold.copy(.12f) else panel)
                        .border(1.dp,if(active) gold else line,shape)
                        .clickable(role=Role.RadioButton){ if(!active) choose(level) }
                        .semantics{selected=active}.padding(horizontal=12.dp,vertical=9.dp)) {
                        Label(level.title,if(active) gold else cream,16)
                        Label(if(rows.isEmpty()) "Свой темп" else
                            "${rows.size} × ${rows.first().breaths} вдохов",muted,14)
                        if(level.pace.isNotEmpty()) Label(level.pace,muted,13)
                    }
                }
            }
        }
    }
}

@Composable
fun HofSummary(r:Rhythm) {
    if(r.manual) {
        Label("Переключайте дыхание, задержку и отдых кнопкой под рисунком. Таймер считает время с начала этапа.",cream,15)
        return
    }
    Column(Modifier.fillMaxWidth().clip(cardShape).background(panel).padding(14.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp)) {
        val first=r.hof.first()
        if(r.hof.all { it.breaths==first.breaths && it.inhale==first.inhale && it.exhale==first.exhale }) {
            Label("Вдохов в раунде · ${first.breaths}",cream,16)
            Label("Вдох ${number(first.inhale)} с   ·   Выдох ${number(first.exhale)} с")
        } else {
            Label("Раунд  ·  Вдохи  ·  Вдох / выдох",cream,15)
            r.hof.forEachIndexed { index,row ->
                Label("${index+1}     ·     ${row.breaths}     ·     ${number(row.inhale)} с / ${number(row.exhale)} с",teal,15)
            }
        }
        HorizontalDivider(color=line)
        Label("Задержка после выдоха",cream,15)
        Label(r.hof.joinToString("   →   "){it.holdText()},gold,16)
        if(r.hof.all { it.recoveryHold==first.recoveryHold }) {
            Label(if(first.recoveryHold==0) "Восстановительный вдох без задержки"
                else "После восстановительного вдоха · ${first.recoveryHold} с")
        } else Label("После вдоха · "+r.hof.joinToString(" / "){it.recoveryHold.toString()}+" с")
        if(r.hofLevel!=null) Label("Темп примерный. Заканчивайте задержку, как только захочется вдохнуть.",teal,14)
    }
}

@Composable
private fun SettingRow(label:String,value:String,click:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(panel)
        .clickable(role=Role.Button,onClick=click).heightIn(min=54.dp).padding(horizontal=14.dp,vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Label(label,cream,16,Modifier.weight(1f))
        Label(value,gold,15)
        Spacer(Modifier.width(6.dp))
        Glyph(Mark.Next,muted,16)
    }
}

private enum class Sheet(val title:String) {
    LEVEL("Выберите основу"), PACE("Темп дыхания"), HOLD("Все раунды"), ROUND("Раунд"), RECOVERY("Восстановление")
}

@Composable
fun HofEditor(s:Store,r:Rhythm) {
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var target by remember { mutableIntStateOf(0) }
    SettingRow("Основа",r.pattern()){sheet=Sheet.LEVEL}
    Stepper("Раунды",r.cycles.toDouble(),1.0,12.0,unit=""){s.draft=r.resizeHof(it.toInt())}
    if(r.manual) HofSummary(r)
    else {
        val first=r.hof.first()
        val uniform=r.hof.all{it.breaths==first.breaths}
        Stepper("Вдохов в раунде",first.breaths.toDouble(),1.0,60.0,unit="",mixed=!uniform){n->
            s.draft=r.updateHof(null){it.copy(breaths=n.toInt())}
        }
        val sameTempo=r.hof.all{it.inhale==first.inhale && it.exhale==first.exhale}
        SettingRow("Темп",if(sameTempo) "${number(first.inhale+first.exhale)} с за цикл" else "Разный"){sheet=Sheet.PACE}
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Label("После выдоха",cream,17,Modifier.weight(1f))
            TextButton(onClick={sheet=Sheet.HOLD}){Text("Для всех")}
        }
        r.hof.indices.chunked(3).forEach { group ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                group.forEach { index ->
                    val row=r.hof[index]
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(panel)
                        .clickable(role=Role.Button){target=index;sheet=Sheet.ROUND}
                        .padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Label("Раунд ${index+1}",muted,13)
                        Label(row.holdText(),teal,17)
                        if(!uniform || !sameTempo) Label("${row.breaths} × ${number(row.inhale+row.exhale)} с",cream,12)
                    }
                }
                repeat(3-group.size){Spacer(Modifier.weight(1f))}
            }
        }
        Spacer(Modifier.height(4.dp))
        val sameRecovery=r.hof.all{it.recoveryIn==first.recoveryIn && it.recoveryOut==first.recoveryOut &&
            it.recoveryHold==first.recoveryHold && it.rest==first.rest}
        SettingRow("Восстановление",if(sameRecovery) number(first.recoveryIn+first.recoveryHold+first.recoveryOut+first.rest)+" с" else "Разное"){
            sheet=Sheet.RECOVERY
        }
    }
    sheet?.let { mode ->
        HofDialog(r,mode,target,{sheet=null}) {s.draft=it;sheet=null}
    }
}

@Composable
private fun HofDialog(r:Rhythm,mode:Sheet,target:Int,cancel:()->Unit,apply:(Rhythm)->Unit) {
    var draft by remember(r,mode,target) { mutableStateOf(r) }
    val single=mode==Sheet.ROUND
    val index=if(single)target else null
    fun edit(block:(HofRound)->HofRound) { draft=draft.updateHof(index,block) }
    var more by remember { mutableStateOf(false) }
    androidx.compose.ui.window.Dialog(onDismissRequest=cancel,
        properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.safeDrawingPadding().padding(16.dp).widthIn(max=480.dp).fillMaxWidth()
            .clip(cardShape).background(dark).border(1.dp,line,cardShape).padding(16.dp),
            verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Title(mode.title+if(single) " ${target+1}" else "",21,Modifier.weight(1f))
                Round(Mark.Close,"Отмена"){cancel()}
            }
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(6.dp)) {
                if(mode==Sheet.LEVEL) {
                    HofLevels(draft){level->draft=r.withLevel(level)}
                    if(draft!=r) Label("При применении параметры раундов заменятся выбранной схемой.",gold)
                } else {
                    val row=draft.hof[index ?: 0]
                    fun mixed(read:(HofRound)->Any) = !single && draft.hof.any{read(it)!=read(row)}
                    if(single || mode==Sheet.HOLD) {
                        Label("Задержка после выдоха",cream,16)
                        val various=mixed{it.open}
                        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            Option("Таймер",!various && !row.open){edit{it.copy(open=false)}}
                            Option("Секундомер",!various && row.open){edit{it.copy(open=true)}}
                        }
                        when {
                            various -> Label("Выберите общий режим для всех раундов.")
                            row.open -> Label("Отсчёт с нуля. Коснитесь рисунка, чтобы закончить задержку.")
                            else -> {
                                Stepper("Время",row.retention.toDouble(),0.0,180.0,5.0,mixed=mixed{it.retention}){v->edit{it.copy(retention=v.toInt())}}
                                Label(if(mixed{it.retention}) "Сейчас время различается. Нажмите на прочерк, чтобы задать общее время."
                                    else "0 с отключает задержку. Вдохните, как только захочется.")
                            }
                        }
                    }
                    if(single) {
                        SettingRow("Другие параметры",if(more) "Скрыть" else "Изменить"){more=!more}
                        if(more) Stepper("Число вдохов",row.breaths.toDouble(),1.0,60.0,unit=""){n->edit{it.copy(breaths=n.toInt())}}
                    }
                    if(mode==Sheet.PACE || more) {
                        if(!single) Label("Один цикл · вдох и выдох. Изменения применятся ко всем раундам.")
                        Stepper("Вдох",row.inhale,.5,10.0,.1,mixed=mixed{it.inhale}){v->edit{it.copy(inhale=v)}}
                        Stepper("Выдох",row.exhale,.5,10.0,.1,mixed=mixed{it.exhale}){v->edit{it.copy(exhale=v)}}
                        if(!mixed{it.inhale} && !mixed{it.exhale}) {
                            Row(Modifier.fillMaxWidth().height(9.dp).clip(cardShape)){
                                Spacer(Modifier.weight(row.inhale.toFloat()).fillMaxHeight().background(teal))
                                Spacer(Modifier.weight(row.exhale.toFloat()).fillMaxHeight().background(gold))
                            }
                            Label("Цикл ${number(row.inhale+row.exhale)} с · ${kotlin.math.round(60/(row.inhale+row.exhale)).toInt()} в минуту",teal)
                        }
                    }
                    if(mode==Sheet.RECOVERY || more) {
                        if(more) Label("Восстановление",teal,16)
                        else Label("В конце каждого раунда. Установите 0 с, чтобы пропустить задержку или отдых.")
                        Stepper("Вдох",row.recoveryIn,1.0,10.0,.5,mixed=mixed{it.recoveryIn}){v->edit{it.copy(recoveryIn=v)}}
                        Stepper("После вдоха",row.recoveryHold.toDouble(),0.0,30.0,mixed=mixed{it.recoveryHold}){v->edit{it.copy(recoveryHold=v.toInt())}}
                        Stepper("Выдох",row.recoveryOut,1.0,10.0,.5,mixed=mixed{it.recoveryOut}){v->edit{it.copy(recoveryOut=v)}}
                        Stepper("Отдых",row.rest.toDouble(),0.0,300.0,5.0,mixed=mixed{it.rest}){v->edit{it.copy(rest=v.toInt())}}
                    }
                }
            }
            Action("Применить",Mark.Check){apply(draft)}
        }
    }
}
