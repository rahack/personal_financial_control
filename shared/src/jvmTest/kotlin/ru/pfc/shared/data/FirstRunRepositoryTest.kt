package ru.pfc.shared.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ru.pfc.shared.data.repository.AccountRepository
import ru.pfc.shared.data.repository.FirstRunRepository
import ru.pfc.shared.data.repository.FirstRunSetup
import ru.pfc.shared.data.repository.PlanningRepository
import ru.pfc.shared.model.Account
import ru.pfc.shared.model.AccountType
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment
import ru.pfc.shared.model.RecurringKind
import ru.pfc.shared.model.RecurringPeriod
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FirstRunRepositoryTest {
    private val database = inMemoryDatabase()
    private val firstRun = FirstRunRepository(database)
    private val accounts = AccountRepository(database)
    private val planning = PlanningRepository(database)

    @AfterTest
    fun close() = database.close()

    private val salary = Recurring(
        id = "salary",
        name = "Зарплата",
        kind = RecurringKind.INCOME,
        amount = rub(50_000),
        period = RecurringPeriod.MONTH,
        anchorDate = today,
        updatedAt = t0,
    )

    /** Отметка о выполненной дате регулярной записи, которую введённый остаток уже учитывает (KTD9). */
    private val salaryReceived = RecurringFulfillment(id = "salary-received", recurringId = "salary", dueDate = today, updatedAt = t0)

    @Test
    fun savesAccountsWithOpeningBalancesAndRecurring() = runBlocking {
        val credit = Account(id = "credit", name = "Т-Банк", type = AccountType.CREDIT_CARD, creditLimit = rub(50_000), updatedAt = t0)
        firstRun.save(
            FirstRunSetup(
                accounts = listOf(account("cash", AccountType.CASH), credit),
                openingBalances = listOf(adjustment("cash-start", rub(30_000), "cash"), adjustment("credit-start", rub(-10_000), "credit")),
                recurring = listOf(salary),
                fulfillments = listOf(salaryReceived),
            ),
        )

        val balances = accounts.observeBalances().first().associate { it.account.id to it.balance }
        assertEquals(mapOf("cash" to rub(30_000), "credit" to rub(-10_000)), balances)
        assertEquals(listOf(salary), planning.observeRecurring().first())
        assertEquals(listOf(salaryReceived), planning.observeFulfillments().first())
    }

    @Test
    fun writesNothingWhenOpeningBalanceBelongsToUnknownAccount() = runBlocking {
        assertFailsWith<IllegalArgumentException> {
            firstRun.save(
                FirstRunSetup(
                    accounts = listOf(account("cash", AccountType.CASH)),
                    openingBalances = listOf(adjustment("cash-start", rub(30_000), "cash"), adjustment("lost", rub(1), "missing")),
                    recurring = listOf(salary),
                    fulfillments = emptyList(),
                ),
            )
        }
        assertTrue(accounts.observeAccounts().first().isEmpty())
        assertTrue(planning.observeRecurring().first().isEmpty())
    }

    @Test
    fun rejectsOpeningBalanceThatIsNotAdjustmentAndFulfillmentOfUnknownRecurring() = runBlocking {
        val cash = account("cash", AccountType.CASH)
        assertFailsWith<IllegalArgumentException> {
            firstRun.save(FirstRunSetup(listOf(cash), listOf(operation("spent", accountId = "cash")), emptyList(), emptyList()))
        }
        assertFailsWith<IllegalArgumentException> {
            firstRun.save(FirstRunSetup(listOf(cash), emptyList(), emptyList(), listOf(salaryReceived)))
        }
        assertTrue(accounts.observeAccounts().first().isEmpty())
    }
}
