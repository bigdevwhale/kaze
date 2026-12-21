package app.kaze

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay

// Stored names are independent of display text and of the order of the screens.
enum class Tip(val message:String) {
    HOME("Нажмите «Начать» или выберите цель внизу, чтобы найти другой ритм."),
    CATALOG("Сердечко добавит практику в избранное. В «Фильтре» есть Вим Хоф и таблицы."),
    SEARCH("Ищите по названию или ритму. Например, введите 478."),
    MINE("Здесь ваши ритмы. Откройте карточку, чтобы изменить практику или создать копию."),
    FAVORITES("Здесь собраны любимые практики. Коснитесь сердечка ещё раз, чтобы убрать практику из списка."),
    DETAILS("Коснитесь обложки, чтобы увидеть анимацию. Для своего ритма создайте копию."),
    TABLE_DETAILS("Нажмите «Заполнить таблицу». Готовая таблица сохранится в разделе «Мои»."),
    EDITOR("Выберите фазу на цветной схеме. Нажмите на число для точного ввода."),
    TABLE_EDITOR("Задайте общее время одной фазы. Остальные значения можно заполнить с шагом."),
    HOF_SETUP("Коснитесь раунда, чтобы изменить только его. «Для всех» меняет задержку сразу во всех раундах."),
    HOF_DETAILS("В «Настроить раунды» можно изменить темп и сохранить свой вариант."),
    HOF_SESSION("Чтобы закончить задержку раньше, коснитесь рисунка."),
    TEMPLATE("Выберите основу для копии. Настройки оригинала сохранятся."),
    COVER("Коснитесь картинки, чтобы выбрать её. Прокрутите вниз, чтобы увидеть остальные."),
    ANIMATION("Выберите узор и палитру. Вверху видно, как будет двигаться рисунок."),
    DRAW("Ведите пальцем от центра. Новый штрих заменит предыдущий."),
    MIX("Выберите музыку и звуки природы. Громкость каждой дорожки регулируется отдельно."),
    GARDEN("Погладьте Юки или нажмите «Играть». За три найденных знака Юки подарит сувенир."),
    SCENES("Завершайте занятия, чтобы открыть пейзажи. Коснитесь доступного фона для главного экрана."),
    HISTORY("Нажмите на запись, чтобы повторить занятие. Карандаш меняет отметку о самочувствии."),
    CALENDAR("Точки отмечают дни с практиками. Выберите дату, чтобы посмотреть занятия."),
    STATS("Выберите 7 или 30 дней. Проведите по столбцам, чтобы узнать время за день."),
    SETTINGS("Здесь меняются общие настройки. Музыку и фон можно выбрать в карточке каждой практики."),
    FINISH("Отметьте самочувствие по желанию. Позже отметку можно изменить в дневнике."),
    SESSION("На вдохе узор растёт, на выдохе сжимается."),
    TABLE_SESSION("Раунды сменяются автоматически. Задержку можно завершить раньше."),
    MANUAL_SESSION("Нажимайте кнопку под рисунком для смены этапа.")
}

class TipBook(seen:Set<String>,enabled:Boolean,private val save:(Set<String>,Boolean)->Unit) {
    private var visited=seen.toSet()
    var enabled by mutableStateOf(enabled)
        private set
    fun available(tip:Tip)=enabled && tip.name !in visited
    fun shown(tip:Tip) {
        if(!available(tip)) return
        visited=visited+tip.name
        save(visited,enabled)
    }
    fun enable(on:Boolean) {
        enabled=on
        save(visited,on)
    }
    fun reset() {
        visited=emptySet()
        enable(true)
    }
}

val LocalTips=staticCompositionLocalOf<TipBook>{error("No tip book")}

@Composable
fun FirstTip(tip:Tip,modifier:Modifier=Modifier,brief:Boolean=false) {
    val book=LocalTips.current
    // Keep this visit visible until dismissed. Re-entering the screen reads the saved flag.
    var visible by remember(book,tip){mutableStateOf(book.available(tip))}
    if(!visible || !book.enabled)return
    LaunchedEffect(book,tip) {
        book.shown(tip)
        if(brief){delay(8500);visible=false}
    }
    if(brief) {
        Row(modifier.fillMaxWidth().clip(cardShape)
            .clickable(onClickLabel="Закрыть подсказку"){visible=false}
            .semantics{liveRegion=LiveRegionMode.Polite}.padding(vertical=4.dp),
            horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
            Label(tip.message,teal,13,Modifier.weight(1f,fill=false))
            Spacer(Modifier.width(6.dp))
            Glyph(Mark.Close,teal,15)
        }
        return
    }
    val showFox=tip !in listOf(Tip.DETAILS,Tip.HOF_DETAILS,Tip.TABLE_DETAILS,Tip.FINISH,Tip.HISTORY,
        Tip.MINE,Tip.FAVORITES,Tip.SEARCH,Tip.GARDEN,Tip.TABLE_EDITOR)
    Row(modifier.fillMaxWidth().clip(cardShape)
        .background(Brush.horizontalGradient(listOf(Color(0xFF203D4C),Color(0xFF112B3D))))
        .border(1.dp,gold.copy(.36f),cardShape)
        .clickable(role=Role.Button,onClickLabel="Закрыть подсказку"){visible=false}
        .semantics { liveRegion=LiveRegionMode.Polite }
        .padding(start=9.dp,end=12.dp,top=9.dp,bottom=9.dp),verticalAlignment=Alignment.CenterVertically) {
        if(showFox) Yuki(1,Modifier.size(44.dp).clip(CircleShape).background(dark.copy(.42f)))
        Label(tip.message,cream,14,Modifier.weight(1f).padding(horizontal=10.dp))
        Glyph(Mark.Close,gold,19)
    }
}

@Composable
fun TipSettings() {
    val book=LocalTips.current
    var reset by remember { mutableStateOf(false) }
    Toggle("Подсказки Юки",book.enabled){reset=false;book.enable(it)}
    if(reset) Label("Подсказки снова появятся при входе на каждый экран.",teal)
    else TextButton(onClick={book.reset();reset=true}) {Text("Показать подсказки заново")}
}
