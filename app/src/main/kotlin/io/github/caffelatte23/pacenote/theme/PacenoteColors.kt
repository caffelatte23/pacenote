package io.github.caffelatte23.pacenote.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

internal data class PacenoteColors(
    val bg: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val track: Color,
    val accentSoft: Color,
    val accentStrong: Color,
    val ringWeek: Color,
    val ringMonth: Color,
    val lateBg: Color,
    val lateFg: Color,
    val okBg: Color,
    val okFg: Color,
    val doneBg: Color,
    val doneFg: Color,
    val pairs: List<RoutineColors>,
    val extras: ExtraColors? = null,
    val secondaryOnTrack: Color = muted,
    val secondaryOnAccent: Color = ink,
    val decoration: Color = extras?.deco2 ?: if (secondaryOnAccent == muted) accentSoft else track,
    val addForeground: Color = surface,
    val firstDecoration: Color = extras?.deco1 ?: doneBg,
    val history: Color = extras?.histCurrent ?: accentSoft,
    val previewForeground: Color = extras?.accentOn ?: bg,
    val accentForeground: Color = extras?.accentOn ?: surface,
)

internal data class RoutineColors(
    val soft: Color,
    val strong: Color,
)

internal data class ExtraColors(
    val line: Color,
    val accentOn: Color,
    val deco1: Color,
    val deco2: Color,
    val shadow: ShadowToken,
    val shadowUp: ShadowToken,
    val check: Color,
    val onTone: Color,
    val chev: Color,
    val histCurrent: Color,
    val paused: Color,
)

internal data class ShadowToken(
    val offset: DpOffset,
    val blurRadius: Dp,
    val color: Color,
)

// docs/design/tokens.json
internal object PacenotePalettes {
    val peach =
        PacenoteColors(
            bg = Color(0xFFFAF6F1),
            surface = Color(0xFFFFFFFF),
            ink = Color(0xFF3A3440),
            muted = Color(0xFF6E6676),
            track = Color(0xFFF0EAE3),
            accentSoft = Color(0xFFFDE3DA),
            accentStrong = Color(0xFFB5502F),
            ringWeek = Color(0xFFE07A5F),
            ringMonth = Color(0xFF9C84D6),
            lateBg = Color(0xFFFBE5DC),
            lateFg = Color(0xFF9C4A2E),
            okBg = Color(0xFFE0F1E8),
            okFg = Color(0xFF2F7356),
            doneBg = Color(0xFFFCEFD2),
            doneFg = Color(0xFF7A5612),
            pairs =
                listOf(
                    RoutineColors(Color(0xFFFDE3DA), Color(0xFFE07A5F)),
                    RoutineColors(Color(0xFFDDF1E8), Color(0xFF5BAE8C)),
                    RoutineColors(Color(0xFFE0E9FB), Color(0xFF6F8FD8)),
                    RoutineColors(Color(0xFFFCEFD2), Color(0xFFE0A93B)),
                    RoutineColors(Color(0xFFECE4FA), Color(0xFF9C84D6)),
                    RoutineColors(Color(0xFFFBE3EC), Color(0xFFD97A9C)),
                    RoutineColors(Color(0xFFE6F2DA), Color(0xFF86B45E)),
                ),
        )

    val mint =
        PacenoteColors(
            bg = Color(0xFFF3F8F5),
            surface = Color(0xFFFFFFFF),
            ink = Color(0xFF2F3A36),
            muted = Color(0xFF5E6B66),
            track = Color(0xFFE3ECE7),
            accentSoft = Color(0xFFD5EFE3),
            accentStrong = Color(0xFF2F7A5C),
            ringWeek = Color(0xFF4FA683),
            ringMonth = Color(0xFF5B8FD0),
            lateBg = Color(0xFFFBE5DC),
            lateFg = Color(0xFF9C4A2E),
            okBg = Color(0xFFDDF1E8),
            okFg = Color(0xFF2A6E52),
            doneBg = Color(0xFFFCEFD2),
            doneFg = Color(0xFF7A5612),
            pairs =
                listOf(
                    RoutineColors(Color(0xFFD5EFE3), Color(0xFF4FA683)),
                    RoutineColors(Color(0xFFDCEBFA), Color(0xFF5B8FD0)),
                    RoutineColors(Color(0xFFE6F4D6), Color(0xFF7FB052)),
                    RoutineColors(Color(0xFFD8F0F0), Color(0xFF3FA3A3)),
                    RoutineColors(Color(0xFFEAE6FA), Color(0xFF8C7FD0)),
                    RoutineColors(Color(0xFFFDF0D5), Color(0xFFD9A441)),
                    RoutineColors(Color(0xFFFBE3E3), Color(0xFFD98080)),
                ),
        ).run { copy(secondaryOnAccent = muted, decoration = accentSoft) }

