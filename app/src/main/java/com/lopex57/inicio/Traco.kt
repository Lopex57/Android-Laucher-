package com.lopex57.inicio

import kotlin.math.abs
import kotlin.math.max

/** Diferença mínima para um ponto contar como parte do símbolo (de 0 a 255). */
private const val DIFERENCA_MINIMA = 20

/**
 * Separa o símbolo do fundo de um ícone e o devolve em branco: quanto mais
 * diferente do fundo, mais opaco. Assim os detalhes viram transparência.
 *
 * Recebe os pontos do ícone completo e os do fundo sozinho. Devolve nulo quando
 * não há um símbolo claro, como em ícones que são uma foto ou cobrem tudo.
 */
fun tracoBranco(completo: IntArray, fundo: IntArray): IntArray? {
    val diferencas = IntArray(completo.size) { diferenca(completo[it], fundo[it]) }
    val histograma = IntArray(256)
    var pontos = 0
    for (d in diferencas) if (d >= DIFERENCA_MINIMA) {
        histograma[d]++
        pontos++
    }
    val cobertura = pontos.toFloat() / completo.size
    if (cobertura < 0.02f || cobertura > 0.60f) return null

    // Os 30% mais diferentes ficam totalmente brancos.
    var teto = 255
    var somados = histograma[255]
    while (somados < pontos * 0.30f && teto > DIFERENCA_MINIMA + 1) somados += histograma[--teto]

    val faixa = max(1, teto - DIFERENCA_MINIMA)
    return IntArray(completo.size) {
        val opacidade = ((diferencas[it] - DIFERENCA_MINIMA) * 255 / faixa).coerceIn(0, 255)
        (opacidade shl 24) or 0xFFFFFF
    }
}

private fun diferenca(a: Int, b: Int): Int = max(
    abs((a shr 16 and 255) - (b shr 16 and 255)),
    max(abs((a shr 8 and 255) - (b shr 8 and 255)), abs((a and 255) - (b and 255)))
)
