package org.quanta.messages.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.graphics.ColorUtils
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.views.MyAppBarLayout
import org.fossify.commons.views.MySearchMenu
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.extensions.config

object QuantaThemeBridge {

    fun apply(context: Context) {
        val config = context.config
        val tokens = tokensFor(context)
        if (BuildConfig.DEBUG) {
            // While the commons "system theme" flag is on, getProperTextColor() and friends read
            // Material You resources and ignore the values written below, so a light preset ends up
            // drawing white text on a white conversation list.
            config.isSystemThemeEnabled = false
        }
        config.primaryColor = tokens.primaryColor
        config.backgroundColor = tokens.backgroundColor
        config.textColor = tokens.textColor
        config.accentColor = tokens.primaryColor
    }

    fun tokensFor(context: Context): QuantaThemeTokens {
        val style = BubbleStyle.fromId(context.config.bubbleStyle)
        return ThemeManager.applyBubbleStyle(ThemeManager.getTokens(context), style)
    }

    fun toolbarColor(context: Context): Int {
        val tokens = tokensFor(context)
        return when (ToolbarStyle.fromId(context.config.toolbarStyle)) {
            ToolbarStyle.SOLID_PRIMARY -> tokens.primaryColor
            ToolbarStyle.TRANSPARENT -> Color.TRANSPARENT
            ToolbarStyle.SURFACE -> tokens.surfaceColor
            ToolbarStyle.MATCH_THEME -> tokens.navBarColor
        }
    }

    fun applyTopToolbar(context: Context, appBar: MyAppBarLayout?) {
        val toolbar = appBar?.toolbar ?: return
        val color = toolbarColor(context)
        val style = ToolbarStyle.fromId(context.config.toolbarStyle)
        val contrast = if (style == ToolbarStyle.TRANSPARENT) {
            tokensFor(context).textColor
        } else {
            color.getContrastColor()
        }
        appBar.setBackgroundColor(color)
        toolbar.setBackgroundColor(color)
        toolbar.setTitleTextColor(contrast)
        toolbar.navigationIcon?.applyColorFilter(contrast)
        toolbar.collapseIcon = context.resources.getColoredDrawableWithColor(
            org.fossify.commons.R.drawable.ic_arrow_left_vector,
            contrast,
        )
        toolbar.overflowIcon = context.resources.getColoredDrawableWithColor(
            org.fossify.commons.R.drawable.ic_three_dots_vector,
            contrast,
        )
        val menu = toolbar.menu
        for (i in 0 until menu.size()) {
            try {
                menu.getItem(i).icon?.setTint(contrast)
            } catch (_: Exception) {
            }
        }
    }

    fun applyMainSearchMenu(context: Context, searchMenu: MySearchMenu) {
        val tokens = tokensFor(context)
        // Strip behind the pill blends with the inbox background so the search bar "floats".
        val stripColor = tokens.backgroundColor
        // The rounded pill is a single, consistent elevated surface.
        val pillColor = elevatedSurface(tokens)
        val contrast = pillColor.getContrastColor()
        val hintColor = ColorUtils.setAlphaComponent(contrast, 150)
        val menuBinding = searchMenu.binding

        searchMenu.setBackgroundColor(stripColor)

        // Tint the rounded pill background to one solid color (mutate so we don't affect other views).
        menuBinding.toolbarContainer.background?.mutate()?.let { bg ->
            bg.setTint(pillColor)
        }

        // The overflow (three-dots) toolbar lives INSIDE the pill; keep it transparent so it
        // blends with the pill instead of showing a mismatched colored box.
        menuBinding.topToolbar.setBackgroundColor(Color.TRANSPARENT)

        menuBinding.topToolbarSearchIcon.applyColorFilter(contrast)
        menuBinding.topToolbarSearch.setTextColor(contrast)
        menuBinding.topToolbarSearch.setHintTextColor(hintColor)
        menuBinding.topToolbar.overflowIcon = context.resources.getColoredDrawableWithColor(
            org.fossify.commons.R.drawable.ic_three_dots_vector,
            contrast,
        )
        val menu = menuBinding.topToolbar.menu
        for (i in 0 until menu.size()) {
            try {
                menu.getItem(i).icon?.setTint(contrast)
            } catch (_: Exception) {
            }
        }
    }

    /** Background for the chat compose bar and other bottom chrome. */
    fun bottomBarColor(context: Context): Int {
        val tokens = tokensFor(context)
        return when (ToolbarStyle.fromId(context.config.toolbarStyle)) {
            ToolbarStyle.SOLID_PRIMARY -> tokens.primaryColor
            ToolbarStyle.TRANSPARENT -> tokens.backgroundColor
            ToolbarStyle.SURFACE -> tokens.surfaceColor
            ToolbarStyle.MATCH_THEME -> tokens.navBarColor
        }
    }

