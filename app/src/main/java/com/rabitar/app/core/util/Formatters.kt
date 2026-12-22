package com.rabitar.app.core.util

object Formatters {
    fun formatMatchLabel(score: Int): String = "${score.coerceIn(0, 100)}% match"

    fun formatProgress(filled: Int, total: Int): String {
        val safeTotal = total.coerceAtLeast(1)
        return "${filled.coerceIn(0, safeTotal)} of $safeTotal"
    }
}
