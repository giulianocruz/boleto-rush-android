package br.com.proximaera.boletorush

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
internal fun RpgFeiraPreview(foreground: Boolean, dedicated: Boolean, onExit: () -> Unit) {
    val context = LocalContext.current
    val storage = remember(context.applicationContext) { RpgFeiraStorage(context.filesDir) }
    val scope = rememberCoroutineScope()
    var record by remember(storage) { mutableStateOf<RpgFeiraCheckpoint?>(null) }
    var error by remember(storage) { mutableStateOf<String?>(null) }
    var writing by remember { mutableStateOf(false) }
    var lastEffect by remember { mutableStateOf("") }
    val settings = remember(context.applicationContext) {
        context.getSharedPreferences("rpg_feira_options", android.content.Context.MODE_PRIVATE)
    }
    var realTime by remember { mutableStateOf(dedicated && settings.getBoolean("real_time", true)) }
    var home by remember { mutableStateOf(dedicated) }
    var options by remember { mutableStateOf(false) }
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

    BackHandler(enabled = dedicated && (options || !home)) {
        if (!writing) {
            if (options) options = false else home = true
        }
    }
    if (dedicated && home) {
        Column(
            Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp), horizontalAlignment = Alignment.Start
        ) {
            Spacer(Modifier.height(34.dp))
            Text("BOLETO RUSH", color = Paper, fontSize = 38.sp, fontWeight = FontWeight.Black)
            Text("ATÉ O FIM DO MÊS", color = Amber, fontWeight = FontWeight.Bold)
            if (options) {
                Text("OPÇÕES", color = Paper, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                RpgAction(if (realTime) "ATIVAR MODO SEM TEMPO" else "ATIVAR CORRIDA EM TEMPO REAL") {
                    realTime = !realTime
                    settings.edit().putBoolean("real_time", realTime).apply()
                }
                Text("Na corrida, toque ou arraste para trocar de faixa.", color = Paper)
                TextButton(onClick = { options = false }) { Text("Voltar", color = Paper) }
            } else {
                val hasProgress = (state?.completedWeeks ?: 0) > 0 || picked.isNotEmpty()
                if (state != null) Text(
                    when {
                        state.receivedSalary -> "Feira Noturna • Fechamento"
                        hasProgress -> "Feira Noturna • Semana ${state.completedWeeks + 1}/4"
                        else -> "Feira Noturna"
                    },
                    color = Paper
                )
                error?.let { Text(it, color = Paper) }
                Button(
                    onClick = { home = false },
                    enabled = current != null,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Ink)
                ) { Text(if (hasProgress) "CONTINUAR" else "COMEÇAR", fontWeight = FontWeight.Black) }
                TextButton(onClick = { options = true }) { Text("Opções", color = Paper) }
            }
        }
        return
    }

    Column(
        Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(12.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            error?.let { Text(it, color = CoralStamp) }
            if (current == null || state == null) {
                if (error == null) Text("Carregando partida…", color = Ink)
            } else if (encounters != null) {
                val encounter = encounters[picked.size]
                Text("SEMANA ${state.completedWeeks + 1}/4", color = Turquoise, fontWeight = FontWeight.Black)
                Text(GameRpgMonth.cash(runningBalance), color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Black)
                if (!realTime) Text(encounter.title, color = Ink, fontWeight = FontWeight.Bold)
                if (!realTime && lastEffect.isNotBlank()) Text(lastEffect, color = Ink)
                if (!dedicated) RpgAction(if (realTime) "VOLTAR À ESCOLHA SEM TEMPO" else "TESTAR CORRIDA EM TEMPO REAL", !writing) { realTime = !realTime }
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
                if (state.fanOwned) Text("Casa: ventilador novo", color = Ink)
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
        TextButton(onClick = { if (dedicated) home = true else onExit() }, enabled = !writing) { Text("Menu", color = Paper) }
    }
}

@Composable
private fun RpgAction(title: String, enabled: Boolean = true, click: () -> Unit) {
    Button(onClick = click, enabled = enabled, modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Turquoise)) {
        Text(title, fontWeight = FontWeight.Bold)
    }
}
