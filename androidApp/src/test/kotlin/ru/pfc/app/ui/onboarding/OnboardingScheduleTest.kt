package ru.pfc.app.ui.onboarding

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import ru.pfc.shared.forecast.SpendableBreakdown
import ru.pfc.shared.model.RecurringKind
import org.junit.Test
import ru.pfc.shared.money.Money
import kotlin.test.assertEquals

/** Даты регулярных записей первого запуска (KTD7, KTD8) и то, как их видит расчёт U4. */
class OnboardingScheduleTest {
    private val moscow = TimeZone.of("Europe/Moscow")

    private fun rub(rubles: Long) = Money(rubles * 100)

    private fun draft(vararg rows: Pair<RecurringKind, RecurringDraft>, cash: String) = OnboardingDraft(
        step = OnboardingStep.RESULT,
        accounts = listOf(AccountDraft(id = "cash", openingId = "cash-start", choice = AccountChoice.CASH, name = "Наличные", balance = cash)),
        incomes = rows.filter { it.first == RecurringKind.INCOME }.map { it.second },
        payments = rows.filter { it.first == RecurringKind.PAYMENT }.map { it.second },
    )

    private fun income(day: Int, amount: String = "50000") =
        RecurringKind.INCOME to RecurringDraft(id = "salary", name = "Зарплата", categoryId = null, amount = amount, day = "$day")

    private fun rent(day: Int, amount: String = "15000") =
        RecurringKind.PAYMENT to RecurringDraft(id = "rent", name = "Аренда", categoryId = null, amount = amount, day = "$day")

    private fun result(draft: OnboardingDraft, today: LocalDate): SpendableBreakdown =
        draft.toSetup(today.atStartOfDayIn(moscow), moscow).spendable(today)

    @Test
    fun salaryOnThe31stEnteredInShortMonthComesOnItsLastDayAndKeepsThe31st() {
        val today = LocalDate(2026, Month.NOVEMBER, 24)
        val setup = draft(income(31), rent(28), cash = "30000").toSetup(today.atStartOfDayIn(moscow), moscow)

        val result = setup.spendable(today)
        assertEquals(LocalDate(2026, Month.NOVEMBER, 30), result.nextIncome?.date)
        assertEquals(rub(2_500), result.perDay)

        val salary = setup.recurring.single { it.kind == RecurringKind.INCOME }
        assertEquals(LocalDate(2026, Month.DECEMBER, 31), salary.nextDate(LocalDate(2026, Month.DECEMBER, 1)))
        assertEquals(LocalDate(2027, Month.FEBRUARY, 28), salary.nextDate(LocalDate(2027, Month.FEBRUARY, 1)))
    }

    @Test
    fun paymentOnThe31stIsExpectedOnTheLastDayOfShortMonth() {
        val today = LocalDate(2026, Month.NOVEMBER, 15)
        val payments = result(draft(rent(31), cash = "40000"), today).payments
        assertEquals(listOf(LocalDate(2026, Month.NOVEMBER, 30)), payments.map { it.date })
    }

    /** Остаток введён после платежа 31 октября: расчёт не вычитает его второй раз как просроченный (KTD9). */
    @Test
    fun paymentFromLastDaysIsNotSubtractedAgain() {
        val today = LocalDate(2026, Month.NOVEMBER, 2)
        val setup = draft(rent(31), cash = "40000").toSetup(today.atStartOfDayIn(moscow), moscow)

        assertEquals(listOf(LocalDate(2026, Month.OCTOBER, 31)), setup.fulfillments.map { it.dueDate })
        assertEquals(listOf(LocalDate(2026, Month.NOVEMBER, 30)), setup.spendable(today).payments.map { it.date })
    }

    @Test
    fun paymentDueTodayIsSubtractedAndEarlierDayWaitsForNextMonth() {
        val today = LocalDate(2026, Month.DECEMBER, 10)
        assertEquals(listOf(today), result(draft(rent(10), cash = "40000"), today).payments.map { it.date })
        assertEquals(emptyList(), result(draft(rent(5), cash = "40000"), today).payments)
    }

    @Test
    fun incomeEarlierInDecemberComesInJanuary() {
        val today = LocalDate(2026, Month.DECEMBER, 10)
        assertEquals(LocalDate(2027, Month.JANUARY, 5), result(draft(income(5), cash = "40000"), today).nextIncome?.date)
    }
}
