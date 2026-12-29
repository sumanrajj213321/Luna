package com.example.ui.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Compact display-only formatting for coin balances.
 * Uses decimal arithmetic so large balances are never rounded through Double.
 * Never use this value for calculations or persistence.
 */
fun formatCoinBalance(value: Long): String {
    val amount = value.coerceAtLeast(0L)
    if (amount < 10_000L) return String.format(Locale.US, "%,d", amount)

    val divisor = when {
        amount >= 1_000_000_000L -> 1_000_000_000L
        amount >= 1_000_000L -> 1_000_000L
        else -> 1_000L
    }
    val suffix = when {
        amount >= 1_000_000_000L -> "B"
        amount >= 1_000_000L -> "M"
        else -> "K"
    }
    val compact = BigDecimal.valueOf(amount)
        .divide(BigDecimal.valueOf(divisor), 1, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
    return compact + suffix
}
