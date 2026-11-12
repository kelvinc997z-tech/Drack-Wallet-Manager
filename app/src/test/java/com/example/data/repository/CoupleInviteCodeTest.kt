package com.example.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoupleInviteCodeTest {
    private fun parse(s: String) = CoupleRepository.parseInviteCode(s)

    @Test fun bareCode() {
        assertEquals("DW-AB2CD3EF", parse("DW-AB2CD3EF"))
        assertEquals("DW-AB2CD3EF", parse("  dw-ab2cd3ef  "))
        assertEquals("DW-AB2CD3EF", parse("DW AB2CD3EF"))
        assertEquals("DW-AB2CD3EF", parse("AB2CD3EF"))
    }

    @Test fun fullLinks() {
        assertEquals("DW-XYZ23456", parse("https://drack.site/join?code=DW-XYZ23456"))
        assertEquals("DW-XYZ23456", parse("https://www.drack.site/join?code=dw-xyz23456&utm=wa"))
        assertEquals("DW-XYZ23456", parse("drackwallet://couple/join?code=DW-XYZ23456"))
    }

    @Test fun codeInsideSharedMessage() {
        val msg = "Yuk kelola uang bersama di DRACK Wallet. Buka tautan ini: https://drack.site/join?code=DW-HJKM2345\nAtau masukkan: DW-HJKM2345"
        assertEquals("DW-HJKM2345", parse(msg))
        assertEquals("DW-HJKM2345", parse("kode kita DW-HJKM2345 ya"))
    }

    @Test fun invalid() {
        assertNull(parse(""))
        assertNull(parse("DW-1234"))
        assertNull(parse("https://drack.site/join"))
        assertNull(parse("DW-ABCDEFG1")) // 1 tidak dipakai di kode undangan
        assertNull(parse("halo sayang"))
    }

    @Test fun generatedCodesAreParsable() {
        repeat(50) {
            val code = CoupleRepository.newInviteCode()
            assertTrue(CoupleRepository.INVITE_CODE_REGEX.matches(code))
            assertEquals(code, parse(code.lowercase()))
        }
    }
}
