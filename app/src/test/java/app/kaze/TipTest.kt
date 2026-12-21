package app.kaze

import org.junit.Assert.*
import org.junit.Test

class TipTest {
    @Test fun firstEntryIsLocalToEachTopic() {
        var seen=emptySet<String>()
        var writes=0
        val book=TipBook(seen,true){keys,_->seen=keys;writes++}
        for(tip in Tip.entries){
            assertTrue(book.available(tip))
            book.shown(tip)
            book.shown(tip)
            assertFalse(book.available(tip))
        }
        assertEquals(Tip.entries.size,writes)
        val nextLaunch=TipBook(seen,true){_,_->}
        assertFalse(Tip.entries.any(nextLaunch::available))
    }
    @Test fun turningTipsOffPreservesHistoryAndResetEnablesAll() {
        var seen=emptySet<String>()
        var enabled=true
        fun open()=TipBook(seen,enabled){ids,on->seen=ids;enabled=on}
        val book=open()
        book.shown(Tip.HOME)
        book.enable(false)
        book.shown(Tip.GARDEN)
        assertFalse(open().available(Tip.EDITOR))
        val next=open()
        next.enable(true)
        assertTrue(next.available(Tip.GARDEN))
        assertFalse(next.available(Tip.HOME))
        next.reset()
        assertTrue(Tip.entries.all(open()::available))
    }
    @Test fun tipsHaveDistinctMessages() {
        assertTrue(Tip.entries.all {it.message.isNotBlank()})
        assertEquals(Tip.entries.size,Tip.entries.map {it.message}.distinct().size)
    }
}
