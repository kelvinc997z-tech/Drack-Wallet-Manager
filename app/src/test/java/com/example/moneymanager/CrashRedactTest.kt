package com.example.moneymanager

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashRedactTest {
    @Test fun hidesAddressesHexAndEmails() {
        val out = CrashReporter.redact("addr kaspa:qpyz9x3k2m4n5p6q7r8s9t0u1v2w3x4y5z6a7b8c9d0e1f 0xdeadbeefcafebabe user@mail.com at Foo.bar(File.kt:12)")
        assertFalse(out.contains("qpyz9x3k2m4n5p6q7r8s9t0u1v2w3x4y5z6a7b8c9d0e1f"))
        assertFalse(out.contains("deadbeef"))
        assertFalse(out.contains("user@mail.com"))
        assertTrue(out.contains("Foo.bar(File.kt:12)"))
    }
}
