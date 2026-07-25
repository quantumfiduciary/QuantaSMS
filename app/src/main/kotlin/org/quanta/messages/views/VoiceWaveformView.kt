package org.quanta.messages.views

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.adjustAlpha
import kotlin.math.max

class VoiceWaveformView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val playedPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barRect = RectF()
    private var amplitudes = IntArray(0)
    private var progress = 0f
    private var onSeekListener: ((Float) -> Unit)? = null

    init {
        val primary = context.getProperPrimaryColor()
        val text = context.getProperTextColor()
        playedPaint.color = primary
        barPaint.color = text.adjustAlpha(0.35f)
    }

    fun setAmplitudes(values: IntArray) {
        amplitudes = values
        invalidate()
    }

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        invalidate()
    }

    fun setColors(foreground: Int) {
        playedPaint.color = foreground
        barPaint.color = foreground.adjustAlpha(0.35f)
        invalidate()
    }

    fun setOnSeekListener(listener: ((Float) -> Unit)?) {
        onSeekListener = listener
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (amplitudes.isEmpty()) return

        val barCount = amplitudes.size
        val gap = max(2f, width * 0.015f)
        val totalGap = gap * (barCount - 1)
        val barWidth = max(2f, (width - totalGap) / barCount)
        val centerY = height / 2f
        val maxBarHeight = height * 0.85f
        val playedBars = (progress * barCount).toInt()

        for (i in amplitudes.indices) {
            val normalized = amplitudes[i] / 255f
            val barHeight = max(4f, normalized * maxBarHeight)
            val left = i * (barWidth + gap)
            val top = centerY - barHeight / 2f
            barRect.set(left, top, left + barWidth, top + barHeight)
            canvas.drawRoundRect(barRect, barWidth / 2f, barWidth / 2f, if (i <= playedBars) playedPaint else barPaint)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (amplitudes.isEmpty() || width == 0) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val seek = (event.x / width).coerceIn(0f, 1f)
                progress = seek
                invalidate()
                onSeekListener?.invoke(seek)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
