package ru.pfc.shared.forecast

import kotlinx.datetime.Month
import ru.pfc.shared.data.repository.AccountBalance
import ru.pfc.shared.model.AccountType
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment
import kotlin.test.Test
import kotlin.test.assertEquals

class ShortageDetectorTest {
    private val today = day(Month.NOVEMBER, 20)

    private fun shortages(vararg recurring: Recurring, balances: List<AccountBalance>, fulfillments: List<RecurringFulfillment> = emptyList()) =
        detectShortages(SpendableInput(balances, recurring.toList(), fulfillments, emptyList(), today))

    @Test
    fun rentAboveAccountBalanceInThreeDaysIsShort() {
        val rent = payment("rent", 30_000, day(Month.NOVEMBER, 23), accountId = "card")
        val result = shortages(rent, balances = listOf(balance(25_000), balance(100_000, id = "savings")))
        assertEquals(listOf(Shortage(Occurrence(rent, day(Month.NOVEMBER, 23)), "card", rub(5_000))), result)
    }

    @Test
    fun paymentsOfOneAccountAddUp() {
        val rent = payment("rent", 20_000, day(Month.NOVEMBER, 22), accountId = "card")
        val loan = payment("loan", 10_000, day(Month.NOVEMBER, 24), accountId = "card")
        val result = shortages(rent, loan, balances = listOf(balance(25_000)))
        assertEquals(listOf(Shortage(Occurrence(loan, day(Month.NOVEMBER, 24)), "card", rub(5_000))), result)
    }

    @Test
    fun onlyFirstShortageOfAnAccountIsReported() {
        val rent = payment("rent", 30_000, day(Month.NOVEMBER, 22), accountId = "card")
        val loan = payment("loan", 10_000, day(Month.NOVEMBER, 24), accountId = "card")
        val result = shortages(rent, loan, balances = listOf(balance(25_000)))
        assertEquals(listOf(Shortage(Occurrence(rent, day(Month.NOVEMBER, 22)), "card", rub(5_000))), result)
    }

    @Test
    fun paymentFromUnknownAccountIsComparedWithOwnMoney() {
        val rent = payment("rent", 30_000, day(Month.NOVEMBER, 23), accountId = "closed")
        val result = shortages(rent, balances = listOf(balance(20_000)))
        assertEquals(listOf(Shortage(Occurrence(rent, day(Month.NOVEMBER, 23)), null, rub(10_000))), result)
    }

    @Test
    fun paymentWithoutAccountCountsPaymentsFromAccountsBeforeIt() {
        val rent = payment("rent", 20_000, day(Month.NOVEMBER, 22), accountId = "card")
        val internet = payment("internet", 10_000, day(Month.NOVEMBER, 24))
        val result = shortages(rent, internet, balances = listOf(balance(25_000)))
        assertEquals(listOf(Shortage(Occurrence(internet, day(Month.NOVEMBER, 24)), null, rub(5_000))), result)
    }

    @Test
    fun checksUpToIncomeWhenItIsFurtherThanSevenDays() {
        val salary = income("salary", 90_000, day(Month.DECEMBER, 5))
        val rent = payment("rent", 30_000, day(Month.DECEMBER, 1), accountId = "card")
        val result = shortages(salary, rent, balances = listOf(balance(25_000)))
        assertEquals(listOf(Shortage(Occurrence(rent, day(Month.DECEMBER, 1)), "card", rub(5_000))), result)
    }

    @Test
    fun paymentWithoutAccountIsComparedWithOwnMoney() {
        val rent = payment("rent", 30_000, day(Month.NOVEMBER, 23))
        assertEquals(emptyList(), shortages(rent, balances = listOf(balance(20_000), balance(15_000, id = "cash"))))
        val result = shortages(rent, balances = listOf(balance(20_000), balance(5_000, id = "cash")))
        assertEquals(listOf(Shortage(Occurrence(rent, day(Month.NOVEMBER, 23)), null, rub(5_000))), result)
    }

    @Test
    fun checksAtLeastSevenDaysAheadEvenWhenIncomeIsSooner() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 22))
        val rent = payment("rent", 30_000, day(Month.NOVEMBER, 26), accountId = "card")
        val result = shortages(salary, rent, balances = listOf(balance(25_000)))
        assertEquals(listOf(Shortage(Occurrence(rent, day(Month.NOVEMBER, 26)), "card", rub(5_000))), result)
    }

    @Test
    fun paidRentRaisesNoAlarm() {
        val rent = payment("rent", 30_000, day(Month.NOVEMBER, 23), accountId = "card")
        val result = shortages(rent, balances = listOf(balance(1_000)), fulfillments = listOf(paid(rent, day(Month.NOVEMBER, 23))))
        assertEquals(emptyList(), result)
    }

    @Test
    fun creditCardPaymentUsesAvailableLimit() {
        val subscription = payment("subscription", 3_000, day(Month.NOVEMBER, 23), accountId = "credit")
        val credit = balance(-48_000, id = "credit", type = AccountType.CREDIT_CARD, creditLimit = rub(50_000))
        assertEquals(listOf(Shortage(Occurrence(subscription, day(Month.NOVEMBER, 23)), "credit", rub(1_000))), shortages(subscription, balances = listOf(credit)))
    }
}
