package com.pouchly.app

import com.pouchly.app.core.util.TokenEstimator
import org.junit.Assert.assertEquals
import org.junit.Test

class TokenEstimatorTest {
    @Test
    fun estimate_emptyString_returnsZero() {
        assertEquals(0, TokenEstimator.estimate(""))
        assertEquals(0, TokenEstimator.estimateComposer(""))
    }

    @Test
    fun estimate_shortString_returnsAtLeastOne() {
        assertEquals(1, TokenEstimator.estimate("hi"))
    }

    @Test
    fun formatCounter_formatsCorrectly() {
        assertEquals("8 kar · ~2 tok", TokenEstimator.formatCounter("12345678"))
    }
}
