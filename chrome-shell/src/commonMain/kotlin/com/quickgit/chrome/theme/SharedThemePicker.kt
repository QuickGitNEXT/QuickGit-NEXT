package com.quickgit.chrome.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private data class ThemeChoice(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val fallbackColors: List<Color> = emptyList(),
    /** When true, only listed in dark mode. When false-only light. null = both. */
    val darkOnly: Boolean = false,
    val lightOnly: Boolean = false
)

private fun swatches(vararg colors: Long): List<Color> = colors.map { Color(it) }

/** Themes that only make sense on dark surfaces. */
private val DarkOnlyIds = setOf("AMOLED", "OBSIDIAN", "CARBON_FIBER", "ABYSS", "ONYX", "INK")

/** Themes aimed at paper / daylight UIs — hide in dark mode. */
private val LightOnlyIds = setOf(
    "PAPERWHITE", "PARCHMENT", "LINEN", "CHALKBOARD", "TYPEWRITER", "VANILLA_SKY"
)

/** One searchable theme catalogue and picker shared by Android and desktop settings. */
private val ThemeChoices = listOf(
    ThemeChoice("ACCENT", "System accent", "Use the colours supplied by your device", "Essentials", swatches(0xFF6750A4, 0xFF8E7CC3, 0xFFB9A5D6, 0xFFE8DEF8)),
    ThemeChoice("AMOLED", "AMOLED black", "Deep black surfaces for OLED displays", "Essentials", swatches(0xFF000000, 0xFF121212, 0xFF6FA8FF, 0xFF56D364), darkOnly = true),
    ThemeChoice("BLUE", "Blue", "A clean, confident blue interface", "Essentials", swatches(0xFF0B57D0, 0xFF8AB4F8, 0xFF174EA6, 0xFFD3E3FD)),
    ThemeChoice("SOLARIZED", "Solarized", "Balanced, low-glare classic palette", "Classic", swatches(0xFF002B36, 0xFF268BD2, 0xFFB58900, 0xFFFDF6E3)),
    ThemeChoice("NORD", "Nord", "Cool arctic blues and soft greys", "Cool", swatches(0xFF2E3440, 0xFF5E81AC, 0xFF88C0D0, 0xFFECEFF4)),
    ThemeChoice("DRACULA", "Dracula", "Dark surfaces with vivid accents", "Vibrant", swatches(0xFF282A36, 0xFFBD93F9, 0xFFFF79C6, 0xFF50FA7B)),
    ThemeChoice("CATPPUCCIN", "Catppuccin", "Soft pastel accents with gentle contrast", "Warm", swatches(0xFF1E1E2E, 0xFFCBA6F7, 0xFFF5C2E7, 0xFFA6E3A1)),
    ThemeChoice("GRUVBOX", "Gruvbox", "Warm retro colours and earthy contrast", "Warm", swatches(0xFF282828, 0xFFFE8019, 0xFFB8BB26, 0xFFEBDBB2)),
    ThemeChoice("TOKYO_NIGHT", "Tokyo Night", "Midnight navy with neon city accents", "Cool", swatches(0xFF1A1B26, 0xFF7AA2F7, 0xFF7DCFFF, 0xFFBB9AF7)),
    ThemeChoice("ONE_DARK", "One Dark", "A familiar balanced editor-inspired look", "Classic", swatches(0xFF282C34, 0xFF61AFEF, 0xFF98C379, 0xFFE5C07B)),
    ThemeChoice("ROSE_PINE", "Rosé Pine", "Muted rose, pine and lavender tones", "Warm"),
    ThemeChoice("EVERFOREST", "Everforest", "Soft forest greens and natural warmth", "Nature"),
    ThemeChoice("KANAGAWA", "Kanagawa", "Japanese ink, wave and moss tones", "Nature"),
    ThemeChoice("MONOKAI", "Monokai", "High-contrast classic coding colours", "Vibrant"),
    ThemeChoice("GITHUB", "GitHub", "Familiar GitHub light and dark styling", "Classic"),
    ThemeChoice("AYU", "Ayu", "Warm amber accents with restrained surfaces", "Warm"),
    ThemeChoice("NIGHT_OWL", "Night Owl", "Deep blue with clear, bright syntax tones", "Cool"),
    ThemeChoice("SYNTHWAVE", "Synthwave '84", "Retro neon pink and cyan", "Vibrant"),
    ThemeChoice("PALENIGHT", "Material Palenight", "Dusky violet and cool blue accents", "Cool"),
    ThemeChoice("COBALT2", "Cobalt2", "Deep ocean blue and golden highlights", "Cool"),
    ThemeChoice("HORIZON", "Horizon", "Warm sunset reds and soft purples", "Warm"),
    ThemeChoice("ZENBURN", "Zenburn", "Quiet, muted colours for long sessions", "Minimal"),
    ThemeChoice("ICEBERG", "Iceberg", "Cool blue-grey with subtle natural accents", "Cool"),
    ThemeChoice("POIMANDRES", "Poimandres", "Soft cyan, sea-glass and lavender", "Cool"),
    ThemeChoice("OXOCARBON", "Oxocarbon", "Monochrome surfaces with electric accents", "Minimal"),
    ThemeChoice("FLEXOKI", "Flexoki", "Paper-inspired neutrals and earthy accents", "Warm"),
    ThemeChoice("TOMORROW", "Tomorrow", "Classic understated editor palette", "Classic"),
    ThemeChoice("SHADES_OF_PURPLE", "Shades of Purple", "Rich purple with bright contrast", "Vibrant"),
    ThemeChoice("MIDNIGHT_BLUE", "Midnight Blue", "Quiet navy surfaces and clear blue accents", "Cool"),
    ThemeChoice("DEEP_OCEAN", "Deep Ocean", "Teal depths with bright sea-glass highlights", "Cool"),
    ThemeChoice("PINE_FOREST", "Pine Forest", "Grounded evergreen greens", "Nature"),
    ThemeChoice("AUTUMN_LEAVES", "Autumn Leaves", "Warm amber, bark and russet tones", "Warm"),
    ThemeChoice("LAVENDER_DREAM", "Lavender Dream", "Airy lavender with soft blue and rose", "Warm"),
    ThemeChoice("CRIMSON_NOIR", "Crimson Noir", "Deep charcoal with elegant crimson accents", "Vibrant"),
    ThemeChoice("EMERALD_CITY", "Emerald City", "Jewel greens with cool aqua highlights", "Nature"),
    ThemeChoice("SAKURA_BLOSSOM", "Sakura Blossom", "Cherry blossom pink and pale blue", "Warm"),
    ThemeChoice("MOCHA", "Mocha", "Coffee, oat and muted sage colours", "Warm"),
    ThemeChoice("SANDSTONE", "Sandstone", "Soft stone neutrals and sunlit accents", "Minimal"),
    ThemeChoice("ARCTIC_FROST", "Arctic Frost", "Glacial blue with mint details", "Cool"),
    ThemeChoice("CYBERPUNK", "Cyberpunk", "Neon magenta and cyan on dark plum", "Vibrant"),
    ThemeChoice("OBSIDIAN", "Obsidian", "Minimal graphite with restrained highlights", "Minimal"),
    ThemeChoice("COPPER", "Copper", "Warm metallic accents over dark umber", "Warm"),
    ThemeChoice("MINT", "Mint", "Fresh mint surfaces with blue accents", "Nature"),
    ThemeChoice("PAPERWHITE", "Paperwhite", "Bright paper surfaces with ink-like text", "Minimal", lightOnly = true),
    ThemeChoice("AMBER_GLOW", "Amber Glow", "Golden amber with olive-green details", "Warm"),
    ThemeChoice("SLATE", "Slate", "Professional slate blue and cool grey", "Cool"),
    ThemeChoice("MOSS", "Moss", "Soft moss greens and natural neutrals", "Nature"),
    ThemeChoice("PEACH", "Peach", "Gentle peach, coral and golden tones", "Warm"),
    ThemeChoice("NORDIC_MIST", "Nordic Mist", "Quiet blue-grey tones inspired by winter skies", "Cool"),
    ThemeChoice("OCEAN_BREEZE", "Ocean Breeze", "Fresh turquoise with deep coastal blues", "Cool"),
    ThemeChoice("CORAL_REEF", "Coral Reef", "Warm coral paired with tropical teal", "Warm"),
    ThemeChoice("BERRY_SMOOTHIE", "Berry Smoothie", "Juicy berry shades and soft violet", "Vibrant"),
    ThemeChoice("BLUEBERRY", "Blueberry", "Rich indigo with cool periwinkle accents", "Cool"),
    ThemeChoice("LILAC_FIELDS", "Lilac Fields", "Gentle lilac, mauve and spring green", "Warm"),
    ThemeChoice("ROSE_GOLD", "Rose Gold", "Elegant rose metal and champagne neutrals", "Warm"),
    ThemeChoice("CHERRY_COLA", "Cherry Cola", "Dark cola browns with cherry red accents", "Warm"),
    ThemeChoice("MATCHA", "Matcha", "Calm tea greens with creamy neutrals", "Nature"),
    ThemeChoice("JADE_GARDEN", "Jade Garden", "Jade green with cool mineral accents", "Nature"),
    ThemeChoice("DESERT_DUSK", "Desert Dusk", "Terracotta, sand and dusky plum", "Warm"),
    ThemeChoice("SAHARA", "Sahara", "Sunlit sand with rich desert ochre", "Warm"),
    ThemeChoice("VOLCANIC", "Volcanic", "Basalt charcoal with molten orange highlights", "Vibrant"),
    ThemeChoice("LAVA_LAMP", "Lava Lamp", "Deep plum with glowing orange and pink", "Vibrant"),
    ThemeChoice("GALAXY", "Galaxy", "Cosmic indigo with starlight violet accents", "Vibrant"),
    ThemeChoice("AURORA", "Aurora", "Northern-light green, cyan and violet", "Vibrant"),
    ThemeChoice("STARLIGHT", "Starlight", "Midnight blue with pale silver highlights", "Cool"),
    ThemeChoice("MOONSTONE", "Moonstone", "Soft mineral grey with blue-violet accents", "Minimal"),
    ThemeChoice("GRAPHITE", "Graphite", "Clean graphite surfaces and crisp blue", "Minimal"),
    ThemeChoice("CARBON_FIBER", "Carbon Fiber", "Near-black surfaces with vivid lime details", "Minimal"),
    ThemeChoice("CHALKBOARD", "Chalkboard", "Classic slate with chalky mint and coral", "Minimal", lightOnly = true),
    ThemeChoice("PARCHMENT", "Parchment", "Warm archival paper and ink colours", "Minimal", lightOnly = true),
    ThemeChoice("VANILLA_SKY", "Vanilla Sky", "Creamy ivory with airy blue accents", "Warm", lightOnly = true),
    ThemeChoice("CITRUS", "Citrus", "Lemon yellow, lime and fresh orange", "Vibrant"),
    ThemeChoice("TANGERINE", "Tangerine", "Bright orange with leafy green contrast", "Warm"),
    ThemeChoice("WATERMELON", "Watermelon", "Juicy pink and refreshing green", "Warm"),
    ThemeChoice("BLUE_STEEL", "Blue Steel", "Professional steel blue and cool silver", "Cool"),
    ThemeChoice("INDIGO_DYE", "Indigo Dye", "Traditional indigo with muted gold details", "Cool"),
    ThemeChoice("PLUM_WINE", "Plum Wine", "Deep plum with soft rose and gold accents", "Warm"),
    ThemeChoice("ORCHID", "Orchid", "Vibrant orchid purple and cool aqua", "Vibrant"),
    ThemeChoice("PEACOCK", "Peacock", "Deep teal with jewel-toned blue and green", "Nature"),
    ThemeChoice("RIVER_STONE", "River Stone", "Balanced stone neutrals with river blue", "Minimal"),
    ThemeChoice("RAINY_DAY", "Rainy Day", "Muted storm blues and gentle lavender", "Cool"),
    ThemeChoice("SPRING_MEADOW", "Spring Meadow", "Fresh meadow greens and sky blue", "Nature"),
    ThemeChoice("AUTUMN_GROVE", "Autumn Grove", "Olive, amber and woodland brown", "Nature"),
    ThemeChoice("FROSTED_MINT", "Frosted Mint", "Pale mint with crisp icy blue", "Nature"),
    ThemeChoice("CANDY_FLOSS", "Candy Floss", "Pastel pink and blue with soft violet", "Warm"),
    ThemeChoice("NEON_TOKYO", "Neon Tokyo", "Electric magenta and cyan city lights", "Vibrant"),
    ThemeChoice("RETRO_ARCADE", "Retro Arcade", "Arcade purple, electric blue and lime", "Vibrant"),
    ThemeChoice("SOLAR_FLARE", "Solar Flare", "Golden sunlight with vivid orange-red", "Vibrant"),
    ThemeChoice("BLACK_PEARL", "Black Pearl", "Inky blue-black with a pearly sheen", "Minimal"),
    ThemeChoice("ESPRESSO", "Espresso", "Dark roast browns with crema highlights", "Warm"),
    ThemeChoice("BURGUNDY", "Burgundy", "Deep wine red with muted gold", "Warm"),
    ThemeChoice("HONEYCOMB", "Honeycomb", "Honey gold on dark wax", "Warm"),
    ThemeChoice("CINNAMON", "Cinnamon", "Spiced reds and toasted tan", "Warm"),
    ThemeChoice("PERSIMMON", "Persimmon", "Ripe orange with leaf green", "Vibrant"),
    ThemeChoice("MARIGOLD", "Marigold", "Bright marigold with garden teal", "Vibrant"),
    ThemeChoice("TERRACOTTA", "Terracotta", "Fired clay with olive accents", "Warm"),
    ThemeChoice("ADOBE", "Adobe", "Sun-baked earth and turquoise", "Warm"),
    ThemeChoice("GINGERBREAD", "Gingerbread", "Ginger browns with icing white", "Warm"),
    ThemeChoice("FLAMINGO", "Flamingo", "Hot pink with lagoon blue", "Vibrant"),
    ThemeChoice("RUBY", "Ruby", "Gemstone red on near-black", "Vibrant"),
    ThemeChoice("CEDAR", "Cedar", "Red cedar wood and forest shade", "Nature"),
    ThemeChoice("FERN", "Fern", "Lush fern greens", "Nature"),
    ThemeChoice("BAMBOO", "Bamboo", "Pale cane and quiet green", "Nature"),
    ThemeChoice("EUCALYPTUS", "Eucalyptus", "Silvery grey-green", "Nature"),
    ThemeChoice("OLIVE_GROVE", "Olive Grove", "Olive and sunlit stone", "Nature"),
    ThemeChoice("RAINFOREST", "Rainforest", "Canopy green with orchid pops", "Nature"),
    ThemeChoice("ALPINE", "Alpine", "Mountain air, fir and snow", "Nature"),
    ThemeChoice("LICHEN", "Lichen", "Soft sage over wet rock", "Nature"),
    ThemeChoice("LAGOON", "Lagoon", "Clear tropical water", "Cool"),
    ThemeChoice("SAPPHIRE", "Sapphire", "Rich jewel blue", "Cool"),
    ThemeChoice("COBALT_NIGHT", "Cobalt Night", "Electric cobalt after dark", "Cool"),
    ThemeChoice("GLACIER", "Glacier", "Pale ice blue and slate", "Cool"),
    ThemeChoice("TWILIGHT", "Twilight", "Blue hour with a last pink glow", "Cool"),
    ThemeChoice("STORM_CLOUD", "Storm Cloud", "Heavy greys with a flash of yellow", "Cool"),
    ThemeChoice("ABYSS", "Abyss", "Deepest sea with bioluminescence", "Cool"),
    ThemeChoice("DENIM", "Denim", "Washed indigo and stitch orange", "Cool"),
    ThemeChoice("ULTRAVIOLET", "Ultraviolet", "Saturated violet and acid green", "Vibrant"),
    ThemeChoice("BUBBLEGUM", "Bubblegum", "Playful pink and sky blue", "Vibrant"),
    ThemeChoice("LASER_LIME", "Laser Lime", "Sharp lime on black", "Vibrant"),
    ThemeChoice("MIAMI", "Miami", "Sunset pink and ocean cyan", "Vibrant"),
    ThemeChoice("FIESTA", "Fiesta", "Festive red, turquoise and gold", "Vibrant"),
    ThemeChoice("ONYX", "Onyx", "Neutral black with soft white", "Minimal"),
    ThemeChoice("PEWTER", "Pewter", "Brushed metal greys", "Minimal"),
    ThemeChoice("LINEN", "Linen", "Undyed fabric and soft ink", "Minimal", lightOnly = true),
    ThemeChoice("INK", "Ink", "Writing ink on cool paper", "Minimal"),
    ThemeChoice("FOG", "Fog", "Low-contrast mist tones", "Minimal"),
    ThemeChoice("MONOCHROME", "Monochrome", "Pure greys, no colour", "Minimal"),
    ThemeChoice("TYPEWRITER", "Typewriter", "Ribbon black and red on cream", "Classic", lightOnly = true),
)

