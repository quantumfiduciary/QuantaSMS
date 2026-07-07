package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.quanta.messages.databinding.ActivityGestureSettingsBinding
import org.quanta.messages.extensions.config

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
        updateTextColors(binding.gestureHolder)
        binding.gestureShakeCompose.isChecked = config.gestureShakeCompose
        binding.gestureSwipeUpSearch.isChecked = config.gestureSwipeUpSearch
        binding.gestureShakeCompose.setOnCheckedChangeListener { _, checked ->
            config.gestureShakeCompose = checked
        }
        binding.gestureSwipeUpSearch.setOnCheckedChangeListener { _, checked ->
            config.gestureSwipeUpSearch = checked
        }
    }
}
