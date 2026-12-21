package app.kaze

import kotlin.math.roundToLong

enum class Mode { BREATH, CO2, O2, HOF }
enum class Guide { SIMPLE, BELLY, LIPS, ALTERNATE, SIGH }
val phases = listOf("Вдох", "Задержка", "Выдох", "Пауза")
val places = listOf("Долина сакуры", "Бамбуковая роща", "Лунная заводь", "Дом фонарей", "Лесной водопад", "Вершина Фудзи")

val coverNames=places+listOf("Парусник","Карпы кои","Алый мост","Белый лотос","Фурин","Журавли",
    "Одуванчик","Рассвет","Чайный дом","Оригами","Волна","Первый снег","Зонт","Лис","Пагода","Бабочка")

fun freeCover(used:List<Rhythm>,source:Int?):Int {
    val choices=coverNames.indices.filter { it!=source }
    return choices.minWith(compareBy<Int>({id->used.count {it.art==id}}, { id->if(id>=18) 0 else 1 }, {it}))
}

data class Segment(val label: String, val ms: Long, val round: Int, val phase: Int, val hint:String = "", val from:Float=0f, val to:Float=1f, val breath:Int=0)

// Fraction of the maximum radius. Ease the turn at each end of the breath.
internal fun breathScale(phase: Int, progress: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    val volume = when (phase) {
        0 -> t
        1 -> 1f
        2 -> 1f - t
        3 -> 0f
        else -> return 0.8f
    }
    val eased = volume * volume * (3f - 2f * volume)
    return 0.03f + 0.97f * eased
}

data class Rhythm(
    val name: String, val art: Int, val cycles: Int,
    val seconds: List<Double>, val description: String = "",
    val mode: Mode = Mode.BREATH,
    val ratios: List<Double> = List(4) { 0.0 },
    val step: Double = 0.0, val scaleAll: Boolean = false,
    val id: String = "", val rows: List<Int> = emptyList(),
    val guide: Guide = Guide.SIMPLE,
    val animation: AnimationStyle = AnimationStyle(motifFor(art)),
    val hof: List<HofRound> = emptyList()
) {
    val table get() = mode == Mode.CO2 || mode == Mode.O2
    val manual get() = mode==Mode.HOF && hof.isEmpty()
    val guidedHof get() = mode==Mode.HOF && hof.isNotEmpty()
    fun values(index: Int): List<Double> {
        val delta = step * index
        if (scaleAll) {
            val base=seconds.mapIndexed { i,t -> if(i>0 && ratios[i]>0) seconds[0]*ratios[i] else t }
            val total = base.sum()
            return base.map { it * (total + delta) / total }
        }
        val inhale = seconds.first() + delta
        return seconds.mapIndexed { i, t ->
            when {
                i == 0 -> inhale
                ratios[i] > 0 -> inhale * ratios[i]
                else -> t
            }
        }
    }

    fun plan() = buildList {
        repeat(cycles) { i ->
            when {
                manual -> {
                    add(Segment("Дыхание", -1, i, 4))
                    add(Segment("Задержка", -1, i, 3))
                    add(Segment("Отдых", -1, i, 4))
                }
                guidedHof -> addAll(hof[i].stages(i))
                table -> {
                    add(Segment("Отдых", rows.getOrElse(i*2) { 0 } * 1000L, i, 4))
                    add(Segment("Задержка", rows.getOrElse(i*2+1) { 0 } * 1000L, i, 3))
                }
                else -> values(i).forEachIndexed { k, value ->
                    if (value > 0) {
                        val ms=(value * 1000).roundToLong()
                        if(guide==Guide.SIGH && k==0) {
                            val split=ms*3/4
                            add(Segment("Вдох",split,i,k,"Через нос",to=.75f))
                            add(Segment("Довдох",ms-split,i,k,"Ещё немного воздуха",from=.75f))
                        } else add(Segment(phases[k],ms,i,k,guide.hint(i,k)))
                    }
                }
            }
        }
    }

    fun problem(): String? {
        if (cycles !in 1..60) return "Укажите от 1 до 60 циклов"
        if (name.isBlank()) return "Дайте практике название"
        if (mode==Mode.HOF) return when {
            cycles>12 -> "Выберите до 12 раундов"
            guidedHof && (hof.size!=cycles || hof.any { !it.valid() }) -> "Проверьте параметры раундов"
            else -> null
        }
        if (table) return if (plan().any { it.ms <= 0 }) "Заполните время отдыха и задержки для каждого раунда" else null
        for (i in 0 until cycles) {
            val row = values(i)
            if (guide==Guide.SIGH && row[0]<2) return "Для двойного вдоха нужно хотя бы 2 с"
            if (row[0] < 1 || row[2] < 1 || row.any { !it.isFinite() || it > 60 || it < 0 }) {
                return "Проверьте цикл ${i+1}. Вдох и выдох от 1 с, каждая фаза до 60 с"
            }
        }
        return null
    }

    fun duration(): String {
        if (manual) return "Свой темп"
        if (problem() != null) return "Настроить"
        if(guidedHof && hof.any { it.open }) return "Своя задержка"
        return (if(guidedHof) "до " else "")+durationText(plan().sumOf { it.ms })
    }
    fun pattern() = when {
        manual -> "Ручной режим"
        guidedHof -> hofLevel?.title ?: "Свои раунды"
        table -> "По раундам"
        else -> values(0).joinToString(" · ") { number(it) } + when {step > 0 -> "  ↗"; step < 0 -> "  ↘"; else -> ""}
    }
}

