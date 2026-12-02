package ru.pfc.shared.data.repository

import androidx.room3.withWriteTransaction
import ru.pfc.shared.data.AppDatabase
import ru.pfc.shared.data.entities.toRow
import ru.pfc.shared.model.Account
import ru.pfc.shared.model.Operation
import ru.pfc.shared.model.OperationType
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment

/**
 * Что собирает первый запуск (R32): счета, их начальные остатки корректировками (KTD7, R40),
 * регулярные доходы и платежи и отметки о платежах последних дней, которые введённый остаток уже учитывает (KTD9).
 */
data class FirstRunSetup(
    val accounts: List<Account>,
    val openingBalances: List<Operation>,
    val recurring: List<Recurring>,
    val fulfillments: List<RecurringFulfillment>,
)

/** Записывает первый запуск одной транзакцией (U6): если проверка не проходит, не записывается ничего. */
class FirstRunRepository(private val database: AppDatabase) {
    private val accountDao = database.accountDao()
    private val operationDao = database.operationDao()
    private val planningDao = database.planningDao()

    suspend fun save(setup: FirstRunSetup) = database.withWriteTransaction {
        val accounts = setup.accounts.associateBy { it.id }
        for (balance in setup.openingBalances) {
            val account = accounts[balance.accountId]
            require(balance.type == OperationType.ADJUSTMENT && account != null) {
                "Начальный остаток — корректировка одного из новых счетов"
            }
            require(balance.balanceAfter?.currency == account.currency) { "Остаток в валюте, отличной от валюты счёта" }
        }
        val recurringIds = setup.recurring.map { it.id }.toSet()
        require(setup.fulfillments.all { it.recurringId in recurringIds }) { "Отметка о платеже не относится к новой регулярной записи" }
        setup.accounts.forEach { accountDao.upsertAccount(it.toRow()) }
        setup.openingBalances.forEach { operationDao.upsert(it.toRow()) }
        setup.recurring.forEach { planningDao.upsertRecurring(it.toRow()) }
        setup.fulfillments.forEach { planningDao.upsertFulfillment(it.toRow()) }
    }
}
