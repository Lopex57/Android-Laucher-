package com.lopex57.inicio

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Process
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

/**
 * Se o launcher falhar, abre a tela de [Socorro] em vez de deixar o celular sem tela inicial.
 * Ela roda em um processo separado, então funciona mesmo que nada daqui consiga abrir.
 */
class Protecao : Application() {
    override fun onCreate() {
        super.onCreate()
        // No socorro, uma falha segue o caminho normal do Android, para não abrir outro sem parar.
        if (processo().endsWith(":socorro")) return
        val doAndroid = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { linha, erro ->
            try {
                // Se a culpa for de um widget, tentar de novo com ele falharia sempre.
                Preferencias.desligarWidgets(this)
                val pedido = Intent(this, Socorro::class.java)
                    .putExtra(Socorro.ERRO, relato(erro))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                startActivity(pedido)
                Process.killProcess(Process.myPid())
                exitProcess(10)
            } catch (outro: Throwable) {
                doAndroid?.uncaughtException(linha, erro)
            }
        }
    }

    /** A versão, o celular e o caminho do erro no código. Nada do que é seu entra aqui. */
    private fun relato(erro: Throwable): String {
        val texto = StringWriter()
        erro.printStackTrace(PrintWriter(texto, true))
        val versao = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: Exception) {
            "?"
        }
        return "Início $versao, ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}\n\n" +
            texto.toString().take(MAIOR_RELATO)
    }

    private fun processo(): String =
        if (Build.VERSION.SDK_INT >= 28) getProcessName().orEmpty()
        else try {
            File("/proc/self/cmdline").readText().substringBefore('\u0000')
        } catch (e: Exception) {
            ""
        }

    private companion object {
        const val MAIOR_RELATO = 12000
    }
}
