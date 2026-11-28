package ru.pfc.shared.forecast

import kotlinx.datetime.daysUntil
import ru.pfc.shared.money.Money
import ru.pfc.shared.time.monthRange

/**
 * «До следующего дохода» и «можно тратить сегодня» (R16, KTD9): собственные деньги минус невыполненные платежи
 * и плановые взносы до ближайшего дохода, делённые на дни от сегодня до дня дохода, не включая его (A4).
 * Без дохода период идёт до 1-го числа следующего месяца.
 */
fun calculateSpendable(input: SpendableInput): SpendableBreakdown {
    val ownMoney = input.ownMoney
    val nextIncome = nextIncome(input.recurring, input.fulfillments, input.today)
    val periodEnd = nextIncome?.date ?: monthRange(input.today).endExclusive
    val days = input.today.daysUntil(periodEnd)
    val payments = duePayments(input.recurring, input.fulfillments, input.today, periodEnd)
    val contributions = input.contributions.filter { it.date >= input.today && it.date < periodEnd }
    val untilIncome = (payments.map { it.recurring.amount } + contributions.map { it.amount })
        .fold(ownMoney) { rest, amount -> rest - amount }
    val perDay = Money(maxOf(0L, untilIncome.minorUnits / days), untilIncome.currency)
    return SpendableBreakdown(
        ownMoney = ownMoney,
        balances = input.balances,
        payments = payments,
        contributions = contributions,
        nextIncome = nextIncome,
        periodEnd = periodEnd,
        days = days,
        untilIncome = untilIncome,
        perDay = perDay,
    )
}
