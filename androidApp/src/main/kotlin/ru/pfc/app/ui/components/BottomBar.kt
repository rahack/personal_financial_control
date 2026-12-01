package ru.pfc.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.pfc.app.R
import ru.pfc.app.ui.navigation.Tab
import ru.pfc.app.ui.theme.MinTouchTarget

/**
 * Нижняя навигация направления B (R34, UX §7): плавающая капсула с тремя вкладками и отдельная круглая кнопка «+» справа.
 * Касание «+» открывает ввод операции, долгое нажатие — голосовой ввод; до вехи M4 оно тоже открывает ручной ввод.
 */
@Composable
fun BottomBar(
    current: Tab,
    onSelect: (Tab) -> Unit,
    onAdd: () -> Unit,
    onAddLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = CircleShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.weight(1f),
        ) {
            Row(Modifier.selectableGroup().padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Tab.entries.forEach { tab -> TabItem(tab, selected = tab == current, onClick = { onSelect(tab) }) }
            }
        }
        AddButton(onAdd, onAddLongPress)
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(CircleShape)
            .defaultMinSize(minWidth = 72.dp, minHeight = MinTouchTarget)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(painterResource(tab.icon), contentDescription = null, tint = color)
        Text(stringResource(tab.label), style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AddButton(onClick: () -> Unit, onLongClick: () -> Unit) {
    val description = stringResource(R.string.add_operation)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics {
                contentDescription = description
                role = Role.Button
            },
    ) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
    }
}
