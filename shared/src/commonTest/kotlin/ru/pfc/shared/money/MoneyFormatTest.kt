package ru.pfc.shared.money

import kotlin.test.Test
import kotlin.test.assertEquals

private const val NBSP = " "

class MoneyFormatTest {
    @Test
    fun groupsThousandsAndOmitsZeroKopecks() {
        assertEquals("12${NBSP}400${NBSP}₽", Money(1_240_000).format())
    }

    @Test
    fun formatsZero() {
        assertEquals("0${NBSP}₽", Money(0).format())
    }

    @Test
    fun showsNonZeroKopecksAfterComma() {
        assertEquals("1${NBSP}234,50${NBSP}₽", Money(123_450).format())
    }

    @Test
    fun padsSingleDigitKopecks() {
        assertEquals("0,05${NBSP}₽", Money(5).format())
    }

    @Test
    fun prefixesNegativeAmountWithMinusSign() {
        assertEquals("−12${NBSP}400${NBSP}₽", Money(-1_240_000).format())
    }

    @Test
    fun keepsMinusForNegativeAmountBelowOneRuble() {
        assertEquals("−0,05${NBSP}₽", Money(-5).format())
        assertEquals("−1${NBSP}234,50${NBSP}₽", Money(-123_450).format())
    }

    @Test
    fun groupsMillions() {
        assertEquals("1${NBSP}000${NBSP}000${NBSP}₽", Money(100_000_000).format())
    }

    @Test
    fun showsCurrencyCodeForNonRubleAmounts() {
        assertEquals("15,99${NBSP}USD", Money(1_599, Currency("USD")).format())
    }

    @Test
    fun currencyWithoutFractionIsStoredInHundredths() {
        assertEquals("1${NBSP}500${NBSP}JPY", Money(150_000, Currency("JPY")).format())
    }

    @Test
    fun parsesWholeRublesWithOrWithoutGroupSpaces() {
        assertEquals(Money(3_000_000), parseMoney("30000"))
        assertEquals(Money(3_000_000), parseMoney("30 000"))
        assertEquals(Money(3_000_000), parseMoney("30${NBSP}000"))
        assertEquals(Money(0), parseMoney("0"))
    }

    @Test
    fun parsesKopecksAfterCommaOrDot() {
        assertEquals(Money(123_450), parseMoney("1234,5"))
        assertEquals(Money(123_456), parseMoney("1234.56"))
    }

    @Test
    fun rejectsTextThatIsNotAnAmount() {
        listOf("", "  ", "-5", "abc", "1,2,3", "1,234", "12345678901234567890").forEach { text ->
            assertEquals(null, parseMoney(text), "«$text»")
        }
    }
}
