package com.lopex57.inicio

import android.view.View
import android.widget.FrameLayout
import android.widget.ListView

/**
 * Uma pasta aberta na lista de aplicativos. A linha dela desliza de onde está até perto do
 * polegar e vira o cabeçalho, enquanto a lista some; ao fechar, faz o caminho de volta.
 *
 * Durante o caminho, a linha de verdade fica escondida e quem anda é uma igual, em uma
 * [Fileira] por cima da lista, para a lista não precisar se montar de novo.
 */
class PastaNaLista(
    private val camada: View,
    /** A lista, a busca e as letras. */
    private val conteudo: View,
    private val lista: ListView,
    aoTocarNoVazio: () -> Unit,
    inflar: () -> View
) {
    private val area = camada.findViewById<FrameLayout>(R.id.itens_da_aberta)
    private val espaco = camada.findViewById<View>(R.id.espaco_da_lista)
    private val fileira = Fileira(area, inflar) { talvezEncerrar() }
    private val abertura = Mola()
    private val movimento = Movimento(::pintar)

    /** O código da pasta que está aberta. */
    var aberta: String? = null
        private set

    /** A pasta que está fora da lista, no caminho ou aberta. */
    var escondida: String? = null
        private set

    init {
        espaco.setOnClickListener { aoTocarNoVazio() }
        espaco.isClickable = false
        conteudo.forceHasOverlappingRendering(false)
    }

    /** @param linha onde a pasta aparece agora, na lista ou nos resultados da busca */
    fun abrir(pasta: Item, itens: List<Item>, linha: View, altura: Int) {
        aberta = pasta.chave
        camada.visibility = View.VISIBLE
        espaco.isClickable = true
        fileira.altura = altura
        if (!fileira.tem(pasta.chave)) {
            fileira.comecar(pasta, aPartirDaBase(linha))
            mostrarLinhas()
            linha.visibility = View.INVISIBLE
        }
        escondida = pasta.chave
        movimento.ir(abertura, 1f, 0.38f)
        fileira.mostrar(itens, comMovimento = true, pasta = pasta.chave, abre = true)
        pintar()
    }

    /** Algo mudou dentro da pasta aberta. */
    fun atualizar(itens: List<Item>, altura: Int, comMovimento: Boolean) {
        fileira.altura = altura
        fileira.mostrar(itens, comMovimento)
    }

    /** @param linha o lugar da pasta na lista, ou nulo se ele não estiver à mostra */
    fun fechar(pasta: Item?, linha: View?) {
        aberta = null
        espaco.isClickable = false
        movimento.ir(abertura, 0f, 0.38f)
        if (pasta != null && linha != null) {
            linha.visibility = View.INVISIBLE
            fileira.mostrar(listOf(pasta), comMovimento = true, pasta = pasta.chave, pousa = aPartirDaBase(linha))
        } else {
            escondida = null
            mostrarLinhas()
            fileira.mostrar(emptyList(), comMovimento = true)
        }
        pintar()
    }

    /** Volta para a lista de uma vez, com a tela já escondida. */
    fun encerrar() {
        aberta = null
        espaco.isClickable = false
        abertura.encaixar(0f)
        pintar()
        limpar()
    }

    private fun pintar() {
        conteudo.alpha = 1f - trecho(abertura.x, 0f, 0.28f)
        conteudo.visibility = if (conteudo.alpha == 0f) View.INVISIBLE else View.VISIBLE
        talvezEncerrar()
    }

    /** A linha de verdade só volta quando a que anda por cima chega no lugar dela. */
    private fun talvezEncerrar() {
        if (aberta == null && camada.visibility == View.VISIBLE && abertura.x == 0f && fileira.parada) limpar()
    }

    private fun limpar() {
        fileira.limpar()
        escondida = null
        mostrarLinhas()
        camada.visibility = View.INVISIBLE
    }

    private fun mostrarLinhas() {
        for (i in 0 until lista.childCount) lista.getChildAt(i).visibility = View.VISIBLE
    }

    /** O alto da linha contado da base da fileira, como a [Fileira] mede. */
    private fun aPartirDaBase(linha: View): Float {
        val daArea = IntArray(2)
        val doPai = IntArray(2)
        area.getLocationInWindow(daArea)
        // Pelo pai e pela posição: a linha está encolhida pelo dedo, e isso mudaria a conta.
        (linha.parent as View).getLocationInWindow(doPai)
        return doPai[1] + linha.top + linha.translationY - daArea[1] - area.height
    }
}
