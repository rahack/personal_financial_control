package ru.pfc.app.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.pfc.app.R
import ru.pfc.app.ui.components.AppCard
import ru.pfc.app.ui.components.HeaderAction
import ru.pfc.app.ui.components.Pill
import ru.pfc.app.ui.components.ScreenHeader
import ru.pfc.app.ui.theme.ThemeSetting

/**
 * Профиль (UX 3.8): всё, что настраивается редко. Здесь пока только внешний вид (R35);
 * разделы счетов, категорий, регулярных платежей и остальные появляются вместе со своими единицами.
 */
@Composable
fun ProfileScreen(theme: ThemeSetting, onThemeChange: (ThemeSetting) -> Unit, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = stringResource(R.string.profile),
            navigation = HeaderAction(R.drawable.ic_back, stringResource(R.string.back), onBack),
        )
        AppCard(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .selectableGroup(),
            ) {
                ThemeSetting.entries.forEach { option ->
                    Pill(
                        text = stringResource(option.label()),
                        selected = theme == option,
                        onClick = { onThemeChange(option) },
                    )
                }
            }
        }
    }
}

@StringRes
private fun ThemeSetting.label(): Int = when (this) {
    ThemeSetting.SYSTEM -> R.string.theme_system
    ThemeSetting.LIGHT -> R.string.theme_light
    ThemeSetting.DARK -> R.string.theme_dark
}
