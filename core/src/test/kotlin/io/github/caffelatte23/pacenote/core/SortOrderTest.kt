package io.github.caffelatte23.pacenote.core

import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SortOrderTest {
    @Test
    fun handlesOpenEndsAndAdjacentKeys() {
        val first = sortOrderBetween(null, null)
        assertTrue(sortOrderBetween(null, "0") < "0")
        assertTrue(sortOrderBetween(first, null) > first)
        assertTrue(sortOrderBetween("0", "1") in "0".."1" && sortOrderBetween("0", "1").length > 1)
        assertThrows(IllegalArgumentException::class.java) { sortOrderBetween("a", "a") }
    }

    @Test
    fun repeatedlySplitsPrefixGapFromBothEnds() {
        var low = "a"
        var high = "a\""
        repeat(500) {
            val middle = sortOrderBetween(low, high)
            assertTrue(low < middle && middle < high)
            if (it % 2 == 0) low = middle else high = middle
        }
    }
}
