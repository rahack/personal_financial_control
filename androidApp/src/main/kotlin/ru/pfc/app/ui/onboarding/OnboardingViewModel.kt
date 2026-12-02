package ru.pfc.app.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.yearMonth
import kotlinx.serialization.Serializable
import ru.pfc.shared.data.repository.AccountBalance
import ru.pfc.shared.data.repository.FirstRunSetup
import ru.pfc.shared.forecast.SpendableBreakdown
import ru.pfc.shared.forecast.SpendableInput
import ru.pfc.shared.forecast.calculateSpendable
import ru.pfc.shared.forecast.overdueDates
import ru.pfc.shared.model.Account
import ru.pfc.shared.model.AccountType
import ru.pfc.shared.model.Bank
import ru.pfc.shared.model.Operation
import ru.pfc.shared.model.OperationSource
import ru.pfc.shared.model.OperationStatus
import ru.pfc.shared.model.OperationType
import ru.pfc.shared.model.Recurring
import ru.pfc.shared.model.RecurringFulfillment
import ru.pfc.shared.model.RecurringKind
import ru.pfc.shared.model.RecurringPeriod
import ru.pfc.shared.money.Money
import ru.pfc.shared.money.parseMoney
import ru.pfc.shared.time.AppClock
import java.util.UUID
import kotlin.time.Instant

/** Ключ черновика в [SavedStateHandle]: черновик переживает поворот экрана и пересоздание процесса. */
internal const val DRAFT_KEY = "onboarding_draft"

/**
 * Категории доходов из начального набора (U3): по категории U4 связывает доход с операцией (KTD9).
 * Аванс и зарплата — «Зарплата», добавленный пользователем доход — «Другие доходы».
 */
private const val SALARY_CATEGORY = "default.salary"
internal const val OTHER_INCOME_CATEGORY = "default.other_income"

/** Шаги первого запуска из UX §4 без банков и доступа к уведомлениям: их добавляет U14. */
enum class OnboardingStep { WELCOME, ACCOUNTS, INCOMES, PAYMENTS, RESULT }

/** Карточка на шаге счетов: банк MVP, другой банк или наличные. */
enum class AccountChoice(val bank: Bank?) { TBANK(Bank.TBANK), VTB(Bank.VTB), OZON(Bank.OZON), OTHER_BANK(null), CASH(null) }

/** Счёт в черновике. Суммы хранятся так, как их ввёл пользователь; пустое поле — 0 ₽. */
@Serializable
data class AccountDraft(
    val id: String,
    /** Идентификатор корректировки с начальным остатком: повторная запись не создаёт второй остаток. */
    val openingId: String,
    val choice: AccountChoice,
    val name: String,
    val credit: Boolean = false,
    val balance: String = "",
    val limit: String = "",
    val debt: String = "",
) {
    val isCredit: Boolean get() = credit && choice != AccountChoice.CASH
    val balanceError: Boolean get() = !isCredit && !balance.isAmountOrBlank()
    val limitError: Boolean get() = isCredit && !limit.isAmountOrBlank()
    val debtError: Boolean get() = isCredit && !debt.isAmountOrBlank()

    /** Проверяются только видимые поля: у кредитной карты — лимит и долг, у остальных счетов — остаток. */
    val isValid: Boolean get() = !balanceError && !limitError && !debtError
}

private fun String.isAmountOrBlank() = isBlank() || parseMoney(this) != null

/** Регулярный доход или платёж в черновике. Строка без суммы не сохраняется. */
@Serializable
data class RecurringDraft(
    val id: String,
    val name: String,
    val categoryId: String?,
    val amount: String = "",
    val day: String = "",
) {
    private val filled: Boolean get() = amount.isNotBlank()
    val nameError: Boolean get() = filled && name.isBlank()
    val amountError: Boolean get() = filled && (parseMoney(amount)?.minorUnits ?: 0) <= 0
    val dayError: Boolean get() = filled && dayOfMonth == null
    val isValid: Boolean get() = !nameError && !amountError && !dayError
    internal val dayOfMonth: Int? get() = day.toIntOrNull()?.takeIf { it in 1..31 }
}

@Serializable
data class OnboardingDraft(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val accounts: List<AccountDraft> = emptyList(),
    val incomes: List<RecurringDraft> = emptyList(),
    val payments: List<RecurringDraft> = emptyList(),
)

/** Названия доходов по умолчанию из ресурсов: аванс 25-го и зарплата 10-го (A9). */
class DefaultIncomes(val advance: String, val salary: String)

