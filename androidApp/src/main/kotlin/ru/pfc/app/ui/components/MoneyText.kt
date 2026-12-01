package ru.pfc.app.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import ru.pfc.shared.money.Money
import ru.pfc.shared.money.format

/** Сумма по UX §6: разряды через неразрывный пробел и знак рубля, например «12 400 ₽». */
@Composable
fun MoneyText(
    money: Money,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    Text(text = money.format(), modifier = modifier, style = style, color = color, maxLines = 1)
}
