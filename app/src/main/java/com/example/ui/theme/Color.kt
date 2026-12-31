package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Default White / Orange / Pink / Black tokens
val PureWhite = Color(0xFFFFFFFF)
val SoftPaper = Color(0xFFF7F5F2)
val WarmSurface = Color(0xFFFAF8F6)
val HairlineGrey = Color(0xFFE6E2DD)
val SubtleGuide = Color(0xFFEDEAE6)

val ObsidianBlack = Color(0xFF0E0E10)
val CharcoalInk = Color(0xFF1F1F24)
val SlateMuted = Color(0xFF6A6A72)

val ElectricOrange = Color(0xFFFF6B1A)
val DeepOrange = Color(0xFFE05206)
val SoftOrangeTint = Color(0xFFFFEDE3)

val HotPink = Color(0xFFFF2E88)
val DeepPink = Color(0xFFD61468)
val SoftPinkTint = Color(0xFFFFE6F1)

/** Full-screen selectable themes that transform the entire game canvas and UI. */
enum class AppThemeId(val id: String) {
    WHITE("white"),
    PINK("pink"),
    BLACK("black"),
    BLUE("blue"),
    YELLOW("yellow"),
    RED("red");

    companion object {
        fun fromId(id: String?): AppThemeId = entries.firstOrNull { it.id == id } ?: WHITE
    }
}

@Immutable
data class OrbitPalette(
    val id: AppThemeId,
    val isLightBg: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val guideLine: Color,
    val wheelCore: Color,
    val wheelText: Color,
    val onBackground: Color,
    val onBackgroundMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val starterPin: Color,
    val swatchFill: Color,
    val swatchAccent: Color,
    val modalBg: Color,
    val modalOnBg: Color,
    val modalBorder: Color,
    val haloColor: Color,
)

object OrbitPalettes {
    val White = OrbitPalette(
        id = AppThemeId.WHITE,
        isLightBg = true,
        background = PureWhite,
        surface = SoftPaper,
        surfaceElevated = PureWhite,
        outline = HairlineGrey,
        guideLine = SubtleGuide,
        wheelCore = ObsidianBlack,
        wheelText = PureWhite,
        onBackground = ObsidianBlack,
        onBackgroundMuted = SlateMuted,
        primary = ElectricOrange,
        onPrimary = PureWhite,
        primaryContainer = SoftOrangeTint,
        onPrimaryContainer = DeepOrange,
        secondary = HotPink,
        onSecondary = PureWhite,
        secondaryContainer = SoftPinkTint,
        onSecondaryContainer = DeepPink,
        starterPin = ObsidianBlack,
        swatchFill = PureWhite,
        swatchAccent = ElectricOrange,
        modalBg = ObsidianBlack,
        modalOnBg = PureWhite,
        modalBorder = HotPink,
        haloColor = SoftOrangeTint,
    )

    val Pink = OrbitPalette(
        id = AppThemeId.PINK,
        isLightBg = false,
        background = Color(0xFFFF2F87),
        surface = Color(0xFFD6196A),
        surfaceElevated = Color(0xFFFF4D99),
        outline = Color(0xFFFF79B2),
        guideLine = Color(0x55FFFFFF),
        wheelCore = Color(0xFF140710),
        wheelText = PureWhite,
        onBackground = PureWhite,
        onBackgroundMuted = Color(0xFFFFD6E8),
        primary = PureWhite,
        onPrimary = Color(0xFFC20E5C),
        primaryContainer = Color(0x38FFFFFF),
        onPrimaryContainer = PureWhite,
        secondary = Color(0xFFFFE14D),
        onSecondary = Color(0xFF1A1200),
        secondaryContainer = Color(0xFF47001F),
        onSecondaryContainer = Color(0xFFFFE14D),
        starterPin = Color(0xFF140710),
        swatchFill = Color(0xFFFF2F87),
        swatchAccent = Color(0xFFFFE14D),
        modalBg = Color(0xFF140710),
        modalOnBg = PureWhite,
        modalBorder = Color(0xFFFFE14D),
        haloColor = Color(0x55FFFFFF),
    )

    val Black = OrbitPalette(
        id = AppThemeId.BLACK,
        isLightBg = false,
        background = Color(0xFF0B0B10),
        surface = Color(0xFF181822),
        surfaceElevated = Color(0xFF222230),
        outline = Color(0xFF313142),
        guideLine = Color(0xFF262636),
        wheelCore = PureWhite,
        wheelText = Color(0xFF0B0B10),
        onBackground = PureWhite,
        onBackgroundMuted = Color(0xFFA0A0B2),
        primary = ElectricOrange,
        onPrimary = PureWhite,
        primaryContainer = Color(0x33FF6B1A),
        onPrimaryContainer = Color(0xFFFF9A62),
        secondary = HotPink,
        onSecondary = PureWhite,
        secondaryContainer = Color(0x33FF2E88),
        onSecondaryContainer = Color(0xFFFF7DB4),
        starterPin = PureWhite,
        swatchFill = Color(0xFF0B0B10),
        swatchAccent = HotPink,
        modalBg = Color(0xFF181822),
        modalOnBg = PureWhite,
        modalBorder = ElectricOrange,
        haloColor = Color(0x30FF2E88),
    )

