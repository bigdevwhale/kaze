package app.kaze

import org.junit.Assert.*
import org.junit.Test

class UpdateTest {
    @Test fun uniqueCovers() {
        assertEquals(18,library.size)
        assertEquals(library.size,library.map { it.art }.distinct().size)
        assertTrue(library.all { it.art in coverNames.indices })
        val personal=mutableListOf<Rhythm>()
        repeat(4) {
            val id=freeCover(personal,lake.art)
            assertTrue(id>=18)
            assertTrue(personal.none { it.art==id })
            personal.add(lake.copy(art=id))
        }
        assertNotEquals(lake.art,freeCover(personal,lake.art))
    }
    @Test fun libraryAndTemplates() {
        assertEquals(15,library.count { it.mode==Mode.BREATH })
        assertEquals(library.size, library.map { it.key() }.distinct().size)
        for(r in library) {
            assertEquals(r.table,r.problem()!=null)
            val personal=r.copy(id="original")
            val copy=personal.customCopy()
            assertTrue(copy.id.isEmpty())
            assertEquals(personal.plan(),copy.plan())
            assertNotEquals(personal.name,copy.name)
            assertEquals("original",personal.id)
        }
    }

    @Test fun sidesAndDoubleInhale() {
        val alternate=library.single { it.guide==Guide.ALTERNATE }
        assertEquals(listOf("Левая ноздря","Правая ноздря","Правая ноздря","Левая ноздря"),alternate.plan().take(4).map {it.hint})
        val sigh=library.single { it.guide==Guide.SIGH }
        assertEquals(30000L,sigh.plan().sumOf {it.ms})
        assertEquals(listOf(3000L,1000L,6000L),sigh.plan().take(3).map{it.ms})
        assertEquals(sigh.plan()[0].to,sigh.plan()[1].from,0f)
        assertEquals(3,sigh.resumeIndex(1))
    }

    @Test fun recommendations() {
        for(hour in 0..23) for(goal in Intention.entries+null) {
            val r=recommend(goal,hour,library.map {it.key()}.toSet(),emptyList())
            assertFalse(r.needsWarning())
            assertNull(r.problem())
            if(goal!=null) assertTrue(r.matches(goal))
        }
        val disliked=Entry(1,lake,30000,"Неуютно")
        assertNotEquals(lake,recommend(Intention.CALM,18,setOf(lake.key()),listOf(disliked)))
        assertEquals(lake,recommend(Intention.SLEEP,22,setOf(lake.key()),emptyList()))
    }

    @Test fun progressAndGarden(){
        assertEquals(listOf(0,-1),arrange(listOf(0,-1),1,1,0))
        assertEquals(listOf(0,1),arrange(listOf(0,-1),1,1,1))
        assertEquals(listOf(1,0),arrange(listOf(0,1),1,0,1))
        assertEquals(listOf(-1,1),arrange(listOf(0,1),0,0,1))
    }

    @Test fun resumeAlwaysStartsWithAnInhale(){
        for(r in library.filter {it.mode==Mode.BREATH}) for(i in 0 until r.cycles) {
            val segment=r.plan()[r.resumeIndex(i)]
            assertEquals(i,segment.round)
            assertEquals(0,segment.phase)
        }
    }

    @Test fun searchAliases() {
        for(term in listOf("со2","co2","o2","4-7-8","животом","анулома","вим хоф","квадрат")) {
            assertTrue(term,library.any { it.searchable().contains(term) })
        }
    }
}
