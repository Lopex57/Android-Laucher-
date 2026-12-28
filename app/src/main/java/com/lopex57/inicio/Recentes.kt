package com.lopex57.inicio

import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Ajuda para quando os aplicativos recentes não abrem. Quem os mostra é sempre o
 * launcher de fábrica, mesmo com outro em uso, e às vezes ele trava. Um aplicativo
 * comum não pode destravá-lo, mas pode levar até a página onde isso é feito.
 */
class Recentes(private val atividade: Activity, private val abrir: (Intent) -> Unit) {

    fun explicar() {
        val texto = StringBuilder(atividade.getString(R.string.recentes_texto))
        if (!ValueAnimator.areAnimatorsEnabled()) {
            texto.append("\n\n").append(atividade.getString(R.string.recentes_animacoes))
        }
        AlertDialog.Builder(atividade, R.style.Dialogo)
            .setTitle(R.string.recentes_titulo)
            .setMessage(texto)
            .setPositiveButton(R.string.recentes_abrir) { _, _ -> abrir(paginaDoLauncherDeFabrica()) }
            .setNegativeButton(R.string.fechar, null)
            .show()
    }

    private fun paginaDoLauncherDeFabrica(): Intent {
        val pacote = launcherDeFabrica() ?: return Intent(Settings.ACTION_APPLICATION_SETTINGS)
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pacote, null))
    }

    /** O próprio Android lê este ajuste para saber quem mostra os recentes. */
    private fun launcherDeFabrica(): String? {
        val ajuste = atividade.resources.getIdentifier("config_recentsComponentName", "string", "android")
        if (ajuste == 0) return null
        return ComponentName.unflattenFromString(atividade.getString(ajuste))?.packageName
    }
}
