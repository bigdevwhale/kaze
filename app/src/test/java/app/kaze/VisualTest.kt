package app.kaze

import org.junit.Assert.*
import org.junit.Test

class VisualTest {
    @Test fun artworkHasDistinctMovement() {
        assertEquals(18,library.map {it.animation.motif}.distinct().size)
        for(r in library) {
            assertEquals(r.animation,r.customCopy().copy(art=18).animation)
            assertEquals(r.animation,r.animation.effective("auto"))
            assertEquals(Motif.CIRCLE,r.animation.effective("ring").motif)
            assertEquals(Motif.LOTUS,r.animation.effective("lotus").motif)
        }
    }

    @Test fun drawingIsIndependentOfCoverAndTiming() {
        val style=AnimationStyle(Motif.INK,3,-1,listOf(500,500,700,400,900,20),9)
        val r=lake.copy(animation=style)
        val copy=r.customCopy().copy(art=12)
        assertEquals(style,copy.animation)
        assertEquals(lake.plan(),copy.plan())
        assertNotEquals(style,lake.animation)
    }

    @Test fun numericQueries() {
        for(term in listOf("478","4 7 8","4–7–8","4:7:8","4-7-8-0"))
            assertTrue(library.single { it.matchesSearch(term) }.name.contains("4–7–8"))
        assertTrue(library.any { it.matchesSearch("СО₂") })
        assertTrue(library.any { it.matchesSearch("CO2") })
        assertFalse(lake.matchesSearch("478"))
    }

    @Test fun progressUsesElapsedMilliseconds() {
        val sleep=library.first{it.name.contains("4–7–8")}
        val offsets=sleep.plan().timeline()
        assertArrayEquals(longArrayOf(0,4000,11000,19000),offsets.take(4).toLongArray())
        assertEquals(76000L,offsets.last())
        for(r in library.filter{ it.mode==Mode.BREATH }) {
            val t=r.plan().timeline()
            for(i in 0 until r.cycles) {
                assertEquals(r.plan().filter{it.round<i}.sumOf{it.ms},t[r.resumeIndex(i)])
            }
        }
    }
}