private val ThemeCategories = listOf("All", "Essentials", "Cool", "Warm", "Nature", "Vibrant", "Minimal", "Classic")

/**
 * Responsive, searchable theme browser. Selection is applied immediately and the same
 * component is used by Android and desktop so the available options cannot drift apart.
 */
@Composable
fun SharedThemePicker(
    selectedTheme: String,
    onThemeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val darkMode = isSystemInDarkTheme()
    val filtered = remember(query, selectedCategory, darkMode) {
        ThemeChoices.filter { choice ->
            val modeOk = when {
                darkMode -> !choice.lightOnly && choice.id !in LightOnlyIds
                else -> !choice.darkOnly && choice.id !in DarkOnlyIds
            }
            modeOk &&
                (selectedCategory == "All" || choice.category == selectedCategory) &&
                (query.isBlank() || choice.name.contains(query, ignoreCase = true) ||
                    choice.id.contains(query, ignoreCase = true) ||
                    choice.description.contains(query, ignoreCase = true))
        }
    }
    val modeCount = remember(darkMode) {
        ThemeChoices.count { choice ->
            if (darkMode) !choice.lightOnly && choice.id !in LightOnlyIds
            else !choice.darkOnly && choice.id !in DarkOnlyIds
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (darkMode) "Choose a dark theme" else "Choose a light theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${ThemeChoices.firstOrNull { it.id.equals(selectedTheme, ignoreCase = true) }?.name ?: selectedTheme} selected · " +
                        "$modeCount ${if (darkMode) "dark" else "light"} themes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    "$modeCount",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search themes…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeCategories.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("No matching themes", fontWeight = FontWeight.SemiBold)
                    Text("Try another name or choose a different category.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            filtered.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { choice ->
                        ThemeChoiceCard(
                            choice = choice,
                            selected = selectedTheme.equals(choice.id, ignoreCase = true),
                            onClick = { onThemeSelected(choice.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemeChoiceCard(
    choice: ThemeChoice,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Show the variant that matches the current system light/dark setting so previews
    // are honest for themes that differ strongly between modes.
    val pair = NamedPalettes[choice.id]
    val palette = if (pair != null) {
        if (isSystemInDarkTheme()) pair.first else pair.second
    } else null
    val colors = if (palette != null) {
        listOf(palette.background, palette.primary, palette.secondary, palette.tertiary)
    } else {
        choice.fallbackColors
    }
    Surface(
        modifier = modifier.clickable(role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                colors.forEach { color ->
                    Box(
                        Modifier.weight(1f).height(9.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(color)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    choice.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                choice.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
