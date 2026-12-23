package com.panosdim.flatman.data

import com.panosdim.flatman.models.Transaction
import java.math.BigDecimal
import java.time.LocalDate

/** Net rent less expenses for each calendar year with recorded transactions. */
data class YearlySavings(val year: Int, val amount: BigDecimal)

fun calculateYearlySavings(
    rents: Map<String, Map<String, Transaction>>,
    expenses: Map<String, Map<String, Transaction>>
): List<YearlySavings> {
    val totals = mutableMapOf<Int, BigDecimal>()

    fun addTransactions(groups: Map<String, Map<String, Transaction>>, sign: Int) {
        groups.values.forEach { transactions ->
            transactions.values.forEach transactionLoop@{ transaction ->
                val year = runCatching { LocalDate.parse(transaction.date).year }.getOrNull()
                    ?: return@transactionLoop
                val amount = transaction.amount.toBigDecimal().multiply(BigDecimal.valueOf(sign.toLong()))
                totals[year] = (totals[year] ?: BigDecimal.ZERO) + amount
            }
        }
    }

    addTransactions(rents, 1)
    addTransactions(expenses, -1)
    return totals.toSortedMap().map { [year, amount] -> YearlySavings(year, amount) }
}
