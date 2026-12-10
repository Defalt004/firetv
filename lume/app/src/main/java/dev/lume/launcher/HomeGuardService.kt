package dev.lume.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

/**
 * O Fire OS 8 não deixa trocar a tela inicial padrão. Este serviço observa só o pacote
 * `com.amazon.tv.launcher` e, quando a home da Amazon (`HomeActivity_vNext`) aparece
 * (botão Home do controle), abre o Lume por cima. Não lê conteúdo de nenhuma tela.
 *
 * As Configurações do Fire OS passam pela `HomeActivity_vNext` de passagem e logo abrem outra
 * tela do mesmo pacote (`MainSettingsActivity`). Por isso o serviço espera [SETTLE_MS]: se outra
 * tela da Amazon aparecer nesse intervalo, não faz nada.
 */
class HomeGuardService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val openLume = Runnable {
        if (!GuardPolicy.shared.shouldOpenLume(android.os.SystemClock.uptimeMillis())) return@Runnable
        startActivity(
            Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (event.packageName != AMAZON_LAUNCHER) return
        handler.removeCallbacks(openLume)
        if (event.className?.toString() == AMAZON_HOME) handler.postDelayed(openLume, SETTLE_MS)
    }

    override fun onInterrupt() = handler.removeCallbacks(openLume)

    override fun onDestroy() {
        handler.removeCallbacks(openLume)
        super.onDestroy()
    }

    companion object {
        private const val AMAZON_LAUNCHER = "com.amazon.tv.launcher"
        private const val AMAZON_HOME = "com.amazon.tv.launcher.ui.HomeActivity_vNext"
        private const val SETTLE_MS = 350L
    }
}