    /** The rounded input pill, lifted slightly off the compose bar / page behind it. */
    fun composeFieldColor(context: Context): Int {
        val tokens = tokensFor(context)
        val bar = bottomBarColor(context)
        val page = tokens.backgroundColor
        // Quantum Daylight (and similar) paints both the page and the bottom bar near-white, so a
        // faint tint disappears. Push the pill darker against light pages so My Notes / chat chrome
        // stays visible.
        if (ColorUtils.calculateLuminance(bar) > 0.85
            && ColorUtils.calculateLuminance(page) > 0.85
        ) {
            return ColorUtils.blendARGB(tokens.surfaceColor, Color.BLACK, 0.12f)
        }
        val blendTarget = if (ColorUtils.calculateLuminance(bar) > 0.5) Color.BLACK else Color.WHITE
        return ColorUtils.blendARGB(bar, blendTarget, 0.08f)
    }

    /**
     * Tints a compose/input pill (chat, My Notes, etc.) so it stays visible on light presets
     * instead of blending into a near-white background with only a faint grey stroke.
     */
    fun applyComposeField(
        context: Context,
        field: View,
        editText: android.widget.TextView? = null,
        icons: List<android.widget.ImageView> = emptyList(),
        labeledButtons: List<android.widget.TextView> = emptyList(),
    ) {
        if (!BuildConfig.DEBUG) {
            return
        }
        val fieldColor = composeFieldColor(context)
        val contrast = fieldColor.getContrastColor()
        field.background?.mutate()?.setTint(fieldColor)
        editText?.setTextColor(contrast)
        editText?.setHintTextColor(ColorUtils.setAlphaComponent(contrast, 140))
        icons.forEach { it.applyColorFilter(contrast) }
        labeledButtons.forEach { button ->
            button.setTextColor(contrast)
            button.compoundDrawables.forEach { drawable ->
                drawable?.applyColorFilter(contrast)
            }
        }
    }

    private fun elevatedSurface(tokens: QuantaThemeTokens): Int {
        // Blend the surface slightly toward the primary/foreground for a subtle, cohesive pill.
        val isLightBg = ColorUtils.calculateLuminance(tokens.backgroundColor) > 0.5
        val blendTarget = if (isLightBg) Color.BLACK else Color.WHITE
        return ColorUtils.blendARGB(tokens.surfaceColor, blendTarget, 0.04f)
    }

    fun applyBottomNav(context: Context, bottomNav: BottomNavigationView?) {
        bottomNav ?: return
        val tokens = tokensFor(context)
        val color = toolbarColor(context)
        val style = ToolbarStyle.fromId(context.config.toolbarStyle)
        bottomNav.setBackgroundColor(color)
        val itemColor = if (style == ToolbarStyle.TRANSPARENT) tokens.textColor else color.getContrastColor()
        bottomNav.itemIconTintList = android.content.res.ColorStateList.valueOf(itemColor)
        bottomNav.itemTextColor = android.content.res.ColorStateList.valueOf(itemColor)
    }

    /** Applies a preset-aware surface to transient UI such as bottom sheets. */
    fun applyPopupSurface(context: Context, root: ViewGroup, tintIcons: Boolean = true) {
        if (!BuildConfig.DEBUG) {
            return
        }
        val tokens = tokensFor(context)
        root.setBackgroundColor(tokens.surfaceColor)
        context.updateTextColors(root)
        if (tintIcons) {
            tintDescendantIcons(root, tokens.textColor)
        }
        org.quanta.messages.helpers.QuantaSettingsUi.tintThemedCards(context, root)
    }

    private fun tintDescendantIcons(view: View, color: Int) {
        if (view is ImageView) {
            view.applyColorFilter(color)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                tintDescendantIcons(view.getChildAt(i), color)
            }
        }
    }

    fun applyBackground(context: Context, target: View, chat: Boolean = false) {
        val uriString = if (chat) context.config.chatBackgroundUri else context.config.appBackgroundUri
        val tokens = tokensFor(context)
        val baseColor = tokens.backgroundColor
        if (uriString.isBlank()) {
            target.background = ColorDrawable(baseColor)
            return
        }
        val overlayAlpha = ((context.config.backgroundDim * 255).toInt()).coerceIn(0, 220)
        val bitmap = runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
                BitmapFactory.decodeStream(input)
            }
        }.getOrNull()
        if (bitmap == null) {
            target.background = ColorDrawable(baseColor)
            return
        }
        val layers = arrayOf<Drawable>(
            BitmapDrawable(context.resources, bitmap),
            ColorDrawable(ColorUtils.setAlphaComponent(Color.BLACK, overlayAlpha)),
        )
        target.background = LayerDrawable(layers)
    }

    fun bubbleBackground(context: Context, sent: Boolean): GradientDrawable {
        val tokens = tokensFor(context)
        val color = if (sent) tokens.sentBubbleColor else tokens.receivedBubbleColor
        val radiusPx = tokens.bubbleCornerRadiusDp * context.resources.displayMetrics.density
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(color)
            if (tokens.useGlow) {
                val strokePx = (1.5f * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
                val strokeColor = if (sent) {
                    tokens.primaryColor
                } else {
                    ColorUtils.setAlphaComponent(tokens.primaryColor, 100)
                }
                setStroke(strokePx, strokeColor)
            }
        }
    }

    fun bubbleTextColor(context: Context, sent: Boolean): Int {
        val tokens = tokensFor(context)
        return if (sent) tokens.sentBubbleTextColor else tokens.receivedBubbleTextColor
    }
}
