package app.kaze

import org.junit.Assert.*
import org.junit.Test

class MotionCycleTest {
    @Test fun sleepIncludesFullHoldAndWraps() {
        val c=MotionCycle(library.single{it.matchesSearch("478")}.previewCycle())
        assertEquals(19000L,c.duration)
        assertEquals(listOf(0,0,1,1,2,2,0), listOf(0L,3999,4000,10999,11000,18999,19000).map{c.phases[c.at(it)].phase})
        assertEquals(.5f,c.fraction(15000),.0001f)
        assertEquals(1f,breathScale(1,c.fraction(6000)),0f)
        assertEquals(.03f,breathScale(2,c.fraction(18999)),.0001f)
    }
    @Test fun allTimedPreviewsMatchFirstCycle() {
        for(r in library.filter{it.mode==Mode.BREATH}) {
            val c=MotionCycle(r.previewCycle())
            assertEquals(r.plan().filter{it.round==0},c.phases)
            for(i in 0..100) {
                val ms=c.duration*i/100
                assertTrue(c.fraction(ms) in 0f..1f)
            }
        }
        val sigh=MotionCycle(library.single{it.guide==Guide.SIGH}.previewCycle())
        assertEquals(.75f,sigh.fraction(sigh.phases.first().ms),0f)
    }
    @Test fun guidedHofPreviewUsesActualPace() {
        val r=library.single{it.mode==Mode.HOF}
        for(level in HofLevel.entries) {
            val selected=r.withLevel(level)
            val actual=selected.previewCycle()
            if(selected.manual) assertTrue(actual.isEmpty())
            else assertEquals(selected.plan().take(2),actual)
        }
        assertTrue(library.filter{it.table}.all { it.previewCycle().isEmpty() })
    }
    @Test fun historicRoundsKeepPreviousTimings() {
        val old=library.single{it.mode==Mode.HOF}.withLevel(HofLevel.EXTENDED)
            .updateHof(null){it.copy(breaths=30,inhale=1.2,exhale=1.2)}
        val loaded=old.encode().rhythm()
        assertEquals(old.plan(),loaded.plan())
        assertNull(loaded.hofLevel)
        assertEquals(792000L,loaded.plan().timeline().last())
    }
}
