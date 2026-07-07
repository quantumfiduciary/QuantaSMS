package org.quanta.messages.helpers

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import kotlin.math.abs

/**
 * Handles the inbox list touch gestures in one place: fling up, fling down, and double tap.
 * Each callback is optional so callers can wire up only the gestures the user has enabled.
 */
class InboxGestureDetector(
    context: Context,
    private val onSwipeUp: (() -> Unit)? = null,
    private val onSwipeDown: (() -> Unit)? = null,
    private val onDoubleTap: (() -> Unit)? = null,
) : GestureDetector.SimpleOnGestureListener() {

    private val detector = GestureDetector(context, this)

    fun onTouchEvent(event: MotionEvent): Boolean = detector.onTouchEvent(event)

    override fun onDoubleTap(e: MotionEvent): Boolean {
        onDoubleTap?.let {
            it()
            return true
        }
        return false
    }

    override fun onFling(
        e1: MotionEvent?,
        e2: MotionEvent,
        velocityX: Float,
        velocityY: Float,
    ): Boolean {
        if (e1 == null) return false
        val diffY = e2.y - e1.y
        val diffX = abs(e2.x - e1.x)
        if (diffX >= 200 || abs(velocityY) <= 200) return false
        if (diffY < -120 && onSwipeUp != null) {
            onSwipeUp.invoke()
            return true
        }
        if (diffY > 120 && onSwipeDown != null) {
            onSwipeDown.invoke()
            return true
        }
        return false
    }
}
