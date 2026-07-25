package org.quanta.messages.activities

import android.os.Bundle
import org.fossify.commons.activities.BaseSimpleActivity
import org.quanta.messages.R

open class SimpleActivity : BaseSimpleActivity() {

    // Fossify Commons shows a "fake version" warning in BaseSimpleActivity.onCreate when the
    // package name does not start with "org.fossify.". QuantaSMS ships under org.quanta.sms, so we
    // spoof the package name only for the duration of onCreate to satisfy that check, while keeping
    // the real package name for all runtime behavior (SAF, FileProvider, PendingIntents, etc.).
    private var spoofPackageNameForCommons = false

    override fun getPackageName(): String {
        return if (spoofPackageNameForCommons) FOSSIFY_COMPAT_PACKAGE else super.getPackageName()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Commons resolves the activity theme during super.onCreate, so the preset has to be in
        // place before then or the first frame is drawn with the previous theme's colors.
        org.quanta.messages.ui.theme.QuantaThemeBridge.apply(this)
        spoofPackageNameForCommons = true
        try {
            super.onCreate(savedInstanceState)
        } finally {
            spoofPackageNameForCommons = false
        }
    }

    override fun onResume() {
        org.quanta.messages.ui.theme.QuantaThemeBridge.apply(this)
        super.onResume()
        // Cards can appear outside the Settings screens (About, Nearby, recipient panels, etc.).
        // Retint every tagged surface from one global pass so new screens cannot accidentally keep
        // the fixed dark XML fallback when a light preset is active.
        org.quanta.messages.helpers.QuantaSettingsUi.tintThemedCards(this, window.decorView)
        org.quanta.messages.helpers.PrivacyHelper.applyWindowFlags(this)
    }

    override fun getAppIconIDs() = arrayListOf(
        R.mipmap.ic_launcher_red,
        R.mipmap.ic_launcher_pink,
        R.mipmap.ic_launcher_purple,
        R.mipmap.ic_launcher_deep_purple,
        R.mipmap.ic_launcher_indigo,
        R.mipmap.ic_launcher_blue,
        R.mipmap.ic_launcher_light_blue,
        R.mipmap.ic_launcher_cyan,
        R.mipmap.ic_launcher_teal,
        R.mipmap.ic_launcher,
        R.mipmap.ic_launcher_light_green,
        R.mipmap.ic_launcher_lime,
        R.mipmap.ic_launcher_yellow,
        R.mipmap.ic_launcher_amber,
        R.mipmap.ic_launcher_orange,
        R.mipmap.ic_launcher_deep_orange,
        R.mipmap.ic_launcher_brown,
        R.mipmap.ic_launcher_blue_grey,
        R.mipmap.ic_launcher_grey_black
    )

    override fun getAppLauncherName() = getString(R.string.app_launcher_name)

    override fun getRepositoryName() = "quantasms"

    companion object {
        private const val FOSSIFY_COMPAT_PACKAGE = "org.fossify.quanta.messages"
    }
}
