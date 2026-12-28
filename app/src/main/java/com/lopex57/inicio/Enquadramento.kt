package com.lopex57.inicio

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// Leva um logotipo da mesa de trabalho, que é grande, para o tamanho exato em que
// ele aparece. Só contas, sem nada do Android, para poder ser testado no computador.

/** Um pedaço quadrado da mesa: o canto de cima à esquerda e o tamanho, em pontos dela. */
class Enquadramento(val x: Float, val y: Float, val tamanho: Float)

/** Um retângulo de pontos. [x1] e [y1] já são o primeiro ponto de fora. */
class Area(val x0: Int, val y0: Int, val x1: Int, val y1: Int) {
    val largura: Int get() = x1 - x0
    val altura: Int get() = y1 - y0
}

/**
 * Um logotipo pronto para virar imagem em qualquer tamanho.
 *
 * [opacidade] vai de 0 a 255. [tom] é a claridade de cada ponto, ou nulo quando tudo
 * é branco. [area] contém tudo o que é visível, e é ela que garante que nada seja
 * cortado: o quadro cresce até ela caber com folga.
 */
class Arte(
    private val lado: Int,
    private val opacidade: IntArray,
    private val tom: IntArray?,
    private val area: Area,
    /** Centro do ícone original, respeitado enquanto o símbolo couber. */
    private val meioX: Float,
    private val meioY: Float,
    /** Tamanho do quadro quando o símbolo cabe nele. */
    private val quadroNormal: Float,
    /** Parte do quadro que o símbolo pode ocupar, de 0 a 1. */
    private val ocupacao: Float,
    /** Arredondamento dos cantos da [area], como parte do lado dela. */
    private val canto: Float = 0f,
    /** Quantos pontos a imagem original tinha no espaço da mesa inteira. */
    private val origem: Int = lado
) {
    /** Escolhe o pedaço da mesa que vai para uma imagem de [destino] pontos. */
    fun enquadrar(destino: Int): Enquadramento {
        val maior = max(area.largura, area.altura).toFloat()
        val medida = max(bordas[2] - bordas[0], bordas[3] - bordas[1])
        // O lado maior passa a ocupar um número inteiro de pontos da tela.
        val naTela = max(1f, arredondar(medida * destino / max(quadroNormal, maior / ocupacao)))
        val tamanho = medida * destino / naTela
        val folga = tamanho * (1 - ocupacao) / 2
        val x = comecar(area.x0, area.x1, meioX, tamanho, folga)
        val y = comecar(area.y0, area.y1, meioY, tamanho, folga)
        // As bordas de cima e da esquerda caem na divisa entre dois pontos da tela,
        // e as linhas retas ficam firmes em vez de se espalharem por dois.
        val ponto = tamanho / destino
        return Enquadramento(
            bordas[0] - arredondar((bordas[0] - x) / ponto) * ponto,
            bordas[1] - arredondar((bordas[1] - y) / ponto) * ponto,
            tamanho
        )
    }

    /**
     * Onde o símbolo começa e termina, em frações de ponto: esquerda, topo, direita e
     * base. Se o primeiro ponto está meio pintado, a borda passa pelo meio dele.
     */
    private val bordas: FloatArray = run {
        fun coluna(x: Int) = (area.y0 until area.y1).maxOf { opacidade[it * lado + x] }
        fun linha(y: Int) = (area.x0 until area.x1).maxOf { opacidade[y * lado + it] }
        fun vazio(fora: Int, dentro: Int) = if (dentro > fora) 1 - fora.toFloat() / dentro else 0f
        if (area.largura < 3 || area.altura < 3) {
            floatArrayOf(area.x0.toFloat(), area.y0.toFloat(), area.x1.toFloat(), area.y1.toFloat())
        } else floatArrayOf(
            area.x0 + vazio(coluna(area.x0), coluna(area.x0 + 1)),
            area.y0 + vazio(linha(area.y0), linha(area.y0 + 1)),
            area.x1 - vazio(coluna(area.x1 - 1), coluna(area.x1 - 2)),
            area.y1 - vazio(linha(area.y1 - 1), linha(area.y1 - 2))
        )
    }

    /** Usa o centro do ícone; se um lado não couber, centraliza o próprio símbolo. */
    private fun comecar(de: Int, ate: Int, meio: Float, tamanho: Float, folga: Float): Float {
        val inicio = meio - tamanho / 2
        val cabe = de >= inicio + folga && ate <= inicio + tamanho - folga
        return if (cabe) inicio else (de + ate - tamanho) / 2
    }

    /** Os pontos da imagem pronta, com [destino] de lado, para ser mostrada sem esticar. */
    fun emTamanho(destino: Int): IntArray {
        val quadro = enquadrar(destino)
        val ponto = quadro.tamanho / destino
        // Se a imagem original é menor que o necessário, o contorno sairia borrado.
        val ampliacao = lado.toFloat() / origem / ponto
        val firme = ampliacao > AMPLIACAO_ACEITA
        val alcance = ceil(lado.toFloat() / origem).toInt()
        val formas = if (firme) firmar(opacidade, lado, alcance, ampliacao) else opacidade
        val claros = if (firme && tom != null) firmar(tom, lado, alcance, ampliacao) else tom

        val alfa = reduzir(lado, quadro, destino) { formas[it].toFloat() }
        val claridade = claros?.let { t -> reduzir(lado, quadro, destino) { formas[it] * t[it] / 255f } }
        return IntArray(destino * destino) { i ->
            val a = alfa[i]
            val t = if (claridade == null) 255 else if (a <= 0f) 0 else inteiroAte255(claridade[i] * 255f / a)
            val final = inteiroAte255(a * cobertura(i % destino, i / destino, quadro, ponto))
            if (final == 0) 0 else (final shl 24) or (t shl 16) or (t shl 8) or t
        }
    }

    /** Quanto de um ponto da tela fica dentro dos cantos arredondados, de 0 a 1. */
    private fun cobertura(x: Int, y: Int, quadro: Enquadramento, ponto: Float): Float {
        if (canto == 0f) return 1f
        val meiaLargura = area.largura / ponto / 2
        val meiaAltura = area.altura / ponto / 2
        val raio = canto * 2 * min(meiaLargura, meiaAltura)
        val dx = abs(x + 0.5f - (area.x0 - quadro.x) / ponto - meiaLargura) - meiaLargura + raio
        val dy = abs(y + 0.5f - (area.y0 - quadro.y) / ponto - meiaAltura) - meiaAltura + raio
        if (dx <= 0 || dy <= 0) return 1f
        return (raio - hypot(dx, dy) + 0.5f).coerceIn(0f, 1f)
    }

    private companion object {
        /** Até aqui, esticar a imagem original não chega a aparecer. */
        const val AMPLIACAO_ACEITA = 1.1f
    }
}

