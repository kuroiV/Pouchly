package com.pouchly.app

import com.pouchly.app.core.security.SecureKeyStore
import org.junit.Assert.assertEquals
import org.junit.Test

class SecureKeyStoreTest {
    @Test
    fun maskSecret_empty_returnsNoKeyLabel() {
        assertEquals("tanpa kunci", SecureKeyStore.maskSecret(""))
    }

    @Test
    fun maskSecret_shortKey_fullyMasks() {
        assertEquals("••••••••", SecureKeyStore.maskSecret("12345678"))
    }

    @Test
    fun maskSecret_longKey_preservesPrefixAndSuffix() {
        assertEquals("sk-a••••••••wxyz", SecureKeyStore.maskSecret("sk-abcdef1234wxyz"))
    }
}
