package br.com.proximaera.boletorush

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** Visual-only selection. Stable preference keys never depend on enum order. */
internal enum class GameScenery(val id: String, val title: String) {
    CENTRO("centro", "CENTRO"),
    ORLA("orla", "ORLA"),
    FEIRA_NOTURNA("feira-noturna", "FEIRA NOTURNA");

    fun next() = when (this) {
        CENTRO -> ORLA
        ORLA -> FEIRA_NOTURNA
        FEIRA_NOTURNA -> CENTRO
    }

    companion object {
        const val PreferenceKey = "scenery_id_v1"
        fun fromId(id: String?): GameScenery = entries.firstOrNull { it.id == id } ?: CENTRO
    }
}

private val WaterfrontSky = listOf(Color(0xFF123A55), Color(0xFF175267), Color(0xFF092136))
private val MarketSky = listOf(Color(0xFF281D42), Color(0xFF43334D), Color(0xFF171626))

/** Desaturated background; no world geometry, spawns, lanes, or hitboxes change. */
internal fun DrawScope.drawAlternateScenery(scene: GameScenery) {
    val w = size.width
    val h = size.height
    fun band(top: Float, height: Float, color: Color) = drawRect(color,Offset(0f,h*top),Size(w,h*height))
    when (scene) {
        GameScenery.CENTRO -> Unit  // drawn by the existing city/chapter painter
        GameScenery.ORLA -> {
            drawRect(Brush.verticalGradient(WaterfrontSky))
            drawCircle(Color(0xFFB8C9B8).copy(alpha=.43f),w*.072f,Offset(w*.77f,h*.34f))
            band(.53f,.28f,Color(0xFF124360))
            for (line in 0..7) {
                val x = w*(.15f+(line*17%29)/40f)
                val y = h*(.555f+line*.028f)
                drawLine(Color(0xFF61949C).copy(alpha=.27f),Offset(x,y),Offset(x+w*.19f,y),w*.002f)
            }
            band(.75f,.25f,Color(0xFF253544))
            band(.75f,.016f,Color(0xFF537B82).copy(alpha=.42f))
            for (x in listOf(w*.11f,w*.89f)) {
                val leaf = Color(0xFF4A7976).copy(alpha=.65f)
                val trunk = Color(0xFF48596A)
                val top = Offset(x,h*.565f)
                drawLine(trunk, Offset(x+w*.027f,h*.78f), top, w*.012f)
                for (tip in listOf(-.10f,-.073f,-.037f,.032f,.065f,.095f)) {
                    drawLine(leaf,top,Offset(x+w*tip,h*(.56f+absLeaf(tip)*.23f)),w*.007f)
                }
            }
        }
        GameScenery.FEIRA_NOTURNA -> {
            drawRect(Brush.verticalGradient(MarketSky))
            val string = Color(0xFF74738B).copy(alpha=.45f)
            drawLine(string,Offset(0f,h*.455f),Offset(w*.5f,h*.5f),w*.003f)
            drawLine(string,Offset(w*.5f,h*.5f),Offset(w,h*.455f),w*.003f)
            val light = Color(0xFFC9A070)
            for (i in 0..10) {
                val x = w*(.05f+i*.09f)
                val y = h*(.465f+.04f*(1f-absLeaf(x/w-.5f)*2))
                drawCircle(light.copy(alpha=.14f),w*.021f,Offset(x,y))
                drawCircle(light.copy(alpha=.65f),w*.007f,Offset(x,y))
            }
            band(.78f,.22f,Color(0xFF292333))
            for ((x,awning) in listOf(.09f to Color(0xFF77546E),.65f to Color(0xFF665A81))) {
                val left = w*x
                val top = h*.615f
                val width = w*.25f
                val roof = Path().apply {
                    moveTo(left,top+h*.07f)
                    lineTo(left+w*.028f,top)
                    lineTo(left+width-w*.028f,top)
                    lineTo(left+width,top+h*.07f)
                    close()
                }
                drawPath(roof,awning)
                drawRoundRect(Color(0xFF4E405C),Offset(left+w*.016f,top+h*.07f),
                    Size(width-w*.032f,h*.13f),CornerRadius(w*.014f))
                for (i in 1..4) {
                    val sx = left+width*i/5f
                    drawLine(awning.copy(alpha=.8f),Offset(sx,top+h*.082f),Offset(sx,top+h*.165f),w*.006f)
                }
            }
        }
    }
}

private fun absLeaf(value: Float) = if (value < 0f) -value else value
