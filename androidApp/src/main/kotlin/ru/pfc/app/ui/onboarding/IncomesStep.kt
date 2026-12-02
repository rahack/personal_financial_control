package ru.pfc.app.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import ru.pfc.app.R
import ru.pfc.app.ui.components.ActionPill

/** Шаг 3 (UX §4): доходы по умолчанию — аванс и зарплата (A9); любой можно удалить или добавить свой. Шаг можно пропустить. */
@Composable
internal fun IncomesStep(
    rows: List<RecurringDraft>,
    onAdd: (String) -> Unit,
    onChange: (RecurringDraft) -> Unit,
    onRemove: (String) -> Unit,
) {
    rows.forEach { row -> key(row.id) { RecurringCard(row, onChange, onRemove) } }
    val name = stringResource(R.string.income_new)
    ActionPill(stringResource(R.string.income_add), onClick = { onAdd(name) })
}
