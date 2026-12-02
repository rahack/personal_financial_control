package ru.pfc.app.ui.onboarding

import android.os.Bundle
import androidx.annotation.StringRes
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import ru.pfc.app.R
import ru.pfc.app.ui.theme.AppTheme
import ru.pfc.app.ui.theme.ThemeSetting
import ru.pfc.shared.data.repository.FirstRunSetup
import ru.pfc.shared.model.AccountType
import ru.pfc.shared.model.RecurringKind
import ru.pfc.shared.money.Money
import ru.pfc.shared.money.format
import ru.pfc.shared.time.AppClock
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class OnboardingFlowTest {
    @get:Rule
    val compose = createComposeRule()

    /** 1 декабря: до 1 января 31 день, до зарплаты 11-го — 10 дней. */
    private val clock = object : AppClock {
        override fun now() = Instant.parse("2026-12-01T09:00:00Z")
        override fun timeZone() = TimeZone.of("Europe/Moscow")
    }

    private var saved: FirstRunSetup? = null
    private var done = false

    private fun string(@StringRes id: Int) = RuntimeEnvironment.getApplication().getString(id)

    private fun rub(rubles: Long) = Money(rubles * 100)

    private fun newViewModel(handle: SavedStateHandle = SavedStateHandle()) = OnboardingViewModel(
        handle = handle,
        clock = clock,
        defaultIncomes = DefaultIncomes(advance = string(R.string.income_advance), salary = string(R.string.income_salary)),
        save = { saved = it },
    )

    private fun showOnboarding(viewModel: OnboardingViewModel = newViewModel()) = compose.setContent {
        AppTheme(ThemeSetting.DARK) { OnboardingScreen(viewModel, onDone = { done = true }) }
    }

    /** Кнопка внизу экрана: она вне прокручиваемого содержимого. */
    private fun tap(@StringRes id: Int) = button(string(id)).performClick()

    /** Карточка или ссылка внутри прокручиваемого содержимого шага. */
    private fun pick(@StringRes id: Int) = button(string(id)).performScrollTo().performClick()

    /** Кнопка или карточка выбора с текстом [text], но не поле ввода с таким значением. */
    private fun button(text: String) = compose.onNode(hasText(text) and hasClickAction() and hasSetTextAction().not())

    private fun field(@StringRes label: Int, index: Int = 0): SemanticsNodeInteraction =
        compose.onAllNodes(hasSetTextAction() and hasText(string(label)))[index].performScrollTo()

    private fun next() = tap(R.string.onboarding_next)

    private fun assertShown(money: Money) = compose.onNodeWithText(money.format()).performScrollTo().assertIsDisplayed()

    @Test
    fun accountsStepNeedsAtLeastOneAccount() {
        showOnboarding()
        tap(R.string.onboarding_start)
        button(string(R.string.onboarding_next)).assertIsNotEnabled()

        pick(R.string.account_cash)
        button(string(R.string.onboarding_next)).assertIsEnabled()

        compose.onNodeWithContentDescription(string(R.string.account_remove)).performClick()
        button(string(R.string.onboarding_next)).assertIsNotEnabled()
    }

    @Test
    fun wrongAmountIsShownAndBlocksNextStep() {
        showOnboarding()
        tap(R.string.onboarding_start)
        pick(R.string.account_cash)
        field(R.string.account_balance).performTextInput("1,2,3")

        compose.onNodeWithText(string(R.string.error_amount)).assertIsDisplayed()
        button(string(R.string.onboarding_next)).assertIsNotEnabled()
    }

    @Test
    fun hiddenWrongLimitDoesNotBlockDebitCard() {
        showOnboarding()
        tap(R.string.onboarding_start)
        pick(R.string.account_tbank)
        pick(R.string.account_credit)
        field(R.string.account_limit).performTextInput("1,2,3")
        button(string(R.string.onboarding_next)).assertIsNotEnabled()

        pick(R.string.account_debit)
        button(string(R.string.onboarding_next)).assertIsEnabled()
    }

    @Test
    fun skippedIncomesAndPaymentsCountUntilEndOfMonthAndOfferIncome() {
        showOnboarding()
        tap(R.string.onboarding_start)
        pick(R.string.account_cash)
        field(R.string.account_balance).performTextInput("31000")
        next()
        tap(R.string.onboarding_skip)
        tap(R.string.onboarding_skip)

        assertShown(rub(1_000))
        pick(R.string.result_add_income)
        compose.onNodeWithText(string(R.string.incomes_title)).assertIsDisplayed()
    }

    /** AE8 без цели: в первом запуске целей нет, поэтому взнос 5 000 ₽ заменён платежом по кредиту на ту же сумму. */
    @Test
    fun fullPathWithAe8DataGivesThousandPerDayAndSavesEverything() {
        showOnboarding()
        tap(R.string.onboarding_start)
        pick(R.string.account_cash)
        field(R.string.account_balance).performTextInput("30 000")
        next()
        field(R.string.recurring_amount, index = 1).performTextInput("50000")
        field(R.string.recurring_day, index = 1).performTextReplacement("11")
        next()
        pick(R.string.payment_rent)
        field(R.string.recurring_amount).performTextInput("15000")
        field(R.string.recurring_day).performTextInput("5")
        pick(R.string.payment_loan)
        field(R.string.recurring_amount, index = 1).performTextInput("5000")
        field(R.string.recurring_day, index = 1).performTextInput("8")
        next()

        assertShown(rub(1_000))
        tap(R.string.result_done)
        compose.waitForIdle()

        val setup = requireNotNull(saved)
        assertEquals(listOf(AccountType.CASH), setup.accounts.map { it.type })
        assertEquals(listOf(rub(30_000)), setup.openingBalances.map { it.balanceAfter })
        assertEquals(
            listOf(
                string(R.string.income_salary) to RecurringKind.INCOME,
                string(R.string.payment_rent) to RecurringKind.PAYMENT,
                string(R.string.payment_loan) to RecurringKind.PAYMENT,
            ),
            setup.recurring.map { it.name to it.kind },
        )
        assertTrue(done)
    }

    @Test
    fun creditCardDebtReducesResultAndLimitIsNotOwnMoney() {
        showOnboarding()
        tap(R.string.onboarding_start)
        pick(R.string.account_cash)
        field(R.string.account_balance).performTextInput("30000")
        pick(R.string.account_tbank)
        pick(R.string.account_credit)
        field(R.string.account_limit).performTextInput("50000")
        field(R.string.account_debt).performTextInput("10000")
        next()
        tap(R.string.onboarding_skip)
        tap(R.string.onboarding_skip)

        assertShown(rub(20_000))
        tap(R.string.result_done)
        compose.waitForIdle()

        val credit = requireNotNull(saved).accounts.single { it.type == AccountType.CREDIT_CARD }
        assertEquals(rub(50_000), credit.creditLimit)
        assertEquals(rub(-10_000), requireNotNull(saved).openingBalances.single { it.accountId == credit.id }.balanceAfter)
    }

    @Test
    fun processRecreationKeepsEnteredData() {
        val handle = SavedStateHandle()
        var viewModel by mutableStateOf(newViewModel(handle))
        compose.setContent { AppTheme(ThemeSetting.DARK) { OnboardingScreen(viewModel, onDone = {}) } }
        tap(R.string.onboarding_start)
        pick(R.string.account_cash)
        field(R.string.account_balance).performTextInput("12345")

        viewModel = newViewModel(SavedStateHandle(mapOf(DRAFT_KEY to handle.get<Bundle>(DRAFT_KEY))))

        compose.onNodeWithText(string(R.string.accounts_title)).assertIsDisplayed()
        compose.onNodeWithText("12345").assertIsDisplayed()
    }

    @Test
    fun databaseWithAccountsOpensHomeInsteadOfOnboarding() {
        compose.setContent { FirstRunGate(flowOf(true), onboarding = { Text("onboarding") }) { Text("home") } }
        compose.onNodeWithText("home").assertIsDisplayed()
        compose.onNodeWithText("onboarding").assertDoesNotExist()
    }

    @Test
    fun emptyDatabaseOpensOnboardingAndHomeAfterIt() {
        compose.setContent {
            FirstRunGate(flowOf(false), onboarding = { done -> Button(onClick = done) { Text("onboarding") } }) { Text("home") }
        }
        compose.onNodeWithText("onboarding").performClick()
        compose.onNodeWithText("home").assertIsDisplayed()
    }
}
