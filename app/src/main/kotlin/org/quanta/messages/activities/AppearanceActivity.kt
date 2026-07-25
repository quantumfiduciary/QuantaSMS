package org.quanta.messages.activities

import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.RadioItem
import org.quanta.messages.BuildConfig
import org.quanta.messages.R
import org.quanta.messages.adapters.ThemePresetAdapter
import org.quanta.messages.databinding.ActivityAppearanceBinding
import org.quanta.messages.extensions.config
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import org.quanta.messages.ui.theme.BubbleStyle
import org.quanta.messages.ui.theme.ThemePreset
import org.quanta.messages.helpers.QuantaSettingsUi
import org.quanta.messages.ui.theme.QuantaThemeBridge
import org.quanta.messages.ui.theme.ToolbarStyle

class AppearanceActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityAppearanceBinding::inflate)
    private var pickingChatBackground = false

    private val pickBackground =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: Exception) {
            }
            if (pickingChatBackground) {
                config.chatBackgroundUri = uri.toString()
            } else {
                config.appBackgroundUri = uri.toString()
            }
            refreshBackgroundLabels()
            recreate()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)

        setupEdgeToEdge(padBottomSystem = listOf(binding.appearanceNestedScrollview))
        setupMaterialScrollListener(
            scrollingView = binding.appearanceNestedScrollview,
            topAppBar = binding.appearanceAppbar
        )
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.appearanceAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.appearanceHolder, binding.appearanceAppbar)
        setupThemeList()
        setupBubbleStyle()
        setupAmoledSwitch()
        setupCustomColors()
        setupToolbarStyle()
        setupBackgroundPickers()
        setupBackgroundDim()
    }

    private fun setupThemeList() {
        // The preview rows need the full width to stay legible; the legacy chips fit two per row.
        binding.appearanceThemeList.layoutManager = if (BuildConfig.DEBUG) {
            LinearLayoutManager(this)
        } else {
            GridLayoutManager(this, 2)
        }
        binding.appearanceThemeList.adapter = ThemePresetAdapter(this) { preset ->
            QuantaThemeBridge.apply(this)
            toast(getString(R.string.theme_applied, getString(preset.displayNameRes)))
            recreate()
        }
    }

    private fun setupBubbleStyle() {
        val style = BubbleStyle.fromId(config.bubbleStyle)
        binding.appearanceBubbleStyle.text = when (style) {
            BubbleStyle.ROUNDED -> getString(R.string.bubble_rounded)
            BubbleStyle.SQUARE -> getString(R.string.bubble_square)
            BubbleStyle.MINIMAL -> getString(R.string.bubble_minimal)
        }
        binding.appearanceBubbleStyle.setOnClickListener {
            val items = arrayListOf(
                RadioItem(0, getString(R.string.bubble_rounded), BubbleStyle.ROUNDED.id),
                RadioItem(1, getString(R.string.bubble_square), BubbleStyle.SQUARE.id),
                RadioItem(2, getString(R.string.bubble_minimal), BubbleStyle.MINIMAL.id),
            )
            val checkedId = items.find { it.value == config.bubbleStyle }?.id ?: 0
            RadioGroupDialog(this, items, checkedId) { selected ->
                config.bubbleStyle = selected as String
                setupBubbleStyle()
                recreate()
            }
        }
    }

    private fun setupAmoledSwitch() {
        binding.appearanceAmoledSwitch.isChecked = config.useAmoledBlack
        binding.appearanceAmoledSwitch.setOnCheckedChangeListener { _, checked ->
            config.useAmoledBlack = checked
            recreate()
        }
    }

    private fun setupCustomColors() {
        binding.appearanceCustomColors.setTextColor(getProperTextColor())
        binding.appearanceCustomColors.setOnClickListener {
            config.themePreset = ThemePreset.CUSTOM.id
            toast(R.string.custom_colors_hint)
        }
    }

    private fun setupToolbarStyle() {
        val style = ToolbarStyle.fromId(config.toolbarStyle)
        binding.appearanceToolbarStyle.text = when (style) {
            ToolbarStyle.MATCH_THEME -> getString(R.string.toolbar_match_theme)
            ToolbarStyle.SOLID_PRIMARY -> getString(R.string.toolbar_solid_primary)
            ToolbarStyle.TRANSPARENT -> getString(R.string.toolbar_transparent)
            ToolbarStyle.SURFACE -> getString(R.string.toolbar_surface)
        }
        binding.appearanceToolbarStyle.setOnClickListener {
            val items = arrayListOf(
                RadioItem(0, getString(R.string.toolbar_match_theme), ToolbarStyle.MATCH_THEME.id),
                RadioItem(1, getString(R.string.toolbar_solid_primary), ToolbarStyle.SOLID_PRIMARY.id),
                RadioItem(2, getString(R.string.toolbar_transparent), ToolbarStyle.TRANSPARENT.id),
                RadioItem(3, getString(R.string.toolbar_surface), ToolbarStyle.SURFACE.id),
            )
            val checked = items.find { it.value == config.toolbarStyle }?.id ?: 0
            RadioGroupDialog(this, items, checked) { selected ->
                config.toolbarStyle = selected as String
                setupToolbarStyle()
                recreate()
            }
        }
    }

    private fun setupBackgroundPickers() {
        refreshBackgroundLabels()
        binding.appearanceAppBackground.setOnClickListener {
            pickingChatBackground = false
            pickBackground.launch(arrayOf("image/*"))
        }
        binding.appearanceChatBackground.setOnClickListener {
            pickingChatBackground = true
            pickBackground.launch(arrayOf("image/*"))
        }
        binding.appearanceClearAppBackground.setOnClickListener {
            config.appBackgroundUri = ""
            refreshBackgroundLabels()
            recreate()
        }
        binding.appearanceClearChatBackground.setOnClickListener {
            config.chatBackgroundUri = ""
            refreshBackgroundLabels()
            recreate()
        }
    }

    private fun refreshBackgroundLabels() {
        binding.appearanceAppBackground.text = if (config.appBackgroundUri.isBlank()) {
            getString(R.string.app_background_none)
        } else {
            getString(R.string.app_background_set)
        }
        binding.appearanceChatBackground.text = if (config.chatBackgroundUri.isBlank()) {
            getString(R.string.chat_background_none)
        } else {
            getString(R.string.chat_background_set)
        }
        binding.appearanceClearAppBackground.isEnabled = config.appBackgroundUri.isNotBlank()
        binding.appearanceClearChatBackground.isEnabled = config.chatBackgroundUri.isNotBlank()
    }

    private fun setupBackgroundDim() {
        val dim = config.backgroundDim
        binding.appearanceBackgroundDim.text =
            getString(R.string.background_dim_label, (dim * 100).toInt())
        binding.appearanceBackgroundDim.setOnClickListener {
            val items = arrayListOf(
                RadioItem(0, "0%", 0f),
                RadioItem(1, "20%", 0.2f),
                RadioItem(2, "35%", 0.35f),
                RadioItem(3, "50%", 0.5f),
                RadioItem(4, "65%", 0.65f),
            )
            val checked = items.minByOrNull { kotlin.math.abs((it.value as Float) - dim) }?.id ?: 2
            RadioGroupDialog(this, items, checked) { selected ->
                config.backgroundDim = selected as Float
                setupBackgroundDim()
                recreate()
            }
        }
    }
}
