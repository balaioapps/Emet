package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.EmetAppTheme

private val EmetNocturnalColorScheme = darkColorScheme(
    primary = AmberGoldPrimary,
    onPrimary = OnAmberGold,
    primaryContainer = AmberGoldContainer,
    onPrimaryContainer = OnAmberGoldContainer,
    secondary = SereneTealSecondary,
    onSecondary = OnSereneTeal,
    secondaryContainer = SereneTealContainer,
    onSecondaryContainer = OnSereneTealContainer,
    tertiary = SoftAmethystTertiary,
    onTertiary = OnSoftAmethyst,
    tertiaryContainer = SoftAmethystContainer,
    onTertiaryContainer = OnSoftAmethystContainer,
    background = ObsidianBg,
    onBackground = WarmIvoryText,
    surface = NightSlateSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = DeepCardSurface,
    onSurfaceVariant = SoftMistText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = NightSlateSurface,
    surfaceContainer = DeepCardSurface,
    surfaceContainerHigh = ElevatedPanelSurface,
    surfaceContainerHighest = HighestPanelSurface,
    outline = MutedDivider,
    outlineVariant = MutedDivider,
    error = SoftCrimsonError,
    onError = OnSoftCrimson,
    errorContainer = SoftCrimsonContainer,
    onErrorContainer = OnSoftCrimsonContainer
)

private val EmetAmoledColorScheme = darkColorScheme(
    primary = AmoledAmberPrimary,
    onPrimary = OnAmberGold,
    primaryContainer = AmberGoldContainer,
    onPrimaryContainer = OnAmberGoldContainer,
    secondary = SereneTealSecondary,
    onSecondary = OnSereneTeal,
    secondaryContainer = SereneTealContainer,
    onSecondaryContainer = OnSereneTealContainer,
    tertiary = SoftAmethystTertiary,
    onTertiary = OnSoftAmethyst,
    tertiaryContainer = SoftAmethystContainer,
    onTertiaryContainer = OnSoftAmethystContainer,
    background = AmoledBg,
    onBackground = AmoledIvoryText,
    surface = AmoledSurface,
    onSurface = AmoledIvoryText,
    surfaceVariant = AmoledCardSurface,
    onSurfaceVariant = AmoledSoftMistText,
    surfaceContainerLowest = AmoledBg,
    surfaceContainerLow = AmoledSurface,
    surfaceContainer = AmoledCardSurface,
    surfaceContainerHigh = AmoledElevatedSurface,
    surfaceContainerHighest = AmoledHighestSurface,
    outline = AmoledDivider,
    outlineVariant = AmoledDivider,
    error = SoftCrimsonError,
    onError = OnSoftCrimson,
    errorContainer = SoftCrimsonContainer,
    onErrorContainer = OnSoftCrimsonContainer
)

private val EmetSepiaColorScheme = lightColorScheme(
    primary = SepiaBronzePrimary,
    onPrimary = OnSepiaBronze,
    primaryContainer = SepiaBronzeContainer,
    onPrimaryContainer = OnSepiaBronzeContainer,
    secondary = SepiaSageSecondary,
    onSecondary = OnSepiaSage,
    secondaryContainer = SepiaSageContainer,
    onSecondaryContainer = OnSepiaSageContainer,
    tertiary = SepiaPlumTertiary,
    onTertiary = OnSepiaPlum,
    tertiaryContainer = SepiaPlumContainer,
    onTertiaryContainer = OnSepiaPlumContainer,
    background = SepiaBg,
    onBackground = SepiaInkText,
    surface = SepiaSurface,
    onSurface = SepiaInkText,
    surfaceVariant = SepiaCardSurface,
    onSurfaceVariant = SepiaMutedText,
    surfaceContainerLowest = SepiaBg,
    surfaceContainerLow = SepiaSurface,
    surfaceContainer = SepiaCardSurface,
    surfaceContainerHigh = SepiaElevatedSurface,
    surfaceContainerHighest = SepiaHighestSurface,
    outline = SepiaDivider,
    outlineVariant = SepiaDivider,
    error = SepiaCrimsonError,
    onError = OnSepiaCrimson,
    errorContainer = SepiaCrimsonContainer,
    onErrorContainer = OnSepiaCrimsonContainer
)

private val EmetPaperLightColorScheme = lightColorScheme(
    primary = PaperNavyPrimary,
    onPrimary = OnPaperNavy,
    primaryContainer = PaperNavyContainer,
    onPrimaryContainer = OnPaperNavyContainer,
    secondary = PaperOliveSecondary,
    onSecondary = OnPaperOlive,
    secondaryContainer = PaperOliveContainer,
    onSecondaryContainer = OnPaperOliveContainer,
    tertiary = PaperPlumTertiary,
    onTertiary = OnPaperPlum,
    tertiaryContainer = PaperPlumContainer,
    onTertiaryContainer = OnPaperPlumContainer,
    background = PaperBg,
    onBackground = PaperInkText,
    surface = PaperSurface,
    onSurface = PaperInkText,
    surfaceVariant = PaperCardSurface,
    onSurfaceVariant = PaperMutedText,
    surfaceContainerLowest = PaperBg,
    surfaceContainerLow = PaperSurface,
    surfaceContainer = PaperCardSurface,
    surfaceContainerHigh = PaperElevatedSurface,
    surfaceContainerHighest = PaperHighestSurface,
    outline = PaperDivider,
    outlineVariant = PaperDivider,
    error = SepiaCrimsonError,
    onError = OnSepiaCrimson,
    errorContainer = SepiaCrimsonContainer,
    onErrorContainer = OnSepiaCrimsonContainer
)

