package com.lopex57.inicio

import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Simula dedo, lista e tela a 120 quadros por segundo, sem precisar de um celular. */
class GavetaTest {
    private val curso = 900f
    private val folga = 24f
    private val impulso = 1200f

    private class ListaFalsa : Gaveta.Lista {
        var rolagem = 0
        var lancamento = 0
        override val noTopo get() = rolagem == 0
        override fun rolar(pontos: Int) { rolagem = (rolagem + pontos).coerceIn(0, 5000) }
        override fun lancar(velocidade: Int) { lancamento = velocidade }
    }

    private val lista = ListaFalsa()
    private val gaveta = Gaveta(curso, folga, impulso, lista)
    private var agora = 0L
    private var x = 500f
    private var y = 0f
    private var naLista = true

    private fun tocar(y: Float, naLista: Boolean = true): Boolean {
        this.y = y
        this.x = 500f
        this.naLista = naLista
        return gaveta.tocar(x, y, naLista)
    }

    /** Um quadro com o dedo na tela. Sem a gaveta, quem recebe o dedo é a lista. */
    private fun mover(dy: Float, dx: Float = 0f): Boolean {
        agora += QUADRO
        y += dy
        x += dx
        val daGaveta = gaveta.mover(x, y, agora)
        if (!daGaveta && naLista && gaveta.aberta) lista.rolar(-dy.toInt())
        return daGaveta
    }

    private fun arrastar(total: Float, quadros: Int) = repeat(quadros) { mover(total / quadros) }

    private fun soltar(velocidade: Float) = gaveta.soltar(velocidade, agora)

    /** Deixa a tela terminar sozinha e devolve as posições de cada quadro. */
    private fun terminar(): List<Float> {
        val posicoes = mutableListOf(gaveta.abertura)
        while (!gaveta.parada) {
            agora += QUADRO
            gaveta.quadro(agora)
            posicoes += gaveta.abertura
            assertTrue("não parou em 1 segundo", posicoes.size < 120)
        }
        return posicoes
    }

    // ---------- Acompanhar o dedo ----------

    @Test
    fun `ao puxar para baixo a tela anda junto com o dedo`() {
        gaveta.encaixar(true)
        tocar(600f)
        arrastar(folga, 3)
        repeat(20) {
            val antes = gaveta.abertura
            mover(25f)
            assertEquals(antes - 25f, gaveta.abertura, 0.01f)
        }
    }

    @Test
    fun `ao arrastar para cima a tela anda junto com o dedo`() {
        tocar(2000f)
        arrastar(-folga, 3)
        repeat(20) {
            val antes = gaveta.abertura
            mover(-25f)
            assertEquals(antes + 25f, gaveta.abertura, 0.01f)
        }
    }

    @Test
    fun `a tela para no fim do curso e responde na hora se o dedo inverte`() {
        tocar(2400f)
        arrastar(-1500f, 20)
        assertEquals(curso, gaveta.abertura, 0f)
        mover(30f)
        assertEquals(curso - 30f, gaveta.abertura, 0.01f)
    }

    @Test
    fun `arrastar de lado nao mexe a tela`() {
        gaveta.encaixar(true)
        tocar(600f)
        repeat(10) { assertFalse(mover(8f, dx = 30f)) }
        assertEquals(curso, gaveta.abertura, 0f)
    }

    @Test
    fun `um arrasto que comeca na diagonal nao da um salto`() {
        gaveta.encaixar(true)
        tocar(600f)
        repeat(6) { assertFalse(mover(20f, dx = 25f)) }
        while (!mover(20f)) Unit
        assertEquals(curso - 20f, gaveta.abertura, 0.01f)
    }

    @Test
    fun `puxar para baixo na tela inicial nao faz nada`() {
        tocar(600f, naLista = false)
        repeat(10) { assertFalse(mover(40f)) }
        assertEquals(0f, gaveta.abertura, 0f)
    }

    // ---------- Soltar ----------

    @Test
    fun `soltar com impulso segue o sentido do dedo, mesmo com pouco arrasto`() {
        gaveta.encaixar(true)
        tocar(600f)
        arrastar(90f, 4)
        soltar(3000f)
        terminar()
        assertFalse(gaveta.aberta)
        assertEquals(0f, gaveta.abertura, 0f)
    }

    @Test
    fun `soltar devagar depois de pouco arrasto devolve a tela`() {
        gaveta.encaixar(true)
        tocar(600f)
        arrastar(200f, 30)
        soltar(100f)
        terminar()
        assertTrue(gaveta.aberta)
        assertEquals(curso, gaveta.abertura, 0f)
    }

