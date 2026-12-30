package com.lopex57.inicio

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Uma opção: o desenho, o texto e o que ela faz. */
class Opcao(val icone: Int, val texto: Int, val acao: () -> Unit)

/** Uma linha do painel: uma pasta que já existe ou "Nova pasta". */
class Destino(val icone: Int, val nome: String, val acao: () -> Unit)

/**
 * O que aparece ao segurar um item: as opções e, depois delas, o painel que pergunta a
 * pasta. Os dois saem do item segurado, que continua claro enquanto o resto escurece.
 */
class Opcoes(private val camada: Camada, private val inflar: (Int, ViewGroup) -> View) {
    private val lugarDaCopia = camada.findViewById<FrameLayout>(R.id.copia)
    private val barra = camada.findViewById<LinearLayout>(R.id.barra)
    private val painel = camada.findViewById<View>(R.id.painel)
    private val titulo = camada.findViewById<TextView>(R.id.painel_titulo)
    private val itens = camada.findViewById<LinearLayout>(R.id.painel_itens)
    private val rolagem = camada.findViewById<View>(R.id.painel_rolagem)
    private val densidade = camada.resources.displayMetrics.density

    private val movimento = Movimento(::pintar)
    private val fundo = Mola()
    private val caixa = Mola()
    private var aberta: View = barra
    private var lugar = Lugar(0, true)
    private var topoDaLinha = 0
    private var alturaDaLinha = 0

    /** Um item cresce um pouco. Um widget não, porque o original apareceria em volta da cópia. */
    private var cresce = true

    // Sem isto, a transparência passaria para todos os fundos da mesma cor.
    private val sombra = camada.background.mutate()

    init {
        camada.setOnClickListener { fechar() }
    }

    val abertas: Boolean
        get() = camada.recebeToques

    /** Quanto o resto da tela aparece agora: 1 é como sempre. */
    val claridade: Float
        get() = 1f - ESCURO * fundo.x.coerceIn(0f, 1f)

    /** Devolve verdadeiro se havia algo aberto. */
    fun fechar(comMovimento: Boolean = true): Boolean {
        val havia = abertas
        // O que está embaixo já responde, mesmo antes de as opções terminarem de sumir.
        camada.recebeToques = false
        if (comMovimento) {
            movimento.ir(caixa, 0f, 0.2f)
            movimento.ir(fundo, 0f, 0.26f)
        } else {
            caixa.encaixar(0f)
            fundo.encaixar(0f)
            pintar()
        }
        return havia
    }

    /**
     * Mostra as opções deste item, da mais para a menos usada. Um nulo é um traço que separa.
     *
     * @param copia a mesma linha, montada de novo, para ficar por cima da sombra
     * @param ponto a altura do dedo, para opções que não são de nenhum item
     * @param aDireita põe as opções no lado direito, para um item que fica lá
     */
    fun mostrar(linha: View, copia: View, opcoes: List<Opcao?>, ponto: Int? = null, aDireita: Boolean = false) {
        val raiz = camada.parent as View
        val margem = (barra.layoutParams as ViewGroup.MarginLayoutParams).marginStart
        barra.translationX = if (aDireita) (raiz.width - barra.layoutParams.width - 2 * margem).toFloat() else 0f
        lembrarDoLugar(linha, copia)
        if (ponto != null) {
            topoDaLinha = ponto
            alturaDaLinha = 0
            lugarDaCopia.removeAllViews()
        }
        barra.removeAllViews()
        val vistas = opcoes.map { if (it == null) inflar(R.layout.item_traco, barra) else montar(it) }
        // As linhas têm altura fixa, então dá para medir antes de ir para a tela.
        for (vista in vistas) barra.addView(vista)
        abrir(barra)
        // A mais usada fica junto do dedo, que está embaixo.
        if (lugar.acima) {
            barra.removeAllViews()
            for (vista in vistas.reversed()) barra.addView(vista)
        }
    }

