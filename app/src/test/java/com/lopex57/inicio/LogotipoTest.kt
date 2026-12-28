package com.lopex57.inicio

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Logotipos inteiros e nítidos, sem celular. Cada teste desenha um ícone simples
 * na mesa de trabalho, de 432 pontos, e olha os pontos que iriam para a tela.
 */
class LogotipoTest {
    private val lado = 432

    /** Quantos pontos da mesa valem 1 dp do ícone, que tem 108 dp de lado. */
    private val dp = lado / 108f

    private val vermelho = 0xFFD03020.toInt()
    private val branco = 0xFFFFFFFF.toInt()
    private val azul = 0xFF1040C0.toInt()

    /** Pinta uma forma por cima do que já existe, com a borda suave. Medidas em dp, a partir do centro. */
    private fun IntArray.pintar(cor: Int, dentro: (Float, Float) -> Boolean): IntArray {
        val saida = copyOf()
        for (y in 0 until lado) for (x in 0 until lado) {
            var cobertos = 0
            for (j in 0 until 4) for (i in 0 until 4) {
                val px = (x + (i + 0.5f) / 4 - lado / 2f) / dp
                val py = (y + (j + 0.5f) / 4 - lado / 2f) / dp
                if (dentro(px, py)) cobertos++
            }
            if (cobertos == 0) continue
            val alfa = (cor ushr 24) * cobertos / 16
            val antes = this[y * lado + x]
            val alfaAntes = antes ushr 24
            val alfaDepois = alfa + alfaAntes * (255 - alfa) / 255
            fun canal(desloca: Int): Int {
                val c = (cor shr desloca) and 255
                val a = (antes shr desloca) and 255
                return if (alfaDepois == 0) 0 else (c * alfa + a * alfaAntes * (255 - alfa) / 255) / alfaDepois
            }
            saida[y * lado + x] = (alfaDepois shl 24) or (canal(16) shl 16) or (canal(8) shl 8) or canal(0)
        }
        return saida
    }

    private fun cheio(cor: Int) = IntArray(lado * lado) { cor }
    private fun vazio() = IntArray(lado * lado)
    private fun disco(raio: Float, cx: Float = 0f, cy: Float = 0f) = { x: Float, y: Float -> hypot(x - cx, y - cy) <= raio }
    private fun bloco(x0: Float, y0: Float, x1: Float, y1: Float) = { x: Float, y: Float -> x >= x0 && x < x1 && y >= y0 && y < y1 }

    private fun opacidade(ponto: Int) = ponto ushr 24
    private fun claridade(ponto: Int) = (ponto and 255) * (ponto ushr 24) / 255

