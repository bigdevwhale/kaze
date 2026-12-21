package app.kaze

import kotlin.math.roundToLong

// The two holds are independent. An open retention counts up, zero seconds skips it.
data class HofRound(
    val breaths:Int = 30,
    val inhale:Double = 1.8,
    val exhale:Double = 1.2,
    val retention:Int = 30,
    val open:Boolean = false,
    val recoveryIn:Double = 3.0,
    val recoveryHold:Int = 15,
    val recoveryOut:Double = 3.0,
    val rest:Int = 0
) {
    fun valid() = breaths in 1..60 && inhale in .5..10.0 && exhale in .5..10.0 &&
        retention in 0..180 && recoveryIn in 1.0..10.0 && recoveryHold in 0..30 &&
        recoveryOut in 1.0..10.0 && rest in 0..300

    fun stages(round:Int) = buildList {
        repeat(breaths) { i ->
            add(Segment("Вдох",(inhale*1000).roundToLong(),round,0,breath=i+1))
            add(Segment("Выдох",(exhale*1000).roundToLong(),round,2,breath=i+1))
        }
        if(open || retention>0) add(Segment("Задержка",if(open) -1L else retention*1000L,round,3,"После выдоха"))
        add(Segment("Вдох",(recoveryIn*1000).roundToLong(),round,0,"Восстановление"))
        if(recoveryHold>0) add(Segment("Задержка",recoveryHold*1000L,round,1,"После вдоха"))
        add(Segment("Выдох",(recoveryOut*1000).roundToLong(),round,2,"Восстановление"))
        if(rest>0) add(Segment("Отдых",rest*1000L,round,4,"Дышите свободно"))
    }
}

// Kaze arrangements inspired by the slow, regular and four-round videos.
// The durations are playback settings, never goals or prerequisites.
// The exhale is a passive "let go", so it is shorter than the full inhale.
enum class HofLevel(val title:String, val rounds:List<HofRound>, val pace:String="") {
    SLOW("Начальный",listOf(30,60,90).map { HofRound(inhale=2.2,exhale=1.6,retention=it) },"медленный темп"),
    REGULAR("Классика",listOf(60,90,90).map { HofRound(retention=it) },"обычный темп"),
    EXTENDED("Расширенный",listOf(60,90,120,150).map { HofRound(breaths=40,retention=it) },"обычный темп"),
    MANUAL("Вручную",emptyList())
}

val Rhythm.hofLevel get()=HofLevel.entries.firstOrNull { it.rounds==hof }
fun Rhythm.withLevel(level:HofLevel) = copy(hof=level.rounds,
    cycles=if(level==HofLevel.MANUAL) cycles else level.rounds.size)
fun Rhythm.resizeHof(n:Int) = copy(cycles=n,hof=if(manual) emptyList() else
    List(n){hof.getOrElse(it){hof.last()}})

// Editing all rounds only changes the field touched, keeping other differences intact.
fun Rhythm.updateHof(index:Int?, edit:(HofRound)->HofRound) =
    copy(hof=hof.mapIndexed { i,row->if(index==null || index==i) edit(row) else row })

fun HofRound.holdText() = when {
    open -> "вручную"
    retention==0 -> "нет"
    else -> "$retention с"
}
