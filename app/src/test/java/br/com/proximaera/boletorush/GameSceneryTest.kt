package br.com.proximaera.boletorush

import org.junit.Assert.assertEquals
import org.junit.Test

class GameSceneryTest {
    @Test fun existingAndInvalidPreferencesKeepTheOriginalScenery() {
        assertEquals(GameScenery.CENTRO, GameScenery.fromId(null))
        assertEquals(GameScenery.CENTRO, GameScenery.fromId("invalid"))
    }

    @Test fun sceneryCyclesThroughBothNewOptionsAndPersistsStableIds() {
        val centro = GameScenery.CENTRO
        val orla = centro.next()
        val feira = orla.next()
        assertEquals("orla", orla.id)
        assertEquals("feira-noturna", feira.id)
        assertEquals(orla, GameScenery.fromId(orla.id))
        assertEquals(feira, GameScenery.fromId(feira.id))
        assertEquals(centro, feira.next())
    }
}