private fun arredondar(valor: Float): Float = floor(valor + 0.5f)

private fun inteiroAte255(valor: Float): Int = (valor + 0.5f).toInt().coerceIn(0, 255)

/**
 * Média por área: cada ponto da tela recebe a média exata do pedaço da mesa que ele
 * cobre. O filtro comum olha só quatro pontos e, ao diminuir muito, pula os outros.
 */
private inline fun reduzir(lado: Int, quadro: Enquadramento, destino: Int, valor: (Int) -> Float): FloatArray {
    val ponto = quadro.tamanho / destino
    val colunas = Partes(quadro.x, ponto, destino, lado)
    val linhas = Partes(quadro.y, ponto, destino, lado)
    val primeira = linhas.primeiro.min()
    val ultima = linhas.ultimo.max()
    val saida = FloatArray(destino * destino)
    val faixa = FloatArray(destino)
    // Primeiro na horizontal, uma linha da mesa por vez, e já somando na vertical.
    var j0 = 0
    for (y in primeira..ultima) {
        for (i in 0 until destino) {
            var soma = 0f
            for (x in colunas.primeiro[i]..colunas.ultimo[i]) soma += valor(y * lado + x) * colunas.peso(i, x)
            faixa[i] = soma
        }
        while (j0 < destino && linhas.ultimo[j0] < y) j0++
        var j = j0
        while (j < destino && linhas.primeiro[j] <= y) {
            if (linhas.ultimo[j] >= y) {
                val peso = linhas.peso(j, y)
                val inicio = j * destino
                for (i in 0 until destino) saida[inicio + i] += faixa[i] * peso
            }
            j++
        }
    }
    return saida
}

/** Quais pontos da mesa cada ponto da tela cobre, em uma direção, e quanto de cada um. */
private class Partes(private val origem: Float, private val passo: Float, destino: Int, lado: Int) {
    val primeiro = IntArray(destino) { floor(origem + it * passo).toInt().coerceAtLeast(0) }
    val ultimo = IntArray(destino) { (ceil(origem + (it + 1) * passo).toInt() - 1).coerceAtMost(lado - 1) }

    fun peso(i: Int, ponto: Int): Float {
        val de = origem + i * passo
        return max(0f, min(de + passo, ponto + 1f) - max(de, ponto.toFloat())) / passo
    }
}

/**
 * Refaz o contorno de uma imagem que foi ampliada. Em volta de cada ponto, acha o mais
 * claro e o mais escuro e aproxima o ponto do lado em que ele já está. Os tons lisos
 * não mudam, porque neles não há diferença em volta.
 */
private fun firmar(valores: IntArray, lado: Int, alcance: Int, ampliacao: Float): IntArray {
    val menores = extremos(valores, lado, alcance) { a, b -> min(a, b) }
    val maiores = extremos(valores, lado, alcance) { a, b -> max(a, b) }
    val forca = ampliacao * 1.5f
    return IntArray(valores.size) {
        val menor = menores[it]
        val faixa = maiores[it] - menor
        if (faixa < 8) valores[it] else {
            val parte = (valores[it] - menor).toFloat() / faixa
            menor + (faixa * (0.5f + (parte - 0.5f) * forca).coerceIn(0f, 1f) + 0.5f).toInt()
        }
    }
}

/** O maior ou o menor valor em volta de cada ponto, até [alcance] pontos de distância. */
private inline fun extremos(valores: IntArray, lado: Int, alcance: Int, escolher: (Int, Int) -> Int): IntArray {
    val deitado = IntArray(valores.size)
    for (y in 0 until lado) for (x in 0 until lado) {
        var e = valores[y * lado + x]
        for (k in max(0, x - alcance)..min(lado - 1, x + alcance)) e = escolher(e, valores[y * lado + k])
        deitado[y * lado + x] = e
    }
    val saida = IntArray(valores.size)
    for (y in 0 until lado) for (x in 0 until lado) {
        var e = deitado[y * lado + x]
        for (k in max(0, y - alcance)..min(lado - 1, y + alcance)) e = escolher(e, deitado[k * lado + x])
        saida[y * lado + x] = e
    }
    return saida
}
