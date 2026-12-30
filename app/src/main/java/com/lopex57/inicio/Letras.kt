package com.lopex57.inicio

import android.graphics.Typeface
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import kotlin.math.abs

/**
 * A faixa de letras ao lado da lista. Com o dedo nela, a lista vai para os aplicativos da
 * letra, que aparece grande no lugar do título, e os outros escurecem.
 */
class Letras(
    private val faixa: LinearLayout,
    private val grande: TextView,
    private val lista: ListView,
    private val titulo: View,
    private val novaLetra: (ViewGroup, String) -> View,
    private val forte: Typeface,
    private val comum: Typeface
) : AbsListView.OnScrollListener {
    private val densidade = faixa.resources.displayMetrics.density
    private val branco = faixa.context.getColor(R.color.texto)
    private val suave = faixa.context.getColor(R.color.texto_suave)
    private val movimento = Movimento(::pintar)

    /** De 0, com a lista como sempre, a 1, com a letra grande à mostra. */
    private val aMostra = Mola()

    /** O grupo de cada linha da lista: uma letra ou [PASTAS]. */
    private var grupos: List<String> = emptyList()
    private var letras: List<Letra> = emptyList()
    private var lado = 0
    private var marcada = -1
    private var escolhida = 0
    private var dedo = 0f
    private var noDedo = false

    /** Verdadeiro enquanto a lista ainda anda sozinha. */
    var rolando = false
        private set

    init {
        faixa.setOnTouchListener { _, toque -> tocar(toque) }
        lista.setOnScrollListener(this)
        // A lista só sabe onde cada linha ficou depois de montada.
        lista.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> if (aMostra.x > 0f) pintarLista() }
        (faixa.parent as View).addOnLayoutChangeListener { _, _, cima, _, baixo, _, _, _, _ ->
            val margens = (faixa.layoutParams as ViewGroup.MarginLayoutParams).run { topMargin + bottomMargin }
            val novo = ladoDaLetra(letras.size, baixo - cima - margens, (26 * densidade).toInt())
            // Com o teclado aberto a faixa está escondida, e não vale encolher as letras.
            if (novo != lado && faixa.visibility == View.VISIBLE) faixa.post { medir(novo) }
        }
    }

    /** Verdadeiro se o toque começa na faixa, que então fica com ele. */
    fun contem(toque: MotionEvent): Boolean {
        if (!faixa.isShown) return false
        val lugar = IntArray(2)
        faixa.getLocationInWindow(lugar)
        return toque.x >= lugar[0] && toque.y >= lugar[1] && toque.y < lugar[1] + faixa.height
    }

    fun receber(novos: List<String>) {
        if (novos == grupos) return
        grupos = novos
        letras = indice(grupos)
        marcada = -1
        faixa.removeAllViews()
        for (letra in letras) {
            val vista = novaLetra(faixa, letra.nome)
            pintarMarca(vista, false)
            faixa.addView(vista)
        }
        lado = 0
        faixa.requestLayout()
        marcar(0)
    }

    /** Volta ao normal de uma vez, com a tela já escondida. */
    fun encerrar() {
        noDedo = false
        aMostra.encaixar(0f)
        pintar()
    }

    private fun medir(novo: Int) {
        lado = novo
        for (i in 0 until faixa.childCount) {
            val vista = faixa.getChildAt(i)
            vista.layoutParams.height = novo
            vista.requestLayout()
        }
    }

    // ---------- O dedo na faixa ----------

    private fun tocar(toque: MotionEvent): Boolean {
        when (toque.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> if (letras.isNotEmpty() && lado > 0) percorrer(toque.y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (noDedo) {
                noDedo = false
                movimento.ir(aMostra, 0f, 0.4f)
            }
        }
        return true
    }

    private fun percorrer(y: Float) {
        dedo = y
        val nova = letraNoDedo(y, lado.toFloat(), letras.size)
        if (!noDedo || nova != escolhida) {
            escolhida = nova
            grande.text = letras[nova].nome
            // Uma palavra inteira, e não uma letra: menor, para caber em uma linha.
            grande.setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (letras[nova].nome == PASTAS) 56f else 88f)
            // Interrompe a lista, se ela ainda estiver rolando.
            if (rolando) lista.smoothScrollBy(0, 0)
            lista.setSelectionFromTop(letras[nova].primeiro + lista.headerViewsCount, abaixoDaLetra())
            faixa.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        noDedo = true
        movimento.ir(aMostra, 1f, 0.26f)
        marcar(nova)
        pintar()
    }

    private fun abaixoDaLetra(): Int = (160 * densidade).toInt()

    // ---------- A lista ----------

    override fun onScrollStateChanged(vista: AbsListView?, estado: Int) {
        rolando = estado == AbsListView.OnScrollListener.SCROLL_STATE_FLING
    }

    override fun onScroll(vista: AbsListView?, primeira: Int, visiveis: Int, total: Int) {
        if (noDedo || letras.isEmpty()) return
        val app = (primeira - lista.headerViewsCount).coerceAtLeast(0)
        marcar(letras.indexOfLast { it.primeiro <= app }.coerceAtLeast(0))
    }

    /** A transparência de um aplicativo que acaba de entrar na tela. */
    fun forca(posicao: Int): Float =
        if (aMostra.x == 0f) 1f else forcaDaLinha(aMostra.x, daEscolhida(posicao), 0f)

    private fun daEscolhida(posicao: Int): Boolean =
        letras.getOrNull(escolhida)?.nome == grupos.getOrNull(posicao)

    private fun marcar(nova: Int) {
        if (nova == marcada) return
        for ((i, sim) in listOf(marcada to false, nova to true)) {
            pintarMarca(faixa.getChildAt(i) ?: continue, sim)
        }
        marcada = nova
    }

    private fun pintarMarca(vista: View, sim: Boolean) {
        if (vista is TextView) {
            vista.typeface = if (sim) forte else comum
            vista.setTextColor(if (sim) branco else suave)
        } else vista.alpha = if (sim) 1f else 0.68f
    }

    // ---------- Desenho ----------

    private fun pintar() {
        val quanto = aMostra.x.coerceIn(0f, 1f)
        val surge = trecho(quanto, 0.2f, 1f)
        grande.alpha = surge
        grande.scaleX = 0.94f + 0.06f * quanto
        grande.scaleY = grande.scaleX
        grande.visibility = if (surge > 0f) View.VISIBLE else View.INVISIBLE
        // As letras perto do dedo saem do caminho dele, para continuarem visíveis.
        for (i in 0 until faixa.childCount) {
            val vista = faixa.getChildAt(i)
            val perto = quanto * (1 - abs((i + 0.5f) * lado - dedo) / (52 * densidade)).coerceAtLeast(0f)
            vista.translationX = -12 * densidade * perto
            vista.scaleX = 1 + 0.5f * perto
            vista.scaleY = vista.scaleX
        }
        pintarLista()
    }

    private fun pintarLista() {
        val quanto = aMostra.x.coerceIn(0f, 1f)
        titulo.alpha = 1 - trecho(quanto, 0f, 0.22f)
        // Os primeiros da lista não têm como subir até embaixo da letra grande: a lista desce.
        val primeiro = lista.getChildAt((letras.getOrNull(escolhida)?.primeiro ?: 0) + lista.headerViewsCount - lista.firstVisiblePosition)
        val falta = if (primeiro == null || lista.canScrollList(-1)) 0 else (abaixoDaLetra() - primeiro.top).coerceAtLeast(0)
        lista.translationY = falta * quanto
        for (i in 0 until lista.childCount) {
            val linha = lista.getChildAt(i)
            if (linha === titulo) continue
            val topo = (linha.top + falta) / densidade
            val posicao = lista.firstVisiblePosition + i - lista.headerViewsCount
            linha.alpha = forcaDaLinha(quanto, daEscolhida(posicao), 1 - trecho(topo, 125f, 157f))
        }
    }
}
