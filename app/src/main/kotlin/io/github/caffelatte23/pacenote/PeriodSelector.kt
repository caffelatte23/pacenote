package io.github.caffelatte23.pacenote

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.caffelatte23.pacenote.core.Period
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors

@Composable
internal fun PeriodSelector(
    options: List<Period>,
    selected: Period,
    role: Role,
    onSelect: (Period) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (Period, Boolean) -> Unit,
) {
    val colors = LocalPacenoteColors.current
    val position = animateFloatAsState(options.indexOf(selected).toFloat(), Motion.move())
    Row(
        modifier
            .selectableGroup()
            .background(colors.surface, CircleShape)
            .padding(4.dp)
            .drawBehind {
                val width = size.width / options.size
                val rtl = layoutDirection == LayoutDirection.Rtl
                val index = if (rtl) options.lastIndex - position.value else position.value
                drawRoundRect(
                    colors.accentSoft,
                    Offset(width * index, 0f),
                    Size(width, size.height),
                    CornerRadius(size.height / 2),
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val active = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .selectable(active, role = role) { onSelect(option) }
                    .sizeIn(minWidth = 52.dp, minHeight = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                label(option, active)
            }
        }
    }
}
