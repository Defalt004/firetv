package dev.lume.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

/**
 * O Fire OS 8 não deixa trocar a tela inicial padrão, nem desativar a da Amazon (pacote protegido),
 * e trata o botão Home antes do filtro de teclas de acessibilidade (testado no controle: nenhuma
 * tecla Home chega a `onKeyEvent`). Resta reagir à tela da Amazon assim que ela aparece e abrir o
 * Lume por cima, na hora — sem espera, para ela ficar o mínimo possível visível.
 *
 * As Configurações do Lume abrem direto (`MainSettingsActivity`), sem passar pela home da Amazon.
 * Quando o menu rápido do Fire TV (segurar Home) aparece, o guarda fica quieto alguns segundos para
 * não cobrir as telas que ele abre. Não lê conteúdo de nenhuma tela.
 */
class HomeGuardService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val now = SystemClock.uptimeMillis()
        when (event.packageName) {
            QUICK_SETTINGS -> GuardPolicy.shared.noteSystemScreenOpened(now)
            AMAZON_LAUNCHER -> if (event.className?.toString() == AMAZON_HOME &&
                GuardPolicy.shared.shouldOpenLume(now)
            ) {
                startActivity(
                    Intent(this, HomeActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION),
                )
            }
        }
    }

    override fun onInterrupt() = Unit

    companion object {
        private const val AMAZON_LAUNCHER = "com.amazon.tv.launcher"
        private const val AMAZON_HOME = "com.amazon.tv.launcher.ui.HomeActivity_vNext"
        private const val QUICK_SETTINGS = "com.amazon.tv.quicksettings.ui"
    }
}
