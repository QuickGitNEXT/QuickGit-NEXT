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
    ),
    "PALENIGHT" to (
        NamedPalette(Color(0xFF292D3E), Color(0xFF323750), Color(0xFF3A3F58), Color(0xFFBFC7D5), Color(0xFF959DCB), Color(0xFF676E95), Color(0xFFC792EA), Color(0xFF82AAFF), Color(0xFFFFCB6B), Color(0xFFF07178)) to
        NamedPalette(Color(0xFFFAFAFA), Color(0xFFF0F0F4), Color(0xFFE4E4EC), Color(0xFF3B3F54), Color(0xFF5F637A), Color(0xFF9396AD), Color(0xFF7C4DBE), Color(0xFF3D63B8), Color(0xFF8A6100), Color(0xFFC0392B))
    ),
    "COBALT2" to (
        NamedPalette(Color(0xFF193549), Color(0xFF1F4662), Color(0xFF25537A), Color(0xFFFFFFFF), Color(0xFFAAC4D8), Color(0xFF5C88A8), Color(0xFFFFC600), Color(0xFF9EFFFF), Color(0xFFFF9D00), Color(0xFFFF628C)) to
        NamedPalette(Color(0xFFF5FAFF), Color(0xFFE6F0FA), Color(0xFFD8E8F5), Color(0xFF193549), Color(0xFF4A6478), Color(0xFF869BAC), Color(0xFF7A5C00), Color(0xFF006A8A), Color(0xFFA34F00), Color(0xFFC2185B))
    ),
    "HORIZON" to (
        NamedPalette(Color(0xFF1C1E26), Color(0xFF232530), Color(0xFF2E303E), Color(0xFFE0E0E0), Color(0xFF9DA0A8), Color(0xFF6C6F93), Color(0xFFE95678), Color(0xFF29D398), Color(0xFFFAB795), Color(0xFFF43E5C)) to
        NamedPalette(Color(0xFFFDF0ED), Color(0xFFFADAD1), Color(0xFFF6CEC3), Color(0xFF2E303E), Color(0xFF5E5A66), Color(0xFF9A8F94), Color(0xFFB02A4E), Color(0xFF0F7A57), Color(0xFF9A4F20), Color(0xFFC4142A))
    ),
    "ZENBURN" to (
        NamedPalette(Color(0xFF3F3F3F), Color(0xFF4A4A4A), Color(0xFF555555), Color(0xFFDCDCCC), Color(0xFFB8B8A8), Color(0xFF7F9F7F), Color(0xFF8CD0D3), Color(0xFF7F9F7F), Color(0xFFF0DFAF), Color(0xFFDCA3A3)) to
        NamedPalette(Color(0xFFF4F4E8), Color(0xFFEAEADA), Color(0xFFDFDFCD), Color(0xFF3F3F3F), Color(0xFF5F5F55), Color(0xFF8F8F80), Color(0xFF2F6F73), Color(0xFF456B45), Color(0xFF7A5F14), Color(0xFF9C3D3D))
    ),
    "ICEBERG" to (
        NamedPalette(Color(0xFF161821), Color(0xFF1E2132), Color(0xFF272C42), Color(0xFFC6C8D1), Color(0xFF9A9EB5), Color(0xFF6B7089), Color(0xFF84A0C6), Color(0xFFB4BE82), Color(0xFFE2A478), Color(0xFFE27878)) to
        NamedPalette(Color(0xFFE8E9EC), Color(0xFFDCDFE7), Color(0xFFCDD1DC), Color(0xFF33374C), Color(0xFF565A72), Color(0xFF8389A3), Color(0xFF2D539E), Color(0xFF52701F), Color(0xFFA84F12), Color(0xFFB83C44))
    ),
    "POIMANDRES" to (
        NamedPalette(Color(0xFF1B1E28), Color(0xFF252B37), Color(0xFF303340), Color(0xFFE4F0FB), Color(0xFFA6ACCD), Color(0xFF506477), Color(0xFF5DE4C7), Color(0xFFADD7FF), Color(0xFFFFFAC2), Color(0xFFD0679D)) to
        NamedPalette(Color(0xFFFAFCFF), Color(0xFFEEF2F8), Color(0xFFE2E8F2), Color(0xFF303340), Color(0xFF565D7A), Color(0xFF8A93AD), Color(0xFF00735E), Color(0xFF2F6394), Color(0xFF7A6A00), Color(0xFFA8366F))
    ),
    "OXOCARBON" to (
        NamedPalette(Color(0xFF161616), Color(0xFF262626), Color(0xFF393939), Color(0xFFF2F4F8), Color(0xFFB6B8BB), Color(0xFF6F6F6F), Color(0xFF78A9FF), Color(0xFF3DDBD9), Color(0xFFBE95FF), Color(0xFFEE5396)) to
        NamedPalette(Color(0xFFFFFFFF), Color(0xFFF2F4F8), Color(0xFFDDE1E6), Color(0xFF161616), Color(0xFF525252), Color(0xFF8D8D8D), Color(0xFF0F62FE), Color(0xFF007D79), Color(0xFF8A3FFC), Color(0xFFD02670))
    ),
    "FLEXOKI" to (
        NamedPalette(Color(0xFF100F0F), Color(0xFF1C1B1A), Color(0xFF282726), Color(0xFFCECDC3), Color(0xFF9F9D96), Color(0xFF6F6E69), Color(0xFF4385BE), Color(0xFF879A39), Color(0xFFDA702C), Color(0xFFD14D41)) to
        NamedPalette(Color(0xFFFFFCF0), Color(0xFFF2F0E5), Color(0xFFE6E4D9), Color(0xFF100F0F), Color(0xFF6F6E69), Color(0xFF9F9D96), Color(0xFF205EA6), Color(0xFF536907), Color(0xFFBC5215), Color(0xFFAF3029))
    ),
    "TOMORROW" to (
        NamedPalette(Color(0xFF1D1F21), Color(0xFF282A2E), Color(0xFF373B41), Color(0xFFC5C8C6), Color(0xFF969896), Color(0xFF5C6370), Color(0xFF81A2BE), Color(0xFFB5BD68), Color(0xFFF0C674), Color(0xFFCC6666)) to
        NamedPalette(Color(0xFFFFFFFF), Color(0xFFEFEFEF), Color(0xFFE0E0E0), Color(0xFF4D4D4C), Color(0xFF6B6D6B), Color(0xFF8E908C), Color(0xFF4271AE), Color(0xFF5F7300), Color(0xFF8F6600), Color(0xFFC82829))
    ),
    "SHADES_OF_PURPLE" to (
        NamedPalette(Color(0xFF2D2B55), Color(0xFF3A3768), Color(0xFF46437A), Color(0xFFFFFFFF), Color(0xFFBEBBE8), Color(0xFF7E74A8), Color(0xFFFAD000), Color(0xFF9EFFFF), Color(0xFFFF9D00), Color(0xFFEC3A37)) to
        NamedPalette(Color(0xFFF8F5FF), Color(0xFFEDE8FC), Color(0xFFE1D9F9), Color(0xFF2D2B55), Color(0xFF565380), Color(0xFF8C89B0), Color(0xFF6D45C9), Color(0xFF00707A), Color(0xFFA35A00), Color(0xFFC62828))
    )
)
