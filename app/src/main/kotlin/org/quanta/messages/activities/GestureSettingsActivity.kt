package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.RadioItem
import org.quanta.messages.R
import org.quanta.messages.databinding.ActivityGestureSettingsBinding
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.GESTURE_SHAKE_ACTION_COMPOSE
import org.quanta.messages.helpers.GESTURE_SHAKE_ACTION_SCROLL_TOP
import org.quanta.messages.helpers.GESTURE_SHAKE_ACTION_SEARCH
import org.quanta.messages.helpers.QuantaSettingsUi

class GestureSettingsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityGestureSettingsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.gestureScroll))
        setupMaterialScrollListener(binding.gestureScroll, binding.gestureAppbar)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.gestureAppbar, NavigationIcon.Arrow)
        QuantaSettingsUi.applySettingsChrome(this, binding.gestureHolder, binding.gestureAppbar)

        binding.gestureShakeCompose.isChecked = config.gestureShakeCompose
        binding.gestureSwipeUpSearch.isChecked = config.gestureSwipeUpSearch
        binding.gestureSwipeDownCompose.isChecked = config.gestureSwipeDownCompose
        binding.gestureDoubleTapScrollTop.isChecked = config.gestureDoubleTapScrollTop
        refreshShakeAction()

        binding.gestureShakeCompose.setOnCheckedChangeListener { _, checked ->
            config.gestureShakeCompose = checked
            refreshShakeAction()
        }
        binding.gestureSwipeUpSearch.setOnCheckedChangeListener { _, checked ->
            config.gestureSwipeUpSearch = checked
        }
        binding.gestureSwipeDownCompose.setOnCheckedChangeListener { _, checked ->
            config.gestureSwipeDownCompose = checked
        }
        binding.gestureDoubleTapScrollTop.setOnCheckedChangeListener { _, checked ->
            config.gestureDoubleTapScrollTop = checked
        }
        binding.gestureShakeAction.setOnClickListener { pickShakeAction() }
    }

    private fun refreshShakeAction() {
        binding.gestureShakeAction.isEnabled = config.gestureShakeCompose
        binding.gestureShakeAction.alpha = if (config.gestureShakeCompose) 1f else 0.4f
        val label = when (config.gestureShakeAction) {
            GESTURE_SHAKE_ACTION_SEARCH -> getString(R.string.gesture_action_search)
            GESTURE_SHAKE_ACTION_SCROLL_TOP -> getString(R.string.gesture_action_scroll_top)
            else -> getString(R.string.gesture_action_compose)
        }
        binding.gestureShakeAction.text = getString(R.string.gesture_shake_action_label, label)
    }

    private fun pickShakeAction() {
        val items = arrayListOf(
            RadioItem(0, getString(R.string.gesture_action_compose), GESTURE_SHAKE_ACTION_COMPOSE),
            RadioItem(1, getString(R.string.gesture_action_search), GESTURE_SHAKE_ACTION_SEARCH),
            RadioItem(2, getString(R.string.gesture_action_scroll_top), GESTURE_SHAKE_ACTION_SCROLL_TOP),
        )
        val checked = items.find { it.value == config.gestureShakeAction }?.id ?: 0
        RadioGroupDialog(this, items, checked) { selected ->
            config.gestureShakeAction = selected as String
            refreshShakeAction()
        }
    }
}
