package ru.pfc.shared.forecast

import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class RecurringScheduleTest {
    @Test
    fun paymentOnThe31stFallsOnThe30thInThirtyDayMonth() {
        val rent = payment("rent", 30_000, day(Month.OCTOBER, 31))
        assertEquals(
            listOf(day(Month.NOVEMBER, 30), day(Month.DECEMBER, 31)),
            rent.occurrences(from = day(Month.NOVEMBER, 1), until = day(Month.JANUARY, 1, year = 2027)),
        )
    }

    @Test
    fun occurrencesIncludeStartAndExcludeEnd() {
        val rent = payment("rent", 30_000, day(Month.OCTOBER, 5))
        assertEquals(
            listOf(day(Month.NOVEMBER, 5)),
            rent.occurrences(from = day(Month.NOVEMBER, 5), until = day(Month.DECEMBER, 5)),
        )
    }

    @Test
    fun noIncomeMeansNoNextIncome() {
        val rent = payment("rent", 30_000, day(Month.OCTOBER, 5))
        assertEquals(null, nextIncome(listOf(rent), emptyList(), day(Month.NOVEMBER, 20)))
    }

    @Test
    fun deletedIncomeIsIgnored() {
        val salary = income("salary", 90_000, day(Month.NOVEMBER, 25)).copy(deletedAt = at)
        assertEquals(null, nextIncome(listOf(salary), emptyList(), day(Month.NOVEMBER, 20)))
    }
}
