package org.quanta.messages.adapters

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.activities.SimpleActivity
import org.quanta.messages.databinding.ItemThemePresetBinding
import org.quanta.messages.databinding.ItemThemePresetRichBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.ui.theme.BubbleStyle
import org.quanta.messages.ui.theme.QuantaThemeBridge
import org.quanta.messages.ui.theme.QuantaThemeTokens
import org.quanta.messages.ui.theme.ThemeManager
import org.quanta.messages.ui.theme.ThemePreset

class ThemePresetAdapter(
    private val activity: SimpleActivity,
    private val onPresetSelected: (ThemePreset) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val presets = ThemePreset.visiblePresets
    private var selectedId = activity.config.themePreset

    override fun getItemCount() = presets.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = activity.layoutInflater
        return if (BuildConfig.DEBUG) {
            PreviewViewHolder(ItemThemePresetRichBinding.inflate(inflater, parent, false))
        } else {
            LegacyViewHolder(ItemThemePresetBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val preset = presets[position]
        when (holder) {
            is PreviewViewHolder -> holder.bind(preset)
            is LegacyViewHolder -> holder.bind(preset)
        }
    }

    private fun select(preset: ThemePreset) {
        selectedId = preset.id
        activity.config.themePreset = preset.id
        QuantaThemeBridge.apply(activity)
        notifyDataSetChanged()
        onPresetSelected(preset)
    }

    /** Resolves a preset's colours without leaving it applied to the app. */
    private fun tokensFor(preset: ThemePreset): QuantaThemeTokens {
        val savedPreset = activity.config.themePreset
        activity.config.themePreset = preset.id
        val tokens = ThemeManager.applyBubbleStyle(
            ThemeManager.getTokens(activity),
            BubbleStyle.fromId(activity.config.bubbleStyle),
        )
        activity.config.themePreset = savedPreset
        return tokens
    }

    private fun swatch(color: Int, cornerRadiusDp: Float) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = cornerRadiusDp * activity.resources.displayMetrics.density
        setColor(color)
    }

    private fun dpToPx(dp: Int) = (dp * activity.resources.displayMetrics.density).toInt()

    inner class PreviewViewHolder(private val binding: ItemThemePresetRichBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(preset: ThemePreset) {
            val tokens = tokensFor(preset)
            val isSelected = preset.id == selectedId
            val textColor = activity.getProperTextColor()
            val accentColor = activity.getProperPrimaryColor()

            binding.themePresetName.text = activity.getString(preset.displayNameRes)
            binding.themePresetName.setTextColor(textColor)
            binding.themePresetDescription.text = activity.getString(descriptionFor(preset))
            binding.themePresetDescription.setTextColor(
                ColorUtils.setAlphaComponent(textColor, 170)
            )

            binding.themePresetPreview.background = swatch(tokens.backgroundColor, 10f)
            binding.themePresetAccent.background = swatch(tokens.primaryColor, 2f)
            binding.themePresetBubbleReceived.background = swatch(tokens.receivedBubbleColor, 4f)
            binding.themePresetBubbleSent.background = swatch(tokens.sentBubbleColor, 4f)

            binding.themePresetRadio.setColors(
                textColor,
                accentColor,
                activity.getProperBackgroundColor()
            )
            binding.themePresetRadio.isChecked = isSelected

            binding.themePresetCard.apply {
                setCardBackgroundColor(QuantaThemeBridge.tokensFor(activity).surfaceColor)
                strokeWidth = dpToPx(if (isSelected) 2 else 1)
                strokeColor = if (isSelected) {
                    accentColor
                } else {
                    ColorUtils.setAlphaComponent(textColor, 40)
                }
                setOnClickListener { select(preset) }
            }
        }

        private fun descriptionFor(preset: ThemePreset) = when (preset) {
            ThemePreset.VOID -> R.string.theme_desc_void
            ThemePreset.LIGHT -> R.string.theme_desc_light
            ThemePreset.STANDARD -> R.string.theme_desc_standard
            ThemePreset.FUTURISTIC -> R.string.theme_desc_futuristic
            ThemePreset.ANCIENT -> R.string.theme_desc_ancient
            ThemePreset.CODE -> R.string.theme_desc_code
            ThemePreset.CUSTOM -> R.string.theme_desc_custom
        }
    }

    inner class LegacyViewHolder(private val binding: ItemThemePresetBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(preset: ThemePreset) {
            binding.themePresetName.text = activity.getString(preset.displayNameRes)
            binding.themePresetCheck.visibility =
                if (preset.id == selectedId) View.VISIBLE else View.GONE

            val tokens = tokensFor(preset)
            binding.themePresetPreview.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(tokens.primaryColor)
            }
            binding.themePresetName.setTextColor(activity.getProperTextColor())
            binding.root.setOnClickListener { select(preset) }
        }
    }
}
