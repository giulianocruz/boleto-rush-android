package br.com.proximaera.boletorush

import org.junit.Assert.*
import org.junit.Test

class GameRpgMonthTest {
    private val allRight = listOf(2, 2, 2)

    @Test fun salaryArrivesOnlyOnFourthWeekEvenAfterHeavyHit() {
        val state = GameRpgMonth.State(completedWeeks = 3, balance = 700)
        val end = GameRpgMonth.settleWeek(state, listOf(1, 0, 0))
        assertTrue(end.receivedSalary)
        assertEquals(1335, end.balance)
        assertEquals(0, end.cleanWeeks)
        assertThrows(IllegalArgumentException::class.java) { GameRpgMonth.settleWeek(end, allRight) }
    }

    @Test fun earlierWeeksDoNotPaySalaryAndPositiveReceiptAllowsVoluntaryPurchase() {
        val start = GameRpgMonth.State()
        val first = GameRpgMonth.settleWeek(start, listOf(2, 0, 1))
        assertFalse(first.receivedSalary)
        assertEquals(775, first.balance)
        assertEquals(1, first.cleanWeeks)
        assertEquals(first, GameRpgMonth.buyFan(first))
        val paid = first.copy(completedWeeks = 4, balance = 1800)
        val bought = GameRpgMonth.buyFan(paid)
        assertTrue(bought.fanOwned)
        assertEquals(500, bought.balance)
        assertEquals(bought, GameRpgMonth.buyFan(bought))
        assertEquals(1150, GameRpgMonth.sellFan(bought).balance)
    }

    @Test fun debtNeverAutoSellsFurnitureOrErasesCareerProgress() {
        val before = GameRpgMonth.State(3, 0, 2, true)
        val closed = GameRpgMonth.settleWeek(before, listOf(0, 1, 1))
        assertEquals(-500, closed.balance)
        assertTrue(closed.fanOwned)
        assertEquals(2, closed.cleanWeeks)
        assertEquals("−R\$ 5,00", GameRpgMonth.cash(closed.balance))
        assertEquals("R\$ 0,05", GameRpgMonth.cash(5))
    }
}
