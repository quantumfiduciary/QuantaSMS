package org.quanta.messages.ui.theme

import androidx.annotation.FontRes
import org.quanta.messages.R

enum class ThemePreset(val id: String, val displayNameRes: Int) {
    VOID("void", R.string.theme_void),
    LIGHT("light", R.string.theme_light),
    STANDARD("standard", R.string.theme_standard),
    FUTURISTIC("futuristic", R.string.theme_futuristic),
    ANCIENT("ancient", R.string.theme_ancient),
    CODE("code", R.string.theme_code),
    CUSTOM("custom", R.string.theme_custom);

    companion object {
        val visiblePresets: List<ThemePreset> = listOf(VOID, LIGHT, STANDARD, FUTURISTIC, ANCIENT, CODE)

        fun fromId(id: String): ThemePreset =
            entries.find { it.id == id } ?: VOID
    }
}

enum class BubbleStyle(val id: String) {
    ROUNDED("rounded"),
    SQUARE("square"),
    MINIMAL("minimal");

    companion object {
        fun fromId(id: String): BubbleStyle =
            entries.find { it.id == id } ?: ROUNDED
    }
}

data class QuantaThemeTokens(
    val backgroundColor: Int,
    val surfaceColor: Int,
    val primaryColor: Int,
    val textColor: Int,
    val secondaryTextColor: Int,
    val sentBubbleColor: Int,
    val receivedBubbleColor: Int,
    val sentBubbleTextColor: Int,
    val receivedBubbleTextColor: Int,
    val dividerColor: Int,
    val navBarColor: Int,
    val useGlow: Boolean = false,
    val useShadows: Boolean = true,
    val bubbleCornerRadiusDp: Float = 16f,
    @FontRes val bodyFontRes: Int? = null,
    @FontRes val headingFontRes: Int? = null,
    val useAmoledBlack: Boolean = false,
)
