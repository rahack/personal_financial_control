package ru.pfc.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.pfc.app.ui.theme.MinTouchTarget

/** «Пилюля» выбора (UX §7): выбранная залита цветом действия, остальные — цветом элементов внутри карточек. */
@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PillSurface(text, selected, modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick))
}

/** «Пилюля» действия, например «Наличные» на шаге счетов: выглядит как невыбранная [Pill], а для диктора это кнопка. */
@Composable
fun ActionPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PillSurface(text, selected = false, modifier.clickable(role = Role.Button, onClick = onClick))
}

@Composable
private fun PillSurface(text: String, selected: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.defaultMinSize(minHeight = MinTouchTarget),
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surfaceContainer,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        )
    }
}
