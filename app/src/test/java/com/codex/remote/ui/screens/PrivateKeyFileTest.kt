package com.codex.remote.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateKeyFileTest {
    @Test
    fun recognizesOpenSshAndPemPrivateKeys() {
        assertTrue(
            looksLikePrivateKey(
                """
                    -----BEGIN OPENSSH PRIVATE KEY-----
                    b3BlbnNzaC1rZXktdjEAAAAA
                    -----END OPENSSH PRIVATE KEY-----
                """.trimIndent(),
            ),
        )
        assertTrue(
            looksLikePrivateKey(
                """
                    -----BEGIN RSA PRIVATE KEY-----
                    MIIEowIBAAKCAQEA
                    -----END RSA PRIVATE KEY-----
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun rejectsNonPrivateKeyText() {
        assertFalse(looksLikePrivateKey("hello"))
        assertFalse(looksLikePrivateKey("-----BEGIN PUBLIC KEY-----\nabc\n-----END PUBLIC KEY-----"))
    }
}