    /** Os limites do que aparece em uma imagem pronta: esquerda, topo, direita, base. */
    private fun limitesDe(pontos: IntArray, n: Int): IntArray {
        var x0 = n; var y0 = n; var x1 = -1; var y1 = -1
        for (y in 0 until n) for (x in 0 until n) if (opacidade(pontos[y * n + x]) > 0) {
            x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y)
        }
        return intArrayOf(x0, y0, x1, y1)
    }

    private fun conferirFolga(pontos: IntArray, n: Int) {
        val (x0, y0, x1, y1) = limitesDe(pontos, n).toList()
        val folga = minOf(minOf(x0, y0), minOf(n - 1 - x1, n - 1 - y1))
        assertTrue("sobraram só $folga pontos em volta, de $n", folga >= n * 7 / 100)
    }

    // ---------- Nada cortado ----------

    @Test fun simboloMaiorQueAAreaVisivelApareceInteiro() {
        val fundo = cheio(vermelho)
        // Um anel de 104 dp, com 8 de espessura: passa dos 72 que normalmente aparecem.
        val arte = dasCamadas(fundo.pintar(branco) { x, y -> hypot(x, y) in 44f..52f }, fundo, lado)!!
        val pronto = arte.emTamanho(90)
        conferirFolga(pronto, 90)
        val (x0, y0, x1, y1) = limitesDe(pronto, 90).toList()
        assertTrue("o anel ficou ${x1 - x0 + 1} por ${y1 - y0 + 1}", abs((x1 - x0) - (y1 - y0)) <= 1)
        // A parte do quadrado que um anel inteiro ocupa.
        val soma = pronto.sumOf { opacidade(it) } / 255f
        val quadrado = (x1 - x0 + 1) * (y1 - y0 + 1)
        assertEquals(Math.PI * (52 * 52 - 44 * 44) / (104 * 104), (soma / quadrado).toDouble(), 0.01)
    }

    @Test fun simboloDeUmaCorMaiorQueAAreaVisivelApareceInteiro() {
        val arte = deUmaCor(vazio().pintar(branco, bloco(-50f, -20f, 50f, 20f)), lado)!!
        conferirFolga(arte.emTamanho(85), 85)
    }

    @Test fun simboloForaDoCentroNaoPerdeUmLado() {
        val fundo = cheio(azul)
        val arte = dasCamadas(fundo.pintar(branco, bloco(-50f, -8f, 0f, 8f)), fundo, lado)!!
        conferirFolga(arte.emTamanho(90), 90)
    }

    /** A soma do que aparece é a mesma antes e depois: nenhum pedaço se perde. */
    @Test fun nenhumPedacoSePerdeEmFormasSorteadas() {
        val sorte = Random(7)
        repeat(60) { vez ->
            var pontos = vazio()
            repeat(1 + sorte.nextInt(4)) {
                val x = sorte.nextFloat() * 90 - 45
                val y = sorte.nextFloat() * 90 - 45
                val r = 2 + sorte.nextFloat() * (50 - max(abs(x), abs(y)))
                pontos = if (sorte.nextBoolean()) pontos.pintar(branco, disco(r.coerceAtMost(53 - max(abs(x), abs(y))), x, y))
                else pontos.pintar(branco, bloco(x - r / 2, y - r / 3, x + r / 2, y + r / 3))
            }
            val arte = deUmaCor(pontos, lado)!!
            for (n in intArrayOf(85, 90, 249)) {
                val pronto = arte.emTamanho(n)
                conferirFolga(pronto, n)
                val escala = arte.enquadrar(n).tamanho / n
                val antes = pontos.sumOf { opacidade(it).toDouble() }
                val depois = pronto.sumOf { opacidade(it).toDouble() } * escala * escala
                assertEquals("sorteio $vez em $n pontos", 1.0, depois / antes, 0.01)
            }
        }
    }

    // ---------- O que já estava bom não muda ----------

    @Test fun simboloDeTamanhoNormalContinuaIgual() {
        val fundo = cheio(vermelho)
        val arte = dasCamadas(fundo.pintar(branco, disco(24f)), fundo, lado)!!
        val (x0, _, x1, _) = limitesDe(arte.emTamanho(90), 90).toList()
        // Até a 1.4, a imagem mostrava 108 / 1,3 dp do ícone.
        assertEquals(48 * 1.3 / 108 * 90, (x1 - x0 + 1).toDouble(), 1.5)
    }

    @Test fun detalhesDoSimboloViramTransparencia() {
        val fundo = cheio(branco)
        val completo = fundo.pintar(0xFF202020.toInt(), disco(28f)).pintar(0xFF909090.toInt(), disco(12f))
        val pronto = dasCamadas(completo, fundo, lado)!!.emTamanho(90)
        val meio = opacidade(pronto[45 * 90 + 45])
        val volta = opacidade(pronto[45 * 90 + 45 + 17])
        assertTrue("meio $meio, volta $volta", meio in 80..170 && volta > 240)
    }

    // ---------- Nitidez ----------

    @Test fun saiNoTamanhoExatoDaTela() {
        val arte = deUmaCor(vazio().pintar(branco, disco(30f)), lado)!!
        for (n in intArrayOf(60, 85, 90, 249)) assertEquals(n * n, arte.emTamanho(n).size)
    }

    @Test fun bordaRetaCaiEmPontosInteiros() {
        // Medidas que não dariam conta redonda na tela.
        val arte = deUmaCor(vazio().pintar(branco, bloco(-23.4f, -17.1f, 24.2f, 16.3f)), lado)!!
        for (n in intArrayOf(85, 90)) {
            val pronto = arte.emTamanho(n)
            val linha = n / 2 * n
            val x0 = (0 until n).first { opacidade(pronto[linha + it]) >= 128 }
            val x1 = (0 until n).last { opacidade(pronto[linha + it]) >= 128 }
            val y0 = (0 until n).first { opacidade(pronto[it * n + n / 2]) >= 128 }
            // Cada borda é um degrau só: cheio de um lado, vazio do outro.
            val degraus = listOf(
                "esquerda" to (linha + x0 to linha + x0 - 1),
                "direita" to (linha + x1 to linha + x1 + 1),
                "topo" to (y0 * n + n / 2 to (y0 - 1) * n + n / 2)
            )
            for ((lado, pontos) in degraus) {
                val dentro = opacidade(pronto[pontos.first])
                val fora = opacidade(pronto[pontos.second])
                assertTrue("$lado em $n: $dentro por dentro e $fora por fora", dentro > 230 && fora < 26)
            }
        }
    }

    @Test fun contornoTemUmPontoDeLarguraMesmoNoTamanhoGrande() {
        val arte = deUmaCor(vazio().pintar(branco, disco(30f)), lado)!!
        val n = 249
        val pronto = arte.emTamanho(n)
        val linha = n / 2 * n
        val intermediarios = (0 until n / 2).count { opacidade(pronto[linha + it]) in 13..242 }
        assertTrue("o contorno tem $intermediarios pontos de largura", intermediarios <= 2)
    }

    // ---------- Ícones que trazem o próprio fundo ----------

    @Test fun imagemInteiraNaCamadaDaFrenteNaoDeixaAnelEmVolta() {
        val fundo = cheio(vermelho)
        val completo = cheio(vermelho).pintar(branco, disco(20f))
        val pronto = dasCamadas(completo, fundo, lado)!!.emTamanho(90)
        val (x0, y0, x1, y1) = limitesDe(pronto, 90).toList()
        assertTrue("há pontos fora do símbolo: $x0 $y0 $x1 $y1", x1 - x0 < 46 && y1 - y0 < 46)
    }

    @Test fun frenteComFundoDeOutraCorViraSimbolo() {
        val completo = cheio(azul).pintar(branco, disco(22f))
        assertNull("a frente cobre tudo", dasCamadas(completo, cheio(branco), lado))
        val arte = daImagem(completo, areaVisivel(lado), lado)!!
        val pronto = arte.emTamanho(90)
        assertEquals(255, opacidade(pronto[45 * 90 + 45]))
        assertEquals(44 * 1.3 / 108 * 90, limitesDe(pronto, 90).let { it[2] - it[0] + 1.0 }, 1.5)
    }

    @Test fun fundoEmDegradeTambemESeparado() {
        val completo = IntArray(lado * lado) { val t = it / lado * 200 / lado; (0xFF shl 24) or (30 + t shl 16) or (60 shl 8) or (230 - t) }
            .pintar(branco, disco(22f))
        assertNotNull(daImagem(completo, areaVisivel(lado), lado))
    }

    @Test fun iconeAntigoDeCantosArredondadosViraSimbolo() {
        val placa = { x: Float, y: Float -> val q = max(0f, abs(x) - 38); val w = max(0f, abs(y) - 38); hypot(q, w) <= 10f }
        val pontos = vazio().pintar(azul, placa).pintar(branco, disco(26f))
        val arte = doIconeAntigo(pontos, lado)
        val pronto = arte.emTamanho(90)
        conferirFolga(pronto, 90)
        assertEquals("o fundo tinha de sumir", 0, opacidade(pronto[45 * 90 + 45 - 34]))
        assertEquals(255, opacidade(pronto[45 * 90 + 45]))
        assertEquals(255, pronto[45 * 90 + 45] and 255)
    }

    @Test fun simboloQueEncostaNaBeiradaMostraOIconeInteiro() {
        // Uma faixa que atravessa o ícone: sem o fundo, pareceria cortada.
        val completo = cheio(azul).pintar(branco, bloco(-60f, -10f, 60f, 10f))
        assertNull(dasCamadas(completo, cheio(azul), lado))
        assertNull(daImagem(completo, areaVisivel(lado), lado))
        val pronto = inteiro(completo, areaVisivel(lado), lado).emTamanho(90)
        conferirFolga(pronto, 90)
        assertEquals("o fundo tem de aparecer", 255, opacidade(pronto[20 * 90 + 45]))
    }

    /** Antes, o quadradinho cinza mostrava só 84% da área visível. */
    @Test fun iconeInteiroMostraTodaAAreaVisivel() {
        val completo = cheio(0xFF000000.toInt()).pintar(branco, bloco(-36f, -6f, -33f, 6f)).pintar(branco, bloco(33f, -6f, 36f, 6f))
        val pronto = inteiro(completo, areaVisivel(lado), lado).emTamanho(90)
        val (x0, _, x1, _) = limitesDe(pronto, 90).toList()
        assertTrue(claridade(pronto[45 * 90 + x0 + 1]) > 200)
        assertTrue(claridade(pronto[45 * 90 + x1 - 1]) > 200)
        assertTrue(claridade(pronto[45 * 90 + 45]) < 90)
    }

    @Test fun logotipoDivididoEntreAsCamadasApareceInteiro() {
        val fundo = cheio(azul).pintar(branco, bloco(-24f, -20f, -6f, 20f))
        val completo = fundo.pintar(branco, bloco(6f, -20f, 24f, 20f))
        val pronto = dasCamadas(completo, fundo, lado)!!.emTamanho(90)
        val linha = 45 * 90 + 45
        assertEquals("a metade que está no fundo", 255, opacidade(pronto[linha - 12]))
        assertEquals("a metade que está na frente", 255, opacidade(pronto[linha + 12]))
    }

    @Test fun sombraFracaAteABeiradaNaoAtrapalha() {
        val fundo = cheio(vermelho)
        val completo = fundo.pintar(0x18000000) { x, y -> abs(x - y) < 20 && x > 0 }.pintar(branco, disco(24f))
        val pronto = dasCamadas(completo, fundo, lado)!!.emTamanho(90)
        val (x0, _, x1, _) = limitesDe(pronto, 90).toList()
        assertEquals(48 * 1.3 / 108 * 90, x1 - x0 + 1.0, 1.5)
    }

    /** A sombra é o fundo mais escuro. Na tela preta, ela viraria um clarão borrado. */
    @Test fun sombraEmVoltaDoSimboloNaoViraClarao() {
        val verde = intArrayOf(46, 158, 80)
        fun comSombra(forca: (Float) -> Float) = IntArray(lado * lado) {
            val r = hypot(it % lado + 0.5f - lado / 2f, it / lado + 0.5f - lado / 2f) / dp
            val luz = 1 - forca(r)
            (0xFF shl 24) or ((verde[0] * luz).toInt() shl 16) or ((verde[1] * luz).toInt() shl 8) or (verde[2] * luz).toInt()
        }
        val fundo = comSombra { 0f }
        val completo = comSombra { r -> (0.4f * (1 - (r - 22) / 9)).coerceIn(0f, 0.4f) }.pintar(branco, disco(22f))
        val pronto = dasCamadas(completo, fundo, lado)!!.emTamanho(90)
        // Dois pontos depois da borda do disco já não pode haver nada.
        val raio = 22 * 1.3f / 108 * 90
        val clarao = pronto.indices.filter { hypot(it % 90 + 0.5f - 45, it / 90 + 0.5f - 45) > raio + 2 }.maxOf { opacidade(pronto[it]) }
        assertTrue("sobrou um clarão de $clarao em 255", clarao <= 8)
    }

    @Test fun parteEscuraELisaDoLogotipoNaoEConfundidaComSombra() {
        val fundo = cheio(0xFF40A060.toInt())
        val completo = fundo.pintar(0xFF2D7043.toInt(), bloco(-24f, -12f, 24f, 12f)).pintar(branco, disco(9f))
        val pronto = dasCamadas(completo, fundo, lado)!!.emTamanho(90)
        assertTrue("sumiu: ${opacidade(pronto[45 * 90 + 45 + 18])}", opacidade(pronto[45 * 90 + 45 + 18]) > 30)
    }

    @Test fun simboloPretoNaoPerdeOContornoSuave() {
        val fundo = cheio(branco)
        val pronto = dasCamadas(fundo.pintar(0xFF000000.toInt(), disco(24f)), fundo, lado)!!.emTamanho(90)
        val soma = pronto.sumOf { opacidade(it) } / 255.0
        val raio = 24 * 1.3 / 108 * 90
        assertEquals(1.0, soma / (Math.PI * raio * raio), 0.03)
    }

    @Test fun desenhoDeUmaCorTodoCheioNaoServe() {
        assertNull(deUmaCor(cheio(branco), lado))
        assertNull(deUmaCor(vazio(), lado))
    }

    // ---------- Origem pequena ----------

    @Test fun origemPequenaAmpliadaContinuaComContornoFirme() {
        // Um ícone de 72 pontos, esticado para a mesa com o filtro comum do Android.
        val pequeno = 72
        val origem = IntArray(pequeno * pequeno) {
            val x = it % pequeno + 0.5f - pequeno / 2f
            val y = it / pequeno + 0.5f - pequeno / 2f
            (255 * (20.5f - hypot(x, y)).coerceIn(0f, 1f)).toInt() shl 24 or 0xFFFFFF
        }
        val esticado = IntArray(lado * lado) {
            val x = ((it % lado + 0.5f) * pequeno / lado - 0.5f).coerceIn(0f, pequeno - 1.001f)
            val y = ((it / lado + 0.5f) * pequeno / lado - 0.5f).coerceIn(0f, pequeno - 1.001f)
            val i = x.toInt(); val j = y.toInt(); val u = x - i; val v = y - j
            fun a(q: Int, w: Int) = opacidade(origem[w * pequeno + q])
            val alfa = (a(i, j) * (1 - u) + a(i + 1, j) * u) * (1 - v) + (a(i, j + 1) * (1 - u) + a(i + 1, j + 1) * u) * v
            alfa.toInt() shl 24 or 0xFFFFFF
        }
        val n = 249
        fun largura(pontos: IntArray) = (0 until n / 2).count { opacidade(pontos[n / 2 * n + it]) in 13..242 }
        val comum = largura(deUmaCor(esticado, lado)!!.emTamanho(n))
        val firme = largura(deUmaCor(esticado, lado, origem = pequeno)!!.emTamanho(n))
        assertTrue("sem o ajuste já estava bom: $comum", comum >= 3)
        assertTrue("o contorno ficou com $firme pontos", firme <= 2)
    }
}
