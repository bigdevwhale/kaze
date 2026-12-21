package app.kaze

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class ExperienceTest {
    @Test fun personalSoundsAreOptional() {
        val original=Mix(2,3,14,85,2,20,true)
        assertEquals(original,Mix.read(original.encode()))
        assertEquals(Mix(),Mix.read(null))
        assertEquals(Mix(),Mix.read("incomplete"))
        assertTrue(original.audible)
        assertFalse(original.copy(natureLevel=0,musicLevel=0).audible)
        assertEquals(20,original.art(lake))
        assertFalse(original.print(true))
        assertTrue(Mix().print(true))
    }
    @Test fun rampOnlyReplacesVaryingColumn() {
        val rows=listOf(5,6,5,6,5,6)
        for(mode in listOf(Mode.CO2,Mode.O2)) {
            val table=library.single{it.mode==mode}.copy(rows=rows)
            assertEquals(if(mode==Mode.CO2) listOf(8,6,6,6,4,6) else listOf(5,8,5,6,5,4),
                table.tableRamp(8,-2)!!.rows)
            assertNull(table.tableRamp(6,-3))
            assertNull(table.tableRamp(297,2))
            assertNull(table.tableRamp(0,0))
        }
    }
    @Test fun visualCycleMatchesSession() {
        val r=lake.copy(cycles=12,seconds=listOf(4.0,4.0,4.0,4.0),step=.5).withRatio(2,2.0)
        assertEquals(listOf(9.5,4.0,19.0,4.0),r.values(11))
        assertEquals(339000L,r.plan().timeline().last())
        assertEquals(4.0,r.withRatio(2,0.0).values(11)[2],0.0)
        val scaled=r.copy(scaleAll=true)
        assertEquals(25.5,scaled.values(11).sum(),.00001)
        assertEquals(scaled.values(11)[0]*2,scaled.values(11)[2],.00001)
        assertEquals(r,scaled.copy(scaleAll=false))
    }
    @Test fun calendarStartsMondayAndCoversLeapDay() {
        val cells=monthCells(YearMonth.of(2024,2))
        assertEquals(3,cells.indexOfFirst {it!=null})
        assertEquals(29,cells.filterNotNull().size)
        assertEquals(0,cells.size%7)
        assertEquals(42,monthCells(YearMonth.of(2026,3)).size)
    }
    @Test fun dailyTotalsUseLocalTime() {
        val instant=Instant.parse("2026-12-31T23:50:00Z").toEpochMilli()
        val days=listOf(Entry(instant,lake,16000),Entry(instant+1,lake,20000),Entry(instant-86400000L,lake,7000))
            .daysEnding(LocalDate.of(2027,1,1),7,ZoneId.of("Europe/Moscow"))
        assertEquals(7,days.size)
        assertEquals(36000L,days.last().total)
        assertEquals(7000L,days[5].total)
        assertTrue(days.first().entries.isEmpty())
    }
    @Test fun seasonalEventsUseLocalCalendar() {
        assertEquals(Season.entries.toSet(),(1..12).map(::seasonFor).toSet())
        assertEquals(Season.WINTER,seasonFor(12))
        assertEquals(Season.SPRING,seasonFor(3))
        assertEquals(Light.NIGHT,lighting(23))
        assertEquals(Light.DAWN,lighting(5))
        assertEquals(Light.DAY,lighting(9))
        assertEquals(Light.SUNSET,lighting(20))
    }
}
