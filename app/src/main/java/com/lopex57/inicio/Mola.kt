package com.lopex57.inicio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Um valor que vai até o destino como se estivesse preso por uma mola. Como guarda a
 * velocidade, pode mudar de rumo a qualquer momento, sem salto nem tranco.
 *
 * Cada passo usa a fórmula exata, e não uma aproximação: o movimento é o mesmo em telas
 * de 60 ou de 144 quadros por segundo. Não depende do Android (veja FluidezTest).
 *
 * @param precisao a distância do destino que já não se percebe, na unidade do valor
 */
class Mola(x: Float = 0f, private val precisao: Float = 0.001f) {
    var x = x
        private set
    var velocidade = 0f
        private set
    var destino = x
        private set

    private var ritmo = 18f
    private var freio = 1f

    val parada: Boolean
        get() = x == destino && velocidade == 0f

    /**
     * Passa a ir para outro destino, a partir de onde está.
     *
     * @param tempo quanto o movimento dura aos olhos, em segundos
     * @param freio com 1 chega sem passar; com menos, passa um pouco e volta
     */
    fun ir(destino: Float, tempo: Float, freio: Float = 1f, velocidade: Float = this.velocidade) {
        this.destino = destino
        this.velocidade = velocidade
        this.freio = freio
        ritmo = 2 * PI.toFloat() / tempo
    }

    /** Vai de uma vez, sem movimento. */
    fun encaixar(x: Float) {
        this.x = x
        destino = x
        velocidade = 0f
    }

    /** O lugar de onde se mede mudou: o valor acompanha e o movimento continua. */
    fun deslocar(quanto: Float) {
        x += quanto
    }

    /** Avança estes segundos. */
    fun passar(tempo: Float) {
        if (parada) return
        val falta = x - destino
        val perda = exp(-freio * ritmo * tempo)
        if (freio >= 1f) {
            val embalo = velocidade + ritmo * falta
            x = destino + (falta + embalo * tempo) * perda
            velocidade = (velocidade - ritmo * embalo * tempo) * perda
        } else {
            val giro = ritmo * sqrt(1 - freio * freio)
            val embalo = (velocidade + freio * ritmo * falta) / giro
            val c = cos(giro * tempo)
            val s = sin(giro * tempo)
            x = destino + (falta * c + embalo * s) * perda
            velocidade = (velocidade * c - (freio * ritmo * velocidade + ritmo * ritmo * falta) / giro * s) * perda
        }
        if (abs(x - destino) < precisao && abs(velocidade) < precisao * 60) encaixar(destino)
    }
}