    val lavender =
        PacenoteColors(
            bg = Color(0xFFF7F5FB),
            surface = Color(0xFFFFFFFF),
            ink = Color(0xFF36324A),
            muted = Color(0xFF676280),
            track = Color(0xFFECE8F4),
            accentSoft = Color(0xFFE6DFFA),
            accentStrong = Color(0xFF6A55B8),
            ringWeek = Color(0xFF8D76D6),
            ringMonth = Color(0xFFD77BA4),
            lateBg = Color(0xFFFBE5DC),
            lateFg = Color(0xFF9C4A2E),
            okBg = Color(0xFFE0F1E8),
            okFg = Color(0xFF2F7356),
            doneBg = Color(0xFFFCEFD2),
            doneFg = Color(0xFF7A5612),
            pairs =
                listOf(
                    RoutineColors(Color(0xFFE6DFFA), Color(0xFF8D76D6)),
                    RoutineColors(Color(0xFFFBE3EE), Color(0xFFD77BA4)),
                    RoutineColors(Color(0xFFDDE6FB), Color(0xFF6D8BD8)),
                    RoutineColors(Color(0xFFFCE9DA), Color(0xFFDB8F5C)),
                    RoutineColors(Color(0xFFDDF1EB), Color(0xFF57AD93)),
                    RoutineColors(Color(0xFFF7EFCF), Color(0xFFC9A43A)),
                    RoutineColors(Color(0xFFEADCF4), Color(0xFFA86FC8)),
                ),
        )

    val night =
        PacenoteColors(
            bg = Color(0xFF1F1D26),
            surface = Color(0xFF2A2733),
            ink = Color(0xFFF2EEF6),
            muted = Color(0xFFB3ADBF),
            track = Color(0xFF3A3645),
            accentSoft = Color(0xFF4A3B47),
            accentStrong = Color(0xFFF0A58C),
            ringWeek = Color(0xFFF0A58C),
            ringMonth = Color(0xFFB9A3F0),
            lateBg = Color(0xFF4A3732),
            lateFg = Color(0xFFF5B9A3),
            okBg = Color(0xFF2F4A40),
            okFg = Color(0xFF9EE0C3),
            doneBg = Color(0xFF4A4230),
            doneFg = Color(0xFFF0D48A),
            pairs =
                listOf(
                    RoutineColors(Color(0xFF4A3732), Color(0xFFF0A58C)),
                    RoutineColors(Color(0xFF2F4A40), Color(0xFF7FD1AE)),
                    RoutineColors(Color(0xFF33405C), Color(0xFF93B2F0)),
                    RoutineColors(Color(0xFF4A4230), Color(0xFFEAC46A)),
                    RoutineColors(Color(0xFF3E3655), Color(0xFFB9A3F0)),
                    RoutineColors(Color(0xFF4A3340), Color(0xFFEE9DBE)),
                    RoutineColors(Color(0xFF3A4A30), Color(0xFFA9D47E)),
                ),
        ).run { copy(secondaryOnAccent = muted, decoration = accentSoft, addForeground = bg) }

