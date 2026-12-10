package dev.lume.launcher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * O Android desliga o serviço de acessibilidade de um app quando ele é atualizado ou parado à força.
 * Sem o serviço, o botão Home volta para a tela da Amazon. Com a permissão WRITE_SECURE_SETTINGS
 * (concedida uma vez por ADB: `pm grant dev.lume.launcher android.permission.WRITE_SECURE_SETTINGS`),
 * o Lume religa o próprio serviço ao abrir, ao ligar a TV e depois de atualizado.
 */
object GuardSetup {

    private const val COMPONENT = "dev.lume.launcher/dev.lume.launcher.HomeGuardService"

    fun ensureEnabled(context: Context) {
        if (context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        val resolver = context.contentResolver
        runCatching {
            val current = Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            val services = current?.split(':')?.filter { it.isNotBlank() && it != "null" }.orEmpty()
            if (COMPONENT !in services) {
                Settings.Secure.putString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    (services + COMPONENT).joinToString(":"),
                )
            }
            if (Settings.Secure.getInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) != 1) {
                Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            }
        }
    }
}

/** TV ligada ou Lume atualizado: religa o serviço do botão Home. */
class GuardBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        GuardSetup.ensureEnabled(context)
    }
}
