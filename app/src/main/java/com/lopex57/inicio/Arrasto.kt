package com.lopex57.inicio

import kotlin.math.abs

/**
 * Reconhece um arrasto vertical do dedo. Só faz contas com posições, sem
 * depender do Android.
 *
 * @param folga movimento mínimo para deixar de ser um toque, em pontos da tela
 * @param distancia movimento necessário para o gesto valer
 */
class Arrasto(private val folga: Float, private val distancia: Float) {
    enum class Resultado { NADA, COMECOU, COMPLETOU }

    private var inicioX = 0f
    private var inicioY = 0f
    private var sentido = 0
    private var descartado = true

    /** Verdadeiro do começo do arrasto até o dedo sair da tela. */
    var ativo = false
        private set

    /** [sentido]: -1 para cima, 1 para baixo, 0 para ignorar este toque. */
    fun tocar(x: Float, y: Float, sentido: Int) {
        inicioX = x
        inicioY = y
        this.sentido = sentido
        descartado = sentido == 0
        ativo = false
    }

    fun mover(x: Float, y: Float): Resultado {
        if (descartado) return Resultado.NADA
        val lado = abs(x - inicioX)
        val avanco = (y - inicioY) * sentido
        if (!ativo) {
            if (lado < folga && abs(avanco) < folga) return Resultado.NADA
            // Foi para o lado ou no sentido contrário: não é este gesto.
            if (avanco < folga || lado > avanco) {
                descartado = true
                return Resultado.NADA
            }
            ativo = true
            return Resultado.COMECOU
        }
        if (avanco < distancia) return Resultado.NADA
        descartado = true
        return Resultado.COMPLETOU
    }

    /** Dedo saiu, ou outro dedo encostou. */
    fun soltar() {
        descartado = true
        ativo = false
    }
}
