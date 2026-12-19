package com.pouchly.app.core.util

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

object TokenEstimator {
    /**
     * Rough character-to-token estimation (~4 chars/token) matching the HTML workspace.
     */
    fun estimate(text: String): Int {
        if (text.isEmpty()) return 0
        return max(1, (text.length / 4.0).roundToInt())
    }

    fun estimateComposer(text: String): Int {
        if (text.isEmpty()) return 0
        return ceil(text.length / 4.0).toInt()
    }

    fun formatCounter(text: String): String {
        val len = text.length
        val tok = estimateComposer(text)
        return "$len kar · ~$tok tok"
    }
}
