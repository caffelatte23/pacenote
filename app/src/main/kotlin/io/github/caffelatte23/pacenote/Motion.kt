package io.github.caffelatte23.pacenote

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role

internal object Motion {
    private const val PRESS = 120
    private const val CHANGE = 200
    private const val MOVE = 300
    const val PRESSED_SCALE = 0.96f

    fun <T> press() = tween<T>(PRESS, easing = LinearOutSlowInEasing)

    fun <T> change() = tween<T>(CHANGE, easing = LinearOutSlowInEasing)

    fun <T> move() = tween<T>(MOVE, easing = LinearOutSlowInEasing)
}

@Composable
internal fun selectionColor(
    selected: Boolean,
    active: Color,
    inactive: Color,
): Color {
    val fraction = animateFloatAsState(if (selected) 1f else 0f, Motion.change())
    return lerp(inactive, active, fraction.value)
}

@Composable
internal fun Modifier.logButton(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed = source.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed.value) Motion.PRESSED_SCALE else 1f, Motion.press())
    return clickable(source, indication = null, role = Role.Button, onClick = onClick)
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
}

internal fun Modifier.moveWithList(scope: LazyItemScope): Modifier =
    with(scope) { this@moveWithList.animateItem(null, Motion.move(), null) }
