package com.thayllon.jarvis

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

data class SkillDescription(val id: String, val description: String, val needsConfirmation: Boolean)

class SkillRegistry {
    val skills = listOf(
        SkillDescription("open_app", "Abrir um aplicativo instalado por nome conhecido", true),
        SkillDescription("read_screen", "Ler texto exposto pela interface de acessibilidade", false),
        SkillDescription("web_search", "Abrir uma pesquisa no navegador", true),
        SkillDescription("choose_file", "Solicitar ao usuário a seleção de um arquivo", true),
        SkillDescription("device_settings", "Abrir uma seção permitida das configurações do Android", true)
    )

    fun openKnownApp(context: Context, app: String): Boolean {
        val packageName = when (app.lowercase().trim()) {
            "youtube" -> "com.google.android.youtube"
            "whatsapp" -> "com.whatsapp"
            "chrome", "navegador" -> "com.android.chrome"
            "configurações", "configuracoes" -> null
            else -> return false
        }
        val intent = if (packageName == null) Intent(Settings.ACTION_SETTINGS)
            else context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    fun openInstalledAppByLabel(context: Context, requestedName: String): Boolean {
        val name = requestedName.trim()
        if (name.isBlank() || name.length > 80) return false
        val manager = context.packageManager
        val matches = manager.getInstalledApplications(0).filter { info ->
            val label = info.loadLabel(manager).toString()
            label.equals(name, ignoreCase = true) && manager.getLaunchIntentForPackage(info.packageName) != null
        }
        if (matches.size != 1) return false
        val launch = manager.getLaunchIntentForPackage(matches.first().packageName) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return true
    }

    fun openDeviceSettings(context: Context, section: String): Boolean {
        val action = when (section.trim().lowercase()) {
            "wifi", "wi-fi", "internet", "rede" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "som", "áudio", "audio" -> Settings.ACTION_SOUND_SETTINGS
            "tela", "display", "brilho" -> Settings.ACTION_DISPLAY_SETTINGS
            "bateria", "energia" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "aplicativos", "apps" -> Settings.ACTION_APPLICATION_SETTINGS
            "acessibilidade" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "armazenamento" -> Settings.ACTION_INTERNAL_STORAGE_SETTINGS
            "segurança", "seguranca" -> Settings.ACTION_SECURITY_SETTINGS
            "configurações", "configuracoes", "geral" -> Settings.ACTION_SETTINGS
            else -> return false
        }
        return try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun searchWeb(context: Context, query: String) {
        val uri = Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