fun number(v: Double) = String.format(java.util.Locale.US,"%.2f",v).trimEnd('0').trimEnd('.').replace('.', ',')
fun durationText(ms: Long): String {
    val s = (ms + 999)/1000
    return when {
        s < 60 -> "$s с"
        s % 60 == 0L -> "${s/60} мин"
        else -> "${s/60} мин ${s%60} с"
    }
}

private fun preset(name: String, art: Int, n: Int, a: Int, b: Int, c: Int, d: Int, info: String, mode: Mode = Mode.BREATH) =
    Rhythm(name, art, n, listOf(a,b,c,d).map { it.toDouble() }, info, mode)

val lake = preset("Тихое озеро",6,18,4,0,6,0,"Спокойно вдохните и плавно выдыхайте чуть дольше. Переходите к следующему вдоху без паузы.")
val library = listOf(
    preset("Равновесие",0,15,4,0,4,0,"Равные по времени вдох и выдох. Этот ритм также называют сама вритти."),
    preset("Квадрат",1,12,4,4,4,4,"Квадратное дыхание. Вдох, задержка, выдох и пауза равны по времени."),
    preset("Сон · 4–7–8",2,4,4,7,8,0,"Вдох через нос, задержка и плавный выдох через рот. Пропускайте задержку при дискомфорте."),
    lake,
    preset("Треугольник",3,10,4,4,4,0,"Три одинаковые фазы. После выдоха сразу начинается новый вдох."),
    preset("Ритм 5–5",7,18,5,0,5,0,"Когерентное дыхание без пауз. Дышите в удобном объёме."),
    preset("Длинный выдох",4,10,3,0,6,0,"Выдох вдвое длиннее вдоха. Связь сохранится, если изменить вдох.").copy(ratios=listOf(0.0,0.0,2.0,0.0)),
    preset("Лестница",8,5,3,0,4,0,"Длина цикла растёт на секунду с сохранением пропорций.").copy(step=1.0,scaleAll=true),
    preset("Диафрагмальное",9,12,4,0,6,0,"Положите ладонь на живот. На вдохе живот мягко поднимается, на выдохе опускается. Плечи расслаблены.").copy(guide=Guide.BELLY),
    preset("Через сомкнутые губы",10,10,2,0,4,0,"Вдыхайте носом. Слегка сложите губы трубочкой и плавно выдыхайте без усилия.").copy(guide=Guide.LIPS,ratios=listOf(0.0,0.0,2.0,0.0)),
    preset("Нади шодхана",11,12,4,0,4,0,"Попеременное дыхание. Мягко закрывайте одну ноздрю. Начните вдох слева, выдох справа. Следующий вдох справа, выдох слева. Подсказка показывает открытую сторону.").copy(guide=Guide.ALTERNATE),
    preset("Физиологический вздох",12,3,4,0,6,0,"Вдох через нос и короткий довдох, затем длинный мягкий выдох через рот. Два вдоха занимают вместе время первой фазы.").copy(guide=Guide.SIGH),
    preset("Утренний ритм",13,10,3,0,3,0,"Одна минута ровного дыхания. Дышите спокойно, в привычном объёме."),
    preset("Вечерний сад",14,12,4,0,6,0,"Вдохните без усилия и мягко отпустите воздух. Между циклами нет паузы."),
    preset("Треугольник с паузой",15,8,3,0,3,3,"Вдох и выдох одинаковой длины, затем короткая пауза. При дискомфорте пропустите её."),
    preset("По методу Вима Хофа",5,3,4,0,4,0,"Серия вдохов и мягких выдохов, задержка после выдоха и восстановительный вдох с короткой задержкой.",Mode.HOF).withLevel(HofLevel.SLOW),
    preset("Таблица CO₂",16,3,4,0,4,0,"Одинаковая задержка и отдельное время отдыха в каждом раунде. Введите свою таблицу для занятий на суше.",Mode.CO2),
    preset("Таблица O₂",17,3,4,0,4,0,"Одинаковый отдых и отдельная задержка в каждом раунде. Введите свою таблицу для занятий на суше.",Mode.O2)
)