    val simple =
        PacenoteColors(
            bg = Color(0xFFF5F5F4),
            surface = Color(0xFFFFFFFF),
            ink = Color(0xFF222222),
            muted = Color(0xFF6B6B6B),
            track = Color(0xFFEBEBEA),
            accentSoft = Color(0xFFEBEBEA),
            accentStrong = Color(0xFF222222),
            ringWeek = Color(0xFF222222),
            ringMonth = Color(0xFF8A8A8A),
            lateBg = Color(0xFFF3E6E1),
            lateFg = Color(0xFF8A3B22),
            okBg = Color(0xFFEBEBEA),
            okFg = Color(0xFF3D3D3D),
            doneBg = Color(0xFF222222),
            doneFg = Color(0xFFFFFFFF),
            pairs =
                listOf(
                    RoutineColors(Color(0xFFF0F0EF), Color(0xFF3A3A3A)),
                    RoutineColors(Color(0xFFF0F0EF), Color(0xFF5C5C5C)),
                    RoutineColors(Color(0xFFF0F0EF), Color(0xFF7A7A7A)),
                    RoutineColors(Color(0xFFF0F0EF), Color(0xFF4A4A4A)),
                    RoutineColors(Color(0xFFF0F0EF), Color(0xFF6A6A6A)),
                    RoutineColors(Color(0xFFF0F0EF), Color(0xFF8A8A8A)),
                    RoutineColors(Color(0xFFF0F0EF), Color(0xFF555555)),
                ),
            extras =
                ExtraColors(
                    line = Color(0xFFEDEDEC),
                    accentOn = Color(0xFFFFFFFF),
                    deco1 = Color(0xFFF5F5F4),
                    deco2 = Color(0xFFF5F5F4),
                    shadow =
                        ShadowToken(
                            offset = DpOffset(0.dp, 1.dp),
                            blurRadius = 3.dp,
                            color = Color(0xFF000000).copy(alpha = 0.06f),
                        ),
                    shadowUp =
                        ShadowToken(
                            offset = DpOffset(0.dp, (-1).dp),
                            blurRadius = 0.dp,
                            color = Color(0xFFEBEBEA),
                        ),
                    check = Color(0xFFCFCFCD),
                    onTone = Color(0xFFFFFFFF),
                    chev = Color(0xFFA3A3A3),
                    histCurrent = Color(0xFFD6D6D4),
                    paused = Color(0xFFEFEFEE),
                ),
        ).run { copy(secondaryOnTrack = ink) }

    val peachNight =
        PacenoteColors(
            bg = Color(0xFF221C1B),
            surface = Color(0xFF2E2625),
            ink = Color(0xFFF6EFEC),
            muted = Color(0xFFBDB0AB),
            track = Color(0xFF3F3533),
            accentSoft = Color(0xFF4A3732),
            accentStrong = Color(0xFFF0A58C),
            ringWeek = Color(0xFFF0A58C),
            ringMonth = Color(0xFFB9A3F0),
            lateBg = Color(0xFF4A3732),
            lateFg = Color(0xFFF5B9A3),
            okBg = Color(0xFF2F4A40),
            okFg = Color(0xFF9EE0C3),
            doneBg = Color(0xFF4A4230),
            doneFg = Color(0xFFF0D48A),
            pairs =
                listOf(
                    RoutineColors(Color(0xFF4A3732), Color(0xFFF0A58C)),
                    RoutineColors(Color(0xFF2F4A40), Color(0xFF7FD1AE)),
                    RoutineColors(Color(0xFF33405C), Color(0xFF93B2F0)),
                    RoutineColors(Color(0xFF4A4230), Color(0xFFEAC46A)),
                    RoutineColors(Color(0xFF3E3655), Color(0xFFB9A3F0)),
                    RoutineColors(Color(0xFF4A3340), Color(0xFFEE9DBE)),
                    RoutineColors(Color(0xFF3A4A30), Color(0xFFA9D47E)),
                ),
        ).run { copy(secondaryOnAccent = muted, decoration = accentSoft, addForeground = bg) }

    val mintNight =
        PacenoteColors(
            bg = Color(0xFF19201E),
            surface = Color(0xFF232C29),
            ink = Color(0xFFEEF5F2),
            muted = Color(0xFFA9B9B2),
            track = Color(0xFF33403B),
            accentSoft = Color(0xFF2F4A40),
            accentStrong = Color(0xFF7FD1AE),
            ringWeek = Color(0xFF7FD1AE),
            ringMonth = Color(0xFF93B2F0),
            lateBg = Color(0xFF4A3732),
            lateFg = Color(0xFFF5B9A3),
            okBg = Color(0xFF2F4A40),
            okFg = Color(0xFF9EE0C3),
            doneBg = Color(0xFF4A4230),
            doneFg = Color(0xFFF0D48A),
            pairs =
                listOf(
                    RoutineColors(Color(0xFF2F4A40), Color(0xFF7FD1AE)),
                    RoutineColors(Color(0xFF33405C), Color(0xFF93B2F0)),
                    RoutineColors(Color(0xFF3A4A30), Color(0xFFA9D47E)),
                    RoutineColors(Color(0xFF2C4848), Color(0xFF7FD3D3)),
                    RoutineColors(Color(0xFF3E3655), Color(0xFFB9A3F0)),
                    RoutineColors(Color(0xFF4A4230), Color(0xFFEAC46A)),
                    RoutineColors(Color(0xFF4A3333), Color(0xFFF0A0A0)),
                ),
        ).run { copy(secondaryOnAccent = muted, decoration = accentSoft, addForeground = bg) }

