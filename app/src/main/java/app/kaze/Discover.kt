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

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import java.time.*
import androidx.compose.ui.res.imageResource

@Composable
fun SceneHeading(title:String,art:Int,back:(()->Unit)?=null,end:@Composable ()->Unit={}) {
    val sheet=ImageBitmap.imageResource(R.drawable.banners)
    val print=LocalWoodblock.current
    Box(Modifier.fillMaxWidth().heightIn(min=94.dp),contentAlignment=Alignment.CenterStart) {
        if(print) Canvas(Modifier.matchParentSize()) {
            val h=sheet.height/4
            val ratio=min(sheet.width/size.width,(h-6)/size.height)
            val crop=IntSize((size.width*ratio).roundToInt(),(size.height*ratio).roundToInt())
            drawImage(sheet,IntOffset((sheet.width-crop.width)/2,art*h+(h-crop.height)/2),crop,
                IntOffset.Zero,IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=FilterQuality.Medium)
        } else Art(art,Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(dark.copy(.8f),dark.copy(if(print) .12f else .48f),clear))))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to dark.copy(.34f),.35f to clear,.72f to clear,1f to dark)))
        Top(title,back,end)
    }
}

fun recommend(goal:Intention?,hour:Int,hearts:Set<String>,history:List<Entry>):Rhythm {
    val purpose=goal ?: when(hour) {
        in 6..10 -> Intention.ENERGY
        in 11..16 -> Intention.FOCUS
        in 17..20 -> Intention.CALM
        else -> Intention.SLEEP
    }
    val pool=library.filter { it.matches(purpose) && !it.needsWarning() }
    val recent=history.take(20)
    val preferred=pool.filter { r -> recent.firstOrNull { it.practice.key()==r.key() }?.mood!="Неуютно" }
    return preferred.maxByOrNull { r ->
        val favorite=if(r.key() in hearts) 4 else 0
        val likes=recent.count { it.practice.key()==r.key() && it.mood=="Спокойнее" }.coerceAtMost(3)
        val repeated=if(recent.firstOrNull()?.practice==r) 3 else 0
        favorite+likes-repeated+if(r.name==when(purpose) {
            Intention.ENERGY -> "Утренний ритм"
            Intention.CALM -> lake.name
            Intention.SLEEP -> "Вечерний сад"
            Intention.FOCUS -> "Равновесие"
        }) 2 else 0
    } ?: library.firstOrNull { !it.needsWarning() && it !in pool && recent.none { e-> e.practice==it && e.mood=="Неуютно" } } ?: lake
}

