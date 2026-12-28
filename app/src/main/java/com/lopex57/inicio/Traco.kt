package com.lopex57.inicio

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Separa o símbolo do resto do ícone. Recebe o ícone já desenhado em uma mesa quadrada
// de pontos e devolve uma [Arte]. Só contas, sem nada do Android.
//
// A mesa representa a camada inteira de um ícone, com 108 dp de lado. No celular,
// normalmente só aparecem os 72 do meio, e o resto é reserva para o recorte.

/** No tamanho normal, a imagem mostra 83 dos 108 dp da camada. */
private const val PARTE_NORMAL = 1 / 1.3f

/** O símbolo ocupa no máximo esta parte da imagem, e sempre sobra uma borda vazia. */
private const val OCUPACAO_DO_SIMBOLO = 0.82f

/** O mesmo, para o ícone que aparece inteiro, com fundo. */
private const val OCUPACAO_DO_INTEIRO = 0.84f

/** Raio dos cantos do ícone inteiro, como parte do lado dele. */
private const val CANTO_DO_INTEIRO = 0.285f

/** Diferença mínima para um ponto contar como parte do símbolo (de 0 a 255). */
private const val DIFERENCA_MINIMA = 20

private const val COBERTURA_MINIMA = 0.025f
private const val COBERTURA_MAXIMA = 0.80f

/** Os 72 dp do meio. */
fun areaVisivel(lado: Int): Area {
    val borda = (lado / 6f + 0.5f).toInt()
    return Area(borda, borda, lado - borda, lado - borda)
}

/**
 * O desenho de uma cor que o próprio aplicativo traz. Só a transparência importa.
 * Nulo quando ele está vazio ou é uma mancha que cobre tudo.
 */
fun deUmaCor(pontos: IntArray, lado: Int, origem: Int = lado): Arte? {
    val opacidade = IntArray(pontos.size) { i -> (pontos[i] ushr 24).let { if (it < 8) 0 else it } }
    val area = limites(opacidade, lado) ?: return null
    if (parteDaBeirada(opacidade, lado) < 0.5f) return simbolo(opacidade, area, lado, origem)

    // Vai até a beirada: é um fundo cheio com o símbolo vazado.
    val visivel = areaVisivel(lado)
    var cheios = 0
    for (y in visivel.y0 until visivel.y1) for (x in visivel.x0 until visivel.x1) {
        if (opacidade[y * lado + x] > 127) cheios++
    }
    if (cheios > visivel.largura * visivel.altura * 0.97f) return null
    return comCantos(opacidade, null, visivel, lado, origem)
}

/**
 * Sem desenho próprio: compara o ícone [completo] com o [fundo] dele e fica só com o que
 * mudou. Nulo quando não há um símbolo solto, como em ícones que são uma foto.
 */
fun dasCamadas(completo: IntArray, fundo: IntArray, lado: Int, origem: Int = lado): Arte? {
    val visivel = areaVisivel(lado)
    // Parte do logotipo pode estar no fundo. Nesse caso, compara com a cor lisa em volta.
    if (temDesenho(fundo, visivel, lado)) daImagem(completo, visivel, lado, origem)?.let { return it }

    val diferencas = IntArray(completo.size) { diferenca(completo[it], fundo[it]) }
    tirarSombra(diferencas, lado, origem) { ehEscurecido(completo[it], fundo[it]) }
    val opacidade = emBranco(diferencas, visivel.largura * visivel.altura, contrasteMinimo = 24) ?: return null
    // O que encosta na beirada da camada continua para fora dela e pareceria cortado.
    if (parteDaBeirada(opacidade, lado) > 0.005f) return null
    return simbolo(opacidade, limites(opacidade, lado) ?: return null, lado, origem)
}

/**
 * Ícone em uma imagem só: descobre a cor do fundo pela volta da [area] e fica com o que é
 * diferente dela. Nulo se a volta não for lisa, porque aí o símbolo passaria do limite.
 */
fun daImagem(pontos: IntArray, area: Area, lado: Int, origem: Int = lado): Arte? {
    val opacidade = naPlaca(pontos, Placa.retangular(area, lado), lado, origem) ?: return null
    return simbolo(opacidade, limites(opacidade, lado) ?: return null, lado, origem)
}