private fun Guide.hint(round:Int,k:Int):String {
    if(k!=0 && k!=2) return ""
    return when(this) {
        Guide.BELLY -> if(k==0) "Живот поднимается" else "Живот опускается"
        Guide.LIPS -> if(k==0) "Через нос" else "Губы трубочкой"
        Guide.ALTERNATE -> if((round%2==0)==(k==0)) "Левая ноздря" else "Правая ноздря"
        Guide.SIGH -> "Через рот"
        Guide.SIMPLE -> ""
    }
}

enum class Intention(val label:String, val scene:Int) {
    CALM("Успокоиться",4), SLEEP("Уснуть",2), FOCUS("Сосредоточиться",1), ENERGY("Взбодриться",5)
}

fun Rhythm.key()=id.ifEmpty { name }
fun Rhythm.matches(goal:Intention) = when(goal) {
    Intention.CALM -> name in setOf("Тихое озеро","Равновесие","Ритм 5–5","Длинный выдох") || guide in setOf(Guide.BELLY,Guide.LIPS,Guide.SIGH)
    Intention.SLEEP -> name in setOf("Вечерний сад","Сон · 4–7–8","Тихое озеро","Длинный выдох")
    Intention.FOCUS -> name in setOf("Квадрат","Треугольник","Нади шодхана","Треугольник с паузой","Равновесие")
    Intention.ENERGY -> name in setOf("Утренний ритм","Лестница","Равновесие","Нади шодхана")
}

fun Rhythm.needsWarning() = mode!=Mode.BREATH || plan().any { it.phase==1 || it.phase==3 }
fun Rhythm.customCopy() = copy(id="",name=(name.take(29)+" · копия"),
    description=if(mode==Mode.BREATH && guide==Guide.SIMPLE) "" else description)

fun Rhythm.searchable() = (name+" "+description+" "+pattern()+" "+when(mode) {
    Mode.CO2 -> "co2 со2"
    Mode.O2 -> "o2 о2"
    Mode.HOF -> "wim hof вим хоф"
    else -> when(guide) {
        Guide.ALTERNATE -> "анулома вилома попеременное"
        Guide.BELLY -> "животом"
        Guide.SIGH -> "двойной вдох"
        else -> ""
    }
}).lowercase().replace("–","-")

fun Rhythm.matchesSearch(query:String):Boolean {
    val term=query.trim().lowercase().replace('–','-').replace('₂','2')
    if (term.isEmpty() || searchable().contains(term)) return true
    if(mode!=Mode.BREATH || !term.all { it.isDigit() || it in " .-/·:" }) return false
    val digits=term.filter(Char::isDigit)
    if(digits.length<2) return false
    val row=values(0)
    return listOf(row,row.filter { it>0 }).any { times ->
        times.all { it%1.0==0.0 } && times.joinToString("") { it.toInt().toString() }==digits
    }
}

fun List<Segment>.timeline():LongArray = runningFold(0L){total,p -> total+p.ms.coerceAtLeast(0)}.toLongArray()

// Replay one real cycle. In guided Hof only the repeating breath pair belongs
// in this preview. A table has no prescribed inhale/exhale tempo.
internal fun Rhythm.previewCycle():List<Segment> = when {
    problem()!=null || table || manual -> emptyList()
    guidedHof -> hof.first().stages(0).take(2)
    else -> plan().takeWhile { it.round==0 }
}

internal class MotionCycle(val phases:List<Segment>) {
    private val offsets=phases.timeline()
    val duration=offsets.last().coerceAtLeast(1)
    fun at(ms:Long):Int {
        val t=ms%duration
        return phases.indices.firstOrNull { t<offsets[it+1] } ?: -1
    }
    fun fraction(ms:Long):Float {
        val i=at(ms)
        if(i<0) return 0f
        val part=phases[i]
        return part.from+(part.to-part.from)*((ms%duration-offsets[i]).toFloat()/part.ms)
    }
}

fun Rhythm.resumeIndex(round:Int):Int = if(mode==Mode.BREATH && round in 0 until cycles)
    plan().indexOfFirst { it.round==round }.coerceAtLeast(0) else 0
