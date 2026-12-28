package com.lopex57.inicio

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * As telas não podem cortar nem esticar um ícone. O Android corta tudo o que passa
 * da borda da linha, e estica a imagem que não tem a medida exata da vista.
 */
class TelasTest {
    private val res = listOf("src/main/res", "app/src/main/res").map { File(it) }.first { it.isDirectory }

    private fun elementos(arquivo: String): List<Element> {
        val nos = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(res, "layout/$arquivo")).getElementsByTagName("*")
        return (0 until nos.length).map { nos.item(it) as Element }
    }

    private fun vista(arquivo: String, id: String): Element =
        elementos(arquivo).first { it.getAttribute("android:id") == "@+id/$id" }

    @Test fun asLinhasNaoEmpurramOIconeParaForaDaBorda() {
        for (arquivo in listOf("item_app.xml", "item_favorito.xml")) for (e in elementos(arquivo)) {
            for (i in 0 until e.attributes.length) {
                val a = e.attributes.item(i)
                val margem = "margin" in a.nodeName || "translation" in a.nodeName
                assertFalse("$arquivo: ${a.nodeName}=${a.nodeValue}", margem && a.nodeValue.startsWith("-"))
            }
        }
    }

    /** As listas começam 4 dp antes da margem; a tela em volta não pode cortar essa parte. */
    @Test fun aTelaEmVoltaNaoCortaAsListas() {
        for ((arquivo, id) in listOf("tela_inicio.xml" to "inicio", "tela_busca.xml" to "busca")) {
            assertEquals(arquivo, "false", vista(arquivo, id).getAttribute("android:clipToPadding"))
        }
        assertEquals("@dimen/recuo_dos_icones", vista("tela_inicio.xml", "favoritos").getAttribute("android:layout_marginStart"))
        val pai = vista("tela_busca.xml", "lista").parentNode as Element
        assertEquals("@dimen/recuo_dos_icones", pai.getAttribute("android:layout_marginStart"))
    }

    /** A medida da vista é a mesma que o conversor lê, então a imagem nunca é esticada. */
    @Test fun aMedidaDosIconesFicaEmUmLugarSo() {
        val onde = listOf(
            Triple("item_favorito.xml", "icone", "icone_inicio"),
            Triple("item_app.xml", "icone", "icone_lista"),
            Triple("tela_trocar.xml", "previa", "icone_previa")
        )
        val medidas = File(res, "values/medidas.xml").readText()
        for ((arquivo, id, medida) in onde) {
            val v = vista(arquivo, id)
            assertEquals(arquivo, "@dimen/$medida", v.getAttribute("android:layout_width"))
            assertEquals(arquivo, "@dimen/$medida", v.getAttribute("android:layout_height"))
            assertEquals("$arquivo: a folga encolheria a imagem", "", v.getAttribute("android:padding"))
            assertTrue(medida, "name=\"$medida\"" in medidas)
        }
    }

    /** Os desenhos do launcher também têm de caber: o traço tem 0,8 de cada lado. */
    @Test fun osDesenhosTemATelaToda() {
        val medidas = File(res, "values/medidas.xml").readText()
        assertTrue("o recuo tem de ser igual ao que a linha perdia", "<dimen name=\"recuo_dos_icones\">-4dp</dimen>" in medidas)
    }
}
