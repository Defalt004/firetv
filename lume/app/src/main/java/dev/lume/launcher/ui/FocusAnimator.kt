package dev.lume.launcher.ui

import android.view.View

/**
 * Foco do cartão: cresce para 1,08 em 250 ms e volta em 150 ms (fechar é mais rápido que abrir).
 * Acende a borda de vidro (`glow`) e a sombra na cor do app.
 */
object FocusAnimator {

    fun onFocus(card: View, glow: View, focused: Boolean, color: Int) {
        val animate = Motion.enabled()
        val scale = if (focused) Motion.FOCUS_SCALE else 1f
        val z = if (focused) card.resources.displayMetrics.density * 12f else 0f
        card.outlineSpotShadowColor = color
        card.outlineAmbientShadowColor = color
        card.animate().cancel()
        glow.animate().cancel()
        if (!animate) {
            card.scaleX = scale; card.scaleY = scale; card.translationZ = z
            glow.alpha = if (focused) 1f else 0f
            return
        }
        val duration = if (focused) Motion.FOCUS_IN else Motion.FOCUS_OUT
        card.animate()
            .scaleX(scale).scaleY(scale).translationZ(z)
            .setDuration(duration)
            .setInterpolator(Motion.SMOOTH_OUT)
            .start()
        glow.animate()
            .alpha(if (focused) 1f else 0f)
            .setDuration(duration)
            .setInterpolator(Motion.SMOOTH_OUT)
            .start()
    }
}
