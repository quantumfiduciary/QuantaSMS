package org.quanta.messages.activities

import android.os.Bundle
import android.widget.ArrayAdapter
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.RadioItem
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityComposeSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.QuantaSettingsUi
import org.quanta.messages.helpers.COMPOSE_MODE_COMPACT
import org.quanta.messages.helpers.COMPOSE_MODE_EXPANDED
import org.quanta.messages.helpers.QuickTemplateStore

class ComposeSettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityComposeSettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.composeSettingsScroll))
        setupMaterialScrollListener(binding.composeSettingsScroll, binding.composeSettingsAppbar)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.composeSettingsAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.composeSettingsHolder, binding.composeSettingsAppbar)
        binding.composeToolbarSwitch.isChecked = config.composeToolbarEnabled
        binding.composeToolbarSwitch.setOnCheckedChangeListener { _, v -> config.composeToolbarEnabled = v }
        setupKeyboardMode()
        setupTemplates()
    }

    private fun setupKeyboardMode() {
        val label = if (config.composeKeyboardMode == COMPOSE_MODE_COMPACT) {
            getString(R.string.keyboard_compact)
        } else {
            getString(R.string.keyboard_expanded)
        }
        binding.composeKeyboardMode.text = "${getString(R.string.keyboard_mode)}: $label"
        binding.composeKeyboardMode.setOnClickListener {
            val items = arrayListOf(
                RadioItem(0, getString(R.string.keyboard_compact), COMPOSE_MODE_COMPACT),
                RadioItem(1, getString(R.string.keyboard_expanded), COMPOSE_MODE_EXPANDED),
            )
            val checkedId = if (config.composeKeyboardMode == COMPOSE_MODE_COMPACT) 0 else 1
            RadioGroupDialog(this, items, checkedId) { selected ->
                config.composeKeyboardMode = selected as String
                setupKeyboardMode()
            }
        }
    }

    private fun setupTemplates() {
        val templates = QuickTemplateStore.getTemplates(this)
        binding.composeTemplatesList.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, templates)
        binding.composeAddTemplate.setOnClickListener {
            val text = binding.composeTemplateInput.text.toString().trim()
            if (text.isNotEmpty()) {
                QuickTemplateStore.addTemplate(this, text)
                binding.composeTemplateInput.setText("")
                setupTemplates()
                toast(R.string.add_template)
            }
        }
    }
}
