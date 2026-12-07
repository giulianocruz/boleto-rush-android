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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF101F29)
private val Paper = Color(0xFFFFEAC6)
private val Amber = Color(0xFFFFC548)
private val Turquoise = Color(0xFF09695F)
private val CoralStamp = Color(0xFF9B322C)

@Composable
internal fun RpgFeiraPreview(foreground: Boolean, onExit: () -> Unit) {
    val context = LocalContext.current
    val storage = remember(context.applicationContext) { RpgFeiraStorage(context.filesDir) }
    val scope = rememberCoroutineScope()
    var record by remember(storage) { mutableStateOf<RpgFeiraCheckpoint?>(null) }
    var error by remember(storage) { mutableStateOf<String?>(null) }
    var writing by remember { mutableStateOf(false) }
    var lastEffect by remember { mutableStateOf("") }
    var realTime by remember { mutableStateOf(false) }
    LaunchedEffect(storage) {
        try {
            record = withContext(Dispatchers.IO) { storage.read() }
        } catch (_: IOException) {
            error = "Não consegui ler o progresso. Sua partida não foi apagada."
        }
    }
    val current = record
    val state = current?.state
    val picked = current?.lanes.orEmpty()
    val encounters = state?.let { GameRpgMonth.Feira.weeks.getOrNull(it.completedWeeks) }
    val runningBalance = (state?.balance ?: 0) + if (encounters == null) 0 else
        picked.mapIndexed { index, lane -> encounters[index].centsByLane[lane] }.sum()

    fun change(expected: RpgFeiraCheckpoint, next: RpgFeiraCheckpoint, effect: String = "") {
        if (writing || record != expected || next == expected) return
        writing = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { storage.write(next) }
                record = next
                lastEffect = effect
                error = null
            } catch (_: IOException) {
                error = "Não consegui salvar. Tente novamente antes de sair."
            } finally {
                writing = false
            }
        }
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
            error?.let { Text(it, color = CoralStamp) }
            if (current == null || state == null) {
                if (error == null) Text("Carregando partida…", color = Ink)
            } else if (encounters != null) {
                val encounter = encounters[picked.size]
                Text("FEIRA NOTURNA • SEMANA ${state.completedWeeks + 1}/4", color = Turquoise, fontWeight = FontWeight.Black)
                Text(GameRpgMonth.cash(runningBalance), color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text(encounter.title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                if (lastEffect.isNotBlank()) Text(lastEffect, color = Ink)
                RpgAction(if (realTime) "VOLTAR À ESCOLHA SEM TEMPO" else "TESTAR CORRIDA EM TEMPO REAL", !writing) { realTime = !realTime }
                if (realTime) {
                    RpgFeiraRunner(current, encounter, foreground, writing) { lane ->
                        val label = listOf("Esquerda", "Centro", "Direita")[lane]
                        change(current, current.choose(lane), "$label: ${GameRpgMonth.cash(encounter.centsByLane[lane])}")
                    }
                } else {
                Text("Escolha uma faixa", color = Ink)
                encounter.centsByLane.forEachIndexed { lane, cents ->
                    val label = listOf("Esquerda", "Centro", "Direita")[lane]
                    val effect = if (cents > 0) "+${GameRpgMonth.cash(cents)}" else GameRpgMonth.cash(cents)
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = if (cents < 0) CoralStamp else Turquoise),
                        enabled = !writing,
                        onClick = { change(current, current.choose(lane), "$label: $effect") }
                    ) { Text("$label • $effect") }
                }
                }
            } else {
                Text("FECHAMENTO", color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Black)
                Text("SALÁRIO CAIU! +${GameRpgMonth.cash(GameRpgMonth.Salary)}", color = Turquoise, fontWeight = FontWeight.Black)
                Text("Saldo: ${GameRpgMonth.cash(state.balance)}", color = Ink, fontSize = 22.sp)
                Text("Carreira: ${state.cleanWeeks}/4 semanas sem cobranças", color = Ink)
                Text(if (state.fanOwned) "Casa: ventilador novo" else "Casa: ventilador antigo", color = Ink)
                if (state.balance < 0) Text("Dívida registrada. Nenhum bem foi tirado.", color = CoralStamp)
                if (state.fanOwned) RpgAction("VENDER POR ${GameRpgMonth.cash(GameRpgMonth.FanResale)}", !writing) { change(current, current.copy(state = GameRpgMonth.sellFan(state))) }
                else RpgAction("MELHORAR A CASA • ${GameRpgMonth.cash(GameRpgMonth.FanPrice)}", !writing && state.balance >= GameRpgMonth.FanPrice) {
                    change(current, current.copy(state = GameRpgMonth.buyFan(state)))
                }
                RpgAction("RECOMEÇAR PRÉVIA", !writing) {
                    change(current, RpgFeiraCheckpoint())
                }
            }
        }
        RpgAction("VOLTAR AO MENU", !writing, click = onExit)
    }
}

@Composable
private fun RpgAction(title: String, enabled: Boolean = true, click: () -> Unit) {
    Button(onClick = click, enabled = enabled, modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Turquoise)) {
        Text(title, fontWeight = FontWeight.Bold)
    }
}
