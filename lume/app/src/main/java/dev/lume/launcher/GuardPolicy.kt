package dev.lume.launcher

/**
 * Quando o Lume abre uma tela do sistema que mora no launcher da Amazon (Configurações, Wi-Fi),
 * o guarda do botão Home fica quieto por [QUIET_MS], para não reabrir o Lume por cima dela.
 */
class GuardPolicy {

    @Volatile private var quietUntil = 0L

    fun noteSystemScreenOpened(nowMs: Long) {
        quietUntil = nowMs + QUIET_MS
    }

    fun shouldOpenLume(nowMs: Long): Boolean = nowMs >= quietUntil

    companion object {
        const val QUIET_MS = 3_000L

        /** Compartilhado entre a HomeActivity e o HomeGuardService (mesmo processo). */
        val shared = GuardPolicy()
    }
}