/** Ícone antigo, sem camadas: uma imagem com o fundo recortado ou com o desenho solto. */
fun doIconeAntigo(pontos: IntArray, lado: Int, origem: Int = lado): Arte {
    val alfa = IntArray(pontos.size) { i -> (pontos[i] ushr 24).let { if (it < 8) 0 else it } }
    val tudo = limites(alfa, lado) ?: Area(0, 0, lado, lado)
    val placa = Placa.achar(pontos, lado)
    if (placa != null) naPlaca(pontos, placa, lado, origem)?.let { opacidade ->
        // O fundo de um ícone antigo faz o papel dos 72 dp visíveis dos novos.
        val quadro = max(tudo.largura, tudo.altura) * 1.5f * PARTE_NORMAL
        val area = limites(opacidade, lado) ?: return@let
        return Arte(
            lado, opacidade, null, area, (tudo.x0 + tudo.x1) / 2f, (tudo.y0 + tudo.y1) / 2f,
            quadro, OCUPACAO_DO_SIMBOLO, origem = origem
        )
    }
    return Arte(
        lado, alfa, emCinza(pontos), tudo, (tudo.x0 + tudo.x1) / 2f, (tudo.y0 + tudo.y1) / 2f,
        0f, OCUPACAO_DO_INTEIRO, origem = origem
    )
}

/** Último recurso, para fotos: o ícone todo, em cinza e com os cantos arredondados. */
fun inteiro(pontos: IntArray, area: Area, lado: Int, origem: Int = lado): Arte =
    comCantos(IntArray(pontos.size) { pontos[it] ushr 24 }, emCinza(pontos), area, lado, origem)

private fun simbolo(opacidade: IntArray, area: Area, lado: Int, origem: Int): Arte =
    Arte(lado, opacidade, null, area, lado / 2f, lado / 2f, lado * PARTE_NORMAL, OCUPACAO_DO_SIMBOLO, origem = origem)

private fun comCantos(opacidade: IntArray, tom: IntArray?, area: Area, lado: Int, origem: Int): Arte {
    val dentro = IntArray(opacidade.size) {
        val x = it % lado
        val y = it / lado
        if (x >= area.x0 && x < area.x1 && y >= area.y0 && y < area.y1) opacidade[it] else 0
    }
    return Arte(lado, dentro, tom, area, lado / 2f, lado / 2f, 0f, OCUPACAO_DO_INTEIRO, CANTO_DO_INTEIRO, origem)
}

/** Tira a cor e clareia sem estourar: o preto vira cinza e o branco continua branco. */
private fun emCinza(pontos: IntArray): IntArray = IntArray(pontos.size) {
    val p = pontos[it]
    val claridade = 0.213f * (p shr 16 and 255) + 0.715f * (p shr 8 and 255) + 0.072f * (p and 255)
    (51 + claridade * 0.8f + 0.5f).toInt().coerceAtMost(255)
}

// ---------- Contas de apoio ----------

private fun limites(opacidade: IntArray, lado: Int): Area? {
    var x0 = lado
    var y0 = lado
    var x1 = 0
    var y1 = 0
    for (y in 0 until lado) {
        val linha = y * lado
        var de = 0
        while (de < lado && opacidade[linha + de] == 0) de++
        if (de == lado) continue
        var ate = lado
        while (opacidade[linha + ate - 1] == 0) ate--
        x0 = min(x0, de)
        x1 = max(x1, ate)
        y0 = min(y0, y)
        y1 = y + 1
    }
    return if (y1 == 0) null else Area(x0, y0, x1, y1)
}

/** Parte da beirada da mesa que está pintada, de 0 a 1. */
private fun parteDaBeirada(opacidade: IntArray, lado: Int): Float {
    var pintados = 0
    val fim = lado - 1
    for (i in 0 until lado) {
        if (opacidade[i] > 0) pintados++
        if (opacidade[fim * lado + i] > 0) pintados++
        if (opacidade[i * lado] > 0) pintados++
        if (opacidade[i * lado + fim] > 0) pintados++
    }
    return pintados / (4f * lado)
}

/**
 * Quanto mais diferente do fundo, mais opaco. Assim os detalhes viram transparência.
 * Nulo quando o que mudou é quase nada ou quase tudo.
 */
