package io.github.caffelatte23.pacenote.core

// Printable ASCII sorts identically in Kotlin and SQLite. Reserve ! for padding.
fun sortOrderBetween(
    before: String?,
    after: String?,
): String {
    val lower = before.orEmpty()
    require(after == null || (lower < after && !after.endsWith('!')))
    val prefix = StringBuilder()
    var bounded = after != null
    while (true) {
        val index = prefix.length
        val left = lower.getOrNull(index) ?: '!'
        val right = if (bounded) requireNotNull(after)[index] else '~'
        if (right - left > 1) return prefix.append(left + (right - left) / 2).toString()
        prefix.append(left)
        bounded = bounded && left == right
    }
}
