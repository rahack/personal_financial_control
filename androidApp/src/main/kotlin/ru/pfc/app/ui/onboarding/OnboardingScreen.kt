package ru.pfc.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import ru.pfc.app.R
import ru.pfc.app.ui.components.AppCard
import ru.pfc.app.ui.components.HeaderAction
import ru.pfc.app.ui.components.ScreenHeader
import ru.pfc.app.ui.theme.MinTouchTarget
import ru.pfc.shared.model.RecurringKind

/**
 * Стартовый экран (U6): нет счетов — первый запуск, есть счета (в том числе после восстановления из копии) — приложение.
 * Выбор делается один раз за запуск: после «Готово» открывается главная, даже если позже удалить все счета.
 */
@Composable
fun FirstRunGate(hasAccounts: Flow<Boolean>, onboarding: @Composable (onDone: () -> Unit) -> Unit, app: @Composable () -> Unit) {
    var showOnboarding by rememberSaveable { mutableStateOf<Boolean?>(null) }
    if (showOnboarding == null) {
        LaunchedEffect(hasAccounts) { showOnboarding = !hasAccounts.first() }
    }
    when (showOnboarding) {
        true -> onboarding { showOnboarding = false }
        false -> app()
        null -> Unit
    }
}

/** Первый запуск (UX §4): приветствие, счета, доходы, платежи и итог «можно тратить сегодня». */
@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(state.done) { if (state.done) currentOnDone() }
    BackHandler(enabled = state.draft.step != OnboardingStep.WELCOME) { viewModel.back() }

    val draft = state.draft
    val modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
    val stepScreen: @Composable (Int, @Composable ColumnScope.() -> Unit) -> Unit = { title, content ->
        StepLayout(
            title = title,
            state = state,
            onBack = viewModel::back,
            onSkip = viewModel::skip,
            onPrimary = if (draft.step == OnboardingStep.RESULT) viewModel::finish else viewModel::next,
            modifier = modifier,
            content = content,
        )
    }
    when (draft.step) {
        OnboardingStep.WELCOME -> WelcomeStep(onStart = viewModel::start, modifier = modifier)
        OnboardingStep.ACCOUNTS -> stepScreen(R.string.accounts_title) {
            AccountsStep(draft.accounts, viewModel::addAccount, viewModel::updateAccount, viewModel::removeAccount)
        }
        OnboardingStep.INCOMES -> stepScreen(R.string.incomes_title) {
            IncomesStep(
                rows = draft.incomes,
                onAdd = { name -> viewModel.addRecurring(RecurringKind.INCOME, name, OTHER_INCOME_CATEGORY) },
                onChange = { viewModel.updateRecurring(RecurringKind.INCOME, it) },
                onRemove = { viewModel.removeRecurring(RecurringKind.INCOME, it) },
            )
        }
        OnboardingStep.PAYMENTS -> stepScreen(R.string.payments_title) {
            PaymentsStep(
                rows = draft.payments,
                onAdd = { name, categoryId -> viewModel.addRecurring(RecurringKind.PAYMENT, name, categoryId) },
                onChange = { viewModel.updateRecurring(RecurringKind.PAYMENT, it) },
                onRemove = { viewModel.removeRecurring(RecurringKind.PAYMENT, it) },
            )
        }
        OnboardingStep.RESULT -> stepScreen(R.string.result_title) {
            state.result?.let { ResultStep(it, onAddIncome = viewModel::editIncomes) }
        }
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.onboarding_welcome),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.weight(1f))
        PrimaryButton(stringResource(R.string.onboarding_start), enabled = true, onClick = onStart)
    }
}

/** Шаг с заголовком и «Назад», прокручиваемым содержимым и кнопками внизу; «Пропустить» есть у доходов и платежей. */
@Composable
private fun StepLayout(
    @StringRes title: Int,
    state: OnboardingState,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onPrimary: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val step = state.draft.step
    Column(
        modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ScreenHeader(
            title = stringResource(title),
            navigation = HeaderAction(R.drawable.ic_back, stringResource(R.string.back), onBack),
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (step == OnboardingStep.INCOMES || step == OnboardingStep.PAYMENTS) {
                TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = MinTouchTarget)) {
                    Text(stringResource(R.string.onboarding_skip))
                }
            }
            val primaryText = if (step == OnboardingStep.RESULT) R.string.result_done else R.string.onboarding_next
            PrimaryButton(stringResource(primaryText), enabled = state.canContinue, onClick = onPrimary)
        }
    }
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Поле суммы в рублях; [isError] показывает подсказку «Проверь сумму». */
@Composable
internal fun AmountField(value: String, onValueChange: (String) -> Unit, @StringRes label: Int, isError: Boolean, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        suffix = { Text("₽") },
        isError = isError,
        supportingText = if (isError) ({ Text(stringResource(R.string.error_amount)) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Карточка регулярного дохода или платежа: название, сумма и число месяца. */
@Composable
internal fun RecurringCard(row: RecurringDraft, onChange: (RecurringDraft) -> Unit, onRemove: (String) -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = row.name,
                onValueChange = { onChange(row.copy(name = it)) },
                label = { Text(stringResource(R.string.recurring_name)) },
                isError = row.nameError,
                supportingText = if (row.nameError) ({ Text(stringResource(R.string.error_name)) }) else null,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            RemoveButton(R.string.recurring_remove) { onRemove(row.id) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AmountField(
                value = row.amount,
                onValueChange = { onChange(row.copy(amount = it)) },
                label = R.string.recurring_amount,
                isError = row.amountError,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = row.day,
                onValueChange = { onChange(row.copy(day = it)) },
                label = { Text(stringResource(R.string.recurring_day)) },
                isError = row.dayError,
                supportingText = if (row.dayError) ({ Text(stringResource(R.string.error_day)) }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun RemoveButton(@StringRes description: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(description))
    }
}
