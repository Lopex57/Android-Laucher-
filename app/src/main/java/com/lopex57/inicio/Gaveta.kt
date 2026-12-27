package com.lopex57.inicio

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * O movimento entre a tela inicial e a lista de aplicativos. A tela anda junto
 * com o dedo e, ao soltar, termina sozinha partindo da velocidade dele.
 *
 * Só faz contas com posições e tempos, sem depender do Android, para poder ser
 * testada sem celular (veja GavetaTest). Os tempos são em nanossegundos.
 *
 * @param curso quanto o dedo anda para ir de uma tela à outra, em pontos
 * @param folga movimento mínimo para deixar de ser um toque, em pontos
 * @param impulso velocidade a partir da qual vale o sentido do dedo, em pontos por segundo
 */
class Gaveta(
    private val curso: Float,
    private val folga: Float,
    private val impulso: Float,
    private val lista: Lista
) {
    /** O que a gaveta precisa saber e pedir à lista de aplicativos. */
    interface Lista {
        /** Verdadeiro quando não há nada escondido acima. */
        val noTopo: Boolean

        /** Rola estes pontos: positivo mostra o que está abaixo. */
        fun rolar(pontos: Int)

        /** Deixa a lista rolando sozinha, em pontos por segundo. */
        fun lancar(velocidade: Int)
    }

    /** Vai de 0, com a tela inicial inteira, até [curso], com a lista inteira. */
    var abertura = 0f
        private set

    /** Onde a gaveta está ou, durante o movimento, para onde ela vai. */
    var aberta = false
        private set

    val parada: Boolean
        get() = !noDedo && mola == null

    private var mola: Mola? = null
    private var inicioDaMola = 0L

    private var esperando = false
    private var noDedo = false
    private var agarrada = false
    private var andou = false
    private var naLista = false
    private var listaRolou = false
    private var devolveAte = 0L
    private var sobra = 0f

    private var inicioX = 0f
    private var inicioY = 0f
    private var ultimoY = 0f

    /** O dedo encostou. Verdadeiro se ele segurou a tela no meio do caminho. */
    fun tocar(x: Float, y: Float, naLista: Boolean): Boolean {
        inicioX = x
        inicioY = y
        ultimoY = y
        this.naLista = naLista && aberta
        listaRolou = false
        andou = false
        devolveAte = 0L
        sobra = 0f
        // Quase no lugar, a tela termina na hora e o toque vale para o que está embaixo dele.
        if (mola != null && abs(destino() - abertura) <= folga) encaixar(aberta)
        agarrada = mola != null
        noDedo = agarrada
        esperando = !agarrada
        mola = null
        return agarrada
    }

    /** O dedo andou. Verdadeiro se ele está movendo a gaveta, e não o que está embaixo. */
    fun mover(x: Float, y: Float, agora: Long): Boolean {
        val anterior = ultimoY
        ultimoY = y
        if (abs(y - inicioY) > folga) andou = true
        if (noDedo) {
            arrastar(y - anterior, agora)
            return true
        }
        if (!esperando) return false

        val desceu = y - inicioY
        val minimo = max(folga, abs(x - inicioX))
        if (naLista && !lista.noTopo) listaRolou = true
        // Conta a partir de onde a folga acabou, para a tela não começar com um salto.
        val partida = when {
            // Na tela inicial, só para cima.
            !aberta -> if (-desceu >= minimo) min(inicioY - folga, anterior) else return false
            // A lista vinha rolando com este dedo e chegou ao topo: a tela continua dali.
            listaRolou -> if (lista.noTopo && y > anterior) anterior else return false
            else -> if (desceu >= minimo) max(inicioY + folga, anterior) else return false
        }
        esperando = false
        noDedo = true
        arrastar(y - partida, agora)
        return true
    }

    /** Outro dedo assumiu o arrasto nesta altura da tela. */
    fun trocarDeDedo(y: Float) {
        ultimoY = y
    }

    /** O dedo saiu, com esta velocidade: positiva para baixo. */
    fun soltar(velocidade: Float, agora: Long) {
        esperando = false
        if (!noDedo) return
        noDedo = false
        if (naLista && abertura == curso) {
            // O dedo estava rolando a lista: ela segue sozinha.
            lista.lancar((-velocidade).toInt())
            return encaixar(true)
        }
        val distancia = abs(abertura - destino())
        val vaiAbrir = when {
            agarrada && !andou -> aberta
            agora < devolveAte -> true
            abs(velocidade) >= impulso -> velocidade < 0
            agarrada -> abertura > curso / 2
            else -> if (distancia > curso / 3) !aberta else aberta
        }
        assentar(vaiAbrir, -velocidade, agora)
    }

    /** O Android tomou o gesto para ele: a tela volta para onde estava. */
    fun cancelar(agora: Long) {
        esperando = false
        if (!noDedo) return
        noDedo = false
        assentar(aberta, 0f, agora)
    }

    /** Vai até uma das telas sem o dedo, como no botão de voltar. */
    fun irPara(aberta: Boolean, agora: Long) {
        val embalo = mola?.velocidade(segundos(agora)) ?: 0f
        esperando = false
        noDedo = false
        assentar(aberta, embalo, agora)
    }

    /** Vai até uma das telas de uma vez, sem movimento. */
    fun encaixar(aberta: Boolean) {
        this.aberta = aberta
        esperando = false
        noDedo = false
        mola = null
        abertura = destino()
    }

    /** Avança o movimento até este instante. */
    fun quadro(agora: Long) {
        val mola = mola ?: return
        val tempo = segundos(agora)
        abertura = mola.posicao(tempo).coerceIn(0f, curso)
        if (mola.chegou(tempo)) encaixar(aberta)
    }

    private fun arrastar(desceu: Float, agora: Long) {
        if (naLista && abertura == curso && (desceu < 0 || !lista.noTopo)) {
            rolar(-desceu)
            return
        }
        // Quem só queria chegar ao topo da lista não deve sair dela sem querer.
        if (listaRolou && abertura == curso) devolveAte = agora + PAUSA
        val nova = abertura - desceu
        abertura = nova.coerceIn(0f, curso)
        if (naLista && nova > curso) rolar(nova - curso)
    }

    private fun rolar(pontos: Float) {
        listaRolou = true
        sobra += pontos
        val inteiros = sobra.toInt()
        sobra -= inteiros
        if (inteiros != 0) lista.rolar(inteiros)
    }

    private fun assentar(aberta: Boolean, velocidade: Float, agora: Long) {
        this.aberta = aberta
        inicioDaMola = agora
        mola = if (abertura == destino()) null else Mola(abertura, destino(), velocidade)
    }

    private fun destino(): Float = if (aberta) curso else 0f

    private fun segundos(agora: Long): Float = max(0L, agora - inicioDaMola) / 1e9f

    private companion object {
        /** O launcher do Android usa a mesma espera quando um gesto passa de uma tela para outra. */
        const val PAUSA = 200_000_000L
    }
}

/**
 * Uma mola que chega ao destino sem balançar. A posição sai de uma fórmula do
 * tempo, então o movimento é o mesmo em telas de 60 ou de 144 quadros por segundo.
 */
private class Mola(partida: Float, private val destino: Float, velocidade: Float) {
    private val distancia = partida - destino
    private val ritmo = velocidade + RAPIDEZ * distancia

    fun posicao(tempo: Float): Float = destino + falta(tempo)

    fun velocidade(tempo: Float): Float =
        (ritmo - RAPIDEZ * (distancia + ritmo * tempo)) * exp(-RAPIDEZ * tempo)

    /** Chegou, ou passou do destino por ter vindo rápido demais. */
    fun chegou(tempo: Float): Boolean {
        val falta = falta(tempo)
        return falta * distancia <= 0 || (abs(falta) < 0.5f && abs(velocidade(tempo)) < 30f)
    }

    private fun falta(tempo: Float): Float = (distancia + ritmo * tempo) * exp(-RAPIDEZ * tempo)

    private companion object {
        /** Quanto maior, mais rápido. Com 22, quase tudo acontece em um quarto de segundo. */
        const val RAPIDEZ = 22f
    }
}