private fun emBranco(diferencas: IntArray, areaDeReferencia: Int, contrasteMinimo: Int): IntArray? {
    val histograma = IntArray(256)
    var pontos = 0
    for (d in diferencas) if (d >= DIFERENCA_MINIMA) {
        histograma[d]++
        pontos++
    }
    if (pontos == 0) return null

    // Os 30% mais diferentes ficam totalmente brancos.
    var teto = 255
    var somados = histograma[255]
    while (somados < pontos * 0.30f && teto > DIFERENCA_MINIMA + 1) somados += histograma[--teto]
    if (teto < contrasteMinimo) return null

    // Diferenças muito menores que a do símbolo são sombra ou variação do fundo.
    val piso = max(DIFERENCA_MINIMA, teto / 8)
    val faixa = max(1, teto - piso)
    var visiveis = 0
    val opacidade = IntArray(diferencas.size) {
        val o = ((diferencas[it] - piso) * 255 / faixa).coerceIn(0, 255)
        if (o > 0) visiveis++
        o
    }
    val cobertura = visiveis.toFloat() / areaDeReferencia
    return if (cobertura < COBERTURA_MINIMA || cobertura > COBERTURA_MAXIMA) null else opacidade
}

private fun diferenca(a: Int, b: Int): Int = max(
    abs((a shr 16 and 255) - (b shr 16 and 255)),
    max(abs((a shr 8 and 255) - (b shr 8 and 255)), abs((a and 255) - (b and 255)))
)

/** O ponto é o próprio fundo, só que até metade mais escuro, sem mudar de cor. */
private fun ehEscurecido(ponto: Int, fundo: Int): Boolean {
    val r = fundo shr 16 and 255
    val g = fundo shr 8 and 255
    val b = fundo and 255
    val claro = max(r, max(g, b))
    if (claro < 40) return false
    val luz = max(ponto shr 16 and 255, max(ponto shr 8 and 255, ponto and 255)).toFloat() / claro
    if (luz < 0.5f || luz >= 1f) return false
    return abs((ponto shr 16 and 255) - r * luz) <= 12 && abs((ponto shr 8 and 255) - g * luz) <= 12 &&
        abs((ponto and 255) - b * luz) <= 12
}

/**
 * Apaga a sombra em volta do símbolo. Na tela preta, "diferente do fundo" vira branco, e
 * a sombra viraria um clarão. Ela é o fundo escurecido em muitos graus, do forte ao nada;
 * uma parte escura do logotipo tem quase toda o mesmo tom, e por isso fica.
 */
private inline fun tirarSombra(diferencas: IntArray, lado: Int, origem: Int, escurecido: (Int) -> Boolean) {
    // 0 = igual ao fundo, 1 = fundo escurecido, 2 = símbolo.
    val tipo = ByteArray(diferencas.size) {
        if (diferencas[it] < DIFERENCA_MINIMA) 0 else if (escurecido(it)) 1 else 2
    }
    // O contorno suave de um símbolo escuro também é o fundo escurecido. Ele fica.
    val perto = vizinhos(tipo, lado, 1 + (lado + origem - 1) / origem)
    val graus = IntArray(258)
    var total = 0
    for (i in tipo.indices) if (tipo[i].toInt() == 1 && !perto[i]) {
        graus[diferencas[i] + 1]++
        total++
    }
    if (total == 0) return
    val maisComum = (1..256).maxOf { graus[it - 1] + graus[it] + graus[it + 1] }
    if (maisComum > total * 0.30f) return
    for (i in tipo.indices) if (tipo[i].toInt() == 1 && !perto[i]) diferencas[i] = 0
}

/** Quais pontos estão a até [alcance] pontos de algum do símbolo, na horizontal e na vertical. */
private fun vizinhos(tipo: ByteArray, lado: Int, alcance: Int): BooleanArray {
    val deitado = BooleanArray(tipo.size)
    for (y in 0 until lado) {
        var ate = -1
        for (x in 0 until lado) if (tipo[y * lado + x].toInt() == 2) {
            for (k in max(ate + 1, x - alcance)..min(lado - 1, x + alcance)) deitado[y * lado + k] = true
            ate = min(lado - 1, x + alcance)
        }
    }
    val saida = BooleanArray(tipo.size)
    for (x in 0 until lado) {
        var ate = -1
        for (y in 0 until lado) if (deitado[y * lado + x]) {
            for (k in max(ate + 1, y - alcance)..min(lado - 1, y + alcance)) saida[k * lado + x] = true
            ate = min(lado - 1, y + alcance)
        }
    }
    return saida
}

