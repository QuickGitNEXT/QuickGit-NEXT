package com.quickgit.desktop.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Colour roles for one light or dark variant of a named theme. Container tints are not
 * listed: they are derived by blending an accent into [background], so adding a theme
 * only needs these ten values per variant.
 *
 * Keep this table identical in the Android and desktop modules.
 */
internal data class NamedPalette(
    val background: Color,
    val container: Color,
    val containerHigh: Color,
    val foreground: Color,
    val muted: Color,
    val outline: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val error: Color
)

/** Keyed by the persisted ColorStyle name; value is (dark, light). */
internal val NamedPalettes: Map<String, Pair<NamedPalette, NamedPalette>> = mapOf(
    "ROSE_PINE" to (
        NamedPalette(Color(0xFF191724), Color(0xFF1F1D2E), Color(0xFF26233A), Color(0xFFE0DEF4), Color(0xFF908CAA), Color(0xFF6E6A86), Color(0xFFC4A7E7), Color(0xFF9CCFD8), Color(0xFFF6C177), Color(0xFFEB6F92)) to
        NamedPalette(Color(0xFFFAF4ED), Color(0xFFF2E9E1), Color(0xFFE8DED6), Color(0xFF575279), Color(0xFF6E6A86), Color(0xFF9893A5), Color(0xFF7A5F96), Color(0xFF286983), Color(0xFFA8660F), Color(0xFFA8465F))
    ),
    "EVERFOREST" to (
        NamedPalette(Color(0xFF2D353B), Color(0xFF343F44), Color(0xFF3D484D), Color(0xFFD3C6AA), Color(0xFF9DA9A0), Color(0xFF7A8478), Color(0xFFA7C080), Color(0xFF7FBBB3), Color(0xFFDBBC7F), Color(0xFFE67E80)) to
        NamedPalette(Color(0xFFFDF6E3), Color(0xFFF4F0D9), Color(0xFFEFEBD4), Color(0xFF4F5B62), Color(0xFF708089), Color(0xFF939F91), Color(0xFF5C6A00), Color(0xFF2A7A99), Color(0xFF8F6500), Color(0xFFC0392B))
    ),
    "KANAGAWA" to (
        NamedPalette(Color(0xFF1F1F28), Color(0xFF2A2A37), Color(0xFF363646), Color(0xFFDCD7BA), Color(0xFFA6A69C), Color(0xFF727169), Color(0xFF7E9CD8), Color(0xFF98BB6C), Color(0xFFE6C384), Color(0xFFE46876)) to
        NamedPalette(Color(0xFFF2ECBC), Color(0xFFE7DBA0), Color(0xFFE4D794), Color(0xFF4A4A63), Color(0xFF68685C), Color(0xFF8A8980), Color(0xFF3F5F96), Color(0xFF52702F), Color(0xFF77713F), Color(0xFFB5353C))
    ),
    "MONOKAI" to (
        NamedPalette(Color(0xFF272822), Color(0xFF32332B), Color(0xFF3E3D32), Color(0xFFF8F8F2), Color(0xFFA59F85), Color(0xFF75715E), Color(0xFF66D9EF), Color(0xFFA6E22E), Color(0xFFFD971F), Color(0xFFF92672)) to
        NamedPalette(Color(0xFFFAFAF5), Color(0xFFF0F0E8), Color(0xFFE6E6DC), Color(0xFF272822), Color(0xFF65634F), Color(0xFF908E7A), Color(0xFF0E6E86), Color(0xFF4F7A00), Color(0xFFA65A00), Color(0xFFC2185B))
    ),
    "GITHUB" to (
        NamedPalette(Color(0xFF0D1117), Color(0xFF161B22), Color(0xFF21262D), Color(0xFFE6EDF3), Color(0xFF8B949E), Color(0xFF30363D), Color(0xFF58A6FF), Color(0xFF3FB950), Color(0xFFD29922), Color(0xFFF85149)) to
        NamedPalette(Color(0xFFFFFFFF), Color(0xFFF6F8FA), Color(0xFFEAEEF2), Color(0xFF1F2328), Color(0xFF59636E), Color(0xFFD0D7DE), Color(0xFF0969DA), Color(0xFF1A7F37), Color(0xFF9A6700), Color(0xFFCF222E))
    ),
    "AYU" to (
        NamedPalette(Color(0xFF0B0E14), Color(0xFF11151C), Color(0xFF1C212B), Color(0xFFBFBDB6), Color(0xFF8A919C), Color(0xFF565B66), Color(0xFFFFB454), Color(0xFFAAD94C), Color(0xFF59C2FF), Color(0xFFF07178)) to
        NamedPalette(Color(0xFFFCFCFC), Color(0xFFF3F4F5), Color(0xFFE7E8E9), Color(0xFF575F66), Color(0xFF6B737A), Color(0xFF8A9199), Color(0xFFA35200), Color(0xFF4C7A00), Color(0xFF1F6FB2), Color(0xFFC0392B))
    ),
    "NIGHT_OWL" to (
        NamedPalette(Color(0xFF011627), Color(0xFF0B2942), Color(0xFF13344F), Color(0xFFD6DEEB), Color(0xFF8BA2B5), Color(0xFF5F7E97), Color(0xFF82AAFF), Color(0xFFADDB67), Color(0xFFC792EA), Color(0xFFEF5350)) to
        NamedPalette(Color(0xFFFBFBFB), Color(0xFFF0F0F0), Color(0xFFE4E4E4), Color(0xFF403F53), Color(0xFF62617A), Color(0xFF90A7B2), Color(0xFF2D5FC4), Color(0xFF0B7A70), Color(0xFF994CC3), Color(0xFFC62828))
    ),
    "SYNTHWAVE" to (
        NamedPalette(Color(0xFF262335), Color(0xFF34294F), Color(0xFF463465), Color(0xFFF4EEFF), Color(0xFFB6B1C4), Color(0xFF848BBD), Color(0xFFFF7EDB), Color(0xFF36F9F6), Color(0xFFFEDE5D), Color(0xFFFE4450)) to
        NamedPalette(Color(0xFFFBF5FF), Color(0xFFF1E6FA), Color(0xFFE7D8F3), Color(0xFF2A2139), Color(0xFF625674), Color(0xFF8F84A8), Color(0xFFB0228C), Color(0xFF00737A), Color(0xFF8A6500), Color(0xFFC4142A))
    )
)
