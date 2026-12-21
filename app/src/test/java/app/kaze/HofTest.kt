package app.kaze

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class HofTest {
    private val base=library.single{it.mode==Mode.HOF}

    @Test fun guidedPrograms() {
        val expected=listOf(listOf(30,60,90),listOf(60,90,90),listOf(60,90,120,150))
        for((i,holds) in expected.withIndex()) {
            val r=base.withLevel(HofLevel.entries[i])
            assertNull(r.problem())
            assertTrue(r.needsWarning())
            assertEquals(holds.size,r.cycles)
            val plan=r.plan()
            assertEquals(holds,plan.filter{it.phase==3}.map{(it.ms/1000).toInt()})
            for((n,round) in plan.groupBy { it.round }) {
                val count=if(i==2)40 else 30
                assertEquals(count*2+4,round.size)
                assertEquals(if(i==0)114000L else count*3000L,round.take(count*2).sumOf{it.ms})
                repeat(count) { k->
                    assertEquals(listOf(0,2),round.slice(k*2..k*2+1).map{it.phase})
                    assertEquals(listOf(k+1,k+1),round.slice(k*2..k*2+1).map{it.breath})
                }
                assertEquals(listOf(3,0,1,2),round.takeLast(4).map{it.phase})
                assertEquals(listOf(holds[n]*1000L,3000L,15000L,3000L),round.takeLast(4).map{it.ms})
            }
        }
        assertEquals(listOf(585000L,573000L,984000L),HofLevel.entries.take(3).map { base.withLevel(it).plan().timeline().last() })
    }

    @Test fun adjustSingleAndAll() {
        val r=base.updateHof(1){it.copy(breaths=7,exhale=1.35)}.updateHof(null){it.copy(inhale=.75)}
        assertEquals(listOf(30,60,90),r.hof.map{it.retention})
        assertEquals(listOf(30,7,30),r.hof.map{it.breaths})
        val round=r.plan().filter{it.round==1}
        assertEquals(18,round.size)
        assertEquals(750L,round.first().ms)
        assertEquals(1350L,round[1].ms)
        assertEquals(30,base.hof[1].breaths)
        assertNull(r.hofLevel)
        assertEquals(r.hof[1],r.resizeHof(2).resizeHof(4).hof.last())
    }

    @Test fun optionalStagesAndOpenHold() {
        val r=base.resizeHof(1).updateHof(null) {
            it.copy(breaths=1,retention=0,recoveryIn=2.5,recoveryHold=0,recoveryOut=4.5,rest=8)
        }
        assertEquals(listOf(2200L,1600L,2500L,4500L,8000L),r.plan().map{it.ms})
        val open=r.updateHof(0){it.copy(open=true)}
        assertEquals(-1L,open.plan()[2].ms)
        assertEquals(3,open.plan()[2].phase)
        assertEquals(0,open.plan()[3].phase)
        assertEquals("Своя задержка",open.duration())
        assertEquals(18800L,open.plan().timeline().last())
    }

    @Test fun malformedPlansAreRejected() {
        assertNotNull(base.copy(cycles=4).problem())
        assertNotNull(base.resizeHof(13).problem())
        assertNotNull(base.updateHof(0){it.copy(inhale=Double.NaN)}.problem())
        assertNotNull(base.updateHof(1){it.copy(breaths=0)}.problem())
        assertNotNull(base.updateHof(2){it.copy(rest=-1)}.problem())
    }

    @Test fun savedPlansAndOldManualCopies() {
        val copy=base.customCopy().updateHof(1){HofRound(17,1.35,1.1,43,true,2.25,8,2.75,35)}
        assertEquals(copy,JSONObject(copy.encode().toString()).rhythm())
        val old=copy.encode().apply{remove("hof")}.rhythm()
        assertTrue(old.manual)
        assertEquals(9,old.plan().size)
        assertTrue(old.plan().all{it.ms<0})
        assertEquals(copy.hof[0],old.withLevel(HofLevel.SLOW).hof[0])
    }
}