/** Se o fundo, sozinho, já tem algo além de uma cor lisa ou de um degradê. */
private fun temDesenho(fundo: IntArray, area: Area, lado: Int): Boolean {
    val placa = Placa.retangular(area, lado)
    val liso = Liso.naVolta(fundo, placa, lado)
    var diferentes = 0
    for (y in area.y0 until area.y1) for (x in area.x0 until area.x1) {
        if (diferenca(fundo[y * lado + x], liso.cor(x, y)) >= DIFERENCA_MINIMA) diferentes++
    }
    return diferentes > area.largura * area.altura * 0.02f
}

/** A opacidade do que é diferente do fundo dentro da [placa], se a volta dela for lisa. */
private fun naPlaca(pontos: IntArray, placa: Placa, lado: Int, origem: Int): IntArray? {
    val liso = Liso.naVolta(pontos, placa, lado)
    var tamanho = 0
    val diferencas = IntArray(pontos.size)
    for (y in placa.area.y0 until placa.area.y1) for (x in placa.area.x0 until placa.area.x1) {
        if (!placa.contem(x, y)) continue
        tamanho++
        diferencas[y * lado + x] = diferenca(pontos[y * lado + x], liso.cor(x, y))
    }
    tirarSombra(diferencas, lado, origem) { ehEscurecido(pontos[it], liso.cor(it % lado, it / lado)) }
    val opacidade = emBranco(diferencas, tamanho, contrasteMinimo = 60) ?: return null

    // Se algo aparece na volta, o símbolo a atravessa e sairia cortado.
    var atravessa = false
    placa.volta { x, y -> if (opacidade[y * lado + x] > 0) atravessa = true }
    if (atravessa) return null

    // Um véu fraco por toda parte é um fundo irregular, e não um símbolo.
    var fracos = 0
    var visiveis = 0
    for (o in opacidade) if (o > 0) {
        visiveis++
        if (o < 77) fracos++
    }
    return if (fracos > visiveis / 2) null else opacidade
}

/** A forma do fundo: onde ele começa e termina em cada linha e em cada coluna. */
private class Placa(
    val area: Area,
    private val esquerda: IntArray,
    private val direita: IntArray,
    private val topo: IntArray,
    private val base: IntArray
) {
    fun contem(x: Int, y: Int): Boolean = x >= esquerda[y] && x <= direita[y] && y >= topo[x] && y <= base[x]

    /** Percorre a linha que contorna a placa por dentro. */
    inline fun volta(fazer: (Int, Int) -> Unit) {
        for (y in area.y0 until area.y1) {
            if (contem(esquerda[y], y)) fazer(esquerda[y], y)
            if (contem(direita[y], y)) fazer(direita[y], y)
        }
        for (x in area.x0 until area.x1) {
            if (contem(x, topo[x])) fazer(x, topo[x])
            if (contem(x, base[x])) fazer(x, base[x])
        }
    }

    companion object {
        fun retangular(area: Area, lado: Int): Placa = Placa(
            area, IntArray(lado) { area.x0 }, IntArray(lado) { area.x1 - 1 },
            IntArray(lado) { area.y0 }, IntArray(lado) { area.y1 - 1 }
        )

        /**
         * Reconhece um fundo cheio, quadrado ou redondo, e o encolhe 5% para fugir do
         * brilho e da sombra da beirada. Nulo quando o desenho é solto.
         */
        fun achar(pontos: IntArray, lado: Int): Placa? {
            val esquerda = IntArray(lado) { lado }
            val direita = IntArray(lado) { -1 }
            val topo = IntArray(lado) { lado }
            val base = IntArray(lado) { -1 }
            var cheios = 0
            for (y in 0 until lado) for (x in 0 until lado) if (pontos[y * lado + x] ushr 24 >= 230) {
                cheios++
                esquerda[y] = min(esquerda[y], x)
                direita[y] = max(direita[y], x)
                topo[x] = min(topo[x], y)
                base[x] = max(base[x], y)
            }
            if (cheios == 0) return null
            val x0 = esquerda.min()
            val x1 = direita.max() + 1
            val y0 = topo.min()
            val y1 = base.max() + 1
            val largura = x1 - x0
            val altura = y1 - y0
            val espalhados = (0 until lado).sumOf { max(0, direita[it] - esquerda[it] + 1) }
            val quadrada = min(largura, altura) > max(largura, altura) * 0.8f
            val semBuracos = cheios > espalhados * 0.99f
            // Um círculo ocupa 78% do quadrado que o contém.
            if (!quadrada || !semBuracos || cheios < largura * altura * 0.74f) return null

            val recuo = max(2, (min(largura, altura) * 0.05f).toInt())
            for (i in 0 until lado) {
                esquerda[i] += recuo
                direita[i] -= recuo
                topo[i] += recuo
                base[i] -= recuo
            }
            return Placa(Area(x0 + recuo, y0 + recuo, x1 - recuo, y1 - recuo), esquerda, direita, topo, base)
        }
    }
}

