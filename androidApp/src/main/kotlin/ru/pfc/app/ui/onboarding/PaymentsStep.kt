package ru.pfc.app.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.pfc.app.R
import ru.pfc.app.ui.components.ActionPill

/**
 * Готовые варианты платежей (UX §4) с категорией из начального набора: по категории U4 связывает платёж
 * с операцией, у которой нет ключа магазина (KTD9).
 */
private enum class PaymentPreset(@StringRes val label: Int, val categoryId: String?) {
    RENT(R.string.payment_rent, "default.housing.rent"),
    MOBILE(R.string.payment_mobile, "default.connection.mobile"),
    INTERNET(R.string.payment_internet, "default.connection.internet"),
    LOAN(R.string.payment_loan, "default.loans"),
    SUBSCRIPTIONS(R.string.payment_subscriptions, "default.subscriptions"),
    OTHER(R.string.payment_other, null),
}

/** Шаг 4 (UX §4): регулярные платежи из готовых вариантов с суммами и датами. Шаг можно пропустить. */
@Composable
internal fun PaymentsStep(
    rows: List<RecurringDraft>,
    onAdd: (name: String, categoryId: String?) -> Unit,
    onChange: (RecurringDraft) -> Unit,
    onRemove: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PaymentPreset.entries.forEach { preset ->
            val name = stringResource(preset.label)
            ActionPill(name, onClick = { onAdd(name, preset.categoryId) })
        }
    }
    rows.forEach { row -> key(row.id) { RecurringCard(row, onChange, onRemove) } }
}
