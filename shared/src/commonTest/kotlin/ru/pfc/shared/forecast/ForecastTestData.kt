package ru.pfc.shared.forecast

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import ru.pfc.shared.data.repository.AccountBalance
import ru.pfc.shared.model.Account
import ru.pfc.shared.model.AccountType
import ru.pfc.shared.model.Goal
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment
import ru.pfc.shared.model.RecurringKind
import ru.pfc.shared.model.RecurringPeriod
import ru.pfc.shared.money.Money
import kotlin.time.Instant

internal val at = Instant.parse("2026-11-01T09:00:00Z")

internal fun rub(rubles: Long) = Money(rubles * 100)

internal fun day(month: Month, dayOfMonth: Int, year: Int = 2026) = LocalDate(year, month, dayOfMonth)

internal fun balance(
    rubles: Long,
    id: String = "card",
    type: AccountType = AccountType.DEBIT_CARD,
    creditLimit: Money? = null,
) = AccountBalance(
    account = Account(id = id, name = id, type = type, creditLimit = creditLimit, updatedAt = at),
    balance = rub(rubles),
    warnings = emptySet(),
)

internal fun monthly(
    id: String,
    kind: RecurringKind,
    rubles: Long,
    anchor: LocalDate,
    accountId: String? = null,
    categoryId: String? = null,
    merchantKey: String? = null,
) = Recurring(
    id = id,
    name = id,
    kind = kind,
    amount = rub(rubles),
    period = RecurringPeriod.MONTH,
    anchorDate = anchor,
    accountId = accountId,
    categoryId = categoryId,
    merchantKey = merchantKey,
    updatedAt = at,
)

internal fun payment(id: String, rubles: Long, anchor: LocalDate, accountId: String? = null) =
    monthly(id, RecurringKind.PAYMENT, rubles, anchor, accountId = accountId)

internal fun income(id: String, rubles: Long, anchor: LocalDate) = monthly(id, RecurringKind.INCOME, rubles, anchor)

internal fun paid(recurring: Recurring, dueDate: LocalDate, operationId: String? = "op") =
    RecurringFulfillment(id = "f-${recurring.id}-$dueDate", recurringId = recurring.id, dueDate = dueDate, operationId = operationId, updatedAt = at)

internal fun contribution(rubles: Long, date: LocalDate) =
    PlannedContribution(Goal(id = "goal", name = "Отпуск", target = rub(90_000), updatedAt = at), rub(rubles), date)
