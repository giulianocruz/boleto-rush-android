package br.com.proximaera.boletorush

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101F29)
private val Paper = Color(0xFFFFEAC6)
private val Amber = Color(0xFFFFC548)
private val Turquoise = Color(0xFF09695F)
private val CoralStamp = Color(0xFF9B322C)

@Composable
internal fun RpgFeiraPreview(onExit: () -> Unit) {
    // This prototype intentionally writes nothing to the arcade save.
    var weeks by rememberSaveable { mutableIntStateOf(0) }
    var balance by rememberSaveable { mutableIntStateOf(700) }
    var cleanWeeks by rememberSaveable { mutableIntStateOf(0) }
    var fan by rememberSaveable { mutableStateOf(false) }
    var firstChoice by rememberSaveable { mutableIntStateOf(-1) }
    var secondChoice by rememberSaveable { mutableIntStateOf(-1) }
    var lastEffect by rememberSaveable { mutableStateOf("") }
    val state = GameRpgMonth.State(weeks, balance, cleanWeeks, fan)
    val picked = listOf(firstChoice, secondChoice).filter { it >= 0 }
    val encounters = GameRpgMonth.Feira.weeks.getOrNull(weeks)
    val runningBalance = if (encounters == null) balance else
        balance + picked.mapIndexed { index, lane -> encounters[index].centsByLane[lane] }.sum()

    fun change(next: GameRpgMonth.State) {
        weeks = next.completedWeeks
        balance = next.balance
        cleanWeeks = next.cleanWeeks
        fan = next.fanOwned
    }

    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("BOLETO RUSH", color = Amber, fontSize = 34.sp, fontWeight = FontWeight.Black)
        Text("ATÉ O FIM DO MÊS • PRÉVIA", color = Paper, fontWeight = FontWeight.Bold)
        Column(
            Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(12.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (encounters != null) {
                val encounter = encounters[picked.size]
                Text("FEIRA NOTURNA • SEMANA ${weeks + 1}/4", color = Turquoise, fontWeight = FontWeight.Black)
                Text(GameRpgMonth.cash(runningBalance), color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text(encounter.title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                if (lastEffect.isNotBlank()) Text(lastEffect, color = Ink)
                Text("Escolha uma faixa", color = Ink)
                encounter.centsByLane.forEachIndexed { lane, cents ->
                    val label = listOf("Esquerda", "Centro", "Direita")[lane]
                    val effect = if (cents > 0) "+${GameRpgMonth.cash(cents)}" else GameRpgMonth.cash(cents)
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = if (cents < 0) CoralStamp else Turquoise),
                        onClick = {
                            lastEffect = "$label: $effect"
                            when (picked.size) {
                                0 -> firstChoice = lane
                                1 -> secondChoice = lane
                                else -> {
                                    change(GameRpgMonth.settleWeek(state, picked + lane))
                                    firstChoice = -1
                                    secondChoice = -1
                                }
                            }
                        }
                    ) { Text("$label • $effect") }
                }
            } else {
                Text("FECHAMENTO", color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Black)
                Text("SALÁRIO CAIU! +${GameRpgMonth.cash(GameRpgMonth.Salary)}", color = Turquoise, fontWeight = FontWeight.Black)
                Text("Saldo: ${GameRpgMonth.cash(balance)}", color = Ink, fontSize = 22.sp)
                Text("Carreira: $cleanWeeks/4 semanas sem cobranças", color = Ink)
                Text(if (fan) "Casa: ventilador novo" else "Casa: ventilador antigo", color = Ink)
                if (balance < 0) Text("Dívida registrada. Nenhum bem foi tirado.", color = CoralStamp)
                if (fan) RpgAction("VENDER POR ${GameRpgMonth.cash(GameRpgMonth.FanResale)}") { change(GameRpgMonth.sellFan(state)) }
                else RpgAction("MELHORAR A CASA • ${GameRpgMonth.cash(GameRpgMonth.FanPrice)}", balance >= GameRpgMonth.FanPrice) {
                    change(GameRpgMonth.buyFan(state))
                }
                RpgAction("RECOMEÇAR PRÉVIA") {
                    change(GameRpgMonth.State())
                    lastEffect = ""
                }
            }
        }
        RpgAction("VOLTAR AO MENU", click = onExit)
    }
}

@Composable
private fun RpgAction(title: String, enabled: Boolean = true, click: () -> Unit) {
    Button(onClick = click, enabled = enabled, modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Turquoise)) {
        Text(title, fontWeight = FontWeight.Bold)
    }
}
