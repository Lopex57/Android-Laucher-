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
        for (arquivo in listOf("item_app.xml", "item_favorito.xml", "item_escolha.xml", "item_destino.xml")) for (e in elementos(arquivo)) {
            for (i in 0 until e.attributes.length) {
                val a = e.attributes.item(i)
                val margem = "margin" in a.nodeName || "translation" in a.nodeName
                assertFalse("$arquivo: ${a.nodeName}=${a.nodeValue}", margem && a.nodeValue.startsWith("-"))
            }
        }
    }

    /** As listas começam antes da margem; a tela em volta não pode cortar essa parte. */
    @Test fun aTelaEmVoltaNaoCortaAsListas() {
        for ((arquivo, id) in listOf("tela_inicio.xml" to "inicio", "tela_pasta.xml" to "pasta")) {
            assertEquals(arquivo, "false", vista(arquivo, id).getAttribute("android:clipToPadding"))
        }
        val pai = vista("tela_pasta.xml", "pasta_lista").parentNode as Element
        assertEquals("@dimen/recuo_dos_icones", pai.getAttribute("android:layout_marginStart"))
    }

    /** No início, na lista e nos resultados, o ícone começa no mesmo ponto: 4 dp antes da margem de 32. */
    @Test fun osIconesDasTresListasFicamAlinhados() {
        val medidas = File(res, "values/medidas.xml").readText()
        fun medida(nome: String) = Regex("name=\"$nome\">(-?\\d+)dp<").find(medidas)!!.groupValues[1].toInt()
        for (arquivo in listOf("item_app.xml", "item_favorito.xml")) {
            assertEquals(arquivo, "@dimen/folga_da_linha", elementos(arquivo).first().getAttribute("android:paddingStart"))
        }
        assertEquals("@dimen/recuo_da_linha", vista("tela_inicio.xml", "favoritos").getAttribute("android:layout_marginStart"))
        for (id in listOf("lista", "achados")) {
            assertEquals(id, "@dimen/margem_da_linha", vista("tela_busca.xml", id).getAttribute("android:layout_marginStart"))
        }
        assertEquals(28, 32 + medida("recuo_da_linha") + medida("folga_da_linha"))
        assertEquals(28, medida("margem_da_linha") + medida("folga_da_linha"))
    }

    /** O melhor resultado tem de continuar junto do campo quando o teclado abre. */
    @Test fun osResultadosFicamPresosEmbaixo() {
        val lista = vista("tela_busca.xml", "achados")
        assertEquals("true", lista.getAttribute("android:stackFromBottom"))
        assertEquals("alwaysScroll", lista.getAttribute("android:transcriptMode"))
    }

    /** A medida da vista é a mesma que o conversor lê, então a imagem nunca é esticada. */
    @Test fun aMedidaDosIconesFicaEmUmLugarSo() {
        val onde = listOf(
            Triple("item_favorito.xml", "icone", "icone_inicio"),
            Triple("item_app.xml", "icone", "icone_inicio"),
            Triple("item_escolha.xml", "icone", "icone_lista"),
            Triple("tela_trocar.xml", "previa", "icone_previa"),
            Triple("tela_trocar.xml", "previa_pasta", "pasta_previa"),
            Triple("tela_trocar.xml", "previa_dentro", "dentro_previa")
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

    /**
     * Uma linha que começa antes da margem, dentro de uma tela que centraliza, anda para
     * a esquerda duas vezes e a tela corta a seta de voltar. Precisa dizer que é do começo.
     */
    @Test fun aSetaDeVoltarNaoSaiPelaBorda() {
        for (arquivo in File(res, "layout").list()!!.filter { it.startsWith("tela_") }) for (e in elementos(arquivo)) {
            val pai = e.parentNode as? Element ?: continue
            val recuada = e.getAttribute("android:layout_marginStart").startsWith("-")
            val centralizado = "center" in pai.getAttribute("android:gravity") && pai.getAttribute("android:orientation") == "vertical"
            if (recuada && centralizado) assertEquals(arquivo, "start", e.getAttribute("android:layout_gravity"))
        }
    }

    /**
     * O Android não entrega toques fora da vista de cima. Com pouco vazio, o recado cobre
     * a data, então precisa morar na mesma vista que ela; se não, "Voltar atrás" aparece
     * mas não responde.
     */
    @Test fun oRecadoDoInicioRespondeAoDedoInteiro() {
        val pai = vista("tela_inicio.xml", "recado_inicio").parentNode as Element
        val dentro = pai.getElementsByTagName("*")
        val nomes = (0 until dentro.length).map { (dentro.item(it) as Element).getAttribute("android:id") }
        assertTrue("$nomes", "@+id/data" in nomes && "@+id/espaco" in nomes)
    }

    /** O contorno de pasta nunca some, e o desenho de dentro é o mesmo que os aplicativos usam. */
    @Test fun oIconeDaPastaMostraSempreAPasta() {
        fun tracos(arquivo: String) = Regex("pathData=\"([^\"]+)\"").findAll(File(res, "drawable/$arquivo").readText()).map { it.groupValues[1] }.toList()
        val contorno = tracos("ic_pasta.xml").single()
        val codigo = File(res, "../java/com/lopex57/inicio/Desenho.kt").readText()
        val nomes = Regex("R\\.drawable\\.desenho_(\\w+), R\\.drawable\\.pasta_(\\w+)").findAll(codigo).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals(35, nomes.size)
        for ((desenho, pasta) in nomes) {
            assertEquals(desenho, pasta)
            assertEquals(pasta, listOf(contorno) + tracos("desenho_$desenho.xml"), tracos("pasta_$pasta.xml"))
        }
    }

    /** O tamanho do nome na tela é o mesmo que a regra das pastas usa para cortar. */
    @Test fun oNomeDaPastaTemUmLimiteSo() {
        assertEquals(Pasta.MAIOR_NOME.toString(), vista("tela_pasta.xml", "pasta_nome").getAttribute("android:maxLength"))
    }

    /** A altura normal da linha é a do XML; o código só mexe nela em telas baixas. */
    @Test fun aLinhaDoInicioTemUmaAlturaSo() {
        assertEquals("${LINHA_NORMAL}dp", elementos("item_favorito.xml").first().getAttribute("android:layout_height"))
    }
}