    val lavenderNight =
        PacenoteColors(
            bg = Color(0xFF1D1A28),
            surface = Color(0xFF282436),
            ink = Color(0xFFF1EEF8),
            muted = Color(0xFFB2ACC4),
            track = Color(0xFF3A354B),
            accentSoft = Color(0xFF3E3655),
            accentStrong = Color(0xFFB9A3F0),
            ringWeek = Color(0xFFB9A3F0),
            ringMonth = Color(0xFFEE9DBE),
            lateBg = Color(0xFF4A3732),
            lateFg = Color(0xFFF5B9A3),
            okBg = Color(0xFF2F4A40),
            okFg = Color(0xFF9EE0C3),
            doneBg = Color(0xFF4A4230),
            doneFg = Color(0xFFF0D48A),
            pairs =
                listOf(
                    RoutineColors(Color(0xFF3E3655), Color(0xFFB9A3F0)),
                    RoutineColors(Color(0xFF4A3340), Color(0xFFEE9DBE)),
                    RoutineColors(Color(0xFF33405C), Color(0xFF93B2F0)),
                    RoutineColors(Color(0xFF4A3A2E), Color(0xFFF0B48A)),
                    RoutineColors(Color(0xFF2F4A40), Color(0xFF7FD1AE)),
                    RoutineColors(Color(0xFF4A4230), Color(0xFFEAC46A)),
                    RoutineColors(Color(0xFF43344F), Color(0xFFD3A3EE)),
                ),
        ).run { copy(secondaryOnAccent = muted, decoration = accentSoft, addForeground = bg) }

    val simpleNight =
        PacenoteColors(
            bg = Color(0xFF1A1A1A),
            surface = Color(0xFF252525),
            ink = Color(0xFFEDEDED),
            muted = Color(0xFFA8A8A8),
            track = Color(0xFF363636),
            accentSoft = Color(0xFF363636),
            accentStrong = Color(0xFFEDEDED),
            ringWeek = Color(0xFFEDEDED),
            ringMonth = Color(0xFF8A8A8A),
            lateBg = Color(0xFF40302B),
            lateFg = Color(0xFFF2B9A5),
            okBg = Color(0xFF333333),
            okFg = Color(0xFFDADADA),
            doneBg = Color(0xFFEDEDED),
            doneFg = Color(0xFF1C1C1C),
            pairs =
                listOf(
                    RoutineColors(Color(0xFF333333), Color(0xFFE6E6E6)),
                    RoutineColors(Color(0xFF333333), Color(0xFFC4C4C4)),
                    RoutineColors(Color(0xFF333333), Color(0xFFA6A6A6)),
                    RoutineColors(Color(0xFF333333), Color(0xFFD6D6D6)),
                    RoutineColors(Color(0xFF333333), Color(0xFFB5B5B5)),
                    RoutineColors(Color(0xFF333333), Color(0xFF969696)),
                    RoutineColors(Color(0xFF333333), Color(0xFFCDCDCD)),
                ),
            extras =
                ExtraColors(
                    line = Color(0xFF393939),
                    accentOn = Color(0xFF1A1A1A),
                    deco1 = Color(0xFF1A1A1A),
                    deco2 = Color(0xFF1A1A1A),
                    shadow =
                        ShadowToken(
                            offset = DpOffset(0.dp, 1.dp),
                            blurRadius = 3.dp,
                            color = Color(0xFF000000).copy(alpha = 0.24f),
                        ),
                    shadowUp =
                        ShadowToken(
                            offset = DpOffset(0.dp, (-1).dp),
                            blurRadius = 0.dp,
                            color = Color(0xFF363636),
                        ),
                    check = Color(0xFF686868),
                    onTone = Color(0xFF1A1A1A),
                    chev = Color(0xFF949494),
                    histCurrent = Color(0xFF555555),
                    paused = Color(0xFF303030),
                ),
        ).run { copy(secondaryOnTrack = ink, addForeground = bg) }
}
