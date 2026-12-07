package br.com.proximaera.boletorush

/** Versioned, standalone RPG progress. The arcade never reads this record. */
internal data class RpgFeiraCheckpoint(
    val state: GameRpgMonth.State = GameRpgMonth.State(),
    val lanes: List<Int> = emptyList()
) {
    fun choose(lane: Int): RpgFeiraCheckpoint {
        require(lane in 0..2)
        if (state.receivedSalary) return this
        val choices = lanes + lane
        val encounters = GameRpgMonth.Feira.weeks[state.completedWeeks]
        return if (choices.size == encounters.size)
            RpgFeiraCheckpoint(GameRpgMonth.settleWeek(state, choices))
        else copy(lanes = choices)
    }

    fun serialize(): String = listOf(
        "1", state.completedWeeks, state.balance, state.cleanWeeks,
        if (state.fanOwned) 1 else 0, lanes.joinToString("")
    ).joinToString("|")

    companion object {
        fun restore(raw: String): RpgFeiraCheckpoint? {
            val parts = raw.split('|')
            if (parts.size != 6 || parts[0] != "1") return null
            val weeks = parts[1].toIntOrNull() ?: return null
            val balance = parts[2].toIntOrNull() ?: return null
            val clean = parts[3].toIntOrNull() ?: return null
            val fan = when (parts[4]) { "0" -> false; "1" -> true; else -> return null }
            val choices = parts[5]
            val total = GameRpgMonth.Feira.weeks.size
            if (weeks !in 0..total || clean !in 0..weeks || balance !in -100_000..100_000 ||
                choices.any { it !in '0'..'2' }) return null
            if (weeks == total) {
                if (choices.isNotEmpty()) return null
            } else if (fan || choices.length >= GameRpgMonth.Feira.weeks[weeks].size) return null
            return RpgFeiraCheckpoint(GameRpgMonth.State(weeks, balance, clean, fan), choices.map { it - '0' })
        }
    }
}
