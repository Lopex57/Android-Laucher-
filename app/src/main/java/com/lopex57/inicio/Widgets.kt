package com.lopex57.inicio

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Os widgets de outros aplicativos no vazio do início.
 *
 * Quem desenha e atualiza cada um é o aplicativo dele; aqui só ficam o lugar, o tamanho e
 * a cor. Eles só são atualizados com a tela inicial à mostra, para não gastar bateria.
 */
class Widgets(
    private val tela: Activity,
    private val lugar: FrameLayout,
    private val folga: Int,
    private val preferencias: Preferencias,
    private val aoSegurar: (Int, View, MotionEvent) -> Unit,
    private val aoEntrar: () -> Unit,
    private val avisar: (Int) -> Unit
) {
    private val gerente: AppWidgetManager? = tela.getSystemService(AppWidgetManager::class.java)
    private val casa = object : AppWidgetHost(tela.applicationContext, CASA) {
        override fun onAppWidgetRemoved(id: Int) = tirar(id)
    }
    private val prateleira = lugar.findViewById<Prateleira>(R.id.widgets)
    private val moldura = lugar.findViewById<View>(R.id.ajuste)
    private val densidade = tela.resources.displayMetrics.density
    private val principal = Handler(Looper.getMainLooper())
    private val vistas = LinkedHashMap<Int, AppWidgetHostView>()

    /** O último tamanho que cada aplicativo ficou sabendo, em pontos. */
    private val contado = HashMap<Int, Pair<Int, Int>>()

    private val semCor = Paint().apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    }

    var vitrine: Vitrine = preferencias.vitrine
        private set

    private val movimento = Movimento(::pintar)
    private val presenca = Mola(1f)

    /** Falso com uma pasta, o calendário ou os próximos dias no lugar deles. */
    var visiveis = true
        private set

    val existem: Boolean
        get() = gerente != null

    /** Depois de uma falha do launcher eles não voltam sozinhos, para não falhar de novo. */
    val desligados: Boolean
        get() = preferencias.widgetsDesligados && vitrine.widgets.isNotEmpty()

    init {
        prateleira.aoMedir = { principal.removeCallbacks(contar); principal.post(contar) }
    }

    // ---------- Pôr na tela ----------

    fun ouvir() = tentar { casa.startListening() }

    fun parar() {
        terminarAjuste()
        largar()
        tentar { casa.stopListening() }
        limpar()
    }

    /** Confere com o Android e põe na tela os que faltam. */
    fun montar() {
        val gerente = gerente ?: return
        if (desligados) {
            for (vista in vistas.values) prateleira.removeView(vista)
            vistas.clear()
            prateleira.arrumar(emptyList(), emptyList())
            return
        }
        val conhecidos = tentar { casa.appWidgetIds.toSet() }
        if (conhecidos != null) vitrine.so(conhecidos).let { if (it.widgets.size != vitrine.widgets.size) guardar(it) }
        for (widget in vitrine.widgets) {
            if (widget.id in vistas) continue
            // Sem informações, o aplicativo está sendo atualizado: fica para a próxima vez.
            val info = tentar { gerente.getAppWidgetInfo(widget.id) } ?: continue
            val vista = tentar { casa.createView(tela, widget.id, info) } ?: continue
            vista.setPadding(0, 0, 0, 0)
            vistas[widget.id] = vista
        }
        val ordem = vitrine.widgets.filter { it.id in vistas }
        if ((0 until prateleira.childCount).map { prateleira.getChildAt(it) } != ordem.map { vistas[it.id] }) {
            prateleira.removeAllViews()
            for (widget in ordem) prateleira.addView(vistas[widget.id])
        }
        vistas.keys.retainAll(ordem.map { it.id }.toSet())
        contado.keys.retainAll(vistas.keys)
        for (widget in ordem) vistas[widget.id]?.let { colorir(it, widget) }
        arrumar()
    }

    private fun arrumar() {
        val naTela = vitrine.widgets.filter { it.id in vistas }
        prateleira.arrumar(naTela.map { px(it.altura) }, naTela.map { px(minimo(vistas[it.id]?.appWidgetInfo)) })
    }

    fun colorir(vista: View, widget: Widget) =
        vista.setLayerType(if (widget.colorido) View.LAYER_TYPE_NONE else View.LAYER_TYPE_HARDWARE, if (widget.colorido) null else semCor)

    private fun guardar(nova: Vitrine) {
        vitrine = nova
        preferencias.vitrine = nova
    }

    /** Conta a cada aplicativo o tamanho que ele tem, para ele se desenhar inteiro. */
    private val contar = Runnable {
        if (ajustando != null) return@Runnable
        for ((id, vista) in vistas) {
            val tamanho = vista.width to vista.height
            if (vista.width == 0 || vista.height == 0 || contado[id] == tamanho) continue
            contado[id] = tamanho
            val w = vista.width / densidade
            val h = vista.height / densidade
            tentar {
                if (Build.VERSION.SDK_INT >= 31) vista.updateAppWidgetSize(Bundle(), listOf(SizeF(w, h)))
                else @Suppress("DEPRECATION") vista.updateAppWidgetSize(null, w.toInt(), h.toInt(), w.toInt(), h.toInt())
            }
        }
    }

    /** Somem para dar lugar a outra coisa e voltam depois dela. */
    fun mostrar(sim: Boolean, comMovimento: Boolean) {
        if (sim != visiveis) {
            visiveis = sim
            if (!sim) {
                terminarAjuste()
                largar()
            }
            prateleira.congelada = !sim
        }
        val destino = if (sim) 1f else 0f
        if (comMovimento) movimento.ir(presenca, destino, if (sim) 0.38f else 0.3f) else presenca.encaixar(destino)
        pintar()
    }

    private fun pintar() {
        // Só aparecem depois que o que estava no lugar deles saiu, para nada se cruzar.
        prateleira.alpha = trecho(presenca.x, 0.5f, 1f)
        prateleira.visibility = if (visiveis || prateleira.alpha > 0f) View.VISIBLE else View.GONE
    }

    // ---------- Adicionar ----------

    /** A altura de entrada, em dp, ou nulo se não houver lugar. */
    private fun alturaPara(info: AppWidgetProviderInfo): Int? {
        val espaco = (prateleira.height / densidade).toInt()
        val livre = livreParaMais(espaco, vitrine.widgets.map { it.altura }, Prateleira.VAO)
        val linhas = linhas(info, densidade)
        return alturaDoNovo(alturaDeEntrada(linhas, minimo(info)), minimo(info), livre)
    }

    fun adicionar(info: AppWidgetProviderInfo) {
        val gerente = gerente ?: return
        preferencias.widgetsDesligados = false
        val altura = alturaPara(info)
        if (altura == null) {
            aoEntrar()
            avisar(R.string.widget_nao_coube)
            return
        }
        val id = tentar { casa.allocateAppWidgetId() } ?: return falhou()
        preferencias.widgetPendente = Widget(id, altura)
        val permitido = tentar { gerente.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null) } ?: false
        if (permitido) configurar(id) else autorizar(id, info)
    }

    /** O próprio Android pergunta se o launcher pode mostrar este widget. */
    @Suppress("DEPRECATION")
    private fun autorizar(id: Int, info: AppWidgetProviderInfo) {
        val pedido = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
        tentar { tela.startActivityForResult(pedido, AUTORIZAR) } ?: falhou()
    }

    private fun configurar(id: Int) {
        val info = tentar { gerente?.getAppWidgetInfo(id) } ?: return falhou()
        if (info.configure == null || configuracaoOpcional(info)) concluir()
        else tentar { casa.startAppWidgetConfigureActivityForResult(tela, id, 0, CONFIGURAR, null) } ?: falhou()
    }

    /** O que a pessoa respondeu nas telas do Android ou do aplicativo. Falso se não era daqui. */
    fun responder(codigo: Int, aceitou: Boolean): Boolean {
        val pendente = preferencias.widgetPendente
        when (codigo) {
            AUTORIZAR -> if (aceitou && pendente != null) configurar(pendente.id) else preferencias.widgetPendente = null
            CONFIGURAR -> if (aceitou) concluir() else preferencias.widgetPendente = null
            AJUSTAR -> Unit
            else -> return false
        }
        return true
    }

    private fun concluir() {
        val novo = preferencias.widgetPendente ?: return
        preferencias.widgetPendente = null
        guardar(vitrine.com(novo.id, novo.altura))
        montar()
        aoEntrar()
    }

    private fun falhou() {
        preferencias.widgetPendente = null
        aoEntrar()
        avisar(R.string.widget_falhou)
    }

    // ---------- Mudar e remover ----------

    fun widget(id: Int): Widget? = vitrine.widgets.firstOrNull { it.id == id }

    fun trocarCor(id: Int) {
        val widget = widget(id) ?: return
        guardar(vitrine.comCor(id, !widget.colorido))
        montar()
    }

    /** O Android só apaga o widget depois, em [limpar], para dar tempo de voltar atrás. */
    fun remover(id: Int): Vitrine {
        val antes = vitrine
        guardar(vitrine.sem(id))
        montar()
        return antes
    }

    fun desfazer(antes: Vitrine) {
        guardar(antes)
        montar()
    }

    fun religar() {
        preferencias.widgetsDesligados = false
        montar()
    }

    fun temAjustes(id: Int): Boolean {
        val info = vistas[id]?.appWidgetInfo ?: return false
        return Build.VERSION.SDK_INT >= 28 && info.configure != null &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE != 0
    }

    fun abrirAjustes(id: Int) {
        tentar { casa.startAppWidgetConfigureActivityForResult(tela, id, 0, AJUSTAR, null) } ?: avisar(R.string.widget_falhou)
    }

    /** O aplicativo dele foi desinstalado. */
    private fun tirar(id: Int) {
        guardar(vitrine.sem(id))
        montar()
    }

    /** Apaga no Android os que não estão mais em uso. */
    private fun limpar() {
        val emUso = vitrine.widgets.map { it.id } + listOfNotNull(preferencias.widgetPendente?.id)
        tentar { for (id in casa.appWidgetIds) if (id !in emUso) casa.deleteAppWidgetId(id) }
    }

    // ---------- Toques ----------

    private var seguro: Int? = null
    private var toqueInicial: MotionEvent? = null
    private var x = 0f
    private var y = 0f
    private val lugarNaTela = IntArray(2)

    private val segurou = Runnable {
        val id = seguro
        val toque = toqueInicial
        val vista = vistas[id]
        if (id != null && toque != null && vista != null) aoSegurar(id, vista, toque)
        largar()
    }

    /** Verdadeiro se o toque é do ajuste de tamanho e não deve seguir para o que está embaixo. */
    fun tratar(toque: MotionEvent, livre: Boolean): Boolean {
        if (ajustando != null || engolindo) return tratarAjuste(toque)
        // Os widgets ficam com os toques deles, então segurar é percebido por fora.
        when (toque.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                largar()
                val id = if (livre && visiveis) sob(toque) else null
                if (id != null) {
                    seguro = id
                    toqueInicial = MotionEvent.obtain(toque)
                    x = toque.x
                    y = toque.y
                    principal.postDelayed(segurou, ViewConfiguration.getLongPressTimeout().toLong())
                }
            }
            MotionEvent.ACTION_MOVE -> if (abs(toque.x - x) > folga || abs(toque.y - y) > folga) largar()
            else -> largar()
        }
        return false
    }

    private fun largar() {
        principal.removeCallbacks(segurou)
        seguro = null
        toqueInicial?.recycle()
        toqueInicial = null
    }

    private fun sob(toque: MotionEvent): Int? = vistas.entries.firstOrNull { contem(it.value, toque, 0) }?.key

    private fun contem(vista: View, toque: MotionEvent, sobra: Int): Boolean {
        if (vista.height == 0 || vista.visibility != View.VISIBLE) return false
        vista.getLocationInWindow(lugarNaTela)
        return toque.x >= lugarNaTela[0] && toque.x < lugarNaTela[0] + vista.width &&
            toque.y >= lugarNaTela[1] - sobra && toque.y < lugarNaTela[1] + vista.height + sobra
    }

    /** Verdadeiro se o toque começa em uma parte do widget que rola: então ele rola, e a lista não abre. */
    fun rola(toque: MotionEvent): Boolean {
        if (toque.actionMasked != MotionEvent.ACTION_DOWN || !visiveis) return false
        val vista = vistas[sob(toque)] ?: return false
        vista.getLocationInWindow(lugarNaTela)
        return rola(vista, toque.x - lugarNaTela[0], toque.y - lugarNaTela[1])
    }

    private fun rola(vista: View, x: Float, y: Float): Boolean {
        if (vista.canScrollVertically(1) || vista.canScrollVertically(-1)) return true
        if (vista !is ViewGroup) return false
        return (0 until vista.childCount).map { vista.getChildAt(it) }.any {
            val dx = x + vista.scrollX - it.left
            val dy = y + vista.scrollY - it.top
            it.visibility == View.VISIBLE && dx >= 0 && dy >= 0 && dx < it.width && dy < it.height && rola(it, dx, dy)
        }
    }

    // ---------- Mudar o tamanho ----------

    private var ajustando: Int? = null
    private var engolindo = false
    private var pegou = false
    private var partida = 0

    /** Mostra a moldura. A partir daí, arrastar para cima ou para baixo muda a altura. */
    fun ajustar(id: Int) {
        if (id !in vistas) return
        ajustando = id
        moldura.visibility = View.VISIBLE
        porMoldura()
    }

    /** Devolve verdadeiro se havia um ajuste em andamento. */
    fun terminarAjuste(): Boolean {
        if (ajustando == null) return false
        ajustando = null
        moldura.visibility = View.GONE
        preferencias.vitrine = vitrine
        contar.run()
        return true
    }

    private fun tratarAjuste(toque: MotionEvent): Boolean {
        val vista = vistas[ajustando]
        when (toque.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                engolindo = true
                pegou = vista != null && contem(vista, toque, px(32))
                y = toque.y
                partida = ajustando?.let { widget(it) }?.altura ?: 0
                if (!pegou) terminarAjuste()
            }
            MotionEvent.ACTION_MOVE -> if (pegou && vista != null) esticar(vista, toque.y - y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                engolindo = false
                pegou = false
                preferencias.vitrine = vitrine
            }
        }
        return true
    }

    private fun esticar(vista: AppWidgetHostView, pontos: Float) {
        val id = ajustando ?: return
        val agora = widget(id)?.altura ?: return
        val espaco = (prateleira.height / densidade).toInt()
        val outros = vitrine.sem(id).widgets.map { it.altura }
        val menor = minimo(vista.appWidgetInfo)
        val maior = livreParaMais(espaco, outros, Prateleira.VAO).coerceAtLeast(menor)
        val passos = Math.round(pontos / densidade / PASSO) * PASSO
        val nova = (partida + passos).coerceIn(menor, maior)
        if (nova == agora) return
        vitrine = vitrine.comAltura(id, nova)
        vista.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        arrumar()
        porMoldura()
    }

    private fun porMoldura() {
        val id = ajustando ?: return
        val antes = vitrine.widgets.takeWhile { it.id != id }.filter { it.id in vistas }
        val linha = moldura.layoutParams as ViewGroup.MarginLayoutParams
        linha.topMargin = (prateleira.layoutParams as ViewGroup.MarginLayoutParams).topMargin - px(FORA) +
            antes.sumOf { px(it.altura) + px(Prateleira.VAO) }
        linha.height = px(widget(id)?.altura ?: 0) + 2 * px(FORA)
        moldura.layoutParams = linha
    }

    private fun px(dp: Int): Int = (dp * densidade + 0.5f).toInt()

    /** O menor tamanho que o aplicativo aceita, em dp. */
    private fun minimo(info: AppWidgetProviderInfo?): Int {
        if (info == null) return MENOR
        val menor = if (info.minResizeHeight > 0) minOf(info.minResizeHeight, info.minHeight) else info.minHeight
        return Math.round(menor / densidade).coerceAtLeast(MENOR)
    }

    /**
     * Tudo aqui passa por outro aplicativo ou pelo serviço do Android, que podem falhar por
     * conta própria. Isso não pode derrubar a tela inicial.
     */
    private fun <T : Any> tentar(faz: () -> T?): T? = try {
        faz()
    } catch (e: RuntimeException) {
        null
    }

    companion object {
        /** O número desta tela para o serviço de widgets. Mudá-lo faria todos sumirem. */
        private const val CASA = 57
        private const val AUTORIZAR = 2
        private const val CONFIGURAR = 3
        private const val AJUSTAR = 4

        /** Em dp: a menor altura de um widget, o passo do ajuste e a distância da moldura. */
        private const val MENOR = 48
        private const val PASSO = 8
        private const val FORA = 7

        private fun configuracaoOpcional(info: AppWidgetProviderInfo): Boolean {
            if (Build.VERSION.SDK_INT < 28) return false
            val asDuas = AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE or AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL
            return info.widgetFeatures and asDuas == asDuas
        }

        fun colunas(info: AppWidgetProviderInfo, densidade: Float): Int =
            (if (Build.VERSION.SDK_INT >= 31) info.targetCellWidth else 0).takeIf { it > 0 }
                ?: quadrados(Math.round(info.minWidth / densidade))

        fun linhas(info: AppWidgetProviderInfo, densidade: Float): Int =
            (if (Build.VERSION.SDK_INT >= 31) info.targetCellHeight else 0).takeIf { it > 0 }
                ?: quadrados(Math.round(info.minHeight / densidade))
    }
}
