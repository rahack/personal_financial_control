package ru.pfc.app.ui.onboarding

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import ru.pfc.app.R
import ru.pfc.app.ui.components.AppCard
import ru.pfc.app.ui.components.MoneyText
import ru.pfc.app.ui.theme.MinTouchTarget
import ru.pfc.shared.forecast.SpendableBreakdown
import ru.pfc.shared.money.Money
import ru.pfc.shared.money.format
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Шаг 7 (UX §4): «Можно тратить сегодня» и расшифровка из U4 — деньги на счетах, платежи до дохода и число дней.
 * Без дохода расчёт идёт до конца месяца, и шаг предлагает указать доход (R16).
 */
@Composable
internal fun ResultStep(result: SpendableBreakdown, onAddIncome: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    MoneyText(result.perDay, style = MaterialTheme.typography.displayLarge, color = colors.onBackground)
    val income = result.nextIncome
    Text(
        text = if (income != null) {
            stringResource(R.string.result_until_income, income.date.dayAndMonth(), result.days)
        } else {
            stringResource(R.string.result_until_month_end, result.days)
        },
        color = colors.onSurfaceVariant,
    )
    result.shortfall?.let { Text(stringResource(R.string.result_shortfall, it.format()), color = colors.onErrorContainer) }
    AppCard(Modifier.fillMaxWidth()) {
        BreakdownLine(stringResource(R.string.result_on_accounts), result.ownMoney)
        result.payments.forEach { payment ->
            BreakdownLine(stringResource(R.string.result_payment, payment.recurring.name, payment.date.dayAndMonth()), -payment.recurring.amount)
        }
        if (result.payments.isNotEmpty()) BreakdownLine(stringResource(R.string.result_left), result.untilIncome)
    }
    if (income == null) {
        Text(stringResource(R.string.result_no_income), color = colors.onSurfaceVariant)
        TextButton(onClick = onAddIncome, modifier = Modifier.heightIn(min = MinTouchTarget)) {
            Text(stringResource(R.string.result_add_income))
        }
    }
}

@Composable
private fun BreakdownLine(label: String, money: Money) {
    Row {
        Text(label, modifier = Modifier.weight(1f))
        MoneyText(money)
    }
}

private val DAY_AND_MONTH = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru"))

/** «11 декабря». */
private fun LocalDate.dayAndMonth(): String = DAY_AND_MONTH.format(toJavaLocalDate())
