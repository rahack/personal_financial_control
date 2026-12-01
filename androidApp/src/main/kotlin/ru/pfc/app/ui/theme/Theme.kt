package ru.pfc.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** Формы UX §7: карточки скруглены на 20 dp, кнопки и переключатели — «пилюли» (CircleShape в компонентах). */
val AppShapes = Shapes(
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(20.dp),
)

/** Минимальный размер касаемого элемента: больше 44 px из UX §7, по рекомендации Android. */
val MinTouchTarget = 48.dp

@Composable
fun isDarkTheme(setting: ThemeSetting): Boolean = when (setting) {
    ThemeSetting.SYSTEM -> isSystemInDarkTheme()
    ThemeSetting.LIGHT -> false
    ThemeSetting.DARK -> true
}

@Composable
fun AppTheme(setting: ThemeSetting, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isDarkTheme(setting)) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
