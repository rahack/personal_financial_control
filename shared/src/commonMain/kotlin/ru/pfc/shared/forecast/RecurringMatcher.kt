package ru.pfc.shared.forecast

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.pfc.shared.model.Operation
import ru.pfc.shared.model.OperationType
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment
import ru.pfc.shared.model.RecurringKind
import ru.pfc.shared.model.TransferDirection
import ru.pfc.shared.money.Money
import kotlin.math.abs

/** На сколько процентов сумма операции может отличаться от суммы регулярной записи (KTD9). */
private const val AMOUNT_TOLERANCE_PERCENT = 15

/**
 * Невыполненная дата регулярного платежа или дохода, с которой связывается операция (KTD9), или null.
 * Совпадают вид (расход или перевод вовне — платёж, доход или перевод извне — доход), ключ магазина или получателя
 * [merchantKey] (KTD10), а у записи без ключа — категория; сумма отличается не больше чем на 15%, дата — не больше чем на 5 дней.
 * Из подходящих выбирается ближайшая по дате, затем по сумме. Вызывают U7, U8, U13 и U15; связь они записывают сами.
 */
fun matchRecurring(
    operation: Operation,
    merchantKey: String?,
    recurring: List<Recurring>,
    fulfillments: List<RecurringFulfillment>,
): Occurrence? {
    val kind = operation.recurringKind() ?: return null
    val amount = operation.amount ?: return null
    val fulfilled = fulfilledDates(fulfillments)
    val date = operation.localDate
    return recurring
        .active(kind)
        .asSequence()
        .filter { it.matchesSource(merchantKey, operation.categoryId) && amount.isCloseTo(it.amount) }
        .flatMap { candidate ->
            candidate.occurrences(date.minus(GRACE_DAYS, DateTimeUnit.DAY), date.plus(GRACE_DAYS + 1, DateTimeUnit.DAY))
                .map { Occurrence(candidate, it) }
        }
        .filterNot { it.recurring.id to it.date in fulfilled }
        .minWithOrNull(
            compareBy<Occurrence> { abs(date.daysUntil(it.date)) }.thenBy { abs(amount.minorUnits - it.recurring.amount.minorUnits) },
        )
}

/** Тот же магазин или получатель (KTD10), а у записи без ключа — та же категория. */
private fun Recurring.matchesSource(merchantKey: String?, categoryId: String?): Boolean =
    if (this.merchantKey != null) this.merchantKey == merchantKey else this.categoryId != null && this.categoryId == categoryId

/** Сумма в той же валюте и отличается от [expected] не больше чем на 15%. */
private fun Money.isCloseTo(expected: Money): Boolean =
    currency == expected.currency && abs(minorUnits - expected.minorUnits) * 100 <= expected.minorUnits * AMOUNT_TOLERANCE_PERCENT

private fun Operation.recurringKind(): RecurringKind? = when {
    deletedAt != null -> null
    type == OperationType.EXPENSE -> RecurringKind.PAYMENT
    type == OperationType.INCOME -> RecurringKind.INCOME
    type == OperationType.TRANSFER && transferAccountId == null ->
        if (transferDirection == TransferDirection.OUT) RecurringKind.PAYMENT else RecurringKind.INCOME
    else -> null
}
