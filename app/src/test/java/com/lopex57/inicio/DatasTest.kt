package com.lopex57.inicio

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** As datas do calendário. As de 2027 foram conferidas com calendários oficiais. */
class DatasTest {
    private val londrina = Cidade("Londrina", "Paraná, Brasil", -23.31, -51.16)

    private fun nomes(ano: Int, mes: Int, cidade: Cidade? = londrina) =
        datasDoMes(ano, mes, cidade).map { "${it.dia.dayOfMonth} ${it.nome}" }

    @Test fun aPascoaCaiNoDiaCerto() {
        val certas = listOf("2024-03-31", "2025-04-20", "2026-04-05", "2027-03-28", "2028-04-16", "2038-04-25", "2049-04-18", "2076-04-19", "2100-03-28")
        for (dia in certas) assertEquals(LocalDate.parse(dia), pascoa(dia.take(4).toInt()))
        for (ano in 1900..2199) {
            val dia = pascoa(ano)
            assertEquals("$dia", DayOfWeek.SUNDAY, dia.dayOfWeek)
            assertTrue("$dia", dia >= LocalDate.of(ano, 3, 22) && dia <= LocalDate.of(ano, 4, 25))
        }
    }

    @Test fun osDezFeriadosNacionais() {
        val feriados = (1..12).flatMap { datasDoMes(2027, it, null) }.filter { it.tipo == Tipo.NACIONAL }.map { it.dia.toString().drop(5) }
        assertEquals(listOf("01-01", "03-26", "04-21", "05-01", "09-07", "10-12", "11-02", "11-15", "11-20", "12-25"), feriados)
        assertTrue("a Consciência Negra é nacional desde 2024", datasDoMes(2023, 11, null).none { it.dia.dayOfMonth == 20 && it.tipo == Tipo.NACIONAL })
    }

    @Test fun asDatasQueMudamDeAnoParaAno() {
        assertEquals(listOf("8 Carnaval", "9 Carnaval", "10 Quarta-feira de Cinzas"), nomes(2027, 2))
        assertEquals(listOf("8 Dia da Mulher", "26 Sexta-feira Santa", "28 Páscoa"), nomes(2027, 3))
        assertEquals(listOf("1 Dia do Trabalho", "9 Dia das Mães", "27 Corpus Christi"), nomes(2027, 5))
        assertEquals("com o mês começando no domingo", listOf("8 Dia dos Pais"), nomes(2027, 8))
        assertEquals("10 Dia das Mães", nomes(2026, 5)[1])
        assertEquals(listOf("9 Dia dos Pais"), nomes(2026, 8))
    }

    @Test fun osFeriadosDaCidadeSoAparecemNela() {
        assertEquals(listOf("4 Padroeiro da cidade", "12 Dia dos Namorados"), nomes(2027, 6))
        assertEquals("10 Aniversário da cidade", nomes(2027, 12).first())
        for (outra in listOf(null, Cidade("Curitiba", "Paraná, Brasil", -25.4, -49.2), Cidade("Londrina", "Buenos Aires, Argentina", 0.0, 0.0))) {
            assertEquals(listOf("12 Dia dos Namorados"), nomes(2027, 6, outra))
            assertTrue((1..12).all { mes -> datasDoMes(2027, mes, outra).none { it.tipo == Tipo.CIDADE } })
        }
    }

    @Test fun duasDatasNoMesmoDiaComOFeriadoPrimeiro() {
        val outubro = datasDoMes(2027, 10, null)
        assertEquals(listOf(12, 12, 15), outubro.map { it.dia.dayOfMonth })
        assertEquals(Tipo.NACIONAL, outubro.first().tipo)
        assertTrue(outubro.first().feriado && !outubro[1].feriado)
    }

    @Test fun aSemanaComecaNaSegunda() {
        assertEquals("1º de dezembro de 2026 é uma terça", 1, vaoDoMes(2026, 12))
        assertEquals("1º de março de 2027 é uma segunda", 0, vaoDoMes(2027, 3))
        assertEquals("1º de agosto de 2027 é um domingo", 6, vaoDoMes(2027, 8))
        assertEquals(5, semanasDoMes(2026, 12))
        assertEquals("fevereiro de 2027 cabe em quatro", 4, semanasDoMes(2027, 2))
        assertEquals("agosto de 2027 precisa de seis", 6, semanasDoMes(2027, 8))
    }

    @Test fun oDiaCabeEmTelasMenores() {
        assertEquals(50, alturaDoDia(981))
        assertEquals(43, alturaDoDia(800))
        assertEquals("nunca menor do que dá para tocar", 32, alturaDoDia(560))
    }
}