data class OnboardingState(
    val draft: OnboardingDraft,
    /** Расчёт для шага «Готово» (R16, UX §4, шаг 7); на остальных шагах null. */
    val result: SpendableBreakdown? = null,
    val saving: Boolean = false,
    /** Данные записаны: приложение переходит на главную. */
    val done: Boolean = false,
) {
    val canContinue: Boolean
        get() = when (draft.step) {
            OnboardingStep.WELCOME -> true
            OnboardingStep.ACCOUNTS -> draft.accounts.isNotEmpty() && draft.accounts.all { it.isValid }
            OnboardingStep.INCOMES -> draft.incomes.all { it.isValid }
            OnboardingStep.PAYMENTS -> draft.payments.all { it.isValid }
            OnboardingStep.RESULT -> !saving && !done
        }
}

/**
 * Первый запуск (U6, R32, F1). Черновик живёт в [SavedStateHandle] и записывается одной транзакцией
 * только на шаге «Готово», поэтому брошенный посередине онбординг не оставляет в базе ничего.
 */
class OnboardingViewModel(
    private val handle: SavedStateHandle,
    private val clock: AppClock,
    private val defaultIncomes: DefaultIncomes,
    private val save: suspend (FirstRunSetup) -> Unit,
) : ViewModel() {
    private val _state = MutableStateFlow(stateOf(restoreDraft() ?: OnboardingDraft(incomes = defaultIncomeRows())))
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    fun start() = updateDraft { it.copy(step = OnboardingStep.ACCOUNTS) }

    fun next() {
        if (!_state.value.canContinue) return
        updateDraft { it.copy(step = OnboardingStep.entries[it.step.ordinal + 1]) }
    }

    /** «Пропустить» на шагах доходов и платежей: введённое на шаге не сохраняется. */
    fun skip() = updateDraft { draft ->
        when (draft.step) {
            OnboardingStep.INCOMES -> draft.copy(incomes = emptyList(), step = OnboardingStep.PAYMENTS)
            OnboardingStep.PAYMENTS -> draft.copy(payments = emptyList(), step = OnboardingStep.RESULT)
            else -> draft
        }
    }

    /** Шаг назад; с приветствия назад некуда. */
    fun back() {
        val step = _state.value.draft.step
        if (step == OnboardingStep.WELCOME) return
        updateDraft { it.copy(step = OnboardingStep.entries[step.ordinal - 1]) }
    }

    /** «Указать доход» на шаге «Готово»: возврат к доходам, после пропуска — снова с доходами по умолчанию. */
    fun editIncomes() = updateDraft { draft ->
        draft.copy(step = OnboardingStep.INCOMES, incomes = draft.incomes.ifEmpty { defaultIncomeRows() })
    }

    fun addAccount(choice: AccountChoice, name: String) = updateDraft {
        it.copy(accounts = it.accounts + AccountDraft(id = newId(), openingId = newId(), choice = choice, name = name))
    }

    fun updateAccount(account: AccountDraft) = updateDraft { draft ->
        draft.copy(accounts = draft.accounts.map { if (it.id == account.id) account else it })
    }

    fun removeAccount(id: String) = updateDraft { draft -> draft.copy(accounts = draft.accounts.filterNot { it.id == id }) }

    fun addRecurring(kind: RecurringKind, name: String, categoryId: String?) =
        changeRecurring(kind) { it + RecurringDraft(id = newId(), name = name, categoryId = categoryId) }

    fun updateRecurring(kind: RecurringKind, row: RecurringDraft) =
        changeRecurring(kind) { rows -> rows.map { if (it.id == row.id) row else it } }

    fun removeRecurring(kind: RecurringKind, id: String) = changeRecurring(kind) { rows -> rows.filterNot { it.id == id } }

    /** «На главную»: запись одной транзакцией; повторное нажатие во время записи ничего не делает. */
    fun finish() {
        if (!_state.value.canContinue) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                save(_state.value.draft.toSetup(clock.now(), clock.timeZone()))
                _state.update { it.copy(done = true) }
            } finally {
                _state.update { it.copy(saving = false) }
            }
        }
    }

    private fun changeRecurring(kind: RecurringKind, change: (List<RecurringDraft>) -> List<RecurringDraft>) = updateDraft { draft ->
        when (kind) {
            RecurringKind.INCOME -> draft.copy(incomes = change(draft.incomes))
            RecurringKind.PAYMENT -> draft.copy(payments = change(draft.payments))
        }
    }

    private fun updateDraft(change: (OnboardingDraft) -> OnboardingDraft) {
        val draft = change(_state.value.draft)
        handle[DRAFT_KEY] = encodeToSavedState(OnboardingDraft.serializer(), draft)
        _state.update { stateOf(draft).copy(saving = it.saving, done = it.done) }
    }

    private fun restoreDraft(): OnboardingDraft? =
        handle.get<SavedState>(DRAFT_KEY)?.let { decodeFromSavedState(OnboardingDraft.serializer(), it) }

    private fun stateOf(draft: OnboardingDraft): OnboardingState {
        if (draft.step != OnboardingStep.RESULT) return OnboardingState(draft)
        val now = clock.now()
        return OnboardingState(draft, draft.toSetup(now, clock.timeZone()).spendable(now.toLocalDateTime(clock.timeZone()).date))
    }

    private fun defaultIncomeRows() = listOf(
        RecurringDraft(id = newId(), name = defaultIncomes.advance, categoryId = SALARY_CATEGORY, day = "25"),
        RecurringDraft(id = newId(), name = defaultIncomes.salary, categoryId = SALARY_CATEGORY, day = "10"),
    )

    private fun newId() = UUID.randomUUID().toString()
}