    @Test
    fun `soltar devagar depois de um terco do curso completa o movimento`() {
        gaveta.encaixar(true)
        tocar(600f)
        arrastar(folga + curso / 3 + 10f, 40)
        soltar(0f)
        terminar()
        assertFalse(gaveta.aberta)
    }

    @Test
    fun `ao soltar a tela continua na velocidade do dedo`() {
        gaveta.encaixar(true)
        tocar(600f)
        arrastar(300f, 12)
        val antes = gaveta.abertura
        soltar(3000f)
        agora += QUADRO
        gaveta.quadro(agora)
        val esperado = 3000f * QUADRO / 1e9f
        assertEquals(esperado, antes - gaveta.abertura, esperado * 0.25f)
    }

    @Test
    fun `chega ao destino sem recuar e em menos de meio segundo`() {
        for (velocidade in listOf(0f, 1200f, 3000f, 9000f, 24000f)) {
            gaveta.encaixar(true)
            tocar(600f)
            arrastar(folga + 400f, 16)
            soltar(velocidade)
            val posicoes = terminar()
            posicoes.zipWithNext { a, b -> assertTrue("recuou com $velocidade: $a para $b", b <= a) }
            assertEquals(0f, gaveta.abertura, 0f)
            assertTrue("demorou ${posicoes.size} quadros com $velocidade", posicoes.size <= 60)
        }
    }

    @Test
    fun `se o sistema toma o gesto a tela volta para onde estava`() {
        tocar(2400f, naLista = false)
        arrastar(-500f, 20)
        gaveta.cancelar(agora)
        terminar()
        assertFalse(gaveta.aberta)
        assertEquals(0f, gaveta.abertura, 0f)
    }

    // ---------- Interromper ----------

    @Test
    fun `tocar no meio do caminho segura a tela e ela segue o novo dedo`() {
        gaveta.irPara(true, agora)
        repeat(6) { agora += QUADRO; gaveta.quadro(agora) }
        val segura = gaveta.abertura
        assertTrue(segura > 0f && segura < curso - folga)
        assertTrue(tocar(1200f))
        agora += 20 * QUADRO
        gaveta.quadro(agora)
        assertEquals(segura, gaveta.abertura, 0f)
        mover(10f)
        assertEquals(segura - 10f, gaveta.abertura, 0.01f)
    }

    @Test
    fun `um toque parado no meio do caminho nao muda o destino`() {
        gaveta.irPara(true, agora)
        repeat(4) { agora += QUADRO; gaveta.quadro(agora) }
        assertTrue(gaveta.abertura < curso / 2)
        tocar(1200f)
        agora += 5 * QUADRO
        soltar(0f)
        terminar()
        assertTrue(gaveta.aberta)
    }

    @Test
    fun `quando ja esta quase no lugar o toque e um toque comum`() {
        gaveta.irPara(true, agora)
        while (curso - gaveta.abertura > folga) { agora += QUADRO; gaveta.quadro(agora) }
        assertFalse(gaveta.parada)
        assertFalse(tocar(1200f))
        assertTrue(gaveta.parada)
        assertEquals(curso, gaveta.abertura, 0f)
    }

    @Test
    fun `voltar no meio da abertura inverte sem tranco`() {
        gaveta.irPara(true, agora)
        repeat(8) { agora += QUADRO; gaveta.quadro(agora) }
        val antes = gaveta.abertura
        agora += QUADRO
        gaveta.quadro(agora)
        val passo = gaveta.abertura - antes
        gaveta.irPara(false, agora)
        val ali = gaveta.abertura
        agora += QUADRO
        gaveta.quadro(agora)
        assertTrue("inverteu de uma vez", gaveta.abertura - ali > passo * 0.3f)
        terminar()
        assertEquals(0f, gaveta.abertura, 0f)
    }

    // ---------- Lista ----------

    @Test
    fun `a lista rola ate o topo e a tela continua com o mesmo dedo`() {
        gaveta.encaixar(true)
        lista.rolagem = 300
        tocar(600f)
        repeat(12) { assertFalse(mover(25f)) }
        assertTrue(lista.noTopo)
        assertTrue(mover(25f))
        assertEquals(curso - 25f, gaveta.abertura, 0.01f)
        mover(25f)
        assertEquals(curso - 50f, gaveta.abertura, 0.01f)
    }

