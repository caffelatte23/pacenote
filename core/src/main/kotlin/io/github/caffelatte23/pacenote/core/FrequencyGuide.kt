package io.github.caffelatte23.pacenote.core

import kotlin.math.abs
import kotlin.math.roundToInt

private const val DAYS = 30
private const val TOLERANCE = 0.15

// 編集画面の目安は暦や休止に左右されない標準的な間隔。
fun Period.guideDays(count: Int): IntRange {
    require(count in 1..maxCount)
    val days = if (this == Period.MONTH) DAYS else maxCount
    val interval = days.toDouble() / count
    val nearest = interval.roundToInt()
    return when {
        interval <= 1 + TOLERANCE -> 1..1
        abs(interval - nearest) < TOLERANCE -> nearest..nearest
        else -> interval.toInt()..interval.toInt() + 1
    }
}
