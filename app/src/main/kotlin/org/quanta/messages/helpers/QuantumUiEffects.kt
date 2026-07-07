package org.quanta.messages.helpers

import android.animation.ObjectAnimator
import android.view.View
import android.view.animation.OvershootInterpolator

object QuantumUiEffects {

    fun pulseSendButton(view: View) {
        view.animate().cancel()
        ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 1.12f, 1f).apply {
            duration = 280
            interpolator = OvershootInterpolator()
            start()
        }
        ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f, 1.12f, 1f).apply {
            duration = 280
            interpolator = OvershootInterpolator()
            start()
        }
    }
}
