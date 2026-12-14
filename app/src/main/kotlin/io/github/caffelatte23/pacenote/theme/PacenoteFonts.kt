package io.github.caffelatte23.pacenote.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.caffelatte23.pacenote.R

internal object PacenoteFonts {
    val zenMaruGothic =
        FontFamily(
            Font(R.font.zen_maru_gothic_medium, FontWeight.Medium),
            Font(R.font.zen_maru_gothic_bold, FontWeight.Bold),
        )

    val nunito =
        FontFamily(
            Font(R.font.nunito_bold, FontWeight.Bold),
            Font(R.font.nunito_extra_bold, FontWeight.ExtraBold),
        )
}
