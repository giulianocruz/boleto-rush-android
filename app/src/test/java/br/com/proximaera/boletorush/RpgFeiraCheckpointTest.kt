package br.com.proximaera.boletorush

import org.junit.Assert.*
import org.junit.Test

class RpgFeiraCheckpointTest {
    private fun reopen(value: RpgFeiraCheckpoint): RpgFeiraCheckpoint =
        requireNotNull(RpgFeiraCheckpoint.restore(value.serialize()))

    @Test fun choiceAndCurrentWeekSurviveReopen() {
        val part = reopen(RpgFeiraCheckpoint().choose(2))
        assertEquals(listOf(2), part.lanes)
        assertEquals(700, part.state.balance)
        val afterWeek = reopen(part.choose(0).choose(1))
        assertEquals(emptyList<Int>(), afterWeek.lanes)
        assertEquals(1, afterWeek.state.completedWeeks)
        assertEquals(775, afterWeek.state.balance)
    }

    @Test fun salaryIsExactlyOnceAcrossClosingAndRepeatedReopens() {
        val beforeBoss = RpgFeiraCheckpoint(GameRpgMonth.State(3, 700, 2))
        val settled = reopen(reopen(beforeBoss.choose(1).choose(0)).choose(0))
        assertEquals(1335, settled.state.balance)
        assertEquals(4, settled.state.completedWeeks)
        assertEquals(settled, reopen(settled).choose(0))
        assertEquals(settled.state.balance, reopen(reopen(settled)).state.balance)
    }

    @Test fun negativeBalanceAndPurchasedFurnitureRoundTrip() {
        assertEquals(-500, reopen(RpgFeiraCheckpoint(GameRpgMonth.State(4, -500, 1))).state.balance)
        val end = RpgFeiraCheckpoint(GameRpgMonth.State(4, 2000, 4))
        val bought = reopen(end.copy(state = GameRpgMonth.buyFan(end.state)))
        assertTrue(bought.state.fanOwned)
        assertEquals(700, bought.state.balance)
    }

    @Test fun rejectInvalidVersionAndImpossiblePositions() {
        listOf("", "2|0|700|0|0|", "1|0|700|0|0|9", "1|0|700|0|0|222",
            "1|4|700|0|0|1", "1|1|700|2|0|", "1|1|700|0|1|", "1|0|9999999|0|0|").forEach {
            assertNull(it, RpgFeiraCheckpoint.restore(it))
        }
    }
}
