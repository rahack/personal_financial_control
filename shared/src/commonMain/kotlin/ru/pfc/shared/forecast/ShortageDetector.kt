package ru.pfc.shared.forecast

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import ru.pfc.shared.model.AccountType
import ru.pfc.shared.money.Money

/** Тревога R18: на [accountId] (null — на всех счетах вместе) не хватает [missing] для платежа [payment]. */
data class Shortage(val payment: Occurrence, val accountId: String?, val missing: Money)

/** На сколько дней вперёд нехватка проверяется, даже если доход ближе (KTD9). */
private const val MIN_LOOKAHEAD_DAYS = 7

/**
 * Первая нехватка по каждому счёту среди невыполненных платежей до ближайшего дохода, но не меньше чем на 7 дней вперёд (KTD9).
 * Платежи одного счёта суммируются по порядку дат. У кредитной карты доступны лимит плюс баланс.
 * Платёж без счёта сравнивается с собственными деньгами за вычетом всех платежей до него.
 */
fun detectShortages(input: SpendableInput): List<Shortage> {
    val incomeDate = nextIncome(input.recurring, input.fulfillments, input.today)?.date
    val lookahead = input.today.plus(MIN_LOOKAHEAD_DAYS, DateTimeUnit.DAY)
    val until = if (incomeDate != null && incomeDate > lookahead) incomeDate else lookahead
    val payments = duePayments(input.recurring, input.fulfillments, input.today, until)
    val ownMoney = input.ownMoney
    val available = input.balances.associate { (account, balance) ->
        account.id to if (account.type == AccountType.CREDIT_CARD) balance + (account.creditLimit ?: Money(0, balance.currency)) else balance
    }

    val shortages = mutableListOf<Shortage>()
    val spentByAccount = mutableMapOf<String, Money>()
    var spentTotal = Money(0)
    val shortAccounts = mutableSetOf<String?>()
    for (payment in payments) {
        val amount = payment.recurring.amount
        spentTotal += amount
        val accountId = payment.recurring.accountId?.takeIf { it in available }
        val (spent, limit) = if (accountId != null) {
            val spent = (spentByAccount[accountId] ?: Money(0)) + amount
            spentByAccount[accountId] = spent
            spent to available.getValue(accountId)
        } else {
            spentTotal to ownMoney
        }
        if (spent > limit && shortAccounts.add(accountId)) shortages += Shortage(payment, accountId, spent - limit)
    }
    return shortages
}