private val EmetForestNightColorScheme = darkColorScheme(
    primary = ForestGoldPrimary,
    onPrimary = OnForestGold,
    primaryContainer = ForestGoldContainer,
    onPrimaryContainer = OnForestGoldContainer,
    secondary = ForestMintSecondary,
    onSecondary = OnForestMint,
    secondaryContainer = ForestMintContainer,
    onSecondaryContainer = OnForestMintContainer,
    tertiary = ForestAmberTertiary,
    onTertiary = OnForestAmber,
    tertiaryContainer = ForestAmberContainer,
    onTertiaryContainer = OnForestAmberContainer,
    background = ForestBg,
    onBackground = ForestIvoryText,
    surface = ForestSurface,
    onSurface = ForestIvoryText,
    surfaceVariant = ForestCardSurface,
    onSurfaceVariant = ForestMistText,
    surfaceContainerLowest = ForestBg,
    surfaceContainerLow = ForestSurface,
    surfaceContainer = ForestCardSurface,
    surfaceContainerHigh = ForestElevatedSurface,
    surfaceContainerHighest = ForestHighestSurface,
    outline = ForestDivider,
    outlineVariant = ForestDivider,
    error = SoftCrimsonError,
    onError = OnSoftCrimson,
    errorContainer = SoftCrimsonContainer,
    onErrorContainer = OnSoftCrimsonContainer
)

private val EmetSapphireColorScheme = darkColorScheme(
    primary = SapphireSkyPrimary,
    onPrimary = OnSapphireSky,
    primaryContainer = SapphireSkyContainer,
    onPrimaryContainer = OnSapphireSkyContainer,
    secondary = SapphireGoldSecondary,
    onSecondary = OnSapphireGold,
    secondaryContainer = SapphireGoldContainer,
    onSecondaryContainer = OnSapphireGoldContainer,
    tertiary = SapphireLavenderTertiary,
    onTertiary = OnSapphireLavender,
    tertiaryContainer = SapphireLavenderContainer,
    onTertiaryContainer = OnSapphireLavenderContainer,
    background = SapphireBg,
    onBackground = SapphireIceText,
    surface = SapphireSurface,
    onSurface = SapphireIceText,
    surfaceVariant = SapphireCardSurface,
    onSurfaceVariant = SapphireMistText,
    surfaceContainerLowest = SapphireBg,
    surfaceContainerLow = SapphireSurface,
    surfaceContainer = SapphireCardSurface,
    surfaceContainerHigh = SapphireElevatedSurface,
    surfaceContainerHighest = SapphireHighestSurface,
    outline = SapphireDivider,
    outlineVariant = SapphireDivider,
    error = SoftCrimsonError,
    onError = OnSoftCrimson,
    errorContainer = SoftCrimsonContainer,
    onErrorContainer = OnSoftCrimsonContainer
)

private val EmetBurgundyColorScheme = darkColorScheme(
    primary = BurgundyGoldPrimary,
    onPrimary = OnBurgundyGold,
    primaryContainer = BurgundyGoldContainer,
    onPrimaryContainer = OnBurgundyGoldContainer,
    secondary = BurgundyRoseSecondary,
    onSecondary = OnBurgundyRose,
    secondaryContainer = BurgundyRoseContainer,
    onSecondaryContainer = OnBurgundyRoseContainer,
    tertiary = BurgundyTealTertiary,
    onTertiary = OnBurgundyTeal,
    tertiaryContainer = BurgundyTealContainer,
    onTertiaryContainer = OnBurgundyTealContainer,
    background = BurgundyBg,
    onBackground = BurgundyCreamText,
    surface = BurgundySurface,
    onSurface = BurgundyCreamText,
    surfaceVariant = BurgundyCardSurface,
    onSurfaceVariant = BurgundyMistText,
    surfaceContainerLowest = BurgundyBg,
    surfaceContainerLow = BurgundySurface,
    surfaceContainer = BurgundyCardSurface,
    surfaceContainerHigh = BurgundyElevatedSurface,
    surfaceContainerHighest = BurgundyHighestSurface,
    outline = BurgundyDivider,
    outlineVariant = BurgundyDivider,
    error = SoftCrimsonError,
    onError = OnSoftCrimson,
    errorContainer = SoftCrimsonContainer,
    onErrorContainer = OnSoftCrimsonContainer
)

private val EmetShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EmetTheme(
    appTheme: EmetAppTheme = EmetAppTheme.NOCTURNAL,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appTheme) {
        EmetAppTheme.NOCTURNAL -> EmetNocturnalColorScheme
        EmetAppTheme.AMOLED -> EmetAmoledColorScheme
        EmetAppTheme.SEPIA -> EmetSepiaColorScheme
        EmetAppTheme.PAPER_LIGHT -> EmetPaperLightColorScheme
        EmetAppTheme.FOREST_NIGHT -> EmetForestNightColorScheme
        EmetAppTheme.MIDNIGHT_SAPPHIRE -> EmetSapphireColorScheme
        EmetAppTheme.CLASSIC_BURGUNDY -> EmetBurgundyColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = EmetTypography,
        shapes = EmetShapes,
        content = content
    )
}
