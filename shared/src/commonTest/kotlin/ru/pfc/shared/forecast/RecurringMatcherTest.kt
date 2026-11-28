package ru.pfc.shared.forecast

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import ru.pfc.shared.model.Operation
import ru.pfc.shared.model.OperationSource
import ru.pfc.shared.model.OperationStatus
import ru.pfc.shared.model.OperationType
import ru.pfc.shared.model.RecurringFulfillment
import ru.pfc.shared.model.RecurringKind
import ru.pfc.shared.model.RecurringPeriod
import ru.pfc.shared.model.TransferDirection
import ru.pfc.shared.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class RecurringMatcherTest {
    private val rent = monthly("rent", RecurringKind.PAYMENT, 30_000, day(Month.OCTOBER, 25), categoryId = "default.housing.rent")
    private val kinopoisk = monthly("kinopoisk", RecurringKind.PAYMENT, 399, day(Month.OCTOBER, 5), merchantKey = "кинопоиск")
    private val salary = monthly("salary", RecurringKind.INCOME, 90_000, day(Month.OCTOBER, 10), merchantKey = "ооо ромашка")

    private fun operation(
        type: OperationType,
        amount: Money,
        date: LocalDate,
        categoryId: String? = null,
        transferDirection: TransferDirection? = null,
    ) = Operation(
        id = "op",
        type = type,
        amount = amount,
        accountId = "card",
        occurredAt = at,
        localDate = date,
        status = OperationStatus.CONFIRMED,
        source = OperationSource.MANUAL,
        categoryId = categoryId,
        transferDirection = transferDirection,
        updatedAt = at,
    )

    private fun match(operation: Operation, merchantKey: String? = null, fulfillments: List<RecurringFulfillment> = emptyList()) =
        matchRecurring(operation, merchantKey, listOf(rent, kinopoisk, salary), fulfillments)

    @Test
    fun rentPaidByManualTransferTwoDaysEarlyIsLinked() {
        val transfer = operation(
            OperationType.TRANSFER,
            rub(30_000),
            day(Month.NOVEMBER, 23),
            categoryId = "default.housing.rent",
            transferDirection = TransferDirection.OUT,
        )
        assertEquals(Occurrence(rent, day(Month.NOVEMBER, 25)), match(transfer))
    }

    @Test
    fun linkedRentIsNeitherSubtractedNorShort() {
        val transfer = operation(OperationType.TRANSFER, rub(30_000), day(Month.NOVEMBER, 23), "default.housing.rent", TransferDirection.OUT)
        val occurrence = match(transfer)!!
        val fulfillment = paid(occurrence.recurring, occurrence.date)
        val input = SpendableInput(listOf(balance(1_000)), listOf(rent.copy(accountId = "card")), listOf(fulfillment), emptyList(), day(Month.NOVEMBER, 23))
        assertEquals(emptyList(), calculateSpendable(input).payments)
        assertEquals(emptyList(), detectShortages(input))
    }

    @Test
    fun purchaseTwentyPercentAboveUsualAmountIsNotLinked() {
        val purchase = operation(OperationType.EXPENSE, Money(47_880), day(Month.NOVEMBER, 5))
        assertEquals(null, match(purchase, merchantKey = "кинопоиск"))
    }

    @Test
    fun purchaseWithinFifteenPercentIsLinkedByMerchantKey() {
        val purchase = operation(OperationType.EXPENSE, Money(44_900), day(Month.NOVEMBER, 6))
        assertEquals(Occurrence(kinopoisk, day(Month.NOVEMBER, 5)), match(purchase, merchantKey = "кинопоиск"))
    }

    @Test
    fun otherMerchantIsNotLinked() {
        val purchase = operation(OperationType.EXPENSE, Money(39_900), day(Month.NOVEMBER, 5))
        assertEquals(null, match(purchase, merchantKey = "okko"))
    }

    @Test
    fun operationMoreThanFiveDaysAwayIsNotLinked() {
        val transfer = operation(OperationType.TRANSFER, rub(30_000), day(Month.NOVEMBER, 19), "default.housing.rent", TransferDirection.OUT)
        assertEquals(null, match(transfer))
    }

    @Test
    fun alreadyFulfilledOccurrenceIsNotLinkedAgain() {
        val transfer = operation(OperationType.TRANSFER, rub(30_000), day(Month.NOVEMBER, 24), "default.housing.rent", TransferDirection.OUT)
        assertEquals(null, match(transfer, fulfillments = listOf(paid(rent, day(Month.NOVEMBER, 25)))))
    }

    @Test
    fun earlySalaryIsLinkedToIncome() {
        val income = operation(OperationType.INCOME, rub(90_000), day(Month.NOVEMBER, 8))
        assertEquals(Occurrence(salary, day(Month.NOVEMBER, 10)), match(income, merchantKey = "ооо ромашка"))
    }

    @Test
    fun nearestOccurrenceWinsAndFulfilledOneIsSkipped() {
        val weekly = monthly("weekly", RecurringKind.PAYMENT, 500, day(Month.NOVEMBER, 2), merchantKey = "яндекс")
            .copy(period = RecurringPeriod.WEEK)
        val purchase = operation(OperationType.EXPENSE, rub(500), day(Month.NOVEMBER, 11))
        assertEquals(Occurrence(weekly, day(Month.NOVEMBER, 9)), matchRecurring(purchase, "яндекс", listOf(weekly), emptyList()))
        assertEquals(
            Occurrence(weekly, day(Month.NOVEMBER, 16)),
            matchRecurring(purchase, "яндекс", listOf(weekly), listOf(paid(weekly, day(Month.NOVEMBER, 9)))),
        )
    }

    @Test
    fun closerAmountWinsOnTheSameDate() {
        val cheaper = monthly("cheaper", RecurringKind.PAYMENT, 1_000, day(Month.NOVEMBER, 10), merchantKey = "озон")
        val closer = monthly("closer", RecurringKind.PAYMENT, 1_100, day(Month.NOVEMBER, 10), merchantKey = "озон")
        val purchase = operation(OperationType.EXPENSE, rub(1_080), day(Month.NOVEMBER, 10))
        assertEquals(Occurrence(closer, day(Month.NOVEMBER, 10)), matchRecurring(purchase, "озон", listOf(cheaper, closer), emptyList()))
    }

    @Test
    fun expenseIsNotLinkedToIncome() {
        val expense = operation(OperationType.EXPENSE, rub(90_000), day(Month.NOVEMBER, 10))
        assertEquals(null, match(expense, merchantKey = "ооо ромашка"))
    }
}
