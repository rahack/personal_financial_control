package ru.pfc.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Цвета направления B «Смелый» (UX §7). Один акцент — лаймовый, всё остальное — оттенки серого.

private val Lime = Color(0xFFC6F432)
private val Ink = Color(0xFF0E0F12)

/**
 * Тёмная тема — основная. Акцент [Lime] — цвет действий, главной цифры и активной вкладки, текст на нём [Ink].
 * Предупреждение (нехватка денег, сломанная автоматизация) — errorContainer и onErrorContainer.
 */
val DarkColors = darkColorScheme(
    primary = Lime,
    onPrimary = Ink,
    primaryContainer = Lime,
    onPrimaryContainer = Ink,
    background = Ink,
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF1A1C22),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF24262E),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainer = Color(0xFF24262E),
    surfaceContainerHigh = Color(0xFF2A2D36),
    outline = Color(0xFF2C2F38),
    outlineVariant = Color(0xFF2C2F38),
    errorContainer = Color(0xFF2A1C12),
    onErrorContainer = Color(0xFFFDBA74),
)

/**
 * Светлая тема (R35). Лаймовый на белом нечитаем как цвет текста, поэтому он работает только как заливка:
 * главная цифра лежит на лаймовой плашке (primaryContainer), а основные кнопки чёрные с лаймовым значком (primary).
 * Цвета элементов внутри карточек, границ и предупреждения UX §7 для светлой темы не задаёт; они подобраны под неё.
 */
val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Lime,
    primaryContainer = Lime,
    onPrimaryContainer = Ink,
    background = Color(0xFFF2F3EE),
    onBackground = Ink,
    surface = Color(0xFFFFFFFF),
    onSurface = Ink,
    surfaceVariant = Color(0xFFECEDE7),
    onSurfaceVariant = Color(0xFF55575E),
    surfaceContainer = Color(0xFFECEDE7),
    surfaceContainerHigh = Color(0xFFE3E4DD),
    outline = Color(0xFFDADBD4),
    outlineVariant = Color(0xFFDADBD4),
    errorContainer = Color(0xFFFFEDD5),
    onErrorContainer = Color(0xFF9A3412),
)
