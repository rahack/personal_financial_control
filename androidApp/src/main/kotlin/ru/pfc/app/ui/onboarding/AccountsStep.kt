package ru.pfc.app.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.pfc.app.R
import ru.pfc.app.ui.components.ActionPill
import ru.pfc.app.ui.components.AppCard
import ru.pfc.app.ui.components.Pill

/**
 * Шаг 2 (UX §4): «Где у тебя деньги?» Карточки банков и наличных добавляют счёт. У карты выбирается тип;
 * у кредитной вместо остатка вводятся лимит и долг (R11, A1). Дальше нельзя без хотя бы одного счёта.
 */
@Composable
internal fun AccountsStep(
    accounts: List<AccountDraft>,
    onAdd: (AccountChoice, String) -> Unit,
    onChange: (AccountDraft) -> Unit,
    onRemove: (String) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AccountChoice.entries.forEach { choice ->
            val name = stringResource(choice.label())
            ActionPill(name, onClick = { onAdd(choice, name) })
        }
    }
    accounts.forEach { account -> key(account.id) { AccountCard(account, onChange, onRemove) } }
}

@Composable
private fun AccountCard(account: AccountDraft, onChange: (AccountDraft) -> Unit, onRemove: (String) -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(account.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            RemoveButton(R.string.account_remove) { onRemove(account.id) }
        }
        if (account.choice != AccountChoice.CASH) {
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(stringResource(R.string.account_debit), selected = !account.credit, onClick = { onChange(account.copy(credit = false)) })
                Pill(stringResource(R.string.account_credit), selected = account.credit, onClick = { onChange(account.copy(credit = true)) })
            }
        }
        if (account.isCredit) {
            AmountField(account.limit, { onChange(account.copy(limit = it)) }, R.string.account_limit, isError = account.limitError)
            AmountField(account.debt, { onChange(account.copy(debt = it)) }, R.string.account_debt, isError = account.debtError)
        } else {
            AmountField(account.balance, { onChange(account.copy(balance = it)) }, R.string.account_balance, isError = account.balanceError)
        }
    }
}

@StringRes
private fun AccountChoice.label(): Int = when (this) {
    AccountChoice.TBANK -> R.string.account_tbank
    AccountChoice.VTB -> R.string.account_vtb
    AccountChoice.OZON -> R.string.account_ozon
    AccountChoice.OTHER_BANK -> R.string.account_other_bank
    AccountChoice.CASH -> R.string.account_cash
}
