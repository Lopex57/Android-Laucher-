package com.lopex57.inicio

import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Uma opção da barrinha: o desenho, o texto e o que ela faz. */
class Opcao(val icone: Int, val texto: Int, val acao: () -> Unit)

/** Uma linha do painel: uma pasta que já existe ou "Nova pasta". */
class Destino(val icone: Int, val nome: String, val acao: () -> Unit)

/**
 * O que aparece ao segurar um item: a barrinha de opções e, depois dela, o painel que
 * pergunta a pasta. Os dois ficam junto da linha que foi segurada.
 */
class Opcoes(private val camada: View, private val inflar: (Int, ViewGroup) -> View) {
    private val barra = camada.findViewById<LinearLayout>(R.id.barra)
    private val painel = camada.findViewById<View>(R.id.painel)
    private val titulo = camada.findViewById<TextView>(R.id.painel_titulo)
    private val itens = camada.findViewById<LinearLayout>(R.id.painel_itens)
    private var topoDaLinha = 0
    private var alturaDaLinha = 0

    init {
        camada.setOnClickListener { fechar() }
    }

    val abertas: Boolean
        get() = camada.visibility == View.VISIBLE

    /** Devolve verdadeiro se havia algo aberto. */
    fun fechar(): Boolean {
        if (!abertas) return false
        camada.visibility = View.GONE
        return true
    }

    fun mostrar(linha: View, opcoes: List<Opcao>) {
        lembrarDoLugar(linha)
        barra.removeAllViews()
        for (opcao in opcoes) {
            val vista = inflar(R.layout.item_opcao, barra) as TextView
            vista.setText(opcao.texto)
            vista.setCompoundDrawablesRelativeWithIntrinsicBounds(0, opcao.icone, 0, 0)
            aoTocar(vista, opcao.acao)
            barra.addView(vista)
        }
        abrir(barra, barra.layoutParams.height)
    }

    /** Vem depois da barrinha e fica junto da mesma linha. */
    fun perguntar(pergunta: String, destinos: List<Destino>) {
        titulo.text = pergunta
        itens.removeAllViews()
        for (destino in destinos) {
            val vista = inflar(R.layout.item_destino, itens)
            vista.findViewById<TextView>(R.id.nome).text = destino.nome
            vista.findViewById<ImageView>(R.id.icone).setImageResource(destino.icone)
            aoTocar(vista, destino.acao)
            itens.addView(vista)
        }
        // As linhas têm altura fixa, então dá para medir antes de o painel ir para a tela.
        painel.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        abrir(painel, painel.measuredHeight)
    }

    private fun aoTocar(vista: View, acao: () -> Unit) = vista.setOnClickListener {
        fechar()
        acao()
    }

    private fun lembrarDoLugar(linha: View) {
        val raiz = camada.parent as View
        val daLinha = IntArray(2)
        val daRaiz = IntArray(2)
        linha.getLocationInWindow(daLinha)
        raiz.getLocationInWindow(daRaiz)
        topoDaLinha = daLinha[1] - daRaiz[1] - raiz.paddingTop
        alturaDaLinha = linha.height
    }

    private fun abrir(vista: View, altura: Int) {
        val raiz = camada.parent as View
        val tela = raiz.height - raiz.paddingTop - raiz.paddingBottom
        vista.translationY = lugarDoPainel(topoDaLinha, alturaDaLinha, altura, tela).toFloat()
        barra.visibility = if (vista === barra) View.VISIBLE else View.GONE
        painel.visibility = if (vista === painel) View.VISIBLE else View.GONE
        camada.visibility = View.VISIBLE
    }
}