/** Um fundo liso ou em degradê reto: a cor varia por igual em cada direção. */
private class Liso(private val c: FloatArray, private val meio: Float) {
    fun cor(x: Int, y: Int): Int {
        val u = x / meio - 1
        val v = y / meio - 1
        fun canal(k: Int) = (c[k] + c[k + 1] * u + c[k + 2] * v + 0.5f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (canal(0) shl 16) or (canal(3) shl 8) or canal(6)
    }

    companion object {
        /** Acha a cor que melhor explica a volta da placa, sem contar os pontos que destoam. */
        fun naVolta(pontos: IntArray, placa: Placa, lado: Int): Liso {
            val meio = lado / 2f
            val primeiro = ajustar(pontos, placa, lado, meio) { _, _ -> true }
            return ajustar(pontos, placa, lado, meio) { x, y ->
                diferenca(pontos[y * lado + x], primeiro.cor(x, y)) < 48
            }
        }

        private inline fun ajustar(
            pontos: IntArray, placa: Placa, lado: Int, meio: Float, vale: (Int, Int) -> Boolean
        ): Liso {
            // Mínimos quadrados: cor = a + b.u + c.v, para cada canal.
            val m = DoubleArray(6)
            val r = DoubleArray(9)
            placa.volta { x, y ->
                if (vale(x, y)) {
                    val u = (x / meio - 1).toDouble()
                    val v = (y / meio - 1).toDouble()
                    m[0] += 1.0; m[1] += u; m[2] += v
                    m[3] += u * u; m[4] += u * v; m[5] += v * v
                    val p = pontos[y * lado + x]
                    for (k in 0 until 3) {
                        val cor = (p shr (16 - 8 * k) and 255).toDouble()
                        r[k * 3] += cor; r[k * 3 + 1] += cor * u; r[k * 3 + 2] += cor * v
                    }
                }
            }
            return Liso(FloatArray(9).also { for (k in 0 until 3) resolver(m, r, k * 3, it) }, meio)
        }

        /** Resolve o sistema 3 por 3 pela regra de Cramer. */
        private fun resolver(m: DoubleArray, r: DoubleArray, k: Int, saida: FloatArray) {
            val (n, u, v) = m
            val uu = m[3]
            val uv = m[4]
            val vv = m[5]
            val det = n * (uu * vv - uv * uv) - u * (u * vv - uv * v) + v * (u * uv - uu * v)
            if (abs(det) < 1e-6) {
                saida[k] = if (n > 0) (r[k] / n).toFloat() else 0f
                return
            }
            val a = r[k]
            val b = r[k + 1]
            val c = r[k + 2]
            saida[k] = ((a * (uu * vv - uv * uv) - u * (b * vv - uv * c) + v * (b * uv - uu * c)) / det).toFloat()
            saida[k + 1] = ((n * (b * vv - uv * c) - a * (u * vv - uv * v) + v * (u * c - b * v)) / det).toFloat()
            saida[k + 2] = ((n * (uu * c - b * uv) - u * (u * c - b * v) + a * (u * uv - uu * v)) / det).toFloat()
        }
    }
}
