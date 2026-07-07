package org.quanta.messages.ui.theme

import android.content.Context
import android.graphics.Color
import androidx.core.graphics.toColorInt
import org.quanta.messages.R
import org.quanta.messages.extensions.config

object ThemeManager {

    fun getTokens(context: Context): QuantaThemeTokens {
        val preset = ThemePreset.fromId(context.config.themePreset)
        return when (preset) {
            ThemePreset.VOID -> voidTokens(context)
            ThemePreset.LIGHT -> lightTokens()
            ThemePreset.STANDARD -> standardTokens(context)
            ThemePreset.FUTURISTIC -> futuristicTokens(context)
            ThemePreset.ANCIENT -> ancientTokens(context)
            ThemePreset.CODE -> codeTokens(context)
            ThemePreset.CUSTOM -> customTokens(context)
        }
    }

    fun applyBubbleStyle(tokens: QuantaThemeTokens, style: BubbleStyle): QuantaThemeTokens {
        return when (style) {
            BubbleStyle.ROUNDED -> tokens.copy(bubbleCornerRadiusDp = 16f)
            BubbleStyle.SQUARE -> tokens.copy(bubbleCornerRadiusDp = 4f)
            BubbleStyle.MINIMAL -> tokens.copy(bubbleCornerRadiusDp = 2f, useShadows = false)
        }
    }

    private fun voidTokens(context: Context): QuantaThemeTokens {
        val amoled = context.config.useAmoledBlack
        return QuantaThemeTokens(
            backgroundColor = if (amoled) android.graphics.Color.BLACK else "#0A0A0F".toColorInt(),
            surfaceColor = "#14141F".toColorInt(),
            primaryColor = "#8B5CF6".toColorInt(),
            textColor = android.graphics.Color.WHITE,
            secondaryTextColor = "#A1A1B5".toColorInt(),
            sentBubbleColor = "#2D1B69".toColorInt(),
            receivedBubbleColor = "#1A1A28".toColorInt(),
            sentBubbleTextColor = android.graphics.Color.WHITE,
            receivedBubbleTextColor = "#E8E8F0".toColorInt(),
            dividerColor = "#2A2A3A".toColorInt(),
            navBarColor = if (amoled) android.graphics.Color.BLACK else "#0A0A0F".toColorInt(),
            useGlow = true,
            bubbleCornerRadiusDp = 18f,
            useAmoledBlack = amoled,
        )
    }

    private fun standardTokens(context: Context): QuantaThemeTokens {
        val isDark = context.config.isUsingSystemDarkTheme()
        return if (isDark) {
            QuantaThemeTokens(
                backgroundColor = "#121212".toColorInt(),
                surfaceColor = "#1E1E1E".toColorInt(),
                primaryColor = "#BB86FC".toColorInt(),
                textColor = Color.WHITE,
                secondaryTextColor = "#B0B0B0".toColorInt(),
                sentBubbleColor = "#3700B3".toColorInt(),
                receivedBubbleColor = "#2C2C2C".toColorInt(),
                sentBubbleTextColor = Color.WHITE,
                receivedBubbleTextColor = Color.WHITE,
                dividerColor = "#333333".toColorInt(),
                navBarColor = "#1E1E1E".toColorInt(),
            )
        } else {
            QuantaThemeTokens(
                backgroundColor = "#FAFAFA".toColorInt(),
                surfaceColor = Color.WHITE,
                primaryColor = "#6200EE".toColorInt(),
                textColor = "#1C1B1F".toColorInt(),
                secondaryTextColor = "#49454F".toColorInt(),
                sentBubbleColor = "#E8DEF8".toColorInt(),
                receivedBubbleColor = "#F3EDF7".toColorInt(),
                sentBubbleTextColor = "#1C1B1F".toColorInt(),
                receivedBubbleTextColor = "#1C1B1F".toColorInt(),
                dividerColor = "#E0E0E0".toColorInt(),
                navBarColor = Color.WHITE,
            )
        }
    }

