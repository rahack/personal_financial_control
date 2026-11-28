package ru.pfc.shared.forecast

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import ru.pfc.shared.data.repository.AccountBalance
import ru.pfc.shared.model.AccountType
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment
import ru.pfc.shared.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class SpendableCalculatorTest {
    private val today = day(Month.NOVEMBER, 20)

    private fun calculate(
        balances: List<AccountBalance> = listOf(balance(30_000)),
        recurring: List<Recurring> = emptyList(),
        fulfillments: List<RecurringFulfillment> = emptyList(),
        contributions: List<PlannedContribution> = emptyList(),
        on: LocalDate = today,
    ) = calculateSpendable(SpendableInput(balances, recurring, fulfillments, contributions, on))

    @Test
    fun salaryInTenDaysWithRentAndGoalContribution() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 30))
        val rent = payment("rent", 15_000, day(Month.NOVEMBER, 25))
        val result = calculate(recurring = listOf(salary, rent), contributions = listOf(contribution(5_000, day(Month.NOVEMBER, 22))))

        assertEquals(rub(30_000), result.ownMoney)
        assertEquals(Occurrence(salary, day(Month.NOVEMBER, 30)), result.nextIncome)
        assertEquals(10, result.days)
        assertEquals(listOf(Occurrence(rent, day(Month.NOVEMBER, 25))), result.payments)
        assertEquals(rub(10_000), result.untilIncome)
        assertEquals(rub(1_000), result.perDay)
        assertEquals(null, result.shortfall)
    }

    @Test
    fun contributionCountsFromTodayButNotOnIncomeDay() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 30))
        val onToday = contribution(1_000, day(Month.NOVEMBER, 20))
        val onIncomeDay = contribution(1_000, day(Month.NOVEMBER, 30))
        val result = calculate(recurring = listOf(salary), contributions = listOf(onToday, onIncomeDay))
        assertEquals(listOf(onToday), result.contributions)
        assertEquals(rub(29_000), result.untilIncome)
    }

    @Test
    fun withoutIncomePeriodRunsToFirstDayOfNextMonth() {
        val result = calculate(on = day(Month.NOVEMBER, 11))
        assertEquals(null, result.nextIncome)
        assertEquals(day(Month.DECEMBER, 1), result.periodEnd)
        assertEquals(20, result.days)
    }

    @Test
    fun nearestOfSeveralIncomesEndsPeriod() {
        val advance = income("advance", 40_000, day(Month.NOVEMBER, 25))
        val salary = income("salary", 60_000, day(Month.NOVEMBER, 10))
        val result = calculate(recurring = listOf(advance, salary))
        assertEquals(Occurrence(advance, day(Month.NOVEMBER, 25)), result.nextIncome)
        assertEquals(5, result.days)
    }

    @Test
    fun paymentOnIncomeDayBelongsToNextPeriod() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 30))
        val rent = payment("rent", 15_000, day(Month.NOVEMBER, 30))
        val result = calculate(recurring = listOf(salary, rent))
        assertEquals(emptyList(), result.payments)
        assertEquals(rub(30_000), result.untilIncome)
    }

    @Test
    fun paidPaymentIsNotSubtracted() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 30))
        val rent = payment("rent", 15_000, day(Month.NOVEMBER, 25))
        val result = calculate(recurring = listOf(salary, rent), fulfillments = listOf(paid(rent, day(Month.NOVEMBER, 25))))
        assertEquals(emptyList(), result.payments)
        assertEquals(rub(30_000), result.untilIncome)
    }

    @Test
    fun earlySalaryLinkedToIncomeMovesPeriodToNextIncome() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 10))
        val result = calculate(
            recurring = listOf(salary),
            fulfillments = listOf(paid(salary, day(Month.NOVEMBER, 10))),
            on = day(Month.NOVEMBER, 8),
        )
        assertEquals(Occurrence(salary, day(Month.DECEMBER, 10)), result.nextIncome)
        assertEquals(32, result.days)
    }

    @Test
    fun unpaidPaymentOverdueByThreeDaysIsSubtracted() {
        val internet = payment("internet", 700, day(Month.NOVEMBER, 17))
        val result = calculate(recurring = listOf(internet))
        assertEquals(listOf(Occurrence(internet, day(Month.NOVEMBER, 17))), result.payments)
        assertEquals(rub(29_300), result.untilIncome)
    }

    @Test
    fun paymentOverdueMoreThanFiveDaysIsNotSubtracted() {
        val internet = payment("internet", 700, day(Month.NOVEMBER, 14))
        assertEquals(emptyList(), calculate(recurring = listOf(internet)).payments)
    }

    @Test
    fun creditCardDebtReducesOwnMoneyButLimitDoesNot() {
        val card = balance(30_000)
        val credit = balance(-10_000, id = "credit", type = AccountType.CREDIT_CARD, creditLimit = rub(50_000))
        assertEquals(rub(20_000), calculate(balances = listOf(card, credit)).ownMoney)
    }

    @Test
    fun negativeResultShowsZeroAndShortfall() {
        val rent = payment("rent", 35_000, day(Month.NOVEMBER, 25))
        val result = calculate(recurring = listOf(rent))
        assertEquals(rub(-5_000), result.untilIncome)
        assertEquals(Money(0), result.perDay)
        assertEquals(rub(5_000), result.shortfall)
    }

    @Test
    fun onIncomeDayPeriodRunsToFollowingIncome() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 20))
        val result = calculate(recurring = listOf(salary))
        assertEquals(Occurrence(salary, day(Month.DECEMBER, 20)), result.nextIncome)
        assertEquals(30, result.days)
    }

    @Test
    fun perDayIsRoundedDownToKopeck() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 23))
        val result = calculate(balances = listOf(balance(100)), recurring = listOf(salary))
        assertEquals(3, result.days)
        assertEquals(Money(3_333), result.perDay)
    }
}
