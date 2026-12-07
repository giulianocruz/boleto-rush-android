package br.com.proximaera.boletorush

import kotlin.math.abs

/** Offline campaign rules; never reads the arcade wallet, calendar, or ad state. */
internal object GameRpgMonth {
    const val Salary = 1800
    const val FanPrice = 1300
    const val FanResale = 650

    data class Scene(val name: String, val weeks: List<List<Encounter>>)
    data class Encounter(val title: String, val centsByLane: List<Int>) {
        init {
            require(centsByLane.size == 3)
            require(centsByLane.any { it >= 0 })
        }
    }

    data class State(
        val completedWeeks: Int = 0,
        val balance: Int = 700,
        val cleanWeeks: Int = 0,
        val fanOwned: Boolean = false
    ) {
        val receivedSalary: Boolean get() = completedWeeks == 4
    }

    val Feira = Scene("Feira Noturna", listOf(
        listOf(
            Encounter("Primeiras moedas", listOf(5, 10, 25)),
            Encounter("Troco do pastel", listOf(25, 10, 5)),
            Encounter("Corredor das barracas", listOf(10, 25, 5))
        ),
        listOf(
            Encounter("Conta da luz", listOf(10, -200, 25)),
            Encounter("A rota longa", listOf(25, 0, -300)),
            Encounter("Taxa da maquininha", listOf(-200, 25, 5))
        ),
        listOf(
            Encounter("O cardápio mudou", listOf(-300, 25, 0)),
            Encounter("Horário de pico", listOf(10, -450, 25)),
            Encounter("Reajuste surpresa", listOf(25, 10, -400))
        ),
        listOf(
            Encounter("Chefão: Taxa Extra", listOf(-500, 10, 25)),
            Encounter("Chefão: Cobrança Dobrada", listOf(25, -600, 5)),
            Encounter("Chefão: Boleto de R\$ 12", listOf(-1200, -1200, 25))
        )
    ))

    fun settleWeek(state: State, lanes: List<Int>): State {
        require(!state.receivedSalary && state.completedWeeks in Feira.weeks.indices)
        val encounters = Feira.weeks[state.completedWeeks]
        require(lanes.size == encounters.size && lanes.all { it in 0..2 })
        val outcomes = encounters.zip(lanes) { encounter, lane -> encounter.centsByLane[lane] }
        val weeks = state.completedWeeks + 1
        return state.copy(
            completedWeeks = weeks,
            cleanWeeks = state.cleanWeeks + if (outcomes.none { it < 0 }) 1 else 0,
            balance = state.balance + outcomes.sum() + if (weeks == Feira.weeks.size) Salary else 0
        )
    }

    fun buyFan(state: State): State =
        if (state.receivedSalary && !state.fanOwned && state.balance >= FanPrice)
            state.copy(balance = state.balance - FanPrice, fanOwned = true) else state

    fun sellFan(state: State): State =
        if (state.receivedSalary && state.fanOwned)
            state.copy(balance = state.balance + FanResale, fanOwned = false) else state

    fun cash(cents: Int): String {
        val absolute = abs(cents.toLong())
        return (if (cents < 0) "−" else "") + "R\$ " +
            "${absolute / 100},${(absolute % 100).toString().padStart(2, '0')}"
    }
}