    @Test
    fun `subindo de novo com o mesmo dedo a lista volta a rolar`() {
        gaveta.encaixar(true)
        lista.rolagem = 100
        tocar(600f)
        arrastar(200f, 8)
        assertEquals(curso - 100f, gaveta.abertura, 0.01f)
        arrastar(-100f, 4)
        assertEquals(curso, gaveta.abertura, 0.01f)
        arrastar(-80f, 4)
        assertEquals(80, lista.rolagem)
        soltar(-2000f)
        assertEquals(2000, lista.lancamento)
        assertTrue(gaveta.aberta && gaveta.parada)
    }

    @Test
    fun `lancar a lista de volta para o topo nao fecha a tela`() {
        gaveta.encaixar(true)
        lista.rolagem = 60
        tocar(1200f)
        arrastar(120f, 4)
        arrastar(-560f, 40)
        assertEquals(500, lista.rolagem)
        arrastar(100f, 3)
        soltar(3000f)
        assertEquals(-3000, lista.lancamento)
        assertTrue(gaveta.aberta && gaveta.parada)
    }

    @Test
    fun `trocar de dedo no meio do arrasto nao move a tela`() {
        tocar(2400f, naLista = false)
        arrastar(-400f, 12)
        val antes = gaveta.abertura
        y = 1300f
        gaveta.trocarDeDedo(y)
        assertEquals(antes, gaveta.abertura, 0f)
        mover(-15f)
        assertEquals(antes + 15f, gaveta.abertura, 0.01f)
    }

    @Test
    fun `depois de desistir o mesmo dedo nao abre a tela`() {
        tocar(2400f, naLista = false)
        gaveta.cancelar(agora)
        repeat(10) { assertFalse(mover(-60f)) }
        assertEquals(0f, gaveta.abertura, 0f)
    }

    @Test
    fun `um puxao rapido para chegar ao topo nao fecha a lista`() {
        gaveta.encaixar(true)
        lista.rolagem = 200
        tocar(600f)
        arrastar(600f, 12)
        assertTrue(gaveta.abertura < curso)
        soltar(6000f)
        terminar()
        assertTrue(gaveta.aberta)
    }

    @Test
    fun `continuar puxando de proposito depois do topo fecha a lista`() {
        gaveta.encaixar(true)
        lista.rolagem = 200
        tocar(600f)
        arrastar(800f, 60)
        soltar(1500f)
        terminar()
        assertFalse(gaveta.aberta)
    }

    @Test
    fun `puxar pela barra de busca fecha mesmo com a lista rolada`() {
        gaveta.encaixar(true)
        lista.rolagem = 700
        tocar(150f, naLista = false)
        arrastar(300f, 12)
        assertEquals(curso - 300f + folga, gaveta.abertura, 0.01f)
        soltar(2000f)
        terminar()
        assertFalse(gaveta.aberta)
        assertEquals(700, lista.rolagem)
    }

    @Test
    fun `abrir com um arrasto longo nao rola a lista`() {
        tocar(2400f, naLista = false)
        arrastar(-1800f, 20)
        soltar(-5000f)
        assertEquals(0, lista.rolagem)
        assertEquals(0, lista.lancamento)
        assertTrue(gaveta.aberta && gaveta.parada)
    }

    // ---------- Qualquer sequência ----------

    @Test
    fun `em qualquer sequencia de dedos a tela nunca anda mais que o dedo e termina em uma das pontas`() {
        val sorteio = Random(57)
        repeat(3000) {
            gaveta.encaixar(sorteio.nextBoolean())
            lista.rolagem = if (sorteio.nextBoolean()) 0 else sorteio.nextInt(800)
            repeat(1 + sorteio.nextInt(4)) {
                tocar(sorteio.nextInt(200, 2600).toFloat(), sorteio.nextBoolean())
                var passo = sorteio.nextInt(-60, 61).toFloat()
                repeat(sorteio.nextInt(40)) {
                    if (sorteio.nextInt(8) == 0) passo = sorteio.nextInt(-90, 91).toFloat()
                    val antes = gaveta.abertura
                    mover(passo, dx = sorteio.nextInt(-90, 91).toFloat())
                    assertTrue("a tela andou mais que o dedo", abs(gaveta.abertura - antes) <= abs(passo) + 0.01f)
                    assertTrue("saiu do curso", gaveta.abertura in 0f..curso)
                }
                if (sorteio.nextInt(5) == 0) gaveta.cancelar(agora) else soltar(passo * 120f)
                repeat(sorteio.nextInt(30)) {
                    agora += QUADRO
                    gaveta.quadro(agora)
                    assertTrue("saiu do curso", gaveta.abertura in 0f..curso)
                }
            }
            terminar()
            assertEquals(if (gaveta.aberta) curso else 0f, gaveta.abertura, 0f)
        }
    }

    private companion object {
        const val QUADRO = 1_000_000_000L / 120
    }
}
