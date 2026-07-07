package org.quanta.messages.helpers

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import kotlin.math.abs

class SwipeUpDetector(
    context: Context,
    private val onSwipeUp: () -> Unit,
) : GestureDetector.SimpleOnGestureListener() {

    private val detector = GestureDetector(context, this)

    fun onTouchEvent(event: MotionEvent): Boolean = detector.onTouchEvent(event)

    override fun onFling(
        e1: MotionEvent?,
        e2: MotionEvent,
        velocityX: Float,
        velocityY: Float,
    ): Boolean {
        if (e1 == null) return false
        val diffY = e2.y - e1.y
        val diffX = abs(e2.x - e1.x)
        if (diffY < -120 && diffX < 200 && abs(velocityY) > 200) {
            onSwipeUp()
            return true
        }
        return false
    }
}
