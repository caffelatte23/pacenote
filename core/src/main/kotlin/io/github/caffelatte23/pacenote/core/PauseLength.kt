package io.github.caffelatte23.pacenote.core

import java.time.LocalDate

enum class PauseLength {
    WEEK,
    TWO_WEEKS,
    MONTH,
    OPEN,
    ;

    fun resumeOn(start: LocalDate): LocalDate? =
        when (this) {
            WEEK -> start.plusWeeks(1)
            TWO_WEEKS -> start.plusWeeks(2)
            MONTH -> start.plusMonths(1)
            OPEN -> null
        }
}
