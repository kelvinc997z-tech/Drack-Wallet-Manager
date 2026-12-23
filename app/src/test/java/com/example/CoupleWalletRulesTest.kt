package com.example

import com.example.data.model.CoupleWallet
import com.example.data.model.canDeleteWallet
import com.example.data.model.defaultExpenseWallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoupleWalletRulesTest {
    private fun w(id: String, archived: Boolean = false) = CoupleWallet(id = id, name = id, icon = "", order = 0, archived = archived)

    @Test fun expenseGoesToFirstActiveWallet() {
        assertEquals("b", defaultExpenseWallet(listOf(w("a", true), w("b"), w("c")))?.id)
    }

    @Test fun expenseFallsBackWhenEverythingArchivedAndHandlesEmpty() {
        assertEquals("a", defaultExpenseWallet(listOf(w("a", true), w("b", true)))?.id)
        assertNull(defaultExpenseWallet(emptyList()))
    }

    @Test fun lastActiveWalletCannotBeDeleted() {
        assertFalse(canDeleteWallet(listOf(w("a"), w("old", true)), "a"))
        assertFalse(canDeleteWallet(listOf(w("a")), "a"))
    }

    @Test fun otherWalletsCanBeDeleted() {
        assertTrue(canDeleteWallet(listOf(w("a"), w("b")), "a"))
        assertTrue(canDeleteWallet(listOf(w("a"), w("old", true)), "old"))
    }
}