    /** Vem depois das opções e fica junto do mesmo item. */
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
        // As linhas têm altura fixa. Se não couberem todas, a última aparece pela metade.
        val raiz = camada.parent as View
        val cabe = raiz.height - raiz.paddingTop - raiz.paddingBottom - (72 * densidade).toInt()
        val linha = destinos.size.let { if (it == 0) 0 else itens.getChildAt(0).layoutParams.height }
        val inteiras = linha * destinos.size
        rolagem.layoutParams.height = if (inteiras <= cabe) inteiras else (cabe / linha) * linha - linha / 2
        rolagem.requestLayout()
        rolagem.scrollTo(0, 0)
        abrir(painel)
    }

    private fun montar(opcao: Opcao): View {
        val vista = inflar(R.layout.item_opcao, barra)
        vista.findViewById<TextView>(R.id.nome).setText(opcao.texto)
        vista.findViewById<ImageView>(R.id.icone).setImageResource(opcao.icone)
        aoTocar(vista, opcao.acao)
        return vista
    }

    private fun aoTocar(vista: View, acao: () -> Unit) = vista.setOnClickListener {
        if (fechar()) acao()
    }

    private fun lembrarDoLugar(linha: View, copia: View) {
        val raiz = camada.parent as View
        val daLinha = IntArray(2)
        val daRaiz = IntArray(2)
        // Pelo pai e pela posição: a linha está encolhida pelo dedo, e isso mudaria a conta.
        (linha.parent as View).getLocationInWindow(daLinha)
        raiz.getLocationInWindow(daRaiz)
        topoDaLinha = daLinha[1] + linha.top + linha.translationY.toInt() - daRaiz[1] - raiz.paddingTop
        alturaDaLinha = linha.height

        cresce = copia !is Espelho
        copia.setBackgroundResource(R.drawable.capa)
        copia.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        lugarDaCopia.removeAllViews()
        lugarDaCopia.addView(copia, FrameLayout.LayoutParams(linha.width, linha.height))
        lugarDaCopia.translationX = (daLinha[0] + linha.left - daRaiz[0] - raiz.paddingLeft).toFloat()
        lugarDaCopia.translationY = topoDaLinha.toFloat()
        lugarDaCopia.pivotX = 90 * densidade
        lugarDaCopia.pivotY = alturaDaLinha / 2f
    }

    private fun abrir(vista: View) {
        val raiz = camada.parent as View
        val tela = raiz.height - raiz.paddingTop - raiz.paddingBottom
        aberta = vista
        barra.visibility = if (vista === barra) View.VISIBLE else View.GONE
        painel.visibility = if (vista === painel) View.VISIBLE else View.GONE
        camada.visibility = View.VISIBLE
        camada.recebeToques = true
        vista.measure(
            View.MeasureSpec.makeMeasureSpec(vista.layoutParams.width.coerceAtLeast(0), View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.UNSPECIFIED
        )
        lugar = lugarDoMenu(topoDaLinha, alturaDaLinha, vista.measuredHeight, tela, (8 * densidade).toInt())
        // Cresce a partir do ícone do item.
        vista.pivotX = 28 * densidade
        vista.pivotY = if (lugar.acima) vista.measuredHeight.toFloat() else 0f
        caixa.encaixar(0f)
        movimento.ir(caixa, 1f, 0.3f, 0.86f)
        movimento.ir(fundo, 1f, 0.3f)
        pintar()
    }

    private fun pintar() {
        val quanto = fundo.x.coerceIn(0f, 1f)
        sombra.alpha = (255 * ESCURO * quanto).toInt()
        lugarDaCopia.alpha = quanto
        lugarDaCopia.scaleX = if (cresce) 1f + 0.02f * quanto else 1f
        lugarDaCopia.scaleY = lugarDaCopia.scaleX

        val resto = (if (lugar.acima) 14 else -14) * densidade * (1f - caixa.x)
        aberta.translationY = lugar.y + resto
        aberta.scaleX = 0.74f + 0.26f * caixa.x
        aberta.scaleY = aberta.scaleX
        aberta.alpha = trecho(caixa.x, 0f, 0.3f)

        if (abertas || !fundo.parada || !caixa.parada || camada.visibility != View.VISIBLE) return
        camada.visibility = View.GONE
        lugarDaCopia.removeAllViews()
    }

    private companion object {
        /** Quanto o resto da tela escurece com as opções abertas. */
        const val ESCURO = 0.72f
    }
}