/** Черновик в данные для записи: счета, их начальные остатки корректировками (KTD7) и регулярные записи с суммой. */
internal fun OnboardingDraft.toSetup(now: Instant, timeZone: TimeZone): FirstRunSetup {
    val today = now.toLocalDateTime(timeZone).date
    val newAccounts = accounts.map { draft ->
        Account(
            id = draft.id,
            name = draft.name,
            type = when {
                draft.choice == AccountChoice.CASH -> AccountType.CASH
                draft.isCredit -> AccountType.CREDIT_CARD
                else -> AccountType.DEBIT_CARD
            },
            bank = draft.choice.bank,
            creditLimit = if (draft.isCredit) parseMoney(draft.limit) else null,
            updatedAt = now,
        )
    }
    val openingBalances = accounts.map { draft ->
        // Долг кредитной карты — отрицательный остаток, лимит в собственные деньги не входит (A1).
        val balance = if (draft.isCredit) -(parseMoney(draft.debt) ?: Money(0)) else parseMoney(draft.balance) ?: Money(0)
        Operation(
            id = draft.openingId,
            type = OperationType.ADJUSTMENT,
            amount = balance,
            accountId = draft.id,
            occurredAt = now,
            localDate = today,
            status = OperationStatus.CONFIRMED,
            source = OperationSource.MANUAL,
            balanceAfter = balance,
            updatedAt = now,
        )
    }
    val recurring = incomes.mapNotNull { it.toRecurring(RecurringKind.INCOME, today, now) } +
        payments.mapNotNull { it.toRecurring(RecurringKind.PAYMENT, today, now) }
    // Платежи последних дней введённый остаток уже учитывает: расчёт не должен вычесть их ещё раз как просроченные.
    val fulfillments = recurring.filter { it.kind == RecurringKind.PAYMENT }.flatMap { payment ->
        payment.overdueDates(today).map { date ->
            RecurringFulfillment(id = fulfillmentId(payment.id, date), recurringId = payment.id, dueDate = date, updatedAt = now)
        }
    }
    return FirstRunSetup(newAccounts, openingBalances, recurring, fulfillments)
}

/** Постоянный идентификатор отметки: повторная запись после сбоя не создаёт вторую отметку на ту же дату. */
private fun fulfillmentId(recurringId: String, date: LocalDate) = UUID.nameUUIDFromBytes("$recurringId/$date".toByteArray()).toString()

/** «Можно тратить» по данным первого запуска (шаг «Готово»): те же правила U4, что и на главной. */
internal fun FirstRunSetup.spendable(today: LocalDate): SpendableBreakdown {
    val balances = accounts.zip(openingBalances) { account, opening -> AccountBalance(account, requireNotNull(opening.balanceAfter), emptySet()) }
    return calculateSpendable(SpendableInput(balances, recurring, fulfillments, emptyList(), today))
}

private fun RecurringDraft.toRecurring(kind: RecurringKind, today: LocalDate, now: Instant): Recurring? {
    if (!isValid) return null
    val amount = parseMoney(amount) ?: return null
    val day = dayOfMonth ?: return null
    return Recurring(
        id = id,
        name = name.trim(),
        kind = kind,
        amount = amount,
        period = RecurringPeriod.MONTH,
        anchorDate = lastDateBefore(today, day),
        categoryId = categoryId,
        updatedAt = now,
    )
}

/**
 * Дата отсчёта для записи на число [day] (KTD7): последняя дата раньше [today] с этим числом. Для 29–31 это ближайший
 * прошедший месяц, где такое число есть: «31-е» 24 ноября даёт 31 октября, поэтому ближайшая дата — 30 ноября,
 * а 31 декабря сохраняется (KTD8).
 */
private fun lastDateBefore(today: LocalDate, day: Int): LocalDate {
    var month = today.yearMonth
    while (true) {
        if (day <= month.lastDay.day) {
            val date = LocalDate(month.year, month.month, day)
            if (date < today) return date
        }
        month = month.minus(1, DateTimeUnit.MONTH)
    }
}
