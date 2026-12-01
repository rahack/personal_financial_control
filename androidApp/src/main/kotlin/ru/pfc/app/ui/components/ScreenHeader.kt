package ru.pfc.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** Заголовок экрана шрифтом Unbounded (UX §7) с необязательными кнопками-значками слева и справа. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    navigation: HeaderAction? = null,
    action: HeaderAction? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigation?.let { HeaderIconButton(it) }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        action?.let { HeaderIconButton(it) }
    }
}

/** Кнопка-значок заголовка; [description] читает экранный диктор. */
class HeaderAction(@DrawableRes val icon: Int, val description: String, val onClick: () -> Unit)

@Composable
private fun HeaderIconButton(action: HeaderAction) {
    IconButton(onClick = action.onClick) {
        Icon(painterResource(action.icon), contentDescription = action.description, tint = MaterialTheme.colorScheme.onBackground)
    }
}
