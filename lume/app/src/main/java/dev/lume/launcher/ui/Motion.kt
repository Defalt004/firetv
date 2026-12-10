package dev.lume.launcher.ui

import android.animation.ValueAnimator
import android.view.animation.PathInterpolator

/** Tokens de movimento do Lume (transitions-dev). */
object Motion {
    /** `smooth-out`: padrão de superfícies. */
    val SMOOTH_OUT = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    const val FOCUS_IN = 250L
    const val FOCUS_OUT = 150L
    const val COLOR = 400L
    const val INTRO_LINE = 350L
    const val FADE = 250L
    const val STAGGER = 40L
    const val PANEL_IN = 250L
    const val PANEL_OUT = 150L

    const val FOCUS_SCALE = 1.08f

    /** Falso quando a escala de animação do sistema está em 0 (animações desligadas). */
    fun enabled(): Boolean = ValueAnimator.areAnimatorsEnabled()
}
