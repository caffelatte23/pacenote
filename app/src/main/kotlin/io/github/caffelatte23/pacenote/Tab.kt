package io.github.caffelatte23.pacenote

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.caffelatte23.pacenote.theme.LocalPacenoteColors
import io.github.caffelatte23.pacenote.theme.PacenoteFonts

internal data class Tab(
    val route: Any,
    val label: Int,
    val icon: Int,
)

internal val tabs =
    listOf(
        Tab(Now, R.string.now, R.drawable.ic_now),
        Tab(Summary, R.string.summary, R.drawable.ic_summary),
        Tab(Routines, R.string.routines, R.drawable.ic_routines),
    )

@Composable
internal fun BottomTabs(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPacenoteColors.current
    Row(
        modifier
            .shadow(8.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(colors.surface)
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
            .selectableGroup(),
    ) {
        tabs.forEach { tab ->
            val active = tab == selected
            val tint = selectionColor(active, colors.ink, colors.muted)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Box(
                    Modifier
                        .size(56.dp, 32.dp)
                        .background(selectionColor(active, colors.accentSoft, colors.surface), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(tab.icon), contentDescription = null, colorFilter = ColorFilter.tint(tint))
                }
                BasicText(
                    stringResource(tab.label),
                    style =
                        TextStyle(
                            color = tint,
                            fontFamily = PacenoteFonts.zenMaruGothic,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp,
                        ),
                )
            }
        }
    }
}
