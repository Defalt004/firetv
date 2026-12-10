package dev.lume.launcher.ui

import android.view.View

/**
 * "A TV acende": uma linha de luz se abre até a tela cheia (350 ms) e some, o relógio aparece
 * (250 ms) e as fileiras entram com 40 ms de escalonamento. Sem animação do sistema: tudo aparece direto.
 */
object IntroSequence {

    fun play(line: View, clock: View, rows: List<View>, onEnd: () -> Unit) {
        if (!Motion.enabled()) {
            line.visibility = View.GONE
            clock.alpha = 1f
            rows.forEach { it.alpha = 1f; it.translationY = 0f }
            onEnd()
            return
        }
        val lift = line.resources.displayMetrics.density * 16f
        clock.alpha = 0f
        rows.forEach { it.alpha = 0f; it.translationY = lift }
        line.visibility = View.VISIBLE
        line.alpha = 1f
        line.post {
            val h = line.height.coerceAtLeast(1)
            line.pivotY = h / 2f
            line.scaleY = 2f / h
            line.animate()
                .scaleY(1f)
                .setDuration(Motion.INTRO_LINE)
                .setInterpolator(Motion.SMOOTH_OUT)
                .withEndAction {
                    line.animate().alpha(0f).setDuration(Motion.FADE)
                        .withEndAction { line.visibility = View.GONE }.start()
                    clock.animate().alpha(1f).setDuration(Motion.FADE)
                        .setInterpolator(Motion.SMOOTH_OUT).start()
                    rows.forEachIndexed { i, row ->
                        row.animate().alpha(1f).translationY(0f)
                            .setStartDelay(i * Motion.STAGGER)
                            .setDuration(Motion.FADE)
                            .setInterpolator(Motion.SMOOTH_OUT)
                            .apply { if (i == rows.lastIndex) withEndAction(onEnd) }
                            .start()
                    }
                }
                .start()
        }
    }
}
