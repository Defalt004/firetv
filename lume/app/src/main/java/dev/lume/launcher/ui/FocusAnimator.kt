package dev.lume.launcher.ui

import android.animation.ValueAnimator
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.view.View
import android.widget.ImageView
import dev.lume.launcher.R

/**
 * Foco do cartão: cresce para 1,08 em 250 ms e volta em 150 ms (fechar é mais rápido que abrir).
 * Acende a borda e o reflexo de vidro e clareia a arte; a sombra fica na cor do app.
 *
 * Desempenho (medido na TV): nada de `alpha` no cartão inteiro nem película por cima — os dois
 * pintam o cartão de novo a cada quadro e levaram a 51% de quadros atrasados. O escurecimento dos
 * cartões fora de foco é um filtro de cor na própria imagem, e as camadas extras (borda, reflexo)
 * ficam com alpha 0 fora do foco, o que faz o Android pular o desenho delas.
 */
object FocusAnimator {

    /** Brilho da arte fora de foco. */
    const val DIM = 0.74f

    fun onFocus(card: View, images: List<ImageView>, overlays: List<View>, focused: Boolean, color: Int) {
        val scale = if (focused) Motion.FOCUS_SCALE else 1f
        val z = if (focused) card.resources.displayMetrics.density * 12f else 0f
        val overlayAlpha = if (focused) 1f else 0f
        card.outlineSpotShadowColor = color
        card.outlineAmbientShadowColor = color
        card.animate().cancel()
        overlays.forEach { it.animate().cancel() }
        (card.getTag(R.id.card) as? ValueAnimator)?.cancel()
        if (!Motion.enabled()) {
            card.scaleX = scale; card.scaleY = scale; card.translationZ = z
            overlays.forEach { it.alpha = overlayAlpha }
            setBrightness(images, if (focused) 1f else DIM)
            return
        }
        val duration = if (focused) Motion.FOCUS_IN else Motion.FOCUS_OUT
        card.animate().scaleX(scale).scaleY(scale).translationZ(z)
            .setDuration(duration).setInterpolator(Motion.SMOOTH_OUT).start()
        overlays.forEach {
            it.animate().alpha(overlayAlpha).setDuration(duration).setInterpolator(Motion.SMOOTH_OUT).start()
        }
        val from = currentBrightness(images)
        val to = if (focused) 1f else DIM
        card.setTag(R.id.card, ValueAnimator.ofFloat(from, to).apply {
            this.duration = duration
            interpolator = Motion.SMOOTH_OUT
            addUpdateListener { setBrightness(images, it.animatedValue as Float) }
            start()
        })
    }

    fun setBrightness(images: List<ImageView>, value: Float) {
        val filter = if (value >= 0.999f) null else ColorMatrixColorFilter(
            ColorMatrix().apply { setScale(value, value, value, 1f) },
        )
        images.forEach {
            it.colorFilter = filter
            it.setTag(R.id.banner, value)
        }
    }

    private fun currentBrightness(images: List<ImageView>): Float =
        images.firstOrNull()?.getTag(R.id.banner) as? Float ?: DIM
}