    val Blue = OrbitPalette(
        id = AppThemeId.BLUE,
        isLightBg = false,
        background = Color(0xFF1462FF),
        surface = Color(0xFF0D49C4),
        surfaceElevated = Color(0xFF2F76FF),
        outline = Color(0xFF669BFF),
        guideLine = Color(0x55FFFFFF),
        wheelCore = Color(0xFF061638),
        wheelText = PureWhite,
        onBackground = PureWhite,
        onBackgroundMuted = Color(0xFFD6E6FF),
        primary = Color(0xFFFFDE3B),
        onPrimary = Color(0xFF061638),
        primaryContainer = Color(0x38FFFFFF),
        onPrimaryContainer = PureWhite,
        secondary = Color(0xFFFF4099),
        onSecondary = PureWhite,
        secondaryContainer = Color(0xFF061638),
        onSecondaryContainer = Color(0xFFFFDE3B),
        starterPin = Color(0xFF061638),
        swatchFill = Color(0xFF1462FF),
        swatchAccent = Color(0xFFFFDE3B),
        modalBg = Color(0xFF061638),
        modalOnBg = PureWhite,
        modalBorder = Color(0xFFFFDE3B),
        haloColor = Color(0x45FFFFFF),
    )

    val Yellow = OrbitPalette(
        id = AppThemeId.YELLOW,
        isLightBg = true,
        background = Color(0xFFFFD629),
        surface = Color(0xFFF0C100),
        surfaceElevated = Color(0xFFFFE266),
        outline = Color(0xFFD1A400),
        guideLine = Color(0x5516140A),
        wheelCore = Color(0xFF16140A),
        wheelText = Color(0xFFFFD629),
        onBackground = Color(0xFF16140A),
        onBackgroundMuted = Color(0xFF594900),
        primary = Color(0xFFFF4B14),
        onPrimary = PureWhite,
        primaryContainer = Color(0x3016140A),
        onPrimaryContainer = Color(0xFF16140A),
        secondary = Color(0xFFFF1A75),
        onSecondary = PureWhite,
        secondaryContainer = Color(0xFF16140A),
        onSecondaryContainer = Color(0xFFFFD629),
        starterPin = Color(0xFF16140A),
        swatchFill = Color(0xFFFFD629),
        swatchAccent = Color(0xFFFF4B14),
        modalBg = Color(0xFF16140A),
        modalOnBg = PureWhite,
        modalBorder = Color(0xFFFF4B14),
        haloColor = Color(0x55FFFFFF),
    )

    val Red = OrbitPalette(
        id = AppThemeId.RED,
        isLightBg = false,
        background = Color(0xFFE62436),
        surface = Color(0xFFBA1626),
        surfaceElevated = Color(0xFFF23F50),
        outline = Color(0xFFFF7582),
        guideLine = Color(0x55FFFFFF),
        wheelCore = Color(0xFF170507),
        wheelText = PureWhite,
        onBackground = PureWhite,
        onBackgroundMuted = Color(0xFFFFD6DA),
        primary = PureWhite,
        onPrimary = Color(0xFFAD101F),
        primaryContainer = Color(0x38FFFFFF),
        onPrimaryContainer = PureWhite,
        secondary = Color(0xFFFFD629),
        onSecondary = Color(0xFF170507),
        secondaryContainer = Color(0xFF420007),
        onSecondaryContainer = Color(0xFFFFD629),
        starterPin = Color(0xFF170507),
        swatchFill = Color(0xFFE62436),
        swatchAccent = Color(0xFFFFD629),
        modalBg = Color(0xFF170507),
        modalOnBg = PureWhite,
        modalBorder = Color(0xFFFFD629),
        haloColor = Color(0x45FFFFFF),
    )

    val all: List<OrbitPalette> = listOf(White, Pink, Black, Blue, Yellow, Red)

    fun forId(id: AppThemeId): OrbitPalette = when (id) {
        AppThemeId.WHITE -> White
        AppThemeId.PINK -> Pink
        AppThemeId.BLACK -> Black
        AppThemeId.BLUE -> Blue
        AppThemeId.YELLOW -> Yellow
        AppThemeId.RED -> Red
    }
}
