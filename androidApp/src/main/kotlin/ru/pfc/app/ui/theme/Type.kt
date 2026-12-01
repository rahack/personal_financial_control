package ru.pfc.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ru.pfc.app.R

// Шрифты UX §7 (лицензия OFL, тексты лицензий — в assets/licenses). Оба файла переменные:
// начертание задаёт ось веса, а Android поддерживает такие шрифты с версии 8.0 — минимальной для приложения.

/** Unbounded 500 и 700 — главная цифра, заголовки экранов, вывод подсказки. */
val Unbounded = FontFamily(
    Font(R.font.unbounded, FontWeight.Medium),
    Font(R.font.unbounded, FontWeight.Bold),
)

/** Inter 400, 500 и 600 — всё остальное. */
val Inter = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
)

val AppTypography = Typography(
    // Главная цифра «Можно тратить сегодня».
    displayLarge = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 52.sp),
    // Заголовки экранов.
    headlineMedium = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    // Вывод подсказки и заголовки карточек.
    titleMedium = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)
