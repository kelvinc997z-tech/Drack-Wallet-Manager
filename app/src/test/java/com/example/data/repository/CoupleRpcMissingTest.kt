package com.example.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoupleRpcMissingTest {
    @Test fun missingFunctionFallsBack() {
        assertTrue(CoupleRepository.rpcMissing(Exception("PGRST202 Could not find the function public.couple_tx_react")))
        assertTrue(CoupleRepository.rpcMissing(Exception("HTTP 404 Not Found")))
    }

    @Test fun realErrorsAreNotSwallowed() {
        assertFalse(CoupleRepository.rpcMissing(Exception("Bukan anggota ruang ini")))
        assertFalse(CoupleRepository.rpcMissing(Exception("Nominal tidak valid")))
        assertFalse(CoupleRepository.rpcMissing(Exception("timeout")))
    }
}
