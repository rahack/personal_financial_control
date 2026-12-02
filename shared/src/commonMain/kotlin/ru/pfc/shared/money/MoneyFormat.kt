package ru.pfc.shared.money

import kotlin.math.abs

private const val NBSP = ' '
private const val MINUS = '−'

/**
 * Сумма для интерфейса по UX §6: разряды через неразрывный пробел, знак «₽» (у других валют — код),
 * копейки после запятой только если они не нулевые. Например, «12 400 ₽» и «1 234,50 ₽».
 */
fun Money.format(): String {
    val units = abs(minorUnits / 100).toString()
    val cents = abs(minorUnits % 100)
    return buildString {
        if (minorUnits < 0) append(MINUS)
        append(units.reversed().chunked(3).joinToString(NBSP.toString()).reversed())
        if (cents != 0L) append(',').append(cents.toString().padStart(2, '0'))
        append(NBSP).append(if (currency == Currency.RUB) "₽" else currency.code)
    }
}

private val AMOUNT = Regex("""(\d+)(?:[.,](\d{1,2}))?""")

/**
 * Сумма из поля ввода: «30 000», «1234,5», «1234.56». Пробелы между разрядами допускаются, копеек не больше двух.
 * null — пустой текст, отрицательная сумма или не сумма.
 */
fun parseMoney(text: String, currency: Currency = Currency.RUB): Money? {
    val match = AMOUNT.matchEntire(text.filterNot { it == ' ' || it == NBSP }) ?: return null
    val units = match.groupValues[1].toLongOrNull()?.takeIf { it <= Long.MAX_VALUE / 100 } ?: return null
    val cents = match.groupValues[2].padEnd(2, '0').toLong()
    return Money(units * 100 + cents, currency)
}
