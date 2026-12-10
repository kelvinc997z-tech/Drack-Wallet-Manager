package com.example.moneymanager

import com.example.ui.screens.CoupleDest
import com.example.ui.screens.CoupleNavState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Back di Ruang Pasangan harus mundur di dalam ruang, bukan langsung ke ruang pribadi. */
class CoupleNavBackTest {
    private fun go(n: CoupleNavState, d: CoupleDest, money: Int = n.moneySub, plan: Int = n.planSub) {
        n.dest = d; n.moneySub = money; n.planSub = plan; n.record()
    }

    @Test fun backWalksThroughPreviousScreens() {
        val n = CoupleNavState()
        go(n, CoupleDest.MONEY)
        go(n, CoupleDest.TALK)
        assertTrue(n.back()); assertEquals(CoupleDest.MONEY, n.dest)
        assertTrue(n.back()); assertEquals(CoupleDest.HOME, n.dest)
        assertFalse(n.back()) // dari Beranda pasangan: keluar ruang
    }

    @Test fun subScreenBacksToItsParent() {
        val n = CoupleNavState()
        go(n, CoupleDest.MONEY, money = 0)
        go(n, CoupleDest.MONEY, money = 1)
        assertTrue(n.back()); assertEquals(0, n.moneySub); assertEquals(CoupleDest.MONEY, n.dest)
    }

    @Test fun homeLeavesImmediately() {
        assertFalse(CoupleNavState().back())
    }

    @Test fun staleDestWithoutHistoryGoesHomeFirst() {
        val n = CoupleNavState()
        n.dest = CoupleDest.PLAN // posisi sisa dari kunjungan sebelumnya, tanpa riwayat
        assertTrue(n.canGoBack())
        assertTrue(n.back()); assertEquals(CoupleDest.HOME, n.dest)
        assertFalse(n.back())
    }
}