    private fun lightTokens(): QuantaThemeTokens {
        return QuantaThemeTokens(
            backgroundColor = "#F6F7FB".toColorInt(),
            surfaceColor = Color.WHITE,
            primaryColor = "#4F46E5".toColorInt(),
            textColor = "#12131A".toColorInt(),
            secondaryTextColor = "#5B5E6B".toColorInt(),
            sentBubbleColor = "#4F46E5".toColorInt(),
            receivedBubbleColor = "#ECEDF3".toColorInt(),
            sentBubbleTextColor = Color.WHITE,
            receivedBubbleTextColor = "#12131A".toColorInt(),
            dividerColor = "#E1E3EC".toColorInt(),
            navBarColor = Color.WHITE,
            useGlow = false,
            useShadows = true,
            bubbleCornerRadiusDp = 18f,
        )
    }

    private fun futuristicTokens(context: Context): QuantaThemeTokens {
        return QuantaThemeTokens(
            backgroundColor = "#0A0E17".toColorInt(),
            surfaceColor = "#141B2D".toColorInt(),
            primaryColor = "#00E5FF".toColorInt(),
            textColor = "#E0F7FA".toColorInt(),
            secondaryTextColor = "#80DEEA".toColorInt(),
            sentBubbleColor = "#1A237E".toColorInt(),
            receivedBubbleColor = "#1C2333".toColorInt(),
            sentBubbleTextColor = "#E0F7FA".toColorInt(),
            receivedBubbleTextColor = "#B2EBF2".toColorInt(),
            dividerColor = "#263238".toColorInt(),
            navBarColor = "#0D1117".toColorInt(),
            useGlow = true,
            bubbleCornerRadiusDp = 20f,
        )
    }

    private fun ancientTokens(context: Context): QuantaThemeTokens {
        return QuantaThemeTokens(
            backgroundColor = "#F4E8D0".toColorInt(),
            surfaceColor = "#EDE0C8".toColorInt(),
            primaryColor = "#5D4037".toColorInt(),
            textColor = "#3E2723".toColorInt(),
            secondaryTextColor = "#6D4C41".toColorInt(),
            sentBubbleColor = "#D7CCC8".toColorInt(),
            receivedBubbleColor = "#EFEBE9".toColorInt(),
            sentBubbleTextColor = "#3E2723".toColorInt(),
            receivedBubbleTextColor = "#4E342E".toColorInt(),
            dividerColor = "#BCAAA4".toColorInt(),
            navBarColor = "#EDE0C8".toColorInt(),
            bubbleCornerRadiusDp = 8f,
            headingFontRes = R.font.literata_regular,
            bodyFontRes = R.font.literata_regular,
        )
    }

    private fun codeTokens(context: Context): QuantaThemeTokens {
        return QuantaThemeTokens(
            backgroundColor = "#0D0D0D".toColorInt(),
            surfaceColor = "#141414".toColorInt(),
            primaryColor = "#00FF41".toColorInt(),
            textColor = "#00FF41".toColorInt(),
            secondaryTextColor = "#FFB000".toColorInt(),
            sentBubbleColor = "#1A2E1A".toColorInt(),
            receivedBubbleColor = "#1A1A1A".toColorInt(),
            sentBubbleTextColor = "#00FF41".toColorInt(),
            receivedBubbleTextColor = "#FFB000".toColorInt(),
            dividerColor = "#2A2A2A".toColorInt(),
            navBarColor = "#0D0D0D".toColorInt(),
            useGlow = false,
            useShadows = false,
            bubbleCornerRadiusDp = 4f,
            bodyFontRes = R.font.jetbrains_mono,
            headingFontRes = R.font.jetbrains_mono,
            useAmoledBlack = true,
        )
    }

    private fun customTokens(context: Context): QuantaThemeTokens {
        val base = standardTokens(context)
        val cfg = context.config
        return base.copy(
            primaryColor = cfg.quantaCustomPrimaryColor ?: base.primaryColor,
            backgroundColor = cfg.quantaCustomBackgroundColor ?: base.backgroundColor,
            sentBubbleColor = cfg.customSentBubbleColor ?: base.sentBubbleColor,
            receivedBubbleColor = cfg.customReceivedBubbleColor ?: base.receivedBubbleColor,
        )
    }
}
