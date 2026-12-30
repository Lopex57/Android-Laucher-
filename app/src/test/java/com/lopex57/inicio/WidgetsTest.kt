package com.lopex57.inicio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetsTest {
    private val duas = Vitrine().com(7, 56).com(9, 126)
    private fun ver(v: Vitrine) = v.widgets.map { Triple(it.id, it.altura, it.colorido) }

    @Test fun entraEmbaixoDosOutrosESemCor() =
        assertEquals(listOf(Triple(7, 56, false), Triple(9, 126, false)), ver(duas))

    @Test fun mudarUmNaoMexeNosOutros() {
        assertEquals(listOf(Triple(7, 56, false), Triple(9, 200, false)), ver(duas.comAltura(9, 200)))
        assertEquals(listOf(Triple(7, 56, true), Triple(9, 126, false)), ver(duas.comCor(7, true)))
        assertEquals(listOf(Triple(9, 126, false)), ver(duas.sem(7)))
        assertEquals(ver(duas), ver(duas.sem(3)))
    }

    @Test fun esqueceOsQueOAndroidJaApagou() = assertEquals(listOf(9), duas.so(setOf(9, 12)).widgets.map { it.id })

    @Test fun guardarELerDevolveOMesmo() {
        val v = duas.comCor(9, true)
        assertEquals(ver(v), ver(Vitrine.ler(v.guardar())))
        assertEquals(0, Vitrine.ler(Vitrine().guardar()).widgets.size)
    }

    @Test fun textoEstragadoNaoDerrubaOLauncher() {
        assertEquals(0, Vitrine.ler(null).widgets.size)
        assertEquals(listOf(3), Vitrine.ler("x\n1;2\n3;80;1\n\n4;;0\n5;-9;0\n3;90;0").widgets.map { it.id })
    }

    @Test fun oTamanhoEmQuadradosSegueATabelaDoAndroid() {
        assertEquals(listOf(1, 1, 2, 3, 4), listOf(0, 40, 110, 180, 250).map { quadrados(it) })
        assertEquals(2, quadrados(41))
    }

    @Test fun aAlturaInicialNuncaFicaAbaixoDoMinimo() {
        assertEquals(56, alturaDeEntrada(1, 40))
        assertEquals(126, alturaDeEntrada(2, 110))
        assertEquals(150, alturaDeEntrada(2, 150))
    }

    @Test fun oNovoEncolheParaCaberMasNaoAlemDoMinimo() {
        assertEquals(126, alturaDoNovo(126, 60, 300))
        assertEquals(90, alturaDoNovo(126, 60, 90))
        assertNull(alturaDoNovo(126, 60, 59))
    }

    @Test fun oLivreDescontaOsVaos() {
        assertEquals(300, livreParaMais(300, emptyList(), 14))
        assertEquals(300 - 56 - 14 - 126 - 14, livreParaMais(300, listOf(56, 126), 14))
    }

    @Test fun comLugarCadaUmTemASuaAltura() =
        assertEquals(listOf(56, 126), alturasQueCabem(listOf(56, 126), listOf(40, 60), 300, 14))

    @Test fun comPoucoLugarTodosEncolhemUmPouco() {
        val a = alturasQueCabem(listOf(100, 200), listOf(50, 100), 229, 14)
        assertTrue(a.sum() in 214..215)
        assertTrue(a[0] in 50..99 && a[1] in 100..199)
    }

    @Test fun oQueNaoCabeNemNoMinimoEspera() {
        assertEquals(listOf(56, 0), alturasQueCabem(listOf(56, 200), listOf(50, 180), 100, 14))
        assertEquals(listOf(0, 0), alturasQueCabem(listOf(56, 200), listOf(50, 180), 20, 14))
        assertEquals(emptyList<Int>(), alturasQueCabem(emptyList(), emptyList(), 100, 14))
    }

    @Test fun nuncaPassamDoEspaco() {
        for (espaco in 0..700 step 7) for (n in 1..4) {
            val desejadas = (1..n).map { 40 + 53 * it }
            val a = alturasQueCabem(desejadas, desejadas.map { it - 25 }, espaco, 14)
            val vistos = a.count { it > 0 }
            assertTrue("$espaco $n $a", a.sum() + 14 * maxOf(0, vistos - 1) <= espaco)
            for (i in a.indices) assertTrue(a[i] == 0 || a[i] in desejadas[i] - 25..desejadas[i])
        }
    }

    @Test fun oMinimoMaiorQueOEscolhidoNaoAtrapalha() =
        assertEquals(listOf(80), alturasQueCabem(listOf(80), listOf(200), 90, 14))
}
