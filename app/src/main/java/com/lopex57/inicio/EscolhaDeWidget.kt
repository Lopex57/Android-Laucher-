package com.lopex57.inicio

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ListView
import android.widget.RemoteViews
import android.widget.TextView
import java.text.Collator
import java.util.concurrent.Executors

/** A tela que mostra os widgets dos aplicativos instalados, com a imagem de cada um. */
class EscolhaDeWidget(
    private val tela: View,
    private val inflar: (Int, ViewGroup?) -> View,
    private val media: Typeface,
    /** Os do próprio launcher que foram removidos, e a amostra de cada um. */
    private val proprios: () -> List<Pair<Proprio, String>>,
    private val amostra: (Proprio, ViewGroup) -> View,
    private val aoTrazer: (Proprio) -> Unit,
    private val aoEscolher: (AppWidgetProviderInfo) -> Unit
) : BaseAdapter() {
    /** Uma linha: o nome de um aplicativo, um widget dele, com [info], ou um do launcher, com [proprio]. */
    private class Linha(
        val nome: String, val info: AppWidgetProviderInfo? = null, val colunas: Int = 0, val linhas: Int = 0,
        val proprio: Proprio? = null
    )

    /** O que o aplicativo mandou para representar o widget. As duas podem faltar. */
    private class Imagem(val figura: Drawable?, val icone: Drawable?)

    private val context: Context = tela.context
    private val densidade = tela.resources.displayMetrics.density
    private val lista = tela.findViewById<ListView>(R.id.widgets_lista)
    private val vazio = tela.findViewById<View>(R.id.widgets_vazio)
    private val principal = Handler(Looper.getMainLooper())
    private val fila = Executors.newSingleThreadExecutor()
    private var linhas: List<Linha> = emptyList()

    /** Muda a cada abertura, para uma resposta atrasada da anterior ser ignorada. */
    private var vez = 0

    /** Poucas de cada vez, porque algumas são grandes. */
    private val imagens = LruCache<Int, Imagem>(12)

    init {
        lista.adapter = this
        lista.setOnItemClickListener { _, _, posicao, _ ->
            val linha = linhas.getOrNull(posicao)
            linha?.info?.let(aoEscolher)
            linha?.proprio?.let(aoTrazer)
        }
    }

    fun abrir() {
        val minha = ++vez
        vazio.visibility = View.GONE
        lista.setSelection(0)
        // Os do launcher não dependem de ninguém, então aparecem na hora.
        val daqui = proprios().map { (proprio, nome) -> Linha(nome, proprio = proprio) }
        val doLauncher = if (daqui.isEmpty()) daqui else listOf(Linha(context.getString(R.string.nome_app))) + daqui
        linhas = doLauncher
        notifyDataSetChanged()
        fila.execute {
            val achadas = try {
                procurar()
            } catch (e: RuntimeException) {
                emptyList()
            }
            principal.post {
                if (minha != vez) return@post
                linhas = doLauncher + achadas
                notifyDataSetChanged()
                vazio.visibility = if (linhas.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    /** Solta as imagens da memória. */
    fun fechar() {
        vez++
        linhas = emptyList()
        imagens.evictAll()
        notifyDataSetChanged()
    }

    fun encerrar() {
        vez++
        fila.shutdownNow()
    }

    private fun procurar(): List<Linha> {
        val gerente = context.getSystemService(AppWidgetManager::class.java) ?: return emptyList()
        val pacotes = context.packageManager
        val ordem = Collator.getInstance()
        val servem = gerente.installedProviders.filter { info ->
            val daTelaInicial = info.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0
            val escondido = Build.VERSION.SDK_INT >= 28 &&
                info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_HIDE_FROM_PICKER != 0
            daTelaInicial && !escondido
        }
        val porApp = servem.groupBy { it.provider.packageName }.map { (pacote, dele) ->
            val nome = try {
                pacotes.getApplicationLabel(pacotes.getApplicationInfo(pacote, 0)).toString()
            } catch (e: Exception) {
                pacote
            }
            nome to dele
        }.sortedWith { a, b -> ordem.compare(a.first, b.first) }
        return porApp.flatMap { (nome, dele) ->
            listOf(Linha(nome)) + dele.map { info ->
                val dela = info.loadLabel(pacotes).orEmpty().trim().ifEmpty { nome }
                Linha(dela, info, Widgets.colunas(info, densidade), Widgets.linhas(info, densidade))
            }
        }
    }

    // ---------- Lista ----------

    override fun getCount(): Int = linhas.size
    override fun getItem(posicao: Int): Any = linhas[posicao]
    override fun getItemId(posicao: Int): Long = posicao.toLong()
    override fun getViewTypeCount(): Int = 2
    override fun getItemViewType(posicao: Int): Int = if (isEnabled(posicao)) 0 else 1
    override fun areAllItemsEnabled(): Boolean = false
    override fun isEnabled(posicao: Int): Boolean = linhas.getOrNull(posicao).let { it?.info != null || it?.proprio != null }

    override fun getView(posicao: Int, reaproveitada: View?, pai: ViewGroup?): View {
        val linha = linhas[posicao]
        if (!isEnabled(posicao)) {
            val titulo = reaproveitada ?: inflar(R.layout.item_dono_do_widget, pai)
            (titulo as TextView).text = linha.nome
            return titulo
        }
        val vista = reaproveitada ?: inflar(R.layout.item_widget, pai)
        val nome = vista.findViewById<TextView>(R.id.widget_nome)
        nome.text = linha.nome
        nome.typeface = media
        vista.findViewById<TextView>(R.id.widget_tamanho).text =
            if (linha.info == null) "" else context.getString(R.string.widget_tamanho, linha.colunas, linha.linhas)
        val quadro = vista.findViewById<FrameLayout>(R.id.widget_quadro)
        quadro.layoutParams.height = ((if (linha.linhas <= 1) 72 else 136) * densidade).toInt()
        if (linha.info != null) mostrarImagem(posicao, linha.info, vista, quadro)
        linha.proprio?.let { mostrarAmostra(it, vista, quadro) }
        return vista
    }

    private fun mostrarAmostra(proprio: Proprio, vista: View, quadro: FrameLayout) {
        val marca = vez to proprio
        if (quadro.tag == marca) return
        quadro.tag = marca
        quadro.removeAllViews()
        vista.findViewById<ImageView>(R.id.widget_imagem).setImageDrawable(null)
        quadro.addView(amostra(proprio, quadro))
    }

    private fun mostrarImagem(posicao: Int, info: AppWidgetProviderInfo, vista: View, quadro: FrameLayout) {
        val imagem = vista.findViewById<ImageView>(R.id.widget_imagem)
        // A lista pode pedir a mesma linha de novo só porque algo mudou de tamanho.
        val marca = vez to posicao
        if (quadro.tag == marca) return
        quadro.removeAllViews()
        quadro.tag = marca
        imagem.setImageDrawable(null)
        val pronta = imagens.get(posicao)
        if (pronta != null) {
            por(pronta, info, imagem, quadro)
            return
        }
        if (fila.isShutdown) return
        val minha = vez
        fila.execute {
            if (minha != vez) return@execute
            val figura = carregar { info.loadPreviewImage(context, 0) }
            val icone = if (figura == null) carregar { info.loadIcon(context, 0) } else null
            principal.post {
                if (minha != vez) return@post
                val lida = Imagem(figura, icone)
                imagens.put(posicao, lida)
                if (quadro.tag == marca) por(lida, info, imagem, quadro)
            }
        }
    }

    private fun por(lida: Imagem, info: AppWidgetProviderInfo, imagem: ImageView, quadro: FrameLayout) {
        if (lida.figura != null) imagem.setImageDrawable(lida.figura)
        else if (!desenhar(info, quadro)) imagem.setImageDrawable(lida.icone)
    }

    /** Os aplicativos mais novos mandam um modelo do widget, em vez de uma imagem. */
    private fun desenhar(info: AppWidgetProviderInfo, quadro: FrameLayout): Boolean {
        if (Build.VERSION.SDK_INT < 31 || info.previewLayout == 0) return false
        return try {
            val modelo = RemoteViews(info.provider.packageName, info.previewLayout).apply(context, quadro)
            quadro.addView(modelo)
            true
        } catch (e: RuntimeException) {
            quadro.removeAllViews()
            false
        }
    }

    private fun carregar(ler: () -> Drawable?): Drawable? = try {
        ler()
    } catch (e: RuntimeException) {
        null
    }
}
