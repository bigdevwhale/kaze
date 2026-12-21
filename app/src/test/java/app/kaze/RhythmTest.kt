package app.kaze

import org.junit.Test
import org.junit.Assert.*

class RhythmTest {
    @Test fun exhaleContractsToADot() {
        assertEquals(1f,breathScale(2,0f),.0001f)
        assertEquals(.03f,breathScale(2,1f),.0001f)
        for(i in 1..100) {
            val t=i/100f
            assertTrue(breathScale(2,t)<breathScale(2,(i-1)/100f))
            assertEquals(breathScale(2,t),breathScale(0,1f-t),.0001f)
        }
    }
    @Test fun holdKeepsPreviousDiameter() {
        for(i in 0..10) {
            assertEquals(breathScale(0,1f),breathScale(1,i/10f),0f)
            assertEquals(breathScale(2,1f),breathScale(3,i/10f),0f)
        }
        assertEquals(breathScale(2,1f),breathScale(0,0f),0f)
    }
    @Test fun classicPresets() {
        val square=library.first { it.name=="Квадрат" }
        assertEquals(48,square.plan().size)
        assertEquals(192000L,square.plan().sumOf {it.ms})
        val evening=library.first { it.name.contains("4–7–8") }
        assertEquals(listOf(4000L,7000L,8000L),evening.plan().take(3).map{it.ms})
        assertTrue(evening.plan().none { it.phase==3 })
    }
    @Test fun manualStages() {
        val r=library.first { it.mode==Mode.HOF }.withLevel(HofLevel.MANUAL)
        assertEquals(3*r.cycles,r.plan().size)
        assertTrue(r.plan().all{it.ms<0})
    }
    @Test fun preserveFractionalTimes() {
        val r=lake.copy(cycles=4,step=.25,seconds=listOf(2.5,0.0,5.0,0.0),ratios=listOf(0.0,0.0,2.0,0.0))
        assertEquals(3250L,r.plan()[6].ms)
        assertEquals(6500L,r.plan()[7].ms)
    }
    @Test fun bounds() {
        assertNotNull(lake.copy(step=5.0,scaleAll=true,cycles=60).problem())
        assertNotNull(lake.copy(name=" ").problem())
        assertNotNull(library.first { it.mode==Mode.O2 }.copy(rows=listOf(10,4,10,5)).problem())
    }
    @Test fun proportional() {
        val r=lake.copy(cycles=5,seconds=listOf(3.0,0.0,6.0,0.0),step=.5,ratios=listOf(0.0,1.0,2.0,0.0))
        assertEquals(listOf(5.0,5.0,10.0,0.0),r.values(4))
        assertEquals(80000L,r.plan().sumOf {it.ms})
        assertEquals(15,r.plan().size)
        assertEquals(null,r.problem())
        assertNotNull(r.copy(step=-1.0).problem())
    }
    @Test fun scale() {
        val r=lake.copy(step=2.0,scaleAll=true)
        assertEquals(listOf(8.0,0.0,12.0,0.0),r.values(5))
        assertEquals("3 мин",lake.duration())
    }
    @Test fun fixedHold() {
        val r=lake.copy(seconds=listOf(3.0,2.0,6.0,0.0),step=.5,ratios=listOf(0.0,0.0,2.0,0.0))
        assertEquals(listOf(5.0,2.0,10.0,0.0),r.values(4))
    }
    @Test fun tables(){
        val co=library.first{it.mode==Mode.CO2}
        assertNotNull(co.problem())
        val r=co.copy(rows=listOf(10,4,9,4,8,4))
        assertNull(r.problem())
        assertEquals(39000L,r.plan().sumOf { it.ms })
    }
}
