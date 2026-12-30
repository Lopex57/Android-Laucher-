package com.lopex57.inicio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.DisplayMetrics
import java.text.Collator
import java.util.concurrent.Executors

/**
 * A lista de aplicativos instalados. Fica na memória e só é refeita
 * quando algo é instalado, atualizado ou removido.
 *
 * Os ícones que faltam são convertidos depois de a lista aparecer, a começar pelos de
 * [primeiros], para a tela inicial nunca ficar esperando por eles.
 */
class Catalogo(
    private val context: Context,
    private val primeiros: () -> Collection<String>,
    private val aoMudar: (List<App>) -> Unit
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val usuarios = context.getSystemService(UserManager::class.java)
    private val pacotes: PackageManager = context.packageManager
    private val conversor = Conversor(context)
    private val principal = Handler(Looper.getMainLooper())
    private val fila = Executors.newSingleThreadExecutor()
    private val recarregar = Runnable { carregar() }
    @Volatile private var encerrado = false

    // As mesmas medidas das telas, já arredondadas pelo Android do mesmo jeito.
    private val noInicio = context.resources.getDimensionPixelSize(R.dimen.icone_inicio)
    private val naLista = context.resources.getDimensionPixelSize(R.dimen.icone_lista)
    private val naPrevia = context.resources.getDimensionPixelSize(R.dimen.icone_previa)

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
        encerrado = true
        launcherApps.unregisterCallback(observador)
        principal.removeCallbacksAndMessages(null)
        fila.shutdownNow()
    }

    /**
     * Abre o aplicativo. As [opcoes] dizem ao Android de onde a janela dele cresce.
     * Devolve falso se não foi possível.
     */
    fun abrir(app: App, origem: Rect?, opcoes: Bundle?): Boolean = try {
        launcherApps.startMainActivity(app.componente, app.usuario, origem, opcoes)
        true
    } catch (e: RuntimeException) {
        false
    }

    /** Espera um instante para juntar vários avisos seguidos em uma recarga só. */
    private fun agendar() {
        principal.removeCallbacks(recarregar)
        principal.postDelayed(recarregar, 400)
    }

    /** Prepara o logotipo no tamanho da tela de trocar ícone. Responde nulo se não der. */
    fun ampliar(app: App, resposta: (Bitmap?) -> Unit) {
        fila.execute {
            val imagem = imagens(app, listOf(naPrevia))?.first()
            conversor.guardarMesa()
            responder { resposta(imagem) }
        }
    }

    private fun responder(acao: () -> Unit) {
        principal.post { if (!encerrado) acao() }
    }

    private fun carregar() {
        fila.execute {
            val primeira = montar()
            responder { aoMudar(primeira) }
            var lista = primeira
            val faltam = lista.filter { it.logotipo == null && it.desenhoAutomatico == null }
            if (faltam.isEmpty()) return@execute

            val urgentes = primeiros().toSet()
            val (antes, depois) = faltam.partition { it.chave in urgentes }
            for (parte in listOf(antes, depois)) {
                if (parte.isEmpty()) continue
                val prontos = HashMap<String, Logotipo>()
                for (app in parte) {
                    if (encerrado) return@execute
                    logotipo(app)?.let { prontos[app.chave] = it }
                }
                val nova = lista.map { app -> prontos[app.chave]?.let { app.com(it) } ?: app }
                lista = nova
                responder { aoMudar(nova) }
            }
            conversor.guardarMesa()
        }
    }

    private fun logotipo(app: App): Logotipo? =
        imagens(app, listOf(noInicio, naLista))?.let { Logotipo(it[0], it[1]) }

    private fun imagens(app: App, lados: List<Int>): List<Bitmap>? {
        conversor.guardadas(app.chave, app.atualizadoEm, lados)?.let { return it }
        return try {
            original(app.info)?.let { conversor.converter(it, app.chave, app.atualizadoEm, lados) }
        } catch (e: RuntimeException) {
            null
        }
    }

    /**
     * Pede a maior resolução que o aplicativo tiver. Sem isso, o Android entrega a da
     * tela do celular, já reduzida, e às vezes a versão modificada pelo fabricante.
     */
    private fun original(info: LauncherActivityInfo): Drawable? = try {
        info.getIcon(DisplayMetrics.DENSITY_XXXHIGH)
    } catch (e: RuntimeException) {
        info.getIcon(0)
    }

    /** Os aplicativos com os ícones que já estão prontos. Os que faltam vêm sem logotipo. */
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
            val data = atualizadoEm(info)
            for (lado in intArrayOf(noInicio, naLista, naPrevia)) arquivos.add(conversor.nomeDoArquivo(chave, data, lado))
            val logotipo = conversor.guardadas(chave, data, listOf(noInicio, naLista))?.let { Logotipo(it[0], it[1]) }
            val deFabrica = info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
            App(
                chave, info.label.toString(), info.componentName, info.user, logotipo,
                automaticos[chave], podeExcluir = !deFabrica, info = info, atualizadoEm = data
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
