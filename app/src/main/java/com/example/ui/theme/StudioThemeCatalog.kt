package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.util.CustomThemeConfig

@Immutable
data class StudioTheme(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val isDarkOnly: Boolean = false,
    val backgroundLight: Color? = null,
    val surfaceLight: Color? = null,
    val backgroundDark: Color? = null,
    val surfaceDark: Color? = null
)

object StudioThemeCatalog {

    val CATEGORIES = listOf(
        "All",
        "Custom & Personal",
        "Prepress & Studio",
        "Nature & Earth",
        "Cyber & Neon",
        "Prestige & Luxury",
        "Pastel & Soft",
        "Bauhaus & Architecture",
        "Cosmic & Astral",
        "Warm & Artisan",
        "Vintage & Retro",
        "Vibrant & Expressive"
    )

    val CURATED_THEME_IDS = setOf(
        "pure_white_light",
        "custom",
        "tonal_glow",
        "liquid_os",
        "tactile_paper_craft",
        "studio_pro_dark",
        "swiss_editorial",
        "blueprint_cyan",
        "risograph_neon",
        "emerald_forest",
        "terracotta_clay",
        "ocean_abyss",
        "cyberpunk_neon",
        "synthwave_sunset",
        "matrix_terminal",
        "sepia_archive",
        "cmyk_process"
    )

    val CURATED_THEMES: List<StudioTheme> by lazy {
        THEMES.filter { it.id in CURATED_THEME_IDS }
    }

