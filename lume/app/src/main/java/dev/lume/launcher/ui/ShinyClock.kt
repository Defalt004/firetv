package dev.lume.launcher.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Shader
import android.util.AttributeSet
import android.widget.TextClock
import androidx.core.content.ContextCompat
import dev.lume.launcher.R

/**
 * Relógio com reflexo que atravessa os números. Portado do React Bits (TextAnimations/ShinyText,
 * MIT + Commons Clause): cor base âmbar, brilho marfim, passagem de 2 s (speed = 2), repetida a cada 6 s.
 */
class ShinyClock @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : TextClock(context, attrs) {

    private val base = ContextCompat.getColor(context, R.color.lume_amber)
    private val shine = ContextCompat.getColor(context, R.color.lume_ivory)
    private val matrix = Matrix()
    private var gradient: LinearGradient? = null
    private var pos = -1f
    private var animator: ValueAnimator? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val band = w * 0.35f
        gradient = LinearGradient(
            -band / 2, 0f, band / 2, 0f,
            intArrayOf(base, shine, base), floatArrayOf(0.15f, 0.5f, 0.85f), Shader.TileMode.CLAMP,
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!Motion.enabled()) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2000L
            startDelay = 1200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = Motion.SMOOTH_OUT
            addUpdateListener {
                // Só os primeiros 2 s de cada ciclo de 6 s têm brilho; o resto fica parado (sem redesenho).
                pos = it.animatedValue as Float
                invalidate()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationRepeat(animation: android.animation.Animator) {
                    animation.pause()
                    pos = -1f; invalidate()
                    postDelayed({ if (isAttachedToWindow) animation.resume() }, 4000L)
                }
            })
            start()
        }
    }

    /** Só anima com o relógio na tela: com outro app aberto, o animador ficava gastando ~7% de CPU. */
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        val a = animator ?: return
        if (isVisible) {
            if (a.isPaused) a.resume()
        } else {
            a.pause()
            pos = -1f
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val g = gradient
        if (g == null || pos < 0f) {
            paint.shader = null
        } else {
            val band = width * 0.35f
            matrix.reset()
            matrix.postTranslate(-band + (width + 2 * band) * pos, 0f)
            g.setLocalMatrix(matrix)
            paint.shader = g
        }
        super.onDraw(canvas)
    }
}
