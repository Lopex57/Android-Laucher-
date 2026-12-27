package com.lopex57.inicio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import java.text.Collator
import java.util.concurrent.Executors

/**
 * A lista de aplicativos instalados. Fica na memória e só é refeita
 * quando algo é instalado, atualizado ou removido.
 */
class Catalogo(private val context: Context, private val aoMudar: (List<App>) -> Unit) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val usuarios = context.getSystemService(UserManager::class.java)
    private val pacotes: PackageManager = context.packageManager
    private val conversor = Conversor(context)
    private val principal = Handler(Looper.getMainLooper())
    private val fila = Executors.newSingleThreadExecutor()
    private val recarregar = Runnable { carregar() }

    private val observador = object : LauncherApps.Callback() {
        override fun onPackageAdded(pacote: String?, usuario: UserHandle?) = agendar()
        override fun onPackageRemoved(pacote: String?, usuario: UserHandle?) = agendar()
        override fun onPackageChanged(pacote: String?, usuario: UserHandle?) = agendar()
        override fun onPackagesAvailable(p: Array<out String>?, u: UserHandle?, trocando: Boolean) = agendar()
        override fun onPackagesUnavailable(p: Array<out String>?, u: UserHandle?, trocando: Boolean) = agendar()
    }

    fun iniciar() {
        launcherApps.registerCallback(observador, principal)
        carregar()
    }

    fun encerrar() {
        launcherApps.unregisterCallback(observador)
        principal.removeCallbacksAndMessages(null)
        fila.shutdownNow()
    }

    /** Devolve falso se o aplicativo não pôde ser aberto. */
    fun abrir(app: App, origem: Rect?): Boolean = try {
        launcherApps.startMainActivity(app.componente, app.usuario, origem, null)
        true
    } catch (e: RuntimeException) {
        false
    }

    /** Espera um instante para juntar vários avisos seguidos em uma recarga só. */
    private fun agendar() {
        principal.removeCallbacks(recarregar)
        principal.postDelayed(recarregar, 400)
    }

    private fun carregar() {
        fila.execute {
            val lista = montar()
            principal.post { aoMudar(lista) }
        }
    }

    private fun montar(): List<App> {
        val encontrados = usuarios.userProfiles.flatMap { usuario ->
            try {
                launcherApps.getActivityList(null, usuario).orEmpty()
            } catch (e: RuntimeException) {
                emptyList<LauncherActivityInfo>()
            }
        }.filter { it.componentName.packageName != context.packageName }

        val automaticos = desenhosAutomaticos(encontrados)
        val arquivos = HashSet<String>()
        val apps = encontrados.map { info ->
            val chave = chave(info.componentName, info.user)
            val arquivo = conversor.nomeDoArquivo(chave, atualizadoEm(info))
            arquivos.add(arquivo)
            val imagem = try {
                conversor.obter(arquivo) { info.getIcon(0) }
            } catch (e: RuntimeException) {
                null
            }
            val deFabrica = info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
            App(
                chave, info.label.toString(), info.componentName, info.user,
                imagem, automaticos[chave], podeExcluir = !deFabrica
            )
        }
        conversor.limpar(arquivos)

        val ordem = Collator.getInstance()
        return apps.sortedWith { a, b -> ordem.compare(a.nome, b.nome) }
    }

    private fun chave(componente: ComponentName, usuario: UserHandle): String =
        componente.flattenToShortString() + "#" + usuarios.getSerialNumberForUser(usuario)

    private fun atualizadoEm(info: LauncherActivityInfo): Long = try {
        pacotes.getPackageInfo(info.componentName.packageName, 0).lastUpdateTime
    } catch (e: PackageManager.NameNotFoundException) {
        0L
    }

    /** Descobre qual é o aplicativo de telefone, de câmera etc. deste celular. */
    private fun desenhosAutomaticos(lista: List<LauncherActivityInfo>): Map<String, Desenho> {
        val meus = lista.filter { it.user == Process.myUserHandle() }
        val resultado = HashMap<String, Desenho>()
        for ((desenho, intencao) in TIPOS) {
            val info = localizar(intencao, meus) ?: continue
            val chave = chave(info.componentName, info.user)
            if (chave !in resultado) resultado[chave] = desenho
        }
        return resultado
    }

    private fun localizar(intencao: Intent, lista: List<LauncherActivityInfo>): LauncherActivityInfo? {
        val padrao = pacotes.resolveActivity(intencao, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
        val candidatos = listOfNotNull(padrao) +
            pacotes.queryIntentActivities(intencao, 0)
                .mapNotNull { it.activityInfo }
                .filter { it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0 }
        for (candidato in candidatos) {
            val doPacote = lista.filter { it.componentName.packageName == candidato.packageName }
            val achado = doPacote.firstOrNull { it.componentName.className == candidato.name }
                ?: doPacote.singleOrNull()
            if (achado != null) return achado
        }
        return null
    }

    private companion object {
        fun categoria(nome: String): Intent = Intent(Intent.ACTION_MAIN).addCategory(nome)

        val TIPOS: List<Pair<Desenho, Intent>> = listOf(
            Desenho.TELEFONE to Intent(Intent.ACTION_DIAL),
            Desenho.MENSAGEM to categoria(Intent.CATEGORY_APP_MESSAGING),
            Desenho.AGENDA to categoria(Intent.CATEGORY_APP_CALENDAR),
            Desenho.CAMERA to Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            Desenho.MUSICA to categoria(Intent.CATEGORY_APP_MUSIC),
            Desenho.EMAIL to categoria(Intent.CATEGORY_APP_EMAIL),
            Desenho.MAPA to categoria(Intent.CATEGORY_APP_MAPS),
            Desenho.FOTO to categoria(Intent.CATEGORY_APP_GALLERY),
            Desenho.PESSOA to categoria(Intent.CATEGORY_APP_CONTACTS),
            Desenho.GLOBO to categoria(Intent.CATEGORY_APP_BROWSER),
            Desenho.CALCULADORA to categoria(Intent.CATEGORY_APP_CALCULATOR),
            Desenho.RELOGIO to Intent(AlarmClock.ACTION_SHOW_ALARMS),
            Desenho.AJUSTES to Intent(Settings.ACTION_SETTINGS)
        )
    }
}