    val THEMES: List<StudioTheme> = listOf(
        // ==================== 0. CUSTOM & PERSONAL ====================
        StudioTheme(
            id = "custom",
            name = "Custom Theme Studio",
            category = "Custom & Personal",
            description = "Interactive personalized palette with selectable colors for every area of the app",
            primary = Color(0xFF0284C7),
            secondary = Color(0xFF0D9488),
            tertiary = Color(0xFF6366F1),
            backgroundLight = Color(0xFFF0F7FF),
            surfaceLight = Color(0xFFFFFFFF),
            backgroundDark = Color(0xFF070D18),
            surfaceDark = Color(0xFF0E1726)
        ),

        // ==================== 1. PREPRESS & STUDIO ====================
        StudioTheme(
            id = "pure_white_light",
            name = "Full Light (White)",
            category = "Prepress & Studio",
            description = "Crisp pure white #FFFFFF background with vibrant colourful UI accents",
            primary = Color(0xFF2563EB),
            secondary = Color(0xFF059669),
            tertiary = Color(0xFFDB2777),
            isDarkOnly = false,
            backgroundLight = Color(0xFFFFFFFF),
            surfaceLight = Color(0xFFFFFFFF)
        ),
        StudioTheme(
            id = "tonal_glow",
            name = "Tonal Glow",
            category = "Prepress & Studio",
            description = "Expressive tonal glow, subtle luminous depth & dynamic color harmony",
            primary = Color(0xFF0284C7),
            secondary = Color(0xFF0D9488),
            tertiary = Color(0xFF6366F1),
            backgroundLight = Color(0xFFF0F7FF),
            surfaceLight = Color(0xFFFFFFFF),
            backgroundDark = Color(0xFF070D18),
            surfaceDark = Color(0xFF0E1726)
        ),
        StudioTheme(
            id = "nordic_slate",
            name = "Nordic Slate & Amber",
            category = "Prepress & Studio",
            description = "Scandinavian charcoal slate, warm honey amber & frost sky blue",
            primary = Color(0xFFF59E0B),
            secondary = Color(0xFF38BDF8),
            tertiary = Color(0xFF10B981),
            backgroundLight = Color(0xFFF8FAFC),
            surfaceLight = Color(0xFFFFFFFF),
            backgroundDark = Color(0xFF0F172A),
            surfaceDark = Color(0xFF1E293B)
        ),
        StudioTheme(
            id = "artisan_riso",
            name = "Artisan Risograph",
            category = "Vibrant & Expressive",
            description = "Fluorescent coral pink, mint teal & sunflower gold print ink",
            primary = Color(0xFFFF3D7F),
            secondary = Color(0xFF00B894),
            tertiary = Color(0xFFFDCB6E),
            backgroundLight = Color(0xFFFFF8FA),
            surfaceLight = Color(0xFFFFFFFF),
            backgroundDark = Color(0xFF1A0E16),
            surfaceDark = Color(0xFF261420)
        ),
        StudioTheme(
            id = "sunset_canyon",
            name = "Sunset Canyon",
            category = "Warm & Artisan",
            description = "Warm canyon terracotta, desert amber & crimson horizon",
            primary = Color(0xFFEA580C),
            secondary = Color(0xFFD97706),
            tertiary = Color(0xFFE11D48),
            backgroundLight = Color(0xFFFFF7ED),
            surfaceLight = Color(0xFFFFFFFF),
            backgroundDark = Color(0xFF1C0D06),
            surfaceDark = Color(0xFF291409)
        ),
        StudioTheme(
            id = "cosmic_nebula",
            name = "Cosmic Astral Nebula",
            category = "Cosmic & Astral",
            description = "Deep celestial violet, starlight cyan & supernova gold",
            primary = Color(0xFF8B5CF6),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFFFBBF24),
            backgroundLight = Color(0xFFF5F3FF),
            surfaceLight = Color(0xFFFFFFFF),
            backgroundDark = Color(0xFF090617),
            surfaceDark = Color(0xFF120C29)
        ),
        StudioTheme(
            id = "monochrome_prepress",
            name = "Prepress Monochrome",
            category = "Prepress & Studio",
            description = "Precision proof monochrome with high-visibility amber safety guides",
            primary = Color(0xFFEAB308),
            secondary = Color(0xFF38BDF8),
            tertiary = Color(0xFFF43F5E),
            backgroundLight = Color(0xFFFAFAFA),
            surfaceLight = Color(0xFFFFFFFF),
            backgroundDark = Color(0xFF09090B),
            surfaceDark = Color(0xFF18181B)
        ),
        StudioTheme(
            id = "tactile_paper_craft",
            name = "Tactile Paper Craft",
            category = "Prepress & Studio",
            description = "Warm natural kraft paper, terracotta & organic studio tones",
            primary = Color(0xFFB85D19),
            secondary = Color(0xFF7A5836),
            tertiary = Color(0xFFD48B55),
            backgroundLight = Color(0xFFFBF6EE),
            surfaceLight = Color(0xFFF4ECE0),
            backgroundDark = Color(0xFF1E1A16),
            surfaceDark = Color(0xFF28231E)
        ),
        StudioTheme(
            id = "studio_pro_dark",
            name = "Obsidian Studio Pro",
            category = "Prepress & Studio",
            description = "Deep obsidian darkroom with electric cyan & violet highlights",
            primary = Color(0xFF38BDF8),
            secondary = Color(0xFF818CF8),
            tertiary = Color(0xFFF59E0B),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0B0F17),
            surfaceDark = Color(0xFF131926)
        ),
        StudioTheme(
            id = "swiss_editorial",
            name = "Swiss Editorial",
            category = "Prepress & Studio",
            description = "Bauhaus high-contrast monochrome & international warm orange",
            primary = Color(0xFFFF3B30),
            secondary = Color(0xFF111111),
            tertiary = Color(0xFF757575),
            backgroundLight = Color(0xFFFFFFFF),
            surfaceLight = Color(0xFFF5F5F5),
            backgroundDark = Color(0xFF121212),
            surfaceDark = Color(0xFF1E1E1E)
        ),
        StudioTheme(
            id = "modern_expressive",
            name = "Modern Dynamic",
            category = "Prepress & Studio",
            description = "Material 3 expressive indigo, violet & rich tonal surfaces",
            primary = Color(0xFF6750A4),
            secondary = Color(0xFF625B71),
            tertiary = Color(0xFF7D5260),
            backgroundLight = Color(0xFFFEF7FF),
            surfaceLight = Color(0xFFF3EDF7),
            backgroundDark = Color(0xFF141218),
            surfaceDark = Color(0xFF1D1B20)
        ),
        StudioTheme(
            id = "blueprint_cyan",
            name = "Blueprint Technical",
            category = "Prepress & Studio",
            description = "Engineering cyan grid, architectural cobalt & clean white",
            primary = Color(0xFF0284C7),
            secondary = Color(0xFF0369A1),
            tertiary = Color(0xFF38BDF8),
            backgroundLight = Color(0xFFF0F9FF),
            surfaceLight = Color(0xFFE0F2FE),
            backgroundDark = Color(0xFF082F49),
            surfaceDark = Color(0xFF0C4A6E)
        ),
        StudioTheme(
            id = "risograph_neon",
            name = "Risograph Studio",
            category = "Prepress & Studio",
            description = "Vibrant riso fluorescent pink, teal green & sunflower yellow",
            primary = Color(0xFFEC4899),
            secondary = Color(0xFF14B8A6),
            tertiary = Color(0xFFEAB308),
            backgroundLight = Color(0xFFFDF2F8),
            surfaceLight = Color(0xFFFCE7F3),
            backgroundDark = Color(0xFF1E101A),
            surfaceDark = Color(0xFF2A1624)
        ),
        StudioTheme(
            id = "letterpress_ink",
            name = "Letterpress Indigo",
            category = "Prepress & Studio",
            description = "Deep oil-based letterpress navy, brass gold & ivory rag paper",
            primary = Color(0xFF1E3A8A),
            secondary = Color(0xFFB45309),
            tertiary = Color(0xFF3B82F6),
            backgroundLight = Color(0xFFFAF7F2),
            surfaceLight = Color(0xFFF3ECE0),
            backgroundDark = Color(0xFF0B1120),
            surfaceDark = Color(0xFF131D33)
        ),
        StudioTheme(
            id = "sepia_archive",
            name = "Sepia Archive",
            category = "Prepress & Studio",
            description = "Historic parchment, vintage walnut ink & antique gold",
            primary = Color(0xFF92400E),
            secondary = Color(0xFF78350F),
            tertiary = Color(0xFFD97706),
            backgroundLight = Color(0xFFFFFBEB),
            surfaceLight = Color(0xFFFEF3C7),
            backgroundDark = Color(0xFF1C1309),
            surfaceDark = Color(0xFF291D0E)
        ),
        StudioTheme(
            id = "cmyk_process",
            name = "CMYK Process",
            category = "Prepress & Studio",
            description = "Prepress process cyan, magenta, yellow & registration black",
            primary = Color(0xFF00A3E0),
            secondary = Color(0xFFEC008C),
            tertiary = Color(0xFFFFEB00),
            backgroundLight = Color(0xFFFAFAFA),
            surfaceLight = Color(0xFFF0F0F0),
            backgroundDark = Color(0xFF121417),
            surfaceDark = Color(0xFF1C2026)
        ),
        StudioTheme(
            id = "monotype_slate",
            name = "Monotype Slate",
            category = "Prepress & Studio",
            description = "Industrial typography slate grey, cool steel & cobalt blue",
            primary = Color(0xFF475569),
            secondary = Color(0xFF2563EB),
            tertiary = Color(0xFF64748B),
            backgroundLight = Color(0xFFF8FAFC),
            surfaceLight = Color(0xFFE2E8F0),
            backgroundDark = Color(0xFF0F172A),
            surfaceDark = Color(0xFF1E293B)
        ),

        // ==================== 2. NATURE & EARTH (12 themes) ====================
        StudioTheme(
            id = "emerald_forest",
            name = "Emerald Forest",
            category = "Nature & Earth",
            description = "Deep evergreen canopy, pine needle & fresh cedar",
            primary = Color(0xFF059669),
            secondary = Color(0xFF047857),
            tertiary = Color(0xFF34D399),
            backgroundLight = Color(0xFFECFDF5),
            surfaceLight = Color(0xFFD1FAE5),
            backgroundDark = Color(0xFF062B1D),
            surfaceDark = Color(0xFF0B3D2B)
        ),
        StudioTheme(
            id = "sage_botanical",
            name = "Sage Botanical",
            category = "Nature & Earth",
            description = "Earthy sage green, soft eucalyptus & warm linen",
            primary = Color(0xFF557C55),
            secondary = Color(0xFF6D8B74),
            tertiary = Color(0xFFA6BB8D),
            backgroundLight = Color(0xFFF7F9F6),
            surfaceLight = Color(0xFFE8EFE6),
            backgroundDark = Color(0xFF172018),
            surfaceDark = Color(0xFF233024)
        ),
        StudioTheme(
            id = "terracotta_clay",
            name = "Terracotta Clay",
            category = "Nature & Earth",
            description = "Sunbaked Tuscan pottery, warm rust & desert sand",
            primary = Color(0xFFC2410C),
            secondary = Color(0xFF9A3412),
            tertiary = Color(0xFFEA580C),
            backgroundLight = Color(0xFFFFF7ED),
            surfaceLight = Color(0xFFFFEDD5),
            backgroundDark = Color(0xFF231109),
            surfaceDark = Color(0xFF33190C)
        ),
        StudioTheme(
            id = "deep_moss",
            name = "Deep Moss",
            category = "Nature & Earth",
            description = "Lush rain-forest moss, dark loam & misty chartreuse",
            primary = Color(0xFF3F6212),
            secondary = Color(0xFF4D7C0F),
            tertiary = Color(0xFF84CC16),
            backgroundLight = Color(0xFFF7FEE7),
            surfaceLight = Color(0xFFECFCCB),
            backgroundDark = Color(0xFF141F06),
            surfaceDark = Color(0xFF1F2F09)
        ),
        StudioTheme(
            id = "desert_dune",
            name = "Desert Dune",
            category = "Nature & Earth",
            description = "Warm golden sand dunes, soft clay & burnt sienna",
            primary = Color(0xFFB45309),
            secondary = Color(0xFFD97706),
            tertiary = Color(0xFFF59E0B),
            backgroundLight = Color(0xFFFFFBEB),
            surfaceLight = Color(0xFFFEF3C7),
            backgroundDark = Color(0xFF241607),
            surfaceDark = Color(0xFF332009)
        ),
        StudioTheme(
            id = "olive_grove",
            name = "Olive Grove",
            category = "Nature & Earth",
            description = "Mediterranean olive trees, warm stone & rich earth",
            primary = Color(0xFF656D4A),
            secondary = Color(0xFF7A845C),
            tertiary = Color(0xFFA4AC86),
            backgroundLight = Color(0xFFF6F7F2),
            surfaceLight = Color(0xFFE9EBE0),
            backgroundDark = Color(0xFF181B13),
            surfaceDark = Color(0xFF25291D)
        ),
        StudioTheme(
            id = "ocean_abyss",
            name = "Ocean Abyss",
            category = "Nature & Earth",
            description = "Deep marine blue, bioluminescent cyan & sea salt",
            primary = Color(0xFF0284C7),
            secondary = Color(0xFF0EA5E9),
            tertiary = Color(0xFF06B6D4),
            backgroundLight = Color(0xFFF0F9FF),
            surfaceLight = Color(0xFFE0F2FE),
            backgroundDark = Color(0xFF031E33),
            surfaceDark = Color(0xFF072B47)
        ),
        StudioTheme(
            id = "coral_reef",
            name = "Coral Reef",
            category = "Nature & Earth",
            description = "Vibrant living coral, tropical aqua & golden sunlight",
            primary = Color(0xFFF43F5E),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFFF59E0B),
            backgroundLight = Color(0xFFFFF1F2),
            surfaceLight = Color(0xFFFFE4E6),
            backgroundDark = Color(0xFF240A10),
            surfaceDark = Color(0xFF361019)
        ),
        StudioTheme(
            id = "autumn_maple",
            name = "Autumn Maple",
            category = "Nature & Earth",
            description = "Crisp crimson maple leaves, pumpkin spice & bronze",
            primary = Color(0xFFDC2626),
            secondary = Color(0xFFD97706),
            tertiary = Color(0xFFB45309),
            backgroundLight = Color(0xFFFEF2F2),
            surfaceLight = Color(0xFFFEE2E2),
            backgroundDark = Color(0xFF260A0A),
            surfaceDark = Color(0xFF381010)
        ),
        StudioTheme(
            id = "redwood_canopy",
            name = "Redwood Canopy",
            category = "Nature & Earth",
            description = "Ancient giant sequoia redwoods, fern green & amber bark",
            primary = Color(0xFF881337),
            secondary = Color(0xFF15803D),
            tertiary = Color(0xFFB45309),
            backgroundLight = Color(0xFFFFF1F2),
            surfaceLight = Color(0xFFFFE4E6),
            backgroundDark = Color(0xFF1A070B),
            surfaceDark = Color(0xFF290B12)
        ),
        StudioTheme(
            id = "arctic_glade",
            name = "Arctic Glade",
            category = "Nature & Earth",
            description = "Glacial ice blue, polar white & frozen fjord teal",
            primary = Color(0xFF0891B2),
            secondary = Color(0xFF0284C7),
            tertiary = Color(0xFF38BDF8),
            backgroundLight = Color(0xFFECFEFF),
            surfaceLight = Color(0xFFCFFAFE),
            backgroundDark = Color(0xFF052129),
            surfaceDark = Color(0xFF09313D)
        ),
        StudioTheme(
            id = "sunlit_meadow",
            name = "Sunlit Meadow",
            category = "Nature & Earth",
            description = "Wild meadow wildflowers, dandelion gold & spring grass",
            primary = Color(0xFF16A34A),
            secondary = Color(0xFFCA8A04),
            tertiary = Color(0xFF22C55E),
            backgroundLight = Color(0xFFF0FDF4),
            surfaceLight = Color(0xFFDCFCE7),
            backgroundDark = Color(0xFF092410),
            surfaceDark = Color(0xFF0F3619)
        ),

        // ==================== 3. CYBER & NEON (10 themes) ====================
        StudioTheme(
            id = "cyberpunk_neon",
            name = "Cyberpunk 2077",
            category = "Cyber & Neon",
            description = "High-voltage neon pink, electric cyan & midnight black",
            primary = Color(0xFFFF007F),
            secondary = Color(0xFF00F0FF),
            tertiary = Color(0xFFFCEE09),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0A0A10),
            surfaceDark = Color(0xFF141422)
        ),
        StudioTheme(
            id = "synthwave_sunset",
            name = "Synthwave Sunset",
            category = "Cyber & Neon",
            description = "Retrofuturistic neon magenta, sunset orange & deep purple",
            primary = Color(0xFFD946EF),
            secondary = Color(0xFFF97316),
            tertiary = Color(0xFF06B6D4),
            isDarkOnly = true,
            backgroundDark = Color(0xFF120824),
            surfaceDark = Color(0xFF1F0E3D)
        ),
        StudioTheme(
            id = "matrix_terminal",
            name = "Matrix Terminal",
            category = "Cyber & Neon",
            description = "Monochrome phosphor green, digital rain & pitch black",
            primary = Color(0xFF22C55E),
            secondary = Color(0xFF15803D),
            tertiary = Color(0xFF4ADE80),
            isDarkOnly = true,
            backgroundDark = Color(0xFF050D07),
            surfaceDark = Color(0xFF0B1A0E)
        ),
        StudioTheme(
            id = "vaporwave_dream",
            name = "Vaporwave Dream",
            category = "Cyber & Neon",
            description = "Aesthetic pastel lavender, retro cyan & dusk pink",
            primary = Color(0xFFA855F7),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFFF472B6),
            backgroundLight = Color(0xFFFAF5FF),
            surfaceLight = Color(0xFFF3E8FF),
            backgroundDark = Color(0xFF1A0B2E),
            surfaceDark = Color(0xFF281345)
        ),
        StudioTheme(
            id = "tokyo_midnight",
            name = "Tokyo Midnight",
            category = "Cyber & Neon",
            description = "Shinjuku neon signs, rainy asphalt & neon magenta",
            primary = Color(0xFFE11D48),
            secondary = Color(0xFF38BDF8),
            tertiary = Color(0xFFA855F7),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0C0E14),
            surfaceDark = Color(0xFF161A24)
        ),
        StudioTheme(
            id = "laser_magenta",
            name = "Laser Magenta",
            category = "Cyber & Neon",
            description = "Ultraviolet violet, hot pink laser & dark cosmos",
            primary = Color(0xFFC026D3),
            secondary = Color(0xFFE879F9),
            tertiary = Color(0xFF38BDF8),
            isDarkOnly = true,
            backgroundDark = Color(0xFF14081F),
            surfaceDark = Color(0xFF220E33)
        ),
        StudioTheme(
            id = "retro_arcade",
            name = "Retro Arcade 1984",
            category = "Cyber & Neon",
            description = "8-bit coin-op arcade neon yellow, electric blue & ruby",
            primary = Color(0xFFEAB308),
            secondary = Color(0xFF2563EB),
            tertiary = Color(0xFFDC2626),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0B0D14),
            surfaceDark = Color(0xFF151926)
        ),
        StudioTheme(
            id = "glitch_violet",
            name = "Glitch Violet",
            category = "Cyber & Neon",
            description = "Digital distortion purple, chromatic cyan & dark void",
            primary = Color(0xFF8B5CF6),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFFF43F5E),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0E0A1A),
            surfaceDark = Color(0xFF19122E)
        ),
        StudioTheme(
            id = "tron_electric",
            name = "Tron Electric",
            category = "Cyber & Neon",
            description = "Lightcycle grid cyan, glowing circuitry & obsidian black",
            primary = Color(0xFF06B6D4),
            secondary = Color(0xFF0284C7),
            tertiary = Color(0xFF22D3EE),
            isDarkOnly = true,
            backgroundDark = Color(0xFF040B12),
            surfaceDark = Color(0xFF091624)
        ),
        StudioTheme(
            id = "quantum_flux",
            name = "Quantum Flux",
            category = "Cyber & Neon",
            description = "High-energy particle turquoise, plasma violet & deep space",
            primary = Color(0xFF14B8A6),
            secondary = Color(0xFF8B5CF6),
            tertiary = Color(0xFFF59E0B),
            isDarkOnly = true,
            backgroundDark = Color(0xFF071217),
            surfaceDark = Color(0xFF0E222C)
        ),

        // ==================== 4. PRESTIGE & LUXURY (10 themes) ====================
        StudioTheme(
            id = "royal_velvet",
            name = "Royal Velvet",
            category = "Prestige & Luxury",
            description = "Deep royal purple, polished brass gold & rich ermine",
            primary = Color(0xFF7E22CE),
            secondary = Color(0xFFB45309),
            tertiary = Color(0xFFA855F7),
            backgroundLight = Color(0xFFFAF5FF),
            surfaceLight = Color(0xFFF3E8FF),
            backgroundDark = Color(0xFF19062D),
            surfaceDark = Color(0xFF270A47)
        ),
        StudioTheme(
            id = "champagne_gold",
            name = "Champagne Gold",
            category = "Prestige & Luxury",
            description = "Effervescent golden bubbles, warm ivory & soft truffle",
            primary = Color(0xFFB45309),
            secondary = Color(0xFFD97706),
            tertiary = Color(0xFFFBBF24),
            backgroundLight = Color(0xFFFCFBF7),
            surfaceLight = Color(0xFFF5F1E6),
            backgroundDark = Color(0xFF1A150D),
            surfaceDark = Color(0xFF292115)
        ),
        StudioTheme(
            id = "midnight_navy",
            name = "Midnight Navy",
            category = "Prestige & Luxury",
            description = "Diplomatic navy blue, burnished platinum & arctic frost",
            primary = Color(0xFF1D4ED8),
            secondary = Color(0xFF64748B),
            tertiary = Color(0xFF38BDF8),
            backgroundLight = Color(0xFFF8FAFC),
            surfaceLight = Color(0xFFF1F5F9),
            backgroundDark = Color(0xFF091124),
            surfaceDark = Color(0xFF101E3D)
        ),
        StudioTheme(
            id = "bordeaux_wine",
            name = "Bordeaux Wine",
            category = "Prestige & Luxury",
            description = "Grand cru burgundy wine, oak barrel & ruby velvet",
            primary = Color(0xFF881337),
            secondary = Color(0xFF9F1239),
            tertiary = Color(0xFFBE123C),
            backgroundLight = Color(0xFFFFF1F2),
            surfaceLight = Color(0xFFFFE4E6),
            backgroundDark = Color(0xFF1F040C),
            surfaceDark = Color(0xFF300713)
        ),
        StudioTheme(
            id = "emerald_onyx",
            name = "Emerald Onyx",
            category = "Prestige & Luxury",
            description = "Imperial emerald jewel, polished black onyx & gold leaf",
            primary = Color(0xFF047857),
            secondary = Color(0xFFD97706),
            tertiary = Color(0xFF10B981),
            isDarkOnly = true,
            backgroundDark = Color(0xFF04140F),
            surfaceDark = Color(0xFF0A241C)
        ),
        StudioTheme(
            id = "rose_gold_luxe",
            name = "Rose Gold Luxe",
            category = "Prestige & Luxury",
            description = "Brushed copper pink, satin cream & warm taupe",
            primary = Color(0xFFBE185D),
            secondary = Color(0xFF9D174D),
            tertiary = Color(0xFFF472B6),
            backgroundLight = Color(0xFFFDF2F8),
            surfaceLight = Color(0xFFFCE7F3),
            backgroundDark = Color(0xFF210512),
            surfaceDark = Color(0xFF33091C)
        ),
        StudioTheme(
            id = "titanium_minimal",
            name = "Titanium Minimal",
            category = "Prestige & Luxury",
            description = "Aerospace matte titanium, gunmetal grey & ice white",
            primary = Color(0xFF475569),
            secondary = Color(0xFF64748B),
            tertiary = Color(0xFF94A3B8),
            backgroundLight = Color(0xFFF8FAFC),
            surfaceLight = Color(0xFFF1F5F9),
            backgroundDark = Color(0xFF0F172A),
            surfaceDark = Color(0xFF1E293B)
        ),
        StudioTheme(
            id = "imperial_plum",
            name = "Imperial Plum",
            category = "Prestige & Luxury",
            description = "Dynastic deep plum, mulberry silk & antique copper",
            primary = Color(0xFF701A75),
            secondary = Color(0xFF86198F),
            tertiary = Color(0xFFC026D3),
            backgroundLight = Color(0xFFFDF4FF),
            surfaceLight = Color(0xFFFAE8FF),
            backgroundDark = Color(0xFF1C061E),
            surfaceDark = Color(0xFF2C0A2F)
        ),
        StudioTheme(
            id = "marble_carrara",
            name = "Marble Carrara",
            category = "Prestige & Luxury",
            description = "Italian white Carrara marble, subtle grey veins & gold",
            primary = Color(0xFF4B5563),
            secondary = Color(0xFFB45309),
            tertiary = Color(0xFF9CA3AF),
            backgroundLight = Color(0xFFFAFAFA),
            surfaceLight = Color(0xFFF4F4F5),
            backgroundDark = Color(0xFF18181B),
            surfaceDark = Color(0xFF27272A)
        ),
        StudioTheme(
            id = "platinum_silk",
            name = "Platinum Silk",
            category = "Prestige & Luxury",
            description = "Shimmering liquid platinum, silver mist & pearl white",
            primary = Color(0xFF334155),
            secondary = Color(0xFF64748B),
            tertiary = Color(0xFF0284C7),
            backgroundLight = Color(0xFFF8FAFC),
            surfaceLight = Color(0xFFF1F5F9),
            backgroundDark = Color(0xFF0B101B),
            surfaceDark = Color(0xFF141C2E)
        ),

        // ==================== 5. PASTEL & SOFT (10 themes) ====================
        StudioTheme(
            id = "lavender_mist",
            name = "Lavender Mist",
            category = "Pastel & Soft",
            description = "Soft Provencal lavender, calming lilac & cloud white",
            primary = Color(0xFF8B5CF6),
            secondary = Color(0xFFA78BFA),
            tertiary = Color(0xFFC4B5FD),
            backgroundLight = Color(0xFFF5F3FF),
            surfaceLight = Color(0xFFEDE9FE),
            backgroundDark = Color(0xFF160E29),
            surfaceDark = Color(0xFF21163D)
        ),
        StudioTheme(
            id = "peach_sorbet",
            name = "Peach Sorbet",
            category = "Pastel & Soft",
            description = "Gentle sweet peach, apricot cream & warm sunshine",
            primary = Color(0xFFF97316),
            secondary = Color(0xFFFB923C),
            tertiary = Color(0xFFFDBA74),
            backgroundLight = Color(0xFFFFF7ED),
            surfaceLight = Color(0xFFFFEDD5),
            backgroundDark = Color(0xFF241006),
            surfaceDark = Color(0xFF361809)
        ),
        StudioTheme(
            id = "mint_cream",
            name = "Mint Cream",
            category = "Pastel & Soft",
            description = "Refreshing sweet spearmint, pistachio & pale foam",
            primary = Color(0xFF10B981),
            secondary = Color(0xFF34D399),
            tertiary = Color(0xFF6EE7B7),
            backgroundLight = Color(0xFFECFDF5),
            surfaceLight = Color(0xFFD1FAE5),
            backgroundDark = Color(0xFF072118),
            surfaceDark = Color(0xFF0C3325)
        ),
        StudioTheme(
            id = "buttercup_yellow",
            name = "Buttercup Yellow",
            category = "Pastel & Soft",
            description = "Cheerful morning buttercup, lemon curd & vanilla",
            primary = Color(0xFFEAB308),
            secondary = Color(0xFFFACC15),
            tertiary = Color(0xFFFDE047),
            backgroundLight = Color(0xFFFEFCE8),
            surfaceLight = Color(0xFFFEF9C3),
            backgroundDark = Color(0xFF241C04),
            surfaceDark = Color(0xFF362A06)
        ),
        StudioTheme(
            id = "powder_blue",
            name = "Powder Blue",
            category = "Pastel & Soft",
            description = "Serene sky blue, baby denim & cotton cloud",
            primary = Color(0xFF38BDF8),
            secondary = Color(0xFF7DD3FC),
            tertiary = Color(0xFFBAE6FD),
            backgroundLight = Color(0xFFF0F9FF),
            surfaceLight = Color(0xFFE0F2FE),
            backgroundDark = Color(0xFF071B26),
            surfaceDark = Color(0xFF0D293B)
        ),
        StudioTheme(
            id = "dusty_rose",
            name = "Dusty Rose",
            category = "Pastel & Soft",
            description = "Romantic vintage rose, muted mauve & warm cashmere",
            primary = Color(0xFFFB7185),
            secondary = Color(0xFFFDA4AF),
            tertiary = Color(0xFFFECDD3),
            backgroundLight = Color(0xFFFFF1F2),
            surfaceLight = Color(0xFFFFE4E6),
            backgroundDark = Color(0xFF260D12),
            surfaceDark = Color(0xFF38141B)
        ),
        StudioTheme(
            id = "vanilla_bean",
            name = "Vanilla Bean",
            category = "Pastel & Soft",
            description = "Warm French vanilla, almond milk & golden caramel",
            primary = Color(0xFFCA8A04),
            secondary = Color(0xFFEAB308),
            tertiary = Color(0xFFFACC15),
            backgroundLight = Color(0xFFFEFCE8),
            surfaceLight = Color(0xFFFEF9C3),
            backgroundDark = Color(0xFF1E1705),
            surfaceDark = Color(0xFF2E2308)
        ),
        StudioTheme(
            id = "lilac_blossom",
            name = "Lilac Blossom",
            category = "Pastel & Soft",
            description = "Spring lilac blossoms, sweet violet & morning dew",
            primary = Color(0xFFC084FC),
            secondary = Color(0xFFD8B4FE),
            tertiary = Color(0xFFE9D5FF),
            backgroundLight = Color(0xFFFAF5FF),
            surfaceLight = Color(0xFFF3E8FF),
            backgroundDark = Color(0xFF1E0E30),
            surfaceDark = Color(0xFF2B1445)
        ),
        StudioTheme(
            id = "seafoam_whisper",
            name = "Seafoam Whisper",
            category = "Pastel & Soft",
            description = "Gentle coastal seafoam, sea glass & bleached driftwood",
            primary = Color(0xFF2DD4BF),
            secondary = Color(0xFF5EEAD4),
            tertiary = Color(0xFF99F6E4),
            backgroundLight = Color(0xFFF0FDFA),
            surfaceLight = Color(0xFFCCFBF1),
            backgroundDark = Color(0xFF06211D),
            surfaceDark = Color(0xFF0B332D)
        ),
        StudioTheme(
            id = "cotton_candy",
            name = "Cotton Candy",
            category = "Pastel & Soft",
            description = "Carnival spun sugar pink, baby blue & marshmallow",
            primary = Color(0xFFF472B6),
            secondary = Color(0xFF38BDF8),
            tertiary = Color(0xFFFBCFE8),
            backgroundLight = Color(0xFFFDF2F8),
            surfaceLight = Color(0xFFFCE7F3),
            backgroundDark = Color(0xFF240C1A),
            surfaceDark = Color(0xFF361227)
        ),

        // ==================== 6. BAUHAUS & ARCHITECTURE (10 themes) ====================
        StudioTheme(
            id = "bauhaus_primary",
            name = "Bauhaus 1919",
            category = "Bauhaus & Architecture",
            description = "Fundamental Bauhaus red, cobalt blue & primary yellow",
            primary = Color(0xFFDC2626),
            secondary = Color(0xFF2563EB),
            tertiary = Color(0xFFEAB308),
            backgroundLight = Color(0xFFFFFFFF),
            surfaceLight = Color(0xFFF5F5F5),
            backgroundDark = Color(0xFF121212),
            surfaceDark = Color(0xFF1E1E1E)
        ),
        StudioTheme(
            id = "brutalist_concrete",
            name = "Brutalist Concrete",
            category = "Bauhaus & Architecture",
            description = "Architectural cast concrete, exposed rebar & graphite",
            primary = Color(0xFF52525B),
            secondary = Color(0xFF71717A),
            tertiary = Color(0xFFA1A1AA),
            backgroundLight = Color(0xFFFAFAFA),
            surfaceLight = Color(0xFFF4F4F5),
            backgroundDark = Color(0xFF18181B),
            surfaceDark = Color(0xFF27272A)
        ),
        StudioTheme(
            id = "de_stijl_mondrian",
            name = "De Stijl Mondrian",
            category = "Bauhaus & Architecture",
            description = "Neo-plasticist primary red, black grid lines & white planes",
            primary = Color(0xFFEF4444),
            secondary = Color(0xFF3B82F6),
            tertiary = Color(0xFFFBBF24),
            backgroundLight = Color(0xFFFFFFFF),
            surfaceLight = Color(0xFFFAFAFA),
            backgroundDark = Color(0xFF0F0F0F),
            surfaceDark = Color(0xFF1A1A1A)
        ),
        StudioTheme(
            id = "charcoal_grid",
            name = "Charcoal Grid",
            category = "Bauhaus & Architecture",
            description = "Architectural drafting charcoal, lead pencil & vellum",
            primary = Color(0xFF374151),
            secondary = Color(0xFF4B5563),
            tertiary = Color(0xFF9CA3AF),
            backgroundLight = Color(0xFFF9FAFB),
            surfaceLight = Color(0xFFF3F4F6),
            backgroundDark = Color(0xFF111827),
            surfaceDark = Color(0xFF1F2937)
        ),
        StudioTheme(
            id = "industrial_rust",
            name = "Industrial Rust",
            category = "Bauhaus & Architecture",
            description = "Weathered corten steel, oxidation orange & iron dark",
            primary = Color(0xFFC2410C),
            secondary = Color(0xFF7C2D12),
            tertiary = Color(0xFFFB923C),
            backgroundLight = Color(0xFFFFF7ED),
            surfaceLight = Color(0xFFFFEDD5),
            backgroundDark = Color(0xFF1F0D07),
            surfaceDark = Color(0xFF2E140B)
        ),
        StudioTheme(
            id = "scandinavian_birch",
            name = "Scandinavian Birch",
            category = "Bauhaus & Architecture",
            description = "Minimal Nordic pale birch, snowy white & lichen green",
            primary = Color(0xFF65A30D),
            secondary = Color(0xFF84CC16),
            tertiary = Color(0xFF4D7C0F),
            backgroundLight = Color(0xFFFAFAF9),
            surfaceLight = Color(0xFFF5F5F4),
            backgroundDark = Color(0xFF1C1917),
            surfaceDark = Color(0xFF292524)
        ),
        StudioTheme(
            id = "bauhaus_cobalt",
            name = "Bauhaus Cobalt",
            category = "Bauhaus & Architecture",
            description = "Deep Walter Gropius cobalt, stark white & geometric black",
            primary = Color(0xFF1D4ED8),
            secondary = Color(0xFFDC2626),
            tertiary = Color(0xFFF59E0B),
            backgroundLight = Color(0xFFF8FAFC),
            surfaceLight = Color(0xFFF1F5F9),
            backgroundDark = Color(0xFF0F172A),
            surfaceDark = Color(0xFF1E293B)
        ),
        StudioTheme(
            id = "minimalist_stone",
            name = "Minimalist Stone",
            category = "Bauhaus & Architecture",
            description = "Smooth limestone pebble, warm beige & serene shale",
            primary = Color(0xFF78716C),
            secondary = Color(0xFFA8A29E),
            tertiary = Color(0xFFD6D3D1),
            backgroundLight = Color(0xFFFAFAF9),
            surfaceLight = Color(0xFFF5F5F4),
            backgroundDark = Color(0xFF1C1917),
            surfaceDark = Color(0xFF292524)
        ),
        StudioTheme(
            id = "monolith_black",
            name = "Monolith Pitch",
            category = "Bauhaus & Architecture",
            description = "Pure absolute black, razor hairline borders & stark white",
            primary = Color(0xFFFFFFFF),
            secondary = Color(0xFFA1A1AA),
            tertiary = Color(0xFF71717A),
            isDarkOnly = true,
            backgroundDark = Color(0xFF000000),
            surfaceDark = Color(0xFF111111)
        ),
        StudioTheme(
            id = "terrazzo_mosaic",
            name = "Terrazzo Mosaic",
            category = "Bauhaus & Architecture",
            description = "Venetian terrazzo chips, terracotta, sage & cream marble",
            primary = Color(0xFFE11D48),
            secondary = Color(0xFF0D9488),
            tertiary = Color(0xFFD97706),
            backgroundLight = Color(0xFFFFFBEB),
            surfaceLight = Color(0xFFFEF3C7),
            backgroundDark = Color(0xFF1F1608),
            surfaceDark = Color(0xFF2E210C)
        ),

        // ==================== 7. COSMIC & ASTRAL (10 themes) ====================
        StudioTheme(
            id = "deep_space",
            name = "Deep Space",
            category = "Cosmic & Astral",
            description = "Interstellar dark matter, distant quasar & starlight",
            primary = Color(0xFF6366F1),
            secondary = Color(0xFF818CF8),
            tertiary = Color(0xFFA5B4FC),
            isDarkOnly = true,
            backgroundDark = Color(0xFF090A1A),
            surfaceDark = Color(0xFF111433)
        ),
        StudioTheme(
            id = "nebula_purple",
            name = "Orion Nebula",
            category = "Cosmic & Astral",
            description = "Glowing interstellar gas, cosmic violet & stellar magenta",
            primary = Color(0xFFA855F7),
            secondary = Color(0xFFEC4899),
            tertiary = Color(0xFF38BDF8),
            isDarkOnly = true,
            backgroundDark = Color(0xFF130924),
            surfaceDark = Color(0xFF221140)
        ),
        StudioTheme(
            id = "aurora_borealis",
            name = "Aurora Borealis",
            category = "Cosmic & Astral",
            description = "Polar northern lights, emerald shimmer & deep night sky",
            primary = Color(0xFF10B981),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFF8B5CF6),
            isDarkOnly = true,
            backgroundDark = Color(0xFF051717),
            surfaceDark = Color(0xFF0B2B2B)
        ),
        StudioTheme(
            id = "andromeda_galaxy",
            name = "Andromeda Galaxy",
            category = "Cosmic & Astral",
            description = "Spiral galaxy pink, cosmic dust lane & deep indigo",
            primary = Color(0xFFF43F5E),
            secondary = Color(0xFF6366F1),
            tertiary = Color(0xFF38BDF8),
            isDarkOnly = true,
            backgroundDark = Color(0xFF12081E),
            surfaceDark = Color(0xFF200F36)
        ),
        StudioTheme(
            id = "solar_flare",
            name = "Solar Flare",
            category = "Cosmic & Astral",
            description = "Solar corona orange, solar wind gold & thermonuclear red",
            primary = Color(0xFFF97316),
            secondary = Color(0xFFEF4444),
            tertiary = Color(0xFFFBBF24),
            isDarkOnly = true,
            backgroundDark = Color(0xFF1C0902),
            surfaceDark = Color(0xFF2E0F04)
        ),
        StudioTheme(
            id = "lunar_dust",
            name = "Lunar Dust",
            category = "Cosmic & Astral",
            description = "Apollo regolith grey, crater white & velvet space dark",
            primary = Color(0xFFE2E8F0),
            secondary = Color(0xFF94A3B8),
            tertiary = Color(0xFF64748B),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0B0E14),
            surfaceDark = Color(0xFF151A24)
        ),
        StudioTheme(
            id = "supernova_crimson",
            name = "Supernova Crimson",
            category = "Cosmic & Astral",
            description = "Exploding star crimson, radiation yellow & cosmic void",
            primary = Color(0xFFE11D48),
            secondary = Color(0xFFF59E0B),
            tertiary = Color(0xFFFB7185),
            isDarkOnly = true,
            backgroundDark = Color(0xFF1C040A),
            surfaceDark = Color(0xFF2E0711)
        ),
        StudioTheme(
            id = "starlight_silver",
            name = "Starlight Silver",
            category = "Cosmic & Astral",
            description = "Crystalline diamond silver, cold nebula blue & black",
            primary = Color(0xFFE0E7FF),
            secondary = Color(0xFF818CF8),
            tertiary = Color(0xFFC7D2FE),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0A0D1A),
            surfaceDark = Color(0xFF12182E)
        ),
        StudioTheme(
            id = "event_horizon",
            name = "Event Horizon",
            category = "Cosmic & Astral",
            description = "Black hole accretion disk, warped orange photon ring & singularity",
            primary = Color(0xFFEA580C),
            secondary = Color(0xFFF59E0B),
            tertiary = Color(0xFF38BDF8),
            isDarkOnly = true,
            backgroundDark = Color(0xFF050508),
            surfaceDark = Color(0xFF0F0E14)
        ),
        StudioTheme(
            id = "celestial_teal",
            name = "Celestial Teal",
            category = "Cosmic & Astral",
            description = "Deep space cyan nebulae, star clusters & dark velvet",
            primary = Color(0xFF14B8A6),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFF6366F1),
            isDarkOnly = true,
            backgroundDark = Color(0xFF05171C),
            surfaceDark = Color(0xFF0B262E)
        ),

        // ==================== 8. WARM & ARTISAN (10 themes) ====================
        StudioTheme(
            id = "cinnamon_spice",
            name = "Cinnamon Spice",
            category = "Warm & Artisan",
            description = "Aromatic Ceylon cinnamon, star anise & brown sugar",
            primary = Color(0xFF9A3412),
            secondary = Color(0xFFC2410C),
            tertiary = Color(0xFFEA580C),
            backgroundLight = Color(0xFFFFF7ED),
            surfaceLight = Color(0xFFFFEDD5),
            backgroundDark = Color(0xFF210B03),
            surfaceDark = Color(0xFF311105)
        ),
        StudioTheme(
            id = "roasted_espresso",
            name = "Roasted Espresso",
            category = "Warm & Artisan",
            description = "Dark roast Italian espresso, rich crema & dark chocolate",
            primary = Color(0xFF78350F),
            secondary = Color(0xFF92400E),
            tertiary = Color(0xFFD97706),
            backgroundLight = Color(0xFFFFFBEB),
            surfaceLight = Color(0xFFFEF3C7),
            backgroundDark = Color(0xFF1A0E04),
            surfaceDark = Color(0xFF2B1707)
        ),
        StudioTheme(
            id = "honey_amber",
            name = "Honey Amber",
            category = "Warm & Artisan",
            description = "Golden clover honey, beeswax candle & raw amber",
            primary = Color(0xFFD97706),
            secondary = Color(0xFFF59E0B),
            tertiary = Color(0xFFFBBF24),
            backgroundLight = Color(0xFFFFFBEB),
            surfaceLight = Color(0xFFFEF3C7),
            backgroundDark = Color(0xFF241604),
            surfaceDark = Color(0xFF362106)
        ),
        StudioTheme(
            id = "warm_chai",
            name = "Warm Chai",
            category = "Warm & Artisan",
            description = "Steeped spiced black tea, cardamom, milk & nutmeg",
            primary = Color(0xFF854D0E),
            secondary = Color(0xFFA16207),
            tertiary = Color(0xFFCA8A04),
            backgroundLight = Color(0xFFFEFCE8),
            surfaceLight = Color(0xFFFEF9C3),
            backgroundDark = Color(0xFF1F1303),
            surfaceDark = Color(0xFF2E1D05)
        ),
        StudioTheme(
            id = "fireside_glow",
            name = "Fireside Glow",
            category = "Warm & Artisan",
            description = "Crackling fireplace embers, glowing coals & cedar smoke",
            primary = Color(0xFFEA580C),
            secondary = Color(0xFFDC2626),
            tertiary = Color(0xFFF59E0B),
            backgroundLight = Color(0xFFFFF7ED),
            surfaceLight = Color(0xFFFFEDD5),
            backgroundDark = Color(0xFF240A04),
            surfaceDark = Color(0xFF360F06)
        ),
        StudioTheme(
            id = "baked_sourdough",
            name = "Artisan Sourdough",
            category = "Warm & Artisan",
            description = "Golden blistered bread crust, stone-ground flour & wheat",
            primary = Color(0xFFA16207),
            secondary = Color(0xFFB45309),
            tertiary = Color(0xFFEAB308),
            backgroundLight = Color(0xFFFFFDF5),
            surfaceLight = Color(0xFFF7F2E4),
            backgroundDark = Color(0xFF1E170A),
            surfaceDark = Color(0xFF2D230F)
        ),
        StudioTheme(
            id = "pumpkin_caramel",
            name = "Pumpkin Caramel",
            category = "Warm & Artisan",
            description = "Autumn roasted pumpkin, salted caramel & brown butter",
            primary = Color(0xFFC2410C),
            secondary = Color(0xFFD97706),
            tertiary = Color(0xFFF97316),
            backgroundLight = Color(0xFFFFF7ED),
            surfaceLight = Color(0xFFFFEDD5),
            backgroundDark = Color(0xFF241005),
            surfaceDark = Color(0xFF361808)
        ),
        StudioTheme(
            id = "roasted_chestnut",
            name = "Roasted Chestnut",
            category = "Warm & Artisan",
            description = "Winter street vendor chestnuts, toasted wood & warm wool",
            primary = Color(0xFF713F12),
            secondary = Color(0xFF854D0E),
            tertiary = Color(0xFFA16207),
            backgroundLight = Color(0xFFFEFCE8),
            surfaceLight = Color(0xFFFEF9C3),
            backgroundDark = Color(0xFF1C0F04),
            surfaceDark = Color(0xFF2A1706)
        ),
        StudioTheme(
            id = "cocoa_bean",
            name = "Raw Cocoa Bean",
            category = "Warm & Artisan",
            description = "Single-origin dark cocoa, roasted nibs & bourbon vanilla",
            primary = Color(0xFF582F0E),
            secondary = Color(0xFF7F4F24),
            tertiary = Color(0xFF936639),
            backgroundLight = Color(0xFFFAF6F0),
            surfaceLight = Color(0xFFF1EAE0),
            backgroundDark = Color(0xFF170C04),
            surfaceDark = Color(0xFF241407)
        ),
        StudioTheme(
            id = "maple_syrup",
            name = "Vermont Maple",
            category = "Warm & Artisan",
            description = "Grade-A dark amber maple syrup, pancake gold & red oak",
            primary = Color(0xFFB45309),
            secondary = Color(0xFF92400E),
            tertiary = Color(0xFFF59E0B),
            backgroundLight = Color(0xFFFFFBEB),
            surfaceLight = Color(0xFFFEF3C7),
            backgroundDark = Color(0xFF211304),
            surfaceDark = Color(0xFF331E06)
        ),

        // ==================== 9. VINTAGE & RETRO (10 themes) ====================
        StudioTheme(
            id = "retro_70s_orange",
            name = "1970s Groove",
            category = "Vintage & Retro",
            description = "Retro psychedelic warm orange, mustard yellow & avocado",
            primary = Color(0xFFEA580C),
            secondary = Color(0xFFCA8A04),
            tertiary = Color(0xFF65A30D),
            backgroundLight = Color(0xFFFFFBEB),
            surfaceLight = Color(0xFFFEF3C7),
            backgroundDark = Color(0xFF210F04),
            surfaceDark = Color(0xFF331706)
        ),
        StudioTheme(
            id = "cassette_80s",
            name = "1980s Boombox",
            category = "Vintage & Retro",
            description = "Neon geometric teal, hot pink cassette & dark chrome",
            primary = Color(0xFF06B6D4),
            secondary = Color(0xFFEC4899),
            tertiary = Color(0xFFFACC15),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0B1017),
            surfaceDark = Color(0xFF141D29)
        ),
        StudioTheme(
            id = "grunge_90s",
            name = "1990s Flannel",
            category = "Vintage & Retro",
            description = "Seattle grunge olive drab, faded flannel crimson & denim",
            primary = Color(0xFF4D7C0F),
            secondary = Color(0xFF991B1B),
            tertiary = Color(0xFF1E40AF),
            backgroundLight = Color(0xFFF7FEE7),
            surfaceLight = Color(0xFFECFCCB),
            backgroundDark = Color(0xFF141C07),
            surfaceDark = Color(0xFF1F2B0B)
        ),
        StudioTheme(
            id = "polaroid_600",
            name = "Polaroid ColorPack",
            category = "Vintage & Retro",
            description = "Instant film warm rainbow stripe, silver body & instant black",
            primary = Color(0xFF0284C7),
            secondary = Color(0xFFDC2626),
            tertiary = Color(0xFFF59E0B),
            backgroundLight = Color(0xFFFAFAFA),
            surfaceLight = Color(0xFFF4F4F5),
            backgroundDark = Color(0xFF18181B),
            surfaceDark = Color(0xFF27272A)
        ),
        StudioTheme(
            id = "kodak_film",
            name = "Kodachrome 64",
            category = "Vintage & Retro",
            description = "Iconic Kodak warm yellow, rich saturated red & slide frame",
            primary = Color(0xFFEAB308),
            secondary = Color(0xFFDC2626),
            tertiary = Color(0xFF2563EB),
            backgroundLight = Color(0xFFFEFCE8),
            surfaceLight = Color(0xFFFEF9C3),
            backgroundDark = Color(0xFF211904),
            surfaceDark = Color(0xFF332606)
        ),
        StudioTheme(
            id = "vintage_newsprint",
            name = "Fleet Street News",
            category = "Vintage & Retro",
            description = "Aged daily newspaper, hot metal type & sepia masthead",
            primary = Color(0xFF44403C),
            secondary = Color(0xFF78716C),
            tertiary = Color(0xFFA8A29E),
            backgroundLight = Color(0xFFF5F5F4),
            surfaceLight = Color(0xFFE7E5E4),
            backgroundDark = Color(0xFF1C1917),
            surfaceDark = Color(0xFF292524)
        ),
        StudioTheme(
            id = "sunset_boulevard",
            name = "Sunset Boulevard",
            category = "Vintage & Retro",
            description = "Golden hour California palms, art deco pink & turquoise pool",
            primary = Color(0xFFF43F5E),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFFF59E0B),
            backgroundLight = Color(0xFFFFF1F2),
            surfaceLight = Color(0xFFFFE4E6),
            backgroundDark = Color(0xFF210810),
            surfaceDark = Color(0xFF330D19)
        ),
        StudioTheme(
            id = "technicolor_classic",
            name = "Technicolor 3-Strip",
            category = "Vintage & Retro",
            description = "Classic Hollywood rich saturated red, emerald green & cyan",
            primary = Color(0xFFE11D48),
            secondary = Color(0xFF059669),
            tertiary = Color(0xFF0284C7),
            backgroundLight = Color(0xFFFAFAFA),
            surfaceLight = Color(0xFFF4F4F5),
            backgroundDark = Color(0xFF131317),
            surfaceDark = Color(0xFF1E1E24)
        ),
        StudioTheme(
            id = "midcentury_modern",
            name = "Mid-Century Modern",
            category = "Vintage & Retro",
            description = "Eames atomic teal, walnut wood & chartreuse yellow",
            primary = Color(0xFF0F766E),
            secondary = Color(0xFF854D0E),
            tertiary = Color(0xFF84CC16),
            backgroundLight = Color(0xFFF0FDFA),
            surfaceLight = Color(0xFFCCFBF1),
            backgroundDark = Color(0xFF071F1D),
            surfaceDark = Color(0xFF0D2E2B)
        ),
        StudioTheme(
            id = "vinyl_record",
            name = "33 RPM Vinyl",
            category = "Vintage & Retro",
            description = "Grooved black vinyl disc, paper center label & warm tube amp",
            primary = Color(0xFFDC2626),
            secondary = Color(0xFFD97706),
            tertiary = Color(0xFF71717A),
            isDarkOnly = true,
            backgroundDark = Color(0xFF0D0D11),
            surfaceDark = Color(0xFF181820)
        ),

        // ==================== 10. VIBRANT & EXPRESSIVE (10 themes) ====================
        StudioTheme(
            id = "electric_tangerine",
            name = "Electric Tangerine",
            category = "Vibrant & Expressive",
            description = "Punchy bright tangerine, vivid coral & energetic zest",
            primary = Color(0xFFF97316),
            secondary = Color(0xFFEA580C),
            tertiary = Color(0xFFFB923C),
            backgroundLight = Color(0xFFFFF7ED),
            surfaceLight = Color(0xFFFFEDD5),
            backgroundDark = Color(0xFF261005),
            surfaceDark = Color(0xFF381807)
        ),
        StudioTheme(
            id = "hyper_lime",
            name = "Hyper Lime",
            category = "Vibrant & Expressive",
            description = "Fluorescent lime green, zesty chartreuse & deep forest",
            primary = Color(0xFF84CC16),
            secondary = Color(0xFF65A30D),
            tertiary = Color(0xFFA3E635),
            backgroundLight = Color(0xFFF7FEE7),
            surfaceLight = Color(0xFFECFCCB),
            backgroundDark = Color(0xFF141F04),
            surfaceDark = Color(0xFF1E2E06)
        ),
        StudioTheme(
            id = "radiant_fuchsia",
            name = "Radiant Fuchsia",
            category = "Vibrant & Expressive",
            description = "High-energy fuchsia pink, orchid purple & violet punch",
            primary = Color(0xFFD946EF),
            secondary = Color(0xFFC026D3),
            tertiary = Color(0xFFE879F9),
            backgroundLight = Color(0xFFFDF4FF),
            surfaceLight = Color(0xFFFAE8FF),
            backgroundDark = Color(0xFF24072B),
            surfaceDark = Color(0xFF360B40)
        ),
        StudioTheme(
            id = "vivid_ultramarine",
            name = "Vivid Ultramarine",
            category = "Vibrant & Expressive",
            description = "Yves Klein blue, electric cobalt & clean optic white",
            primary = Color(0xFF2563EB),
            secondary = Color(0xFF1D4ED8),
            tertiary = Color(0xFF60A5FA),
            backgroundLight = Color(0xFFEFF6FF),
            surfaceLight = Color(0xFFDBEAFE),
            backgroundDark = Color(0xFF081736),
            surfaceDark = Color(0xFF0E2352)
        ),
        StudioTheme(
            id = "fiesta_marigold",
            name = "Fiesta Marigold",
            category = "Vibrant & Expressive",
            description = "Dia de Muertos vibrant marigold, festival orange & magenta",
            primary = Color(0xFFF59E0B),
            secondary = Color(0xFFE11D48),
            tertiary = Color(0xFF8B5CF6),
            backgroundLight = Color(0xFFFFFBEB),
            surfaceLight = Color(0xFFFEF3C7),
            backgroundDark = Color(0xFF241604),
            surfaceDark = Color(0xFF362106)
        ),
        StudioTheme(
            id = "dragonfruit_pink",
            name = "Dragonfruit Pink",
            category = "Vibrant & Expressive",
            description = "Exotic dragonfruit magenta, kiwi green seeds & snow white",
            primary = Color(0xFFE11D48),
            secondary = Color(0xFF10B981),
            tertiary = Color(0xFFFB7185),
            backgroundLight = Color(0xFFFFF1F2),
            surfaceLight = Color(0xFFFFE4E6),
            backgroundDark = Color(0xFF24060E),
            surfaceDark = Color(0xFF360915)
        ),
        StudioTheme(
            id = "island_turquoise",
            name = "Island Turquoise",
            category = "Vibrant & Expressive",
            description = "Bora Bora lagoon turquoise, sea breeze & coral sand",
            primary = Color(0xFF0D9488),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFF2DD4BF),
            backgroundLight = Color(0xFFF0FDFA),
            surfaceLight = Color(0xFFCCFBF1),
            backgroundDark = Color(0xFF041C1A),
            surfaceDark = Color(0xFF072926)
        ),
        StudioTheme(
            id = "acid_yellow",
            name = "Acid Yellow",
            category = "Vibrant & Expressive",
            description = "Bold electric acid lemon, stark black & optic lime",
            primary = Color(0xFFFACC15),
            secondary = Color(0xFFA3E635),
            tertiary = Color(0xFFEAB308),
            backgroundLight = Color(0xFFFEFCE8),
            surfaceLight = Color(0xFFFEF9C3),
            backgroundDark = Color(0xFF1C1702),
            surfaceDark = Color(0xFF2B2303)
        ),
        StudioTheme(
            id = "crimson_rush",
            name = "Crimson Rush",
            category = "Vibrant & Expressive",
            description = "Adrenaline racing red, checkered carbon & stark white",
            primary = Color(0xFFDC2626),
            secondary = Color(0xFFB91C1C),
            tertiary = Color(0xFFEF4444),
            backgroundLight = Color(0xFFFEF2F2),
            surfaceLight = Color(0xFFFEE2E2),
            backgroundDark = Color(0xFF240606),
            surfaceDark = Color(0xFF360909)
        ),
        StudioTheme(
            id = "prism_rainbow",
            name = "Prism Spectral",
            category = "Vibrant & Expressive",
            description = "Refracted prism violet, pure spectral cyan & rainbow gold",
            primary = Color(0xFF7C3AED),
            secondary = Color(0xFF06B6D4),
            tertiary = Color(0xFFF59E0B),
            backgroundLight = Color(0xFFF5F3FF),
            surfaceLight = Color(0xFFEDE9FE),
            backgroundDark = Color(0xFF140A29),
            surfaceDark = Color(0xFF1F0F3D)
        )
    )

    private val themesById: Map<String, StudioTheme> by lazy {
        HashMap<String, StudioTheme>(THEMES.size * 2).apply {
            for (theme in THEMES) {
                put(theme.id.lowercase(), theme)
            }
        }
    }

    private val defaultAppearanceCache =
        java.util.concurrent.ConcurrentHashMap<Pair<String, Boolean>, com.example.util.PaletteAppearanceColors>()

    fun findThemeById(id: String, customConfig: CustomThemeConfig? = null): StudioTheme {
        if (id.equals("custom", ignoreCase = true)) {
            val cfg = customConfig ?: CustomThemeConfig()
            val isDark = cfg.isDark
            val bg = Color(cfg.background)
            val surf = Color(cfg.surface)
            return StudioTheme(
                id = "custom",
                name = "Custom Theme Studio",
                category = "Custom & Personal",
                description = "User-customized color scheme across every area of the application",
                primary = Color(cfg.primary),
                secondary = Color(cfg.secondary),
                tertiary = Color(cfg.tertiary),
                isDarkOnly = isDark,
                backgroundLight = if (!isDark) bg else null,
                surfaceLight = if (!isDark) surf else null,
                backgroundDark = if (isDark) bg else null,
                surfaceDark = if (isDark) surf else null
            )
        }
        val normalizedId = when {
            id.equals("liquid_os", ignoreCase = true) -> "tonal_glow"
            id.equals("pure_black_dark", ignoreCase = true) -> "studio_pro_dark"
            else -> id.lowercase()
        }
        return themesById[normalizedId]
            ?: themesById["tonal_glow"]
            ?: THEMES.first()
    }

    /**
     * Produces a complete, genuine Light or Dark 13-token appearance for any built-in [StudioTheme],
     * designed cleanly for dark surfaces vs light canvases (never a naive color inversion)
     * and verified against WCAG 2.2 AA contrast ratios.
     */
    fun defaultAppearanceFor(
        theme: StudioTheme,
        isDark: Boolean
    ): com.example.util.PaletteAppearanceColors {
        val normalizedId = theme.id.lowercase()
        if (normalizedId != "custom" && themesById[normalizedId] === theme) {
            return defaultAppearanceCache.computeIfAbsent(Pair(normalizedId, isDark)) {
                computeDefaultAppearanceFor(theme, isDark)
            }
        }
        return computeDefaultAppearanceFor(theme, isDark)
    }

    private fun computeDefaultAppearanceFor(
        theme: StudioTheme,
        isDark: Boolean
    ): com.example.util.PaletteAppearanceColors {
        val rawPrimary = theme.primary.toArgbLong()
        val rawSecondary = theme.secondary.toArgbLong()
        val rawTertiary = theme.tertiary.toArgbLong()

        // Special crafted overrides for flagship palettes
        when (theme.id.lowercase()) {
            "pure_white_light" -> if (!isDark) {
                return com.example.util.PaletteAppearanceColors(
                    primary = 0xFF2563EB,
                    secondary = 0xFF047857,
                    tertiary = 0xFFBE185D,
                    iconAccent = 0xFF2563EB,
                    background = 0xFFFFFFFF,
                    surface = 0xFFFFFFFF,
                    surfaceVariant = 0xFFF1F5F9,
                    cardContainer = 0xFFF8FAFC,
                    buttonContainer = 0xFFFFFFFF,
                    textPrimary = 0xFF090D16,
                    textSecondary = 0xFF334155,
                    borderOutline = 0xFF64748B,
                    borderSubtle = 0xFFCBD5E1
                )
            } else {
                return com.example.util.PaletteAppearanceColors(
                    primary = 0xFF60A5FA,
                    secondary = 0xFF34D399,
                    tertiary = 0xFFF472B6,
                    iconAccent = 0xFF60A5FA,
                    background = 0xFF090D16,
                    surface = 0xFF111827,
                    surfaceVariant = 0xFF1E293B,
                    cardContainer = 0xFF151F30,
                    buttonContainer = 0xFF1E293B,
                    textPrimary = 0xFFF8FAFC,
                    textSecondary = 0xFFCBD5E1,
                    borderOutline = 0xFF60A5FA,
                    borderSubtle = 0xFF334155
                )
            }
            "studio_pro_dark" -> if (isDark) {
                return com.example.util.PaletteAppearanceColors(
                    primary = 0xFF38BDF8,
                    secondary = 0xFF818CF8,
                    tertiary = 0xFFF59E0B,
                    iconAccent = 0xFF38BDF8,
                    background = 0xFF0B0F17,
                    surface = 0xFF131926,
                    surfaceVariant = 0xFF202A3C,
                    cardContainer = 0xFF161E2E,
                    buttonContainer = 0xFF1F2A3E,
                    textPrimary = 0xFFF8FAFC,
                    textSecondary = 0xFFCBD5E1,
                    borderOutline = 0xFF38BDF8,
                    borderSubtle = 0xFF334155
                )
            } else {
                return com.example.util.PaletteAppearanceColors(
                    primary = 0xFF0284C7,
                    secondary = 0xFF4F46E5,
                    tertiary = 0xFFD97706,
                    iconAccent = 0xFF0369A1,
                    background = 0xFFF1F5F9,
                    surface = 0xFFFFFFFF,
                    surfaceVariant = 0xFFE2E8F0,
                    cardContainer = 0xFFF8FAFC,
                    buttonContainer = 0xFFFFFFFF,
                    textPrimary = 0xFF090D16,
                    textSecondary = 0xFF334155,
                    borderOutline = 0xFF0284C7,
                    borderSubtle = 0xFFCBD5E1
                )
            }
            "swiss_editorial" -> if (isDark) {
                return com.example.util.PaletteAppearanceColors(
                    primary = 0xFFFF5A4F,
                    secondary = 0xFFE2E8F0,
                    tertiary = 0xFF94A3B8,
                    iconAccent = 0xFFFF5A4F,
                    background = 0xFF111111,
                    surface = 0xFF1B1B1B,
                    surfaceVariant = 0xFF2B2B2B,
                    cardContainer = 0xFF1F1F1F,
                    buttonContainer = 0xFF282828,
                    textPrimary = 0xFFFAFAFA,
                    textSecondary = 0xFFD4D4D8,
                    borderOutline = 0xFF71717A,
                    borderSubtle = 0xFF3F3F46
                )
            } else {
                return com.example.util.PaletteAppearanceColors(
                    primary = 0xFFD92B20,
                    secondary = 0xFF1F2937,
                    tertiary = 0xFF475569,
                    iconAccent = 0xFFD92B20,
                    background = 0xFFFFFFFF,
                    surface = 0xFFF8F8F8,
                    surfaceVariant = 0xFFE5E7EB,
                    cardContainer = 0xFFF3F4F6,
                    buttonContainer = 0xFFFFFFFF,
                    textPrimary = 0xFF111111,
                    textSecondary = 0xFF374151,
                    borderOutline = 0xFF4B5563,
                    borderSubtle = 0xFFD1D5DB
                )
            }
        }

        val bg = if (isDark) {
            theme.backgroundDark?.toArgbLong()
                ?: ContrastEngine.blendArgb(0xFF090D16L, rawPrimary, 0.08f)
        } else {
            theme.backgroundLight?.toArgbLong()
                ?: ContrastEngine.blendArgb(0xFFF8FAFCL, rawPrimary, 0.06f)
        }

        val surf = if (isDark) {
            theme.surfaceDark?.toArgbLong()
                ?: ContrastEngine.blendArgb(ContrastEngine.blendArgb(bg, 0xFF1E293BL, 0.45f), rawPrimary, 0.05f)
        } else {
            theme.surfaceLight?.toArgbLong()
                ?: ContrastEngine.blendArgb(0xFFFFFFFFL, rawPrimary, 0.02f)
        }

        val surfVariant = if (isDark) {
            ContrastEngine.blendArgb(surf, 0xFF334155L, 0.42f).let {
                ContrastEngine.blendArgb(it, rawPrimary, 0.08f)
            }
        } else {
            ContrastEngine.blendArgb(bg, rawPrimary, 0.12f).let {
                ContrastEngine.blendArgb(it, 0xFFE2E8F0L, 0.40f)
            }
        }

        val cardBg = if (isDark) {
            ContrastEngine.blendArgb(surf, 0xFF1E293BL, 0.28f)
        } else {
            ContrastEngine.blendArgb(0xFFFFFFFFL, bg, 0.35f)
        }

        val btnBg = if (isDark) {
            ContrastEngine.blendArgb(surfVariant, 0xFF1E293BL, 0.30f)
        } else {
            0xFFFFFFFFL
        }

        val safePrimary = ContrastEngine.adaptColorForContrastArgb(
            rawPrimary,
            surf,
            ContrastEngine.WCAG_UI_COMPONENT_AA
        )
        val safeSecondary = ContrastEngine.adaptColorForContrastArgb(
            rawSecondary,
            surf,
            ContrastEngine.WCAG_UI_COMPONENT_AA
        )
        val safeTertiary = ContrastEngine.adaptColorForContrastArgb(
            rawTertiary,
            surf,
            ContrastEngine.WCAG_UI_COMPONENT_AA
        )
        val safeIcon = ContrastEngine.adaptColorForContrastArgb(
            safePrimary,
            surf,
            ContrastEngine.WCAG_UI_COMPONENT_AA
        )

        val defaultPrimaryInk = ContrastEngine.bestContrastingInkArgb(
            bgArgb = bg,
            preferredArgb = if (isDark) 0xFFF8FAFCL else 0xFF090D16L,
            minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
        val cardSafePrimaryInk = if (
            ContrastEngine.wcagContrastRatio(defaultPrimaryInk, cardBg) >= ContrastEngine.WCAG_NORMAL_TEXT_AA
        ) {
            defaultPrimaryInk
        } else {
            ContrastEngine.bestContrastingInkArgb(cardBg, defaultPrimaryInk, ContrastEngine.WCAG_NORMAL_TEXT_AA)
        }
        val textSecondary = ContrastEngine.resolveSecondaryTextArgb(
            bgArgb = bg,
            primaryInkArgb = cardSafePrimaryInk,
            minRatio = ContrastEngine.WCAG_NORMAL_TEXT_AA
        )
        val borderOutline = ContrastEngine.resolveBorderOutlineArgb(surf, safePrimary, strong = true)
        val borderSubtle = ContrastEngine.resolveBorderOutlineArgb(surf, safePrimary, strong = false)

        return com.example.util.PaletteAppearanceColors(
            primary = safePrimary,
            secondary = safeSecondary,
            tertiary = safeTertiary,
            iconAccent = safeIcon,
            background = bg,
            surface = surf,
            surfaceVariant = surfVariant,
            cardContainer = cardBg,
            buttonContainer = btnBg,
            textPrimary = cardSafePrimaryInk,
            textSecondary = textSecondary,
            borderOutline = borderOutline,
            borderSubtle = borderSubtle
        )
    }
}
