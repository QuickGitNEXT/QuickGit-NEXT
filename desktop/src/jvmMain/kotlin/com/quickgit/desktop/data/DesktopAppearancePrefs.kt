package com.quickgit.desktop.data

import java.io.File
import java.util.Properties
import java.util.concurrent.CopyOnWriteArrayList

enum class DesktopColorStyle {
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
        fun fromStorage(value: String?): DesktopColorStyle =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: ACCENT
    }
}

object DesktopAppearancePrefs {
    private val file: File by lazy {
        val home = System.getProperty("user.home") ?: "."
        File(home, ".config/quickgitnext/appearance.properties").also { it.parentFile?.mkdirs() }
    }

    private val listeners = CopyOnWriteArrayList<(DesktopColorStyle) -> Unit>()

    private fun load(): Properties = Properties().also { p ->
        if (file.isFile) runCatching { file.inputStream().use { p.load(it) } }
    }

    private fun save(p: Properties) {
        runCatching { file.outputStream().use { p.store(it, "QuickGitNEXT appearance") } }
    }

    fun getColorStyle(): DesktopColorStyle =
        DesktopColorStyle.fromStorage(load().getProperty("color_style"))

    fun setColorStyle(style: DesktopColorStyle) {
        val p = load()
        p.setProperty("color_style", style.name)
        save(p)
        listeners.forEach { runCatching { it(style) } }
    }

    fun addListener(listener: (DesktopColorStyle) -> Unit) {
        listeners += listener
    }

    fun removeListener(listener: (DesktopColorStyle) -> Unit) {
        listeners -= listener
    }
}
