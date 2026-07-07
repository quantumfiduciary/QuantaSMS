package org.quanta.messages.adapters

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.onGlobalLayout
import org.quanta.messages.R
import org.quanta.messages.activities.SimpleActivity
import org.quanta.messages.databinding.ItemThemePresetBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.ui.theme.BubbleStyle
import org.quanta.messages.ui.theme.ThemeManager
import org.quanta.messages.ui.theme.ThemePreset

class ThemePresetAdapter(
    private val activity: SimpleActivity,
    private val onPresetSelected: (ThemePreset) -> Unit,
) : RecyclerView.Adapter<ThemePresetAdapter.ViewHolder>() {

    private val presets = ThemePreset.visiblePresets
    private var selectedId = activity.config.themePreset

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemThemePresetBinding.inflate(activity.layoutInflater, parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(presets[position])
    }

    override fun getItemCount() = presets.size

    inner class ViewHolder(private val binding: ItemThemePresetBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(preset: ThemePreset) {
            binding.themePresetName.text = activity.getString(preset.displayNameRes)
            binding.themePresetCheck.visibility =
                if (preset.id == selectedId) View.VISIBLE else View.GONE

            val savedPreset = activity.config.themePreset
            activity.config.themePreset = preset.id
            val tokens = ThemeManager.applyBubbleStyle(
                ThemeManager.getTokens(activity),
                BubbleStyle.fromId(activity.config.bubbleStyle)
            )
            activity.config.themePreset = savedPreset

            val preview = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(tokens.primaryColor)
            }
            binding.themePresetPreview.background = preview
            binding.themePresetName.setTextColor(activity.getProperTextColor())

            binding.root.setOnClickListener {
                selectedId = preset.id
                activity.config.themePreset = preset.id
                org.quanta.messages.ui.theme.QuantaThemeBridge.apply(activity)
                notifyDataSetChanged()
                onPresetSelected(preset)
            }
        }
    }
}
