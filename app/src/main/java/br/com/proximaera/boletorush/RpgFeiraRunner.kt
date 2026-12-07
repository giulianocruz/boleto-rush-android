package br.com.proximaera.boletorush

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Same full-width tap/drag model as the arcade, snapped to three RPG lanes. */
internal object RpgFeiraGate {
    const val NormalMs = 3600L
    const val BossMs = 4800L
    fun laneAt(xFraction: Float): Int = (xFraction.coerceIn(0f, 1f) * 3).toInt().coerceAtMost(2)
    fun advance(elapsed: Long, delta: Long, duration: Long): Long =
        (elapsed + delta.coerceIn(0L, 100L)).coerceAtMost(duration)
}

@Composable
internal fun RpgFeiraRunner(
    checkpoint: RpgFeiraCheckpoint,
    encounter: GameRpgMonth.Encounter,
    foreground: Boolean,
    writing: Boolean,
    onResolve: (Int) -> Unit
) {
    val boss = checkpoint.state.completedWeeks == 3
    val duration = if (boss) RpgFeiraGate.BossMs else RpgFeiraGate.NormalMs
    var lane by remember(checkpoint) { mutableIntStateOf(1) }
    var elapsed by remember(checkpoint) { mutableLongStateOf(0L) }
    var paused by remember { mutableStateOf(false) }
    var resolved by remember(checkpoint) { mutableStateOf(false) }
    val resolve by rememberUpdatedState(onResolve)
    val ready = foreground && !paused && !writing && !resolved

    LaunchedEffect(checkpoint, ready) {
        if (!ready) return@LaunchedEffect
        var mark = withFrameNanos { it }
        while (elapsed < duration) {
            withFrameNanos { now ->
                elapsed = RpgFeiraGate.advance(elapsed, (now - mark) / 1_000_000, duration)
                mark = now
            }
        }
        resolved = true
        resolve(lane)
    }

    val safe = Color(0xFF5CE2B1)
    val charge = Color(0xFFFF836E)
    val roadway = Color(0xFF142631)
    val amber = Color(0xFFFFC548)
    val distance = elapsed.toFloat() / duration
    if (boss) Text("CHEFÃO DA FEIRA • CUIDADO COM AS FAIXAS VERMELHAS", color = Color(0xFF8B271F), fontWeight = FontWeight.Bold)
    Text("Toque ou arraste para trocar de faixa. A travessia confirma a faixa ao chegar.", color = roadway)
    Canvas(
        Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(10.dp))
            .background(roadway)
            .pointerInput(ready) {
                if (ready) detectTapGestures { lane = RpgFeiraGate.laneAt(it.x / size.width) }
            }.pointerInput(ready) {
                if (ready) detectHorizontalDragGestures(
                    onDragStart = { lane = RpgFeiraGate.laneAt(it.x / size.width) },
                    onHorizontalDrag = { change, _ ->
                        lane = RpgFeiraGate.laneAt(change.position.x / size.width)
                        change.consume()
                    }
                )
            }
    ) {
        val band = size.width / 3f
        val lineY = size.height * .79f
        val y = size.height * .10f + (lineY - size.height * .10f) * distance
        drawRect(Color(0xFF254454), Offset(lane * band, 0f), Size(band, size.height))
        for (i in 1..2) drawLine(Color(0xFF8DA6B0), Offset(i * band, 0f), Offset(i * band, size.height), 2.dp.toPx())
        drawLine(amber, Offset(0f, lineY), Offset(size.width, lineY), 3.dp.toPx())
        encounter.centsByLane.forEachIndexed { i, cents ->
            drawRoundRect(
                if (cents < 0) charge else safe,
                Offset(i * band + band * .13f, y - 8.dp.toPx()),
                Size(band * .74f, 16.dp.toPx()),
                CornerRadius(4.dp.toPx())
            )
        }
        drawCircle(amber, 11.dp.toPx(), Offset((lane + .5f) * band, lineY + 22.dp.toPx()))
    }
    Text("Faixa atual: " + listOf("Esquerda", "Centro", "Direita")[lane], color = roadway, fontWeight = FontWeight.Bold)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("Esq.", "Centro", "Dir.").forEachIndexed { index, label ->
            val value = encounter.centsByLane[index]
            OutlinedButton(onClick = { lane = index }, enabled = ready,
                modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) {
                Column {
                    Text(label, color = roadway, fontWeight = FontWeight.Bold)
                    Text(GameRpgMonth.cash(value), color = if (value < 0) Color(0xFF8B271F) else Color(0xFF09695F))
                }
            }
        }
    }
    if (resolved) {
        Button(onClick = { resolve(lane) }, enabled = !writing, modifier = Modifier.fillMaxWidth()) {
            Text(if (writing) "SALVANDO TRAVESSIA…" else "TENTAR SALVAR TRAVESSIA")
        }
    } else {
        OutlinedButton(onClick = { paused = !paused }, enabled = foreground, modifier = Modifier.fillMaxWidth()) {
            Text(if (paused) "RETOMAR CORRIDA" else "PAUSAR CORRIDA", color = roadway)
        }
    }
}
