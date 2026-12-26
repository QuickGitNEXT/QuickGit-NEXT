package com.quickgit.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Phone navigation density:
 * - [AUTO] — large phones (~6.3″+) and tablets 6–8″ → NEXT floating nav
 * - [LARGE] — NEXT: floating bottom nav (large phones + 6–8″ tablets)
 * - [COMPACT] — Material Classic (A11): Android 11-style fixed bottom navigation on phones
 * - [CHROME] — Chrome mode: ChromeOS-style top shell (repo tabs + Home + ☰ menu) on phone-class
 *   devices; the same shell tablets get from [WideUiMode.CHROMEBOOK], with a denser tab
 *   strip. Ignored on tablets/Chromebooks (they use [WideUiMode]).
 */
enum class PhoneNavMode {
    AUTO,
    LARGE,
    COMPACT,
    CHROME;

    companion object {
        fun fromStorage(value: String?): PhoneNavMode =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Wide-device chrome (tablets & Chromebooks / Googlebook OS):
 * - [AUTO] — Chromebook / Googlebook / FEATURE_PC hosts always → ChromeOS top shell
 *   (repo tabs as window chrome), even in a narrow freeform window; tablets ≈12″+ →
 *   same shell; other wide devices → Material floating nav
 * - [MATERIAL] — force Material mode: M3 Expressive floating bottom nav (phones + desktop).
 *   Formerly "NEXT" / "Tablet mode"; stored values "NEXT" and "TABLET" still read as MATERIAL.
 * - [CHROMEBOOK] — force ChromeOS top-chrome shell
 */
enum class WideUiMode {
    AUTO,
    MATERIAL,
    CHROMEBOOK;

    companion object {
        fun fromStorage(value: String?): WideUiMode =
            // Pre-rename installs: TABLET / NEXT → Material floating nav.
            if (value.equals("TABLET", ignoreCase = true) || value.equals("NEXT", ignoreCase = true)) MATERIAL
            else entries.find { it.name.equals(value, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Legacy desktop-rail preference. Kept for migration only; UI no longer exposes it.
 */
@Deprecated("Use PhoneNavMode / WideUiMode")
enum class DesktopLayoutMode {
    AUTO,
    ALWAYS,
    NEVER;

    companion object {
        fun fromStorage(value: String?): DesktopLayoutMode =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Color / surface style for the whole app (Classic, NEXT, Chrome, Chromebook):
 * - [ACCENT] — Material You / system accent (default)
 * - [AMOLED] — pure black OLED surfaces
 * - [BLUE] — cohesive blue palette
 * - [SOLARIZED] — Solarized light/dark
 */
enum class ColorStyle {
    ACCENT,
    AMOLED,
    BLUE,
    SOLARIZED,
    NORD,
    DRACULA,
    CATPPUCCIN,
    GRUVBOX,
    TOKYO_NIGHT,
    ONE_DARK,
    ROSE_PINE,
    EVERFOREST,
    KANAGAWA,
    MONOKAI,
    GITHUB,
    AYU,
    NIGHT_OWL,
    SYNTHWAVE,
    PALENIGHT,
    COBALT2,
    HORIZON,
    ZENBURN,
    ICEBERG,
    POIMANDRES,
    OXOCARBON,
    FLEXOKI,
    TOMORROW,
    SHADES_OF_PURPLE,
    MIDNIGHT_BLUE,
    DEEP_OCEAN,
    PINE_FOREST,
    AUTUMN_LEAVES,
    LAVENDER_DREAM,
    CRIMSON_NOIR,
    EMERALD_CITY,
    SAKURA_BLOSSOM,
    MOCHA,
    SANDSTONE,
    ARCTIC_FROST,
    CYBERPUNK,
    OBSIDIAN,
    COPPER,
    MINT,
    PAPERWHITE,
    AMBER_GLOW,
    SLATE,
    MOSS,
    PEACH,
    NORDIC_MIST,
    OCEAN_BREEZE,
    CORAL_REEF,
    BERRY_SMOOTHIE,
    BLUEBERRY,
    LILAC_FIELDS,
    ROSE_GOLD,
    CHERRY_COLA,
    MATCHA,
    JADE_GARDEN,
    DESERT_DUSK,
    SAHARA,
    VOLCANIC,
    LAVA_LAMP,
    GALAXY,
    AURORA,
    STARLIGHT,
    MOONSTONE,
    GRAPHITE,
    CARBON_FIBER,
    CHALKBOARD,
    PARCHMENT,
    VANILLA_SKY,
    CITRUS,
    TANGERINE,
    WATERMELON,
    BLUE_STEEL,
    INDIGO_DYE,
    PLUM_WINE,
    ORCHID,
    PEACOCK,
    RIVER_STONE,
    RAINY_DAY,
    SPRING_MEADOW,
    AUTUMN_GROVE,
    FROSTED_MINT,
    CANDY_FLOSS,
    NEON_TOKYO,
    RETRO_ARCADE,
    SOLAR_FLARE,
    BLACK_PEARL,
    ESPRESSO,
    BURGUNDY,
    HONEYCOMB,
    CINNAMON,
    PERSIMMON,
    MARIGOLD,
    TERRACOTTA,
    ADOBE,
    GINGERBREAD,
    FLAMINGO,
    RUBY,
    CEDAR,
    FERN,
    BAMBOO,
    EUCALYPTUS,
    OLIVE_GROVE,
    RAINFOREST,
    ALPINE,
    LICHEN,
    LAGOON,
    SAPPHIRE,
    COBALT_NIGHT,
    GLACIER,
    TWILIGHT,
    STORM_CLOUD,
    ABYSS,
    DENIM,
    ULTRAVIOLET,
    BUBBLEGUM,
    LASER_LIME,
    MIAMI,
    FIESTA,
    ONYX,
    PEWTER,
    LINEN,
    INK,
    FOG,
    MONOCHROME,
    TYPEWRITER;

    companion object {
        fun fromStorage(value: String?): ColorStyle =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: ACCENT
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _colorStyle = MutableStateFlow(
        ColorStyle.fromStorage(prefs.getString(KEY_COLOR_STYLE, null))
    )
    val colorStyle: StateFlow<ColorStyle> = _colorStyle.asStateFlow()

    fun setColorStyle(style: ColorStyle) {
        prefs.edit().putString(KEY_COLOR_STYLE, style.name).apply()
        _colorStyle.value = style
    }

    private val _phoneNavMode = MutableStateFlow(
        PhoneNavMode.fromStorage(prefs.getString(KEY_PHONE_NAV, null))
            .let { stored ->
                // One-time migration from old desktop_layout_mode on first run
                if (prefs.contains(KEY_PHONE_NAV)) stored
                else when (DesktopLayoutMode.fromStorage(prefs.getString(KEY_DESKTOP_LAYOUT, null))) {
                    DesktopLayoutMode.NEVER -> PhoneNavMode.COMPACT
                    DesktopLayoutMode.ALWAYS -> PhoneNavMode.LARGE
                    DesktopLayoutMode.AUTO -> PhoneNavMode.AUTO
                }
            }
    )
    val phoneNavMode: StateFlow<PhoneNavMode> = _phoneNavMode.asStateFlow()

    private val _wideUiMode = MutableStateFlow(
        WideUiMode.fromStorage(prefs.getString(KEY_WIDE_UI, null))
            .let { stored ->
                if (prefs.contains(KEY_WIDE_UI)) stored
                else when (DesktopLayoutMode.fromStorage(prefs.getString(KEY_DESKTOP_LAYOUT, null))) {
                    DesktopLayoutMode.ALWAYS -> WideUiMode.CHROMEBOOK
                    DesktopLayoutMode.NEVER -> WideUiMode.MATERIAL
                    DesktopLayoutMode.AUTO -> WideUiMode.AUTO
                }
            }
    )
    val wideUiMode: StateFlow<WideUiMode> = _wideUiMode.asStateFlow()

    /** @deprecated Prefer [phoneNavMode] / [wideUiMode]. */
    @Deprecated("Use phoneNavMode / wideUiMode")
    private val _desktopLayoutMode = MutableStateFlow(DesktopLayoutMode.AUTO)
    @Deprecated("Use phoneNavMode / wideUiMode")
    val desktopLayoutMode: StateFlow<DesktopLayoutMode> = _desktopLayoutMode.asStateFlow()

    fun setPhoneNavMode(mode: PhoneNavMode) {
        prefs.edit().putString(KEY_PHONE_NAV, mode.name).apply()
        _phoneNavMode.value = mode
    }

    fun setWideUiMode(mode: WideUiMode) {
        prefs.edit().putString(KEY_WIDE_UI, mode.name).apply()
        _wideUiMode.value = mode
    }

    @Deprecated("Use setPhoneNavMode / setWideUiMode")
    fun setDesktopLayoutMode(mode: DesktopLayoutMode) {
        // Map legacy calls into the new prefs
        when (mode) {
            DesktopLayoutMode.AUTO -> {
                setPhoneNavMode(PhoneNavMode.AUTO)
                setWideUiMode(WideUiMode.AUTO)
            }
            DesktopLayoutMode.ALWAYS -> {
                setPhoneNavMode(PhoneNavMode.LARGE)
                setWideUiMode(WideUiMode.CHROMEBOOK)
            }
            DesktopLayoutMode.NEVER -> {
                setPhoneNavMode(PhoneNavMode.COMPACT)
                setWideUiMode(WideUiMode.MATERIAL)
            }
        }
        _desktopLayoutMode.value = mode
    }

    companion object {
        private const val PREFS_NAME = "quickgitnext_prefs"
        private const val KEY_DESKTOP_LAYOUT = "desktop_layout_mode"
        private const val KEY_PHONE_NAV = "phone_nav_mode"
        private const val KEY_WIDE_UI = "wide_ui_mode"
        private const val KEY_COLOR_STYLE = "color_style"
    }
}
