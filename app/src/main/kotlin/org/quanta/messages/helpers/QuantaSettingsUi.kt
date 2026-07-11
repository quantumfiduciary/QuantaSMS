package org.quanta.messages.helpers

import android.view.ViewGroup
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.views.MyAppBarLayout
import org.quanta.messages.activities.SimpleActivity
import org.quanta.messages.ui.theme.QuantaThemeBridge

object QuantaSettingsUi {

    fun applySettingsChrome(activity: SimpleActivity, holder: ViewGroup, appBar: MyAppBarLayout) {
        QuantaThemeBridge.applyTopToolbar(activity, appBar)
        holder.setBackgroundColor(activity.getProperBackgroundColor())
        activity.updateTextColors(holder)
    }
}
