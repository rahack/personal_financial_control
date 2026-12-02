package ru.pfc.shared.forecast

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment
import ru.pfc.shared.model.RecurringKind

/** Сколько дней после даты невыполненный платёж ещё вычитается и с какой разницей в днях операция с ним связывается (KTD9). */
internal const val GRACE_DAYS = 5

/** Даты записи с [from] включительно до [until], не включая его. */
fun Recurring.occurrences(from: LocalDate, until: LocalDate): List<LocalDate> {
    val dates = mutableListOf<LocalDate>()
    var date = nextDate(from)
    while (date < until) {
        dates += date
        date = nextDate(date.plus(1, DateTimeUnit.DAY))
    }
    return dates
}

/**
 * Прошедшие даты записи, которые расчёт ещё вычитает как невыполненные (KTD9): не старше [GRACE_DAYS] дней, без сегодняшней.
 * Первый запуск отмечает их выполненными: введённый остаток их уже учитывает.
 */
fun Recurring.overdueDates(today: LocalDate): List<LocalDate> = occurrences(today.minus(GRACE_DAYS, DateTimeUnit.DAY), today)

/**
 * Ближайший доход строго после сегодняшнего дня (A4: в день дохода период идёт до следующего).
 * Доход, уже связанный с операцией, считается полученным: берётся следующий (KTD9).
 */
fun nextIncome(recurring: List<Recurring>, fulfillments: List<RecurringFulfillment>, today: LocalDate): Occurrence? {
    val fulfilled = fulfilledDates(fulfillments)
    return recurring
        .active(RecurringKind.INCOME)
        .map { income ->
            var date = income.nextDate(today.plus(1, DateTimeUnit.DAY))
            while (income.id to date in fulfilled) date = income.nextDate(date.plus(1, DateTimeUnit.DAY))
            Occurrence(income, date)
        }
        .minByOrNull { it.date }
}

/** Невыполненные платежи с датой от [today] минус [GRACE_DAYS] до [until], не включая его, по возрастанию даты. */
internal fun duePayments(
    recurring: List<Recurring>,
    fulfillments: List<RecurringFulfillment>,
    today: LocalDate,
    until: LocalDate,
): List<Occurrence> {
    val fulfilled = fulfilledDates(fulfillments)
    val from = today.minus(GRACE_DAYS, DateTimeUnit.DAY)
    return recurring
        .active(RecurringKind.PAYMENT)
        .flatMap { payment -> payment.occurrences(from, until).map { Occurrence(payment, it) } }
        .filterNot { it.recurring.id to it.date in fulfilled }
        .sortedBy { it.date }
}

/** Неудалённые записи вида [kind]. */
internal fun List<Recurring>.active(kind: RecurringKind): List<Recurring> = filter { it.kind == kind && it.deletedAt == null }

internal fun fulfilledDates(fulfillments: List<RecurringFulfillment>): Set<Pair<String, LocalDate>> =
    fulfillments.filter { it.deletedAt == null }.map { it.recurringId to it.dueDate }.toSet()
