package org.quanta.messages.helpers

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.views.MyAppBarLayout
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.activities.SimpleActivity
import org.quanta.messages.ui.theme.QuantaThemeBridge

object QuantaSettingsUi {

    fun applySettingsChrome(activity: SimpleActivity, holder: ViewGroup, appBar: MyAppBarLayout) {
        QuantaThemeBridge.applyTopToolbar(activity, appBar)
        holder.setBackgroundColor(activity.getProperBackgroundColor())
        activity.updateTextColors(holder)
        tintThemedCards(activity, holder)
    }

    /**
     * The "bento" settings cards ship with a fixed dark fill, so on light presets they render as
     * dark boxes with dark (theme) text on top. Retint every tagged card/row to the active theme's
     * surface color so the containers track the theme the same way the text does.
     */
    fun tintThemedCards(context: Context, root: View) {
        if (!BuildConfig.DEBUG) {
            return
        }
        val tokens = QuantaThemeBridge.tokensFor(context)
        val strokePx = context.resources.displayMetrics.density.toInt().coerceAtLeast(1)
        val cardTag = context.getString(R.string.quanta_themed_card_tag)
        val accentTag = context.getString(R.string.quanta_themed_accent_tag)
        val legacyAccent = context.getColor(R.color.quanta_accent)
        tintRecursive(
            view = root,
            cardTag = cardTag,
            accentTag = accentTag,
            surface = tokens.surfaceColor,
            stroke = tokens.dividerColor,
            accent = tokens.primaryColor,
            legacyAccent = legacyAccent,
            strokePx = strokePx,
        )
    }

    private fun tintRecursive(
        view: View,
        cardTag: String,
        accentTag: String,
        surface: Int,
        stroke: Int,
        accent: Int,
        legacyAccent: Int,
        strokePx: Int,
    ) {
        if (view.tag == cardTag) {
            tintCardBackground(view, surface, stroke, strokePx)
        }
        if (view.tag == accentTag) {
            when (view) {
                is ImageView -> view.applyColorFilter(accent)
                is TextView -> {
                    view.setTextColor(accent)
                    view.compoundDrawables.forEach { it?.applyColorFilter(accent) }
                }
            }
        }
        // Existing settings/help XML uses a fixed quanta_accent tint. Preserve the author's intent
        // while replacing that legacy color with the selected preset's actual primary token.
        when (view) {
            is ImageView -> {
                if (view.imageTintList?.defaultColor == legacyAccent) {
                    view.imageTintList = android.content.res.ColorStateList.valueOf(accent)
                }
            }

            is TextView -> {
                if (view.compoundDrawableTintList?.defaultColor == legacyAccent) {
                    view.compoundDrawableTintList =
                        android.content.res.ColorStateList.valueOf(accent)
                }
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                tintRecursive(
                    view.getChildAt(i),
                    cardTag,
                    accentTag,
                    surface,
                    stroke,
                    accent,
                    legacyAccent,
                    strokePx,
                )
            }
        }
    }

    private fun tintCardBackground(view: View, surface: Int, stroke: Int, strokePx: Int) {
        val background = view.background?.mutate() ?: return
        when (background) {
            is GradientDrawable -> {
                background.setColor(surface)
                background.setStroke(strokePx, stroke)
            }

            is RippleDrawable -> {
                for (i in 0 until background.numberOfLayers) {
                    if (background.getId(i) == android.R.id.mask) {
                        continue
                    }
                    val layer = background.getDrawable(i)
                    if (layer is GradientDrawable) {
                        layer.setColor(surface)
                        layer.setStroke(strokePx, stroke)
                    }
                }
            }

            else -> return
        }
        view.background = background
    }
}
