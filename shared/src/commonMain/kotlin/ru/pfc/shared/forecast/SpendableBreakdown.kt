package ru.pfc.shared.forecast

import kotlinx.datetime.LocalDate
import ru.pfc.shared.data.repository.AccountBalance
import ru.pfc.shared.model.Goal
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment
import ru.pfc.shared.money.Money

/** Дата, на которую приходится регулярный платёж или доход. */
data class Occurrence(val recurring: Recurring, val date: LocalDate)

/** Плановый взнос на цель [goal] в день [date] (R16, U19). */
data class PlannedContribution(val goal: Goal, val amount: Money, val date: LocalDate)

/** Снимок данных для расчёта (KTD9): балансы, регулярные записи с отметками выполнения, плановые взносы и сегодняшний день. */
data class SpendableInput(
    val balances: List<AccountBalance>,
    val recurring: List<Recurring>,
    val fulfillments: List<RecurringFulfillment>,
    val contributions: List<PlannedContribution>,
    val today: LocalDate,
) {
    /** Собственные деньги: сумма балансов; долг кредитной карты вычитается, лимит не прибавляется (A1). */
    val ownMoney: Money get() = balances.fold(Money(0)) { sum, it -> sum + it.balance }
}

/**
 * Расшифровка «можно тратить» (R16): её показывает нижний лист на главной (UX 3.1) —
 * деньги на счетах, минус платежи до дохода списком, минус взносы на цели, делённое на дни.
 */
data class SpendableBreakdown(
    val ownMoney: Money,
    val balances: List<AccountBalance>,
    /** Невыполненные платежи до дохода, включая просроченные не больше чем на 5 дней (KTD9). */
    val payments: List<Occurrence>,
    val contributions: List<PlannedContribution>,
    /** Ближайший доход; null — доход не задан, период идёт до конца месяца. */
    val nextIncome: Occurrence?,
    /** День, которым период заканчивается; сам он в период не входит (A4). */
    val periodEnd: LocalDate,
    val days: Int,
    /** «До следующего дохода»; может быть меньше нуля. */
    val untilIncome: Money,
    /** «Можно тратить сегодня»: округление вниз до копейки, не меньше нуля. */
    val perDay: Money,
) {
    /** Сколько не хватает, если «до следующего дохода» меньше нуля: экран показывает «0 ₽» и эту сумму. */
    val shortfall: Money? get() = if (untilIncome.minorUnits < 0) -untilIncome else null
}