@Composable
fun Home(s:Store) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) { while(true) { kotlinx.coroutines.delay(60000);now=ZonedDateTime.now() } }
    val today=s.history.filter { Instant.ofEpochMilli(it.date).atZone(now.zone).toLocalDate()==now.toLocalDate() }
    val pick=remember(s.history,s.hearts,s.intention,now.hour) { recommend(s.intention,now.hour,s.hearts,s.history) }
    val bookmark=s.bookmark
    val last=bookmark?.practice ?: s.history.firstOrNull()?.practice
    val hasLast=last!=null
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heroHeight = (maxHeight-if(hasLast) 298.dp else 214.dp).coerceIn(426.dp,maxOf(426.dp,maxWidth*1.52f+80.dp))
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(heroHeight)) {
                val img = Modifier.fillMaxWidth().height(heroHeight-90.dp)
                Art(s.scene,img)
                Box(img.background(Brush.verticalGradient(0f to dark.copy(.76f),.32f to clear,.64f to clear,.88f to dark.copy(.89f),1f to dark)))
                if(s.motion) Fireflies(img)
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start=19.dp,end=12.dp,top=5.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Glyph(Mark.Wind,gold,28)
                    Text("KAZE",Modifier.padding(start=8.dp).weight(1f),fontFamily=serif,fontSize=21.sp,letterSpacing=2.sp,color=cream,maxLines=1,softWrap=false)
                    Row(Modifier.heightIn(min=48.dp).clip(CircleShape).clickable { s.page=Page.JOURNAL },
                        verticalAlignment=Alignment.CenterVertically) {
                        Row(Modifier.background(dark.copy(.65f),CircleShape).padding(horizontal=11.dp,vertical=7.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Glyph(if(today.isEmpty()) Mark.Time else Mark.Check,if(today.isEmpty()) gold else teal,16)
                            Spacer(Modifier.width(6.dp))
                            Label(if(today.isEmpty()) "Сегодня" else "Сегодня  "+durationText(today.sumOf { it.time }),cream,13)
                        }
                    }
                    Round(Mark.Gear,"Настройки") { s.page=Page.SETTINGS }
                }
                FirstTip(Tip.HOME,Space.statusBarsPadding().padding(top=62.dp))
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally) {
                    val reason=when {
                        pick.key() in s.hearts -> "Из избранного"
                        s.intention!=null -> s.intention!!.label
                        now.hour in 6..10 -> "Доброе утро"
                        now.hour in 11..16 -> "Дневная пауза"
                        else -> "На вечер"
                    }
                    Label(reason,gold,14,Modifier.background(dark.copy(.55f),CircleShape).padding(horizontal=12.dp,vertical=3.dp))
                    Title(pick.name,if(pick.name.length>16) 26 else 31)
                    if(pick.guide==Guide.ALTERNATE) Label("Чередуйте стороны по подсказкам",teal,14)
                    if(pick.guide==Guide.SIGH) Label("Два вдоха подряд, затем выдох",teal,14)
                    Row(Modifier.clip(CircleShape).clickable { s.open(pick) }.heightIn(min=46.dp).padding(horizontal=16.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        val row=pick.values(0)
                        Label("Вдох ${number(row[0])} с    ·    Выдох ${number(row[2])} с",cream,16)
                        Spacer(Modifier.width(10.dp))
                        Glyph(Mark.Tune,gold,19)
                    }
                    Action("Начать  ·  "+pick.duration(),Mark.Play,Modifier.fillMaxWidth(.85f)) {
                        s.origin=Page.HOME
                        s.begin(pick)
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
            if(last!=null) {
                Row(Space.padding(top=8.dp).clip(cardShape).background(panel).clickable {
                    if(bookmark!=null) {
                        s.origin=Page.HOME
                        if(last.needsWarning()) {s.open(last);s.resumeRequested=true;s.warning=true}
                        else s.begin(last,bookmark)
                    } else s.open(last)
                }.padding(9.dp),verticalAlignment=Alignment.CenterVertically) {
                    Art(last.art,Modifier.size(48.dp).clip(CircleShape))
                    Column(Modifier.padding(horizontal=12.dp).weight(1f)) {
                        Label(if(bookmark==null) "Повторить последнюю" else "Продолжить · цикл ${bookmark.round+1}",gold,13)
                        Text(last.name,color=cream,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                    if(bookmark!=null) Round(Mark.Close,"Убрать незавершённое занятие",muted,panel) { s.forgetBookmark() }
                    else Glyph(Mark.Next,gold)
                }
            }
            Row(Space.padding(top=5.dp),verticalAlignment=Alignment.CenterVertically) {
                Title("Что вам нужно?",22)
                Spacer(Modifier.weight(1f))
                TextButton(onClick={s.catalog()}) { Text("Все");Glyph(Mark.Next,gold,17) }
            }
            Goals(s,home=true)
            Spacer(Modifier.height(15.dp))
        }
    }
}

@Composable
fun Goals(s:Store,home:Boolean) {
    Column(Space,verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Intention.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                pair.forEach { goal ->
                    val active=s.filter==goal.label && !home
                    val shape=RoundedCornerShape(16.dp)
                    Box(Modifier.weight(1f).heightIn(min=if(home) 65.dp else 53.dp).clip(shape)
                        .border(if(active) 2.dp else 1.dp,if(active) gold else line,shape)
                        .clickable {
                            s.catalog(if(active) "Все" else goal.label)
                            if(home) { s.intention=goal;s.persist() }
                        }.semantics { selected=active },contentAlignment=Alignment.CenterStart) {
                        Art(goal.scene,Modifier.matchParentSize())
                        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(dark.copy(.88f),dark.copy(.6f)))))
                        Row(Modifier.padding(horizontal=8.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                            CharmIcon(goal.charm,31)
                            Spacer(Modifier.width(6.dp))
                            androidx.compose.foundation.text.BasicText(if(goal==Intention.FOCUS)"Собраться" else goal.label,
                                style=androidx.compose.ui.text.TextStyle(fontSize=15.sp,lineHeight=20.sp,
                                    fontWeight=FontWeight.SemiBold,color=if(active) gold else cream),
                                maxLines=1,softWrap=false,
                                autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(11.sp,15.sp,.5.sp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Catalog(s:Store) {
    val search=s.search
    var filters by rememberSaveable {mutableStateOf(false)}
    val tabs=listOf("Все","Мои","Избранное")
    val special=s.filter !in tabs
    SceneHeading("Практики",0) {
        Round(if(search) Mark.Close else Mark.Search,if(search) "Закрыть поиск" else "Поиск") {
            s.search=!search
            s.query=""
            if(s.search) s.filter="Все"
        }
    }
    if(search) {
        val focus=remember {FocusRequester()}
        LaunchedEffect(Unit){focus.requestFocus()}
        OutlinedTextField(s.query,{ s.query=it },Space.focusRequester(focus),singleLine=true,shape=cardShape,
            placeholder={ Label("Название или ритм, например 478") },
            trailingIcon={ if(s.query.isNotEmpty()) Round(Mark.Close,"Очистить поиск"){s.query=""} })
    }
    Row(Space.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            tabs.forEach { tag ->
                Option(if(tag=="Все" && !search) "Готовые" else tag,s.filter==tag) { s.filter=tag }
            }
        }
        Column(Modifier.widthIn(min=58.dp).heightIn(min=48.dp).clip(cardShape).clickable(role=Role.Button) {filters=true},
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            CharmIcon(Charm.FILTER,26)
            Label("Фильтр",if(special)teal else gold,13)
        }
    }
    if(special) Row(Space.padding(bottom=8.dp).clip(cardShape).background(panel).clickable {s.filter="Все"}
        .heightIn(min=48.dp).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically) {
        Label(if(s.filter=="Особые")"Вим Хоф и таблицы" else s.filter,gold,16,Modifier.weight(1f))
        Label("Сбросить",cream,14)
        Glyph(Mark.Close,cream,18)
    }
    if(filters) AlertDialog(onDismissRequest={filters=false},title={Text("Подбор практики")},text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            (listOf("Особые","Без задержек")+Intention.entries.map { it.label }).forEach { label ->
                Row(Modifier.fillMaxWidth().clip(cardShape).clickable {
                    s.filter=label
                    filters=false
                }.heightIn(min=54.dp).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    val purpose=Intention.entries.find{it.label==label}
                    CharmIcon(purpose?.charm ?: if(label=="Особые") Charm.FUJI else Charm.WIND,38)
                    Label(if(label=="Особые")"Вим Хоф и таблицы" else label,cream,16,Modifier.weight(1f).padding(start=12.dp))
                    if(label==s.filter) Glyph(Mark.Check,gold)
                }
            }
        }
    },confirmButton={TextButton(onClick={s.filter="Все";filters=false}){Text("Все практики")}},
        dismissButton={TextButton(onClick={filters=false}){Text("Закрыть")}})
    val tip=when {
        search -> Tip.SEARCH
        s.filter=="Мои" -> Tip.MINE
        s.filter=="Избранное" -> Tip.FAVORITES
        else -> Tip.CATALOG
    }
    val goal=Intention.entries.find{it.label==s.filter}
    val source=if(search || s.filter in listOf("Мои","Избранное")) s.saved+library else library
    val results=source.filter { r ->
        r.matchesSearch(s.query) && when(s.filter) {
            "Мои" -> r.id.isNotEmpty()
            "Избранное" -> r.key() in s.hearts
            "Без задержек" -> !r.needsWarning()
            "Особые" -> r.mode!=Mode.BREATH
            else -> goal==null || r.matches(goal)
        }
    }
    val list=androidx.compose.foundation.lazy.rememberLazyListState()
    var previous by rememberSaveable { mutableStateOf(s.query+s.filter) }
    LaunchedEffect(s.query,s.filter){ if(previous!=s.query+s.filter) list.scrollToItem(0);previous=s.query+s.filter }
    LazyColumn(Modifier.fillMaxWidth(),state=list,contentPadding=PaddingValues(start=20.dp,end=20.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item(key="catalogTip") { FirstTip(tip) }
        if(results.isEmpty()) item {
            YukiNote(when {
                s.query.isNotBlank() -> "Ничего не найдено. Попробуйте другое название."
                s.filter=="Мои" -> "Начните с чистого листа или возьмите за основу готовую практику."
                else -> "Нажмите на сердечко рядом с любимой практикой."
            },if(s.query.isNotBlank())0 else 1)
            if(s.filter=="Мои" && s.query.isBlank()) Action("Создать практику",Mark.Plus,Modifier.fillMaxWidth().padding(top=15.dp)){s.edit()}
            if(s.filter=="Избранное" && s.query.isBlank()) Action("Перейти к практикам",Mark.Lotus,Modifier.fillMaxWidth().padding(top=15.dp)){s.catalog()}
        }
        items(results,key={it.key()}) { r ->
            Row(Modifier.fillMaxWidth().clip(cardShape).background(panel).clickable { s.open(r) }.padding(9.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Art(r.art,Modifier.size(76.dp).clip(RoundedCornerShape(16.dp)))
                Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
                    Label(r.name,cream,17)
                    Label(when {
                        r.mode==Mode.HOF -> if(r.id.isEmpty()) "3 уровня и ручной режим" else r.pattern()
                        r.table -> "Таблица по раундам"
                        r.step!=0.0 -> "Меняющийся ритм"
                        r.guide==Guide.ALTERNATE -> "Смена сторон"
                        r.guide==Guide.SIGH -> "Двойной вдох"
                        r.needsWarning() -> r.values(0).filter{it>0}.joinToString(" – "){number(it)}+" с"
                        else -> "Вдох "+number(r.seconds[0])+" с · Выдох "+number(r.values(0)[2])+" с"
                    },muted,13)
                    Label((if(r.id.isNotBlank() && s.filter!="Мои") "Моя  ·  " else "")+r.duration(),gold,13)
                }
                val fav = r.key() in s.hearts
                Box(Modifier.size(48.dp).clip(CircleShape).clickable {
                    s.toggleHeart(r)
                }.semantics { contentDescription=if(fav) "Убрать из избранного" else "В избранное" },contentAlignment=Alignment.Center) {
                    Glyph(Mark.Heart,if(fav) gold else muted,21,fav)
                }
            }
        }
    }
}
