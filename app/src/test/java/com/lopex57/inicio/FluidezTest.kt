package com.lopex57.inicio

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** As contas dos movimentos, das letras e do lugar das opções, sem precisar de um celular. */
class FluidezTest {
    private fun Mola.ateParar(quadro: Float = 1 / 120f): List<Float> {
        val posicoes = mutableListOf(x)
        while (!parada) {
            passar(quadro)
            posicoes += x
            assertTrue("não parou em 3 segundos", posicoes.size * quadro < 3)
        }
        return posicoes
    }

    // ---------- Mola ----------

    @Test fun `a mola chega ao destino sem passar dele`() {
        val mola = Mola(precisao = 0.5f)
        mola.ir(300f, tempo = 0.36f)
        val posicoes = mola.ateParar()
        assertEquals(300f, mola.x, 0f)
        assertTrue(posicoes.zipWithNext().all { (a, b) -> b >= a })
        assertTrue(posicoes.max() <= 300f)
    }

    @Test fun `com menos freio ela passa um pouco e volta`() {
        val mola = Mola(precisao = 0.5f)
        mola.ir(300f, tempo = 0.34f, freio = 0.82f)
        val maior = mola.ateParar().max()
        assertTrue("$maior", maior > 300f && maior < 312f)
        assertEquals(300f, mola.x, 0f)
    }

    @Test fun `mudar de rumo no meio nao da salto nem tranco`() {
        val mola = Mola(precisao = 0.5f)
        mola.ir(300f, tempo = 0.36f)
        repeat(8) { mola.passar(1 / 120f) }
        val x = mola.x
        val velocidade = mola.velocidade
        assertTrue(velocidade > 100f)
        mola.ir(0f, tempo = 0.36f)
        assertEquals(x, mola.x, 0f)
        assertEquals(velocidade, mola.velocidade, 0f)
        mola.passar(1 / 120f)
        assertTrue("ainda anda para o lado em que ia", mola.x > x)
        mola.ateParar()
        assertEquals(0f, mola.x, 0f)
    }

    @Test fun `o movimento e o mesmo em telas de 60 e de 144 quadros`() {
        for (freio in listOf(1f, 0.82f)) {
            val lenta = Mola(precisao = 0.01f)
            val rapida = Mola(precisao = 0.01f)
            for ((mola, quadros) in listOf(lenta to 60, rapida to 144)) {
                mola.ir(100f, tempo = 0.36f, freio = freio, velocidade = 500f)
                repeat(quadros / 6) { mola.passar(1f / quadros) }
            }
            assertEquals(lenta.x, rapida.x, 0.05f)
            assertEquals(lenta.velocidade, rapida.velocidade, 1f)
        }
    }

    @Test fun `deslocar muda o lugar sem mudar a velocidade`() {
        val mola = Mola(precisao = 0.5f)
        mola.ir(300f, tempo = 0.36f)
        mola.passar(0.05f)
        val x = mola.x
        val velocidade = mola.velocidade
        mola.deslocar(-40f)
        assertEquals(x - 40f, mola.x, 0.001f)
        assertEquals(velocidade, mola.velocidade, 0f)
    }

    // ---------- Contas de apoio ----------

    @Test fun `o trecho vai de zero a um e nao passa`() {
        assertEquals(0f, trecho(0.1f, 0.3f, 0.7f), 0f)
        assertEquals(0.5f, trecho(0.5f, 0.3f, 0.7f), 0.001f)
        assertEquals(1f, trecho(0.9f, 0.3f, 0.7f), 0f)
    }

    @Test fun `passar da beirada fica cada vez mais dificil`() {
        assertEquals(0f, elastico(0f, 1000f), 0f)
        assertTrue(elastico(100f, 1000f) in 40f..60f)
        val ganhos = (0..5).map { elastico((it + 1) * 100f, 1000f) - elastico(it * 100f, 1000f) }
        assertTrue(ganhos.zipWithNext().all { (a, b) -> b < a })
        assertEquals(-elastico(100f, 1000f), elastico(-100f, 1000f), 0f)
    }

    // ---------- Letras ----------

    @Test fun `cada letra aponta para o primeiro aplicativo dela`() {
        val nomes = listOf("99", "agenda", "ajustes", "banco", "camera", "carteira", "onibus")
        assertEquals(listOf("#" to 0, "A" to 1, "B" to 3, "C" to 4, "O" to 6), indice(nomes.map { letraDe(it) }).map { it.nome to it.primeiro })
    }

    @Test fun `uma letra aparece uma vez so, mesmo fora de ordem`() {
        assertEquals(listOf("#" to 0, "A" to 1, "B" to 2), indice(listOf("1a", "a", "b", "!c", "", "a2").map { letraDe(it) }).map { it.nome to it.primeiro })
        assertEquals(emptyList<Letra>(), indice(emptyList()))
    }

    @Test fun `o dedo escolhe a letra e nao sai da faixa`() {
        assertEquals(0, letraNoDedo(y = -30f, lado = 20f, quantas = 5))
        assertEquals(0, letraNoDedo(y = 19f, lado = 20f, quantas = 5))
        assertEquals(3, letraNoDedo(y = 60f, lado = 20f, quantas = 5))
        assertEquals(4, letraNoDedo(y = 900f, lado = 20f, quantas = 5))
    }

    @Test fun `as letras encolhem para caber`() {
        assertEquals(26, ladoDaLetra(quantas = 16, altura = 800, normal = 26))
        assertEquals(20, ladoDaLetra(quantas = 20, altura = 400, normal = 26))
    }

    @Test fun `ao percorrer, so a letra escolhida continua forte`() {
        assertEquals(1f, forcaDaLinha(letras = 1f, escolhida = true, encoberta = 0f), 0f)
        assertEquals(0.24f, forcaDaLinha(letras = 1f, escolhida = false, encoberta = 0f), 0.001f)
        assertEquals("embaixo da letra grande nada aparece", 0f, forcaDaLinha(1f, true, 1f), 0f)
        assertEquals("parada, a lista fica como sempre", 1f, forcaDaLinha(0f, false, 1f), 0f)
    }

    // ---------- Opções ----------

    @Test fun `as opcoes ficam acima do item e, sem espaco, abaixo`() {
        assertEquals(Lugar(312, true), lugarDoMenu(topo = 600, linha = 64, menu = 280, tela = 900, folga = 8))
        assertEquals(Lugar(172, false), lugarDoMenu(topo = 100, linha = 64, menu = 280, tela = 900, folga = 8))
    }

    @Test fun `as opcoes nunca saem da tela`() {
        for (topo in 0..536 step 8) {
            val lugar = lugarDoMenu(topo, 64, 420, 600, 8)
            assertTrue("$topo: ${lugar.y}", lugar.y >= 0 && lugar.y + 420 <= 600)
        }
    }

    @Test fun `ao arrastar, o item troca de lugar no meio do vizinho`() {
        assertEquals(2, lugarAoArrastar(y = 128f, altura = 64, quantos = 5))
        assertEquals(2, lugarAoArrastar(y = 155f, altura = 64, quantos = 5))
        assertEquals(3, lugarAoArrastar(y = 165f, altura = 64, quantos = 5))
        assertEquals(0, lugarAoArrastar(y = -200f, altura = 64, quantos = 5))
        assertEquals(4, lugarAoArrastar(y = 900f, altura = 64, quantos = 5))
        assertFalse(abs(lugarAoArrastar(0f, 64, 1)) > 0)
    }
}
