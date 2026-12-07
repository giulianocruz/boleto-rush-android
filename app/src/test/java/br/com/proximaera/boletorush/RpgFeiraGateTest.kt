package br.com.proximaera.boletorush

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RpgFeiraGateTest {
    @Test fun touchPositionSnapsToThreeLanesAndClampsEdges() {
        assertEquals(0, RpgFeiraGate.laneAt(-1f))
        assertEquals(0, RpgFeiraGate.laneAt(.15f))
        assertEquals(1, RpgFeiraGate.laneAt(.5f))
        assertEquals(2, RpgFeiraGate.laneAt(.85f))
        assertEquals(2, RpgFeiraGate.laneAt(1.3f))
    }

    @Test fun onlyActiveFrameTimeCountsAndArrivalCannotOvershoot() {
        val duration = RpgFeiraGate.NormalMs
        assertEquals(500L, RpgFeiraGate.advance(500, -10, duration))
        assertEquals(600L, RpgFeiraGate.advance(500, 3_000, duration))
        assertEquals(duration, RpgFeiraGate.advance(duration - 20, 100, duration))
        assertEquals(duration, RpgFeiraGate.advance(duration, 100, duration))
        assertTrue(RpgFeiraGate.BossMs > duration)
    }
}
