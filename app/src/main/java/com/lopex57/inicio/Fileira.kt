package com.lopex57.inicio

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import kotlin.math.abs

/** O que vai em uma linha da [Fileira]. */
class Item(
    val chave: String,
    /** Muda quando a mesma chave passa a ter outro desenho: uma pasta e o cabeçalho dela. */
    val papel: Int = 0,
    val preencher: (View) -> Unit,
    val tocar: (View) -> Unit,
    val segurar: ((View) -> Unit)? = null
)

/**
 * Os itens do início ou de uma pasta aberta na lista, que deslizam de um lugar para outro em vez de trocar de uma vez.
 *
 * Cada linha é reconhecida pela chave. Quem continua desliza até o lugar novo, quem sai
 * some, e só então quem entra aparece, para os nomes não se cruzarem. Como cada uma anda
 * com a sua [Mola], dá para abrir e fechar uma pasta sem esperar o movimento terminar.
 *
 * Todas as linhas ficam no alto da [area] e só mudam de posição e de transparência, que a
 * placa de vídeo aplica sem montar a tela de novo.
 */
class Fileira(
    private val area: FrameLayout,
    private val inflar: () -> View,
    /** Avisa a cada quadro quanto o resto da tela deve aparecer: menos enquanto um item é arrastado. */
    private val aoPintar: (Float) -> Unit
) {
    private class Linha(val vista: View, var item: Item) {
        val icone: ImageView = vista.findViewById(R.id.icone)
        var lugar = 0

        /** O alto da linha, contado da base da fileira: sempre negativo. */
        val y = Mola(precisao = 0.5f)

        /** O caminho da entrada ou da saída, de 0 a 1, e a transparência em que começou. */
        val vez = Mola(1f)
        var comecou = 1f
        var sai = false
        var espera = 0f

        /** A troca de desenho. Na metade, com o ícone apagado, entra o novo. */
        val troca = Mola(1f)
        var trocando = false
        var vestir: (() -> Unit)? = null

        /** De 0 a 1, o quanto a linha da pasta já saiu da frente desta. */
        var livre = 1f

        val forca: Float
            get() = if (sai) comecou * (1f - trecho(vez.x, 0f, 0.28f))
            else comecou + (1f - comecou) * livre * trecho(vez.x, 0.34f + espera, 0.78f + espera)
    }

    private val densidade = area.resources.displayMetrics.density
    private val movimento = Movimento(::pintar)
    private val linhas = ArrayList<Linha>()

    /** A linha da pasta que abriu ou fechou por último. */
    private var daPasta: Linha? = null

    /** O item que está no dedo ou voltando para o lugar. */
    private var solta: Linha? = null
    private var partida = 0f
    private val capa = Mola()
    private val outros = Mola(1f)

    val quantos: Int
        get() = linhas.count { !it.sai }

    /** Verdadeiro enquanto um item está no dedo. */
    var arrastando = false
        private set

    val parada: Boolean
        get() = linhas.all { it.y.parada && it.vez.parada && !it.trocando }

    fun tem(chave: String): Boolean = linhas.any { it.item.chave == chave }

    /** A altura de cada linha, em pontos. */
    var altura = 0
        set(valor) {
            if (field == valor) return
            field = valor
            for (linha in linhas) {
                medir(linha.vista)
                if (!linha.sai) linha.y.encaixar(alvo(linha.lugar, quantos))
            }
            arrumar()
        }

    val total: Int
        get() = quantos * altura

    /** Fica só com este item, no lugar em que ele já aparecia em outra parte da tela. */
    fun comecar(item: Item, y: Float) {
        limpar()
        criar(item).y.encaixar(y)
        arrumar()
    }

    fun limpar() {
        pousar()
        arrastando = false
        daPasta = null
        linhas.clear()
        area.removeAllViews()
    }

    /**
     * Mostra estes itens.
     *
     * @param pasta a chave da pasta que está abrindo ou fechando: os itens dela saem de lá
     *     ou voltam para lá
     * @param desceu quanto a base da fileira muda de lugar agora, em pontos
     * @param pousa onde a pasta que fecha termina, se não for no lugar dela na fileira
     */
    fun mostrar(
        itens: List<Item>, comMovimento: Boolean, pasta: String? = null, abre: Boolean = false,
        desceu: Int = 0, pousa: Float? = null
    ) {
        val antes = linhas.associateBy { it.item.chave }
        if (desceu != 0) for (linha in linhas) linha.y.deslocar(-desceu.toFloat())
        if (pasta != null) daPasta = antes[pasta]
        val origem = antes[pasta]?.y?.x
        val lugarAntigo = antes[pasta]?.lugar ?: 0
        val lugarNovo = itens.indexOfFirst { it.chave == pasta }

        for (linha in linhas) {
            if (linha.sai || itens.any { it.chave == linha.item.chave }) continue
            sair(linha)
            val destino = when {
                pasta == null -> linha.y.x
                abre -> linha.y.x + desvio(linha.lugar < lugarAntigo)
                else -> pousa ?: alvo(lugarNovo, itens.size)
            }
            movimento.ir(linha.y, destino, 0.38f)
        }
        for ((i, item) in itens.withIndex()) {
            val alvo = pousa?.takeIf { item.chave == pasta } ?: alvo(i, itens.size)
            val velha = antes[item.chave]
            val linha = velha ?: criar(item)
            linha.lugar = i
            if (velha == null) {
                linha.y.encaixar(when {
                    pasta == null -> alvo
                    abre -> origem ?: alvo
                    else -> alvo + desvio(i < lugarNovo)
                })
                entrar(linha, 0f, if (abre) minOf(i * 0.03f, 0.2f) else 0f)
            } else {
                vestir(linha, item, comMovimento)
                if (linha.sai) entrar(linha, linha.forca, 0f)
            }
            if (linha === solta && arrastando) continue
            if (comMovimento) movimento.ir(linha.y, alvo, 0.38f)
            else if (linha.y.destino != alvo) linha.y.encaixar(alvo)
        }
        if (!comMovimento) {
            for (linha in linhas) if (linha.sai || linha.comecou < 1f) linha.vez.encaixar(1f)
        }
        arrumar()
    }

    // ---------- Mudar a ordem ----------

    /**
     * Solta um item da fileira para ele seguir o dedo. A [forca] é a que os outros têm
     * agora, para não haver um clarão ao fechar as opções.
     */
    fun pegar(chave: String, forca: Float): Boolean {
        val linha = linhas.firstOrNull { it.item.chave == chave && !it.sai } ?: return false
        pousar()
        solta = linha
        arrastando = true
        partida = linha.y.x
        linha.vista.background = area.context.getDrawable(R.drawable.capa)?.mutate()
        linha.vista.translationZ = 1f
        linha.vista.pivotX = 90 * densidade
        linha.vista.pivotY = altura / 2f
        capa.encaixar(1f)
        outros.encaixar(forca)
        movimento.ir(outros, 0.68f, 0.3f)
        pintar()
        return true
    }

    /** O dedo andou isto desde que pegou o item. Verdadeiro se ele trocou de lugar. */
    fun levar(andou: Float): Boolean {
        val linha = solta ?: return false
        val n = quantos
        val y = partida + andou
        val dentro = y.coerceIn(alvo(0, n), alvo(n - 1, n))
        linha.y.encaixar(dentro + elastico(y - dentro, 900 * densidade))
        val lugar = lugarAoArrastar(dentro - alvo(0, n), altura, n)
        val mudou = lugar != linha.lugar
        if (mudou) {
            val fila = emOrdem().toMutableList()
            fila.remove(linha)
            fila.add(lugar, linha)
            for ((i, outra) in fila.withIndex()) {
                outra.lugar = i
                if (outra !== linha) movimento.ir(outra.y, alvo(i, n), 0.3f, 0.9f)
            }
        }
        pintar()
        return mudou
    }

    /** Solta o item com a velocidade do dedo e devolve a ordem em que tudo ficou. */
    fun soltar(velocidade: Float): List<String> {
        val linha = solta ?: return emptyList()
        arrastando = false
        movimento.ir(linha.y, alvo(linha.lugar, quantos), 0.34f, 0.82f, velocidade)
        movimento.ir(capa, 0f, 0.4f)
        movimento.ir(outros, 1f, 0.34f)
        return emOrdem().map { it.item.chave }
    }

    private fun emOrdem(): List<Linha> = linhas.filter { !it.sai }.sortedBy { it.lugar }

    private fun pousar() {
        solta?.vista?.let {
            it.background = null
            it.translationZ = 0f
            it.scaleX = 1f
            it.scaleY = 1f
        }
        solta = null
    }

    // ---------- Linhas ----------

    private fun alvo(lugar: Int, quantos: Int): Float = -(quantos - lugar) * altura.toFloat()

    /** Os itens que dão lugar aos da pasta se afastam um pouco dela. */
    private fun desvio(acima: Boolean): Float = (if (acima) -36 else 36) * densidade

    private fun criar(item: Item): Linha {
        val vista = inflar()
        val linha = Linha(vista, item)
        // A sombra seria preta sobre preto: só daria trabalho.
        vista.outlineProvider = null
        medir(vista)
        area.addView(vista)
        linhas += linha
        // Quem ainda está surgindo não responde, para dois toques seguidos em uma pasta não
        // abrirem um aplicativo sem querer.
        vista.setOnClickListener { if (linha.forca > 0.6f) linha.item.tocar(it) }
        vista.setOnLongClickListener {
            val segurar = linha.item.segurar
            if (segurar != null && linha.forca > 0.6f) segurar(it)
            segurar != null
        }
        vestir(linha, item, false)
        return linha
    }

    private fun medir(vista: View) {
        vista.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, altura)
    }

    private fun vestir(linha: Linha, item: Item, suave: Boolean) {
        val outroPapel = item.papel != linha.item.papel
        linha.item = item
        if (!suave || !outroPapel) {
            if (linha.vestir != null && suave) linha.vestir = { item.preencher(linha.vista) }
            else {
                linha.vestir = null
                item.preencher(linha.vista)
            }
            return
        }
        // Parte da transparência em que o ícone está, se já houver uma troca no meio.
        val forca = if (linha.trocando) abs(2 * linha.troca.x - 1) else 1f
        linha.troca.encaixar((1 - forca) / 2)
        linha.trocando = true
        linha.vestir = { item.preencher(linha.vista) }
        movimento.ir(linha.troca, 1f, 0.34f)
    }

    private fun entrar(linha: Linha, forca: Float, espera: Float) {
        linha.sai = false
        linha.vista.isClickable = true
        linha.vista.isLongClickable = true
        linha.vista.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        percorrer(linha, forca, espera)
    }

    private fun sair(linha: Linha) {
        val forca = linha.forca
        linha.sai = true
        // Sem isto, a linha que some receberia toques no lugar da que ficou embaixo dela.
        linha.vista.isClickable = false
        linha.vista.isLongClickable = false
        linha.vista.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        percorrer(linha, forca, 0f)
    }

    private fun percorrer(linha: Linha, forca: Float, espera: Float) {
        linha.comecou = forca
        linha.espera = espera
        linha.vez.encaixar(0f)
        movimento.ir(linha.vez, 1f, 0.38f)
    }

    /** Reserva o lugar das linhas que ficam e põe todas onde devem estar agora. */
    private fun arrumar() {
        if (area.layoutParams.height != total) {
            area.layoutParams.height = total
            area.requestLayout()
        }
        pintar()
    }

    private fun pintar() {
        for (linha in linhas.filter { it.sai && it.forca == 0f }) {
            if (linha === solta) pousar()
            linhas -= linha
            area.removeView(linha.vista)
        }
        val chegou = solta
        if (chegou != null && !arrastando && capa.parada && chegou.y.parada) pousar()

        val base = total
        for (linha in linhas) {
            if (linha.vez.parada && !linha.sai) linha.comecou = 1f
            val vista = linha.vista
            vista.translationY = base + linha.y.x
            linha.livre = espacoLivre(linha)
            vista.alpha = linha.forca * (if (linha === solta) 1f else outros.x.coerceIn(0f, 1f))
            if (linha.trocando) trocarDesenho(linha)
        }
        solta?.vista?.let {
            val quanto = capa.x.coerceIn(0f, 1f)
            it.background?.alpha = (255 * quanto).toInt()
            it.scaleX = 1f + 0.02f * quanto
            it.scaleY = 1f + 0.02f * quanto
        }
        aoPintar(outros.x.coerceIn(0f, 1f))
    }

    /** Quem está entrando espera a linha da pasta passar, para os nomes não se cruzarem. */
    private fun espacoLivre(linha: Linha): Float {
        val pasta = daPasta
        if (pasta == null || pasta === linha || linha.sai || linha.comecou == 1f) return 1f
        return trecho(abs(linha.y.x - pasta.y.x) / altura, 0.5f, 0.95f)
    }

    private fun trocarDesenho(linha: Linha) {
        val x = linha.troca.x
        if (x >= 0.5f) {
            linha.vestir?.invoke()
            linha.vestir = null
        }
        linha.icone.alpha = abs(2 * x - 1).coerceIn(0f, 1f)
        linha.icone.translationX = if (x < 0.5f) 0f else (2 - 2 * x) * 8 * densidade
        if (!linha.troca.parada) return
        linha.trocando = false
        linha.icone.alpha = 1f
        linha.icone.translationX = 0f
    }
}
